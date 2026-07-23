package com.oa.ai.service;

import javax.annotation.PostConstruct;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

/**
 * 内置 OA 知识库：从 classpath 的 kb.txt 加载全部知识，
 * 每次对话作为系统提示词的一部分传给千问，让模型优先基于知识库作答。
 */
@Component
public class KnowledgeBase {

    private String context;

    @PostConstruct
    public void init() {
        StringBuilder sb = new StringBuilder();
        try (InputStream in = new ClassPathResource("kb.txt").getInputStream();
             BufferedReader br = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8))) {
            String line;
            while ((line = br.readLine()) != null) {
                sb.append(line).append('\n');
            }
        } catch (IOException e) {
            sb.append("（知识库加载失败）");
        }
        this.context = sb.toString();
    }

    public String getContext() {
        return context;
    }
}
