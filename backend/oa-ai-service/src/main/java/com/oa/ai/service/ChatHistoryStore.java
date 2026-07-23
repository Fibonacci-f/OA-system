package com.oa.ai.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import redis.clients.jedis.Jedis;
import redis.clients.jedis.JedisPool;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 对话历史存储：
 * - 优先写入/读取 Redis（key = oa:ai:chat:history:{sessionId}），重启不丢；
 * - Redis 不可用时降级到内存 Map（单实例、重启后丢失），保证对话不崩。
 * 每条消息以 {"role":"user|assistant","content":"..."} 的 JSON 字符串存入列表，
 * 仅保留最近 maxLen 条以控制后续调用 token 开销。
 */
@Service
public class ChatHistoryStore {

    @Autowired
    private JedisPool jedisPool;
    @Autowired
    private ObjectMapper objectMapper;

    @Value("${chat.history.max:40}")
    private int maxLen;

    private static final String KEY_PREFIX = "oa:ai:chat:history:";
    private final Map<String, List<Map<String, String>>> memoryFallback = new ConcurrentHashMap<>();

    private String key(String sessionId) {
        return KEY_PREFIX + sessionId;
    }

    public List<Map<String, String>> load(String sessionId) {
        try (Jedis j = jedisPool.getResource()) {
            List<String> raw = j.lrange(key(sessionId), 0, -1);
            List<Map<String, String>> list = new ArrayList<>();
            for (String s : raw) {
                try {
                    list.add(objectMapper.readValue(s, new TypeReference<Map<String, String>>() {}));
                } catch (Exception ignored) {
                }
            }
            return list;
        } catch (Exception e) {
            return memoryFallback.getOrDefault(sessionId, new ArrayList<>());
        }
    }

    public void append(String sessionId, String role, String content) {
        Map<String, String> m = new LinkedHashMap<>();
        m.put("role", role);
        m.put("content", content);
        try {
            String json = objectMapper.writeValueAsString(m);
            try (Jedis j = jedisPool.getResource()) {
                j.rpush(key(sessionId), json);
                j.ltrim(key(sessionId), -maxLen, -1);
            }
        } catch (Exception e) {
            List<Map<String, String>> list = memoryFallback.computeIfAbsent(sessionId, k -> new ArrayList<>());
            list.add(m);
            while (list.size() > maxLen) list.remove(0);
        }
    }

    public void clear(String sessionId) {
        try (Jedis j = jedisPool.getResource()) {
            j.del(key(sessionId));
        } catch (Exception ignored) {
        }
        memoryFallback.remove(sessionId);
    }
}
