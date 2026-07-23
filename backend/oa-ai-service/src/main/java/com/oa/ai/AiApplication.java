package com.oa.ai;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * OA AI 客服服务（通义千问大模型）
 * 端口：8083，context-path：/api/v1/ai
 * 网关已路由 /api/v1/ai/** -> http://localhost:8083
 */
@SpringBootApplication
public class AiApplication {
    public static void main(String[] args) {
        SpringApplication.run(AiApplication.class, args);
    }
}
