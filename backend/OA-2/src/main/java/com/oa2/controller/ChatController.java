package com.oa2.controller;

import com.oa2.dao.KbDocDao;
import com.oa2.pojo.ChatAnswer;
import com.oa2.pojo.KbDoc;
import com.oa2.util.RESP;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.List;

/**
 * 员工端 - AI 客服 FAQ 降级问答（当 AI 大模型服务不可用时使用本地知识库）
 * 完整路由前缀：/api/v1/employee/chat
 */
@RestController
@RequestMapping("/chat")
public class ChatController {

    @Autowired
    private KbDocDao kbDocDao;

    /** 首屏推荐问题（热门） */
    @GetMapping("/suggestions")
    public RESP suggestions() {
        List<String> list = kbDocDao.selectHotQuestions();
        return RESP.ok(list);
    }

    /** 本地知识库问答 */
    @PostMapping("/ask")
    public RESP ask(@RequestBody java.util.Map<String, String> body) {
        String question = body == null ? "" : body.getOrDefault("question", "");
        ChatAnswer answer = new ChatAnswer();

        List<KbDoc> hits = (question == null || question.trim().isEmpty())
                ? new ArrayList<>()
                : kbDocDao.search(question.trim());

        if (hits != null && !hits.isEmpty()) {
            KbDoc best = hits.get(0);
            answer.setAnswer(best.getAnswer());
            answer.setMatched(true);
            answer.setConfidence(0.9);

            // 其余命中项作为相关问题
            for (int i = 1; i < hits.size(); i++) {
                KbDoc h = hits.get(i);
                answer.getRelated().add(new ChatAnswer.Related(h.getQuestion(), 0.8 - i * 0.1));
            }
        } else {
            answer.setAnswer("抱歉，我暂时没有从知识库中找到与您问题完全匹配的答案。您可以换种说法，或联系部门管理员 / 行政部前台获取帮助。");
            answer.setMatched(false);
            answer.setConfidence(0.0);
        }

        // 推荐问题：取热门问题（最多 4 条）
        List<String> hot = kbDocDao.selectHotQuestions();
        if (hot != null) {
            answer.setSuggestions(new ArrayList<>(hot.size() > 4 ? hot.subList(0, 4) : hot));
        }

        return RESP.ok(answer);
    }
}
