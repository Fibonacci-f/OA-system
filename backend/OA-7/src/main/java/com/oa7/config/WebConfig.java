package com.oa7.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * Web 配置。
 * 登录拦截器与权限拦截器统一在 {@link InterceptorConfig} 中注册，
 * 此处不再重复注册，避免拦截器重复执行与顺序歧义。
 */
@Configuration
public class WebConfig implements WebMvcConfigurer {
}
