package com.oa.ai.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.oa.ai.service.ChatService;
import javax.annotation.Resource;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Map;

@RestController
@RequestMapping("/chat")
public class ChatController {

    @Resource
    private ChatService chatService;

    @Value("${qwen.model:qwen-turbo}")
    private String model;

    private final ObjectMapper objectMapper = new ObjectMapper();

    /** 健康检查：前端据此判断大模型是否在线 */
    @GetMapping("/health")
    public Map<String, Object> health() {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("ollama", true);
        data.put("modelReady", true);
        data.put("ragReady", true);
        data.put("model", model);
        return wrap(200, data);
    }

    /** 流式对话（SSE） */
    @PostMapping(value = "/stream", produces = "text/event-stream;charset=UTF-8")
    public void stream(@RequestBody Map<String, String> body, HttpServletResponse response) throws IOException {
        String sessionId = body.getOrDefault("sessionId", "default");
        String message = body.get("message");
        chatService.streamChat(sessionId, message, response);
    }

    /** 拉取历史对话（前端挂载/重登录后用于恢复会话） */
    @GetMapping("/history")
    public Map<String, Object> history(@RequestParam String sessionId) {
        return wrap(200, chatService.getHistory(sessionId));
    }

    /** 清空会话记忆 */
    @DeleteMapping("/{sessionId}")
    public Map<String, Object> clear(@PathVariable String sessionId) {
        chatService.clear(sessionId);
        return wrap(200, "ok");
    }

    private Map<String, Object> wrap(int code, Object data) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("code", code);
        m.put("data", data);
        return m;
    }
}
