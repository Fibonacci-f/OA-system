package com.oa7.controller;

import com.liuvei.common.SysFun;
import com.oa7.dao.AdmDao;
import com.oa7.dao.AdminRoleDao;
import com.oa7.pojo.Admin;
import com.oa7.util.RESP;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpSession;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 管理员端 - 管理员认证控制器
 * 完整路由前缀：/api/v1/admin/auth
 */
@RestController
@RequestMapping("/auth")
public class AdmController {

    @Autowired
    private AdmDao admDao;

    @Autowired
    private AdminRoleDao adminRoleDao;

    @PostMapping("/login")
    public String login(@RequestBody Admin admin, HttpSession session) {
        Admin db = admDao.selectByName(admin);
        if (db == null) {
            return "false";
        }
        String input = admin.getPwd();
        String md5 = SysFun.md5(input);
        boolean ok = md5.equals(db.getPwd()) || input.equals(db.getPwd());
        if (!ok) {
            return "false";
        }
        session.setAttribute("admin", db);
        // 登录时加载角色与权限，供权限拦截器与前端使用
        session.setAttribute("adminRoles", adminRoleDao.selectRoleCodesByAdminId(db.getId()));
        session.setAttribute("adminPermissions", adminRoleDao.selectPermCodesByAdminId(db.getId()));
        return "true";
    }

    @PostMapping("/register")
    public String register(@RequestBody Admin admin) {
        Admin exist = admDao.selectByName(admin);
        if (exist != null) {
            return "false";
        }
        admin.setPwd(SysFun.md5(admin.getPwd()));
        admDao.insertAdm(admin);
        return "true";
    }

    @GetMapping("/profile")
    public RESP profile(HttpSession session) {
        Admin admin = (Admin) session.getAttribute("admin");
        if (admin == null) {
            return RESP.error("未登录");
        }
        Map<String, Object> map = new HashMap<>();
        map.put("id", admin.getId());
        map.put("name", admin.getName());
        return RESP.ok(map);
    }

    /** 返回当前登录管理员信息（含角色与权限），前端据此渲染菜单与按钮 */
    @GetMapping("/info")
    public RESP info(HttpSession session) {
        Admin admin = (Admin) session.getAttribute("admin");
        if (admin == null) {
            return RESP.error(401, "未登录");
        }
        Map<String, Object> map = new HashMap<>();
        map.put("id", admin.getId());
        map.put("name", admin.getName());
        map.put("roles", session.getAttribute("adminRoles"));
        map.put("permissions", session.getAttribute("adminPermissions"));
        return RESP.ok(map);
    }

    @PostMapping("/logout")
    public RESP logout(HttpSession session) {
        session.removeAttribute("admin");
        session.removeAttribute("adminRoles");
        session.removeAttribute("adminPermissions");
        return RESP.ok("true");
    }
}
