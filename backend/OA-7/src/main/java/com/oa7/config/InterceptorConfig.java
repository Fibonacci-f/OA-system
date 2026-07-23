package com.oa7.config;

import com.oa7.interceptor.LoginInterceptor;
import com.oa7.interceptor.PermissionInterceptor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * @name: chenle
 * @Date: 2021/12/24 16:44
 * @Author: IAO
 * @Description: 登录验证
 */
@Configuration
public class InterceptorConfig implements WebMvcConfigurer {
    @Bean
    public LoginInterceptor loginInterceptor(){
        return new LoginInterceptor();
    }

    @Bean
    public PermissionInterceptor permissionInterceptor(){
        return new PermissionInterceptor();
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        // 第一层：登录验证拦截器
        registry.addInterceptor(loginInterceptor())
                .excludePathPatterns("/")
                .excludePathPatterns("/auth/login")     // 管理员登录接口
                .excludePathPatterns("/auth/register")  // 管理员注册接口
                .excludePathPatterns("/auth/logout")    // 管理员退出登录接口
                .excludePathPatterns("/static/**");
        // 第二层：权限拦截器（按 URL+Method 校验权限，超级管理员放行）
        registry.addInterceptor(permissionInterceptor())
                .excludePathPatterns("/auth/**")        // 认证相关接口不受权限拦截
                .excludePathPatterns("/error")
                .excludePathPatterns("/static/**");
    }

    //需要告知系统，这是要被当成静态文件的！
    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        //第一个方法设置访问路径前缀，第二个方法设置资源路径
        registry.addResourceHandler("/static/**").addResourceLocations("classpath:/static/");
    }
}
