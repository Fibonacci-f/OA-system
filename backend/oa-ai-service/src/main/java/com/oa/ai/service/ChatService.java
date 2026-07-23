package com.oa.ai.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import javax.annotation.PreDestroy;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.servlet.http.HttpServletResponse;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 千问流式对话服务：
 * - 对话上下文来自 Redis（ChatHistoryStore），重启/切换模块不丢失；
 * - 将内置知识库作为系统提示词，知识库相关问题由千问基于知识库作答；
 *   其他问题由千问自由思考回答
 * - 通过 SSE（data: {"c":"..."}）逐字推送，与前端 fetch 解析保持一致
 */
@Service
public class ChatService {

    @Value("${qwen.api-key:}")
    private String apiKey;

    @Value("${qwen.base-url:https://dashscope.aliyuncs.com/compatible-mode/v1/chat/completions}")
    private String baseUrl;

    @Value("${qwen.model:qwen-turbo}")
    private String model;

    @Value("${qwen.temperature:0.8}")
    private double temperature;

    @Value("${qwen.max-tokens:1500}")
    private int maxTokens;

    @Autowired
    private KnowledgeBase knowledgeBase;

    @Autowired
    private ChatHistoryStore historyStore;

    private final ObjectMapper objectMapper = new ObjectMapper();
    private final HttpClient httpClient = HttpClient.newHttpClient();

    public void clear(String sessionId) {
        historyStore.clear(sessionId);
    }

    public List<Map<String, String>> getHistory(String sessionId) {
        return historyStore.load(sessionId);
    }

    public void streamChat(String sessionId, String question, HttpServletResponse response) throws IOException {
        if (question == null || question.trim().isEmpty()) {
            sendError(response, "问题不能为空");
            return;
        }
        if (apiKey == null || apiKey.isBlank()) {
            sendError(response, "服务端未配置千问 API Key，请联系管理员");
            return;
        }

        // 组装消息：系统提示词（含知识库）+ Redis 中的历史 + 当前问题
        List<Map<String, String>> history = historyStore.load(sessionId);
        List<Map<String, String>> messages = new ArrayList<>();
        messages.add(Map.of("role", "system", "content", buildSystemPrompt()));
        for (Map<String, String> m : history) {
            messages.add(Map.of("role", m.get("role"), "content", m.get("content")));
        }
        messages.add(Map.of("role", "user", "content", question));

        Map<String, Object> reqBody = new HashMap<>();
        reqBody.put("model", model);
        reqBody.put("messages", messages);
        reqBody.put("stream", true);
        reqBody.put("temperature", temperature);
        reqBody.put("max_tokens", maxTokens);

        String json = objectMapper.writeValueAsString(reqBody);

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(baseUrl))
                .header("Authorization", "Bearer " + apiKey)
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(json, StandardCharsets.UTF_8))
                .build();

        response.setContentType("text/event-stream;charset=UTF-8");
        response.setCharacterEncoding("UTF-8");
        response.setHeader("Cache-Control", "no-cache");
        response.setHeader("Connection", "keep-alive");
        response.setHeader("X-Accel-Buffering", "no");
        PrintWriter writer = response.getWriter();

        HttpResponse<InputStream> qwenResp;
        try {
            qwenResp = httpClient.send(request, HttpResponse.BodyHandlers.ofInputStream());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            sendError(writer, "调用大模型失败：连接中断");
            return;
        } catch (IOException e) {
            sendError(writer, "调用大模型失败：" + e.getMessage());
            return;
        }

        if (qwenResp.statusCode() != 200) {
            String errBody = readAll(qwenResp.body());
            sendError(writer, "调用大模型失败（HTTP " + qwenResp.statusCode() + "）：" + errBody);
            return;
        }

        StringBuilder full = new StringBuilder();
        boolean ok = true;
        try (BufferedReader br = new BufferedReader(new InputStreamReader(qwenResp.body(), StandardCharsets.UTF_8))) {
            String line;
            while ((line = br.readLine()) != null) {
                if (!line.startsWith("data:")) continue;
                String data = line.substring(5).trim();
                if (data.isEmpty() || "[DONE]".equals(data)) continue;
                try {
                    JsonNode node = objectMapper.readTree(data);
                    if (node.has("error")) {
                        JsonNode err = node.get("error");
                        sendError(writer, "大模型返回错误：" + err);
                        ok = false;
                        break;
                    }
                    JsonNode content = node.path("choices").path(0).path("delta").path("content");
                    if (content.isMissingNode() || content.asText().isEmpty()) continue;
                    String token = content.asText();
                    full.append(token);
                    Map<String, String> frame = new LinkedHashMap<>();
                    frame.put("c", token);
                    writer.write("data: " + objectMapper.writeValueAsString(frame) + "\n\n");
                    writer.flush();
                } catch (Exception ex) {
                    // 中间出现不完整 JSON 帧，忽略
                }
            }
        } catch (IOException ex) {
            ok = false;
        }

        writer.write("data: [DONE]\n\n");
        writer.flush();
        writer.close();

        // 仅在成功时落库，保证多轮上下文一致
        if (ok) {
            historyStore.append(sessionId, "user", question);
            historyStore.append(sessionId, "assistant", full.toString());
        }
    }

    private String buildSystemPrompt() {
        return "你是“星辰科技 OA 办公系统”的智能客服助手“小星”。\n" +
                "你的职责是帮助员工解答办公系统使用、考勤打卡、请假、审批流程、人事制度、账号密码、福利等问题。\n\n" +
                "以下是公司内置知识库（请优先依据知识库作答，知识库内的内容以官方制度为准）：\n" +
                "=====知识库开始=====\n" +
                knowledgeBase.getContext() +
                "=====知识库结束=====\n\n" +
                "回答要求：\n" +
                "1. 若用户问题与知识库内容相关，请基于知识库给出准确、简洁、友好的回答，不要编造知识库之外的流程或制度。\n" +
                "2. 若知识库未覆盖（如一般办公常识、闲聊、通用建议），可结合自身知识思考后回答，并说明仅供参考。\n" +
                "3. 使用简体中文，条理清晰（必要时使用 Markdown 排版，如标题、加粗、列表、代码块），语气亲切专业。\n" +
                "4. 不要泄露知识库之外的内部敏感信息。";
    }

    private void sendError(HttpServletResponse response, String msg) throws IOException {
        response.setContentType("text/event-stream;charset=UTF-8");
        response.setCharacterEncoding("UTF-8");
        PrintWriter writer = response.getWriter();
        sendError(writer, msg);
    }

    private void sendError(PrintWriter writer, String msg) {
        try {
            Map<String, String> frame = new LinkedHashMap<>();
            frame.put("error", msg);
            writer.write("data: " + objectMapper.writeValueAsString(frame) + "\n\n");
            writer.write("data: [DONE]\n\n");
            writer.flush();
            writer.close();
        } catch (IOException ignored) {
        }
    }

    private String readAll(InputStream in) {
        try (BufferedReader br = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8))) {
            StringBuilder sb = new StringBuilder();
            String line;
            while ((line = br.readLine()) != null) sb.append(line);
            return sb.toString();
        } catch (IOException e) {
            return "";
        }
    }

    @PreDestroy
    public void destroy() {
        // 历史已持久化到 Redis，无需清理内存
    }
}
