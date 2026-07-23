package com.oa.ai.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import redis.clients.jedis.JedisPool;
import redis.clients.jedis.JedisPoolConfig;

/**
 * 复用项目统一的 Redis 地址（127.0.0.1:6379，无密码）；
 * 提供 JedisPool 供对话历史持久化使用。
 */
@Configuration
public class RedisConfig {

    @Value("${spring.redis.host:127.0.0.1}")
    private String host;
    @Value("${spring.redis.port:6379}")
    private int port;
    @Value("${spring.redis.password:}")
    private String password;
    @Value("${spring.redis.timeout:5000}")
    private int timeout;

    @Bean(destroyMethod = "close")
    public JedisPool jedisPool() {
        JedisPoolConfig config = new JedisPoolConfig();
        config.setMaxTotal(50);
        config.setMaxIdle(20);
        config.setMinIdle(5);
        config.setTestOnBorrow(true);
        if (password != null && !password.isBlank()) {
            return new JedisPool(config, host, port, timeout, password);
        }
        return new JedisPool(config, host, port, timeout);
    }
}
