package com.oa2.controller;

import com.oa2.pojo.Emp;
import com.oa2.pojo.Notification;
import com.oa2.dao.NotificationDao;
import com.oa2.util.RESP;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpSession;
import java.util.List;

/**
 * 员工端 - 通知公告（站内信）
 */
@RestController
@RequestMapping("/notification")
public class NotificationController {

    @Autowired
    private NotificationDao notificationDao;

    /** 当前员工通知列表（含已读标记） */
    @GetMapping
    public RESP list(HttpSession session) {
        Emp emp = (Emp) session.getAttribute("emp");
        if (emp == null) {
            return RESP.error(401, "未登录");
        }
        List<Notification> list = notificationDao.selectForEmp(emp.getNumber());
        return RESP.ok(list);
    }

    /** 当前员工未读数量（用于顶部红点/角标实时刷新） */
    @GetMapping("/unread-count")
    public RESP unreadCount(HttpSession session) {
        Emp emp = (Emp) session.getAttribute("emp");
        if (emp == null) {
            return RESP.error(401, "未登录");
        }
        return RESP.ok(notificationDao.countUnread(emp.getNumber()));
    }

    /** 标记单条已读 */
    @PostMapping("/{id}/read")
    public RESP markRead(@PathVariable String id, HttpSession session) {
        Emp emp = (Emp) session.getAttribute("emp");
        if (emp == null) {
            return RESP.error(401, "未登录");
        }
        notificationDao.markRead(id, emp.getNumber());
        return RESP.ok("ok");
    }

    /** 全部标记为已读 */
    @PostMapping("/read-all")
    public RESP markAll(HttpSession session) {
        Emp emp = (Emp) session.getAttribute("emp");
        if (emp == null) {
            return RESP.error(401, "未登录");
        }
        notificationDao.markAllRead(emp.getNumber());
        return RESP.ok("ok");
    }
}
