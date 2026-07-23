package com.oa7.controller;

import com.oa7.service.SignService;
import com.oa7.util.RESP;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 后台数据面板统计控制器
 * 完整路由前缀：/api/v1/admin/dashboard
 *
 * 该接口仅做登录校验（不检查细粒度权限），所有已登录管理员均可访问，
 * 以便数据面板统计组件对任意管理员角色都展示数据。
 */
@RestController
@RequestMapping("/dashboard")
public class DashboardController {

    @Autowired
    private SignService signService;

    @GetMapping("/stats")
    public RESP stats() {
        return signService.dashboardStats();
    }
}
