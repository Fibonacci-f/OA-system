package com.oa7.controller;

import com.oa7.dao.PermissionDao;
import com.oa7.dao.RoleDao;
import com.oa7.pojo.Permission;
import com.oa7.pojo.Role;
import com.oa7.util.RESP;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpSession;
import java.util.*;

/**
 * 角色管理（仅超级管理员可写）
 */
@RestController
@RequestMapping("/roles")
public class RoleController {

    @Autowired
    private RoleDao roleDao;

    @Autowired
    private PermissionDao permissionDao;

    @GetMapping
    public RESP list() {
        return RESP.ok(roleDao.selectAll());
    }

    @GetMapping("/{roleId}/permissions")
    public RESP permissions(@PathVariable int roleId) {
        return RESP.ok(roleDao.selectPermCodesByRoleId(roleId));
    }

    @PostMapping
    public RESP add(@RequestBody Role role, HttpSession session) {
        if (!isSuper(session)) return RESP.error(403, "无权限");
        role.setStatus(role.getStatus() == null ? 1 : role.getStatus());
        roleDao.insert(role);
        return RESP.ok(role);
    }

    @PutMapping("/{roleId}")
    public RESP update(@PathVariable int roleId, @RequestBody Role role, HttpSession session) {
        if (!isSuper(session)) return RESP.error(403, "无权限");
        Role exist = roleDao.selectById(roleId);
        if (exist == null) return RESP.error("角色不存在");
        if ("super_admin".equals(exist.getRoleCode())) {
            return RESP.error(403, "超级管理员角色不可修改");
        }
        role.setRoleId(roleId);
        roleDao.update(role);
        return RESP.ok("true");
    }

    @DeleteMapping("/{roleId}")
    public RESP delete(@PathVariable int roleId, HttpSession session) {
        if (!isSuper(session)) return RESP.error(403, "无权限");
        Role exist = roleDao.selectById(roleId);
        if (exist == null) return RESP.error("角色不存在");
        if ("super_admin".equals(exist.getRoleCode())) {
            return RESP.error(403, "超级管理员角色不可删除");
        }
        roleDao.deleteRolePerms(roleId);
        roleDao.deleteById(roleId);
        return RESP.ok("true");
    }

    @PutMapping("/{roleId}/permissions")
    public RESP assign(@PathVariable int roleId, @RequestBody Map<String, Object> body, HttpSession session) {
        if (!isSuper(session)) return RESP.error(403, "无权限");
        Role exist = roleDao.selectById(roleId);
        if (exist == null) return RESP.error("角色不存在");
        // 超级管理员权限固定为全部，忽略前端传入
        if ("super_admin".equals(exist.getRoleCode())) {
            return RESP.ok("true");
        }
        List<?> permCodes = (List<?>) body.get("permCodes");
        roleDao.deleteRolePerms(roleId);
        if (permCodes != null) {
            for (Object c : permCodes) {
                Permission p = permissionDao.selectByCode(c.toString());
                if (p != null) {
                    roleDao.insertRolePerm(roleId, p.getPermId());
                }
            }
        }
        return RESP.ok("true");
    }

    private boolean isSuper(HttpSession session) {
        List<String> roles = (List<String>) session.getAttribute("adminRoles");
        return roles != null && roles.contains("super_admin");
    }
}
