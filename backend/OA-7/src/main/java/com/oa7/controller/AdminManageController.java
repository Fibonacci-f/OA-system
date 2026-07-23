package com.oa7.controller;

import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;
import com.liuvei.common.SysFun;
import com.oa7.dao.AdmDao;
import com.oa7.dao.AdminRoleDao;
import com.oa7.dao.RoleDao;
import com.oa7.pojo.Admin;
import com.oa7.pojo.Role;
import com.oa7.util.RESP;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpSession;
import java.util.*;

/**
 * 管理员账号管理（仅超级管理员可操作）
 */
@RestController
@RequestMapping("/admins")
public class AdminManageController {

    @Autowired
    private AdmDao admDao;

    @Autowired
    private RoleDao roleDao;

    @Autowired
    private AdminRoleDao adminRoleDao;

    @GetMapping
    public RESP list(@RequestParam(value = "keyword", required = false) String keyword,
                     @RequestParam(value = "currentPage", defaultValue = "1") int currentPage,
                     @RequestParam(value = "pageSize", defaultValue = "10") int pageSize) {
        PageHelper.startPage(currentPage, pageSize);
        List<Admin> list = admDao.selectAdmins(keyword);
        List<Map<String, Object>> data = new ArrayList<>();
        for (Admin a : list) {
            data.add(toMap(a));
        }
        PageInfo<Admin> pi = new PageInfo<>(list);
        return RESP.ok(data, pi.getPageNum(), (int) pi.getTotal());
    }

    @GetMapping("/{id}")
    public RESP get(@PathVariable int id) {
        Admin a = admDao.selectById(id);
        if (a == null) return RESP.error("管理员不存在");
        return RESP.ok(toMap(a));
    }

    @PostMapping
    public RESP add(@RequestBody Map<String, Object> body, HttpSession session) {
        if (!isSuper(session)) return RESP.error(403, "无权限");
        String name = (String) body.get("name");
        String pwd = (String) body.get("pwd");
        if (name == null || name.trim().isEmpty()) return RESP.error("账号不能为空");
        if (pwd == null || pwd.trim().isEmpty()) return RESP.error("密码不能为空");
        if (admDao.selectByName(new Admin() {{ setName(name); }}) != null) {
            return RESP.error("账号已存在");
        }
        Admin a = new Admin();
        a.setName(name);
        a.setPwd(SysFun.md5(pwd));
        a.setPhone((String) body.get("phone"));
        a.setStatus(body.get("status") == null ? 1 : Integer.parseInt(body.get("status").toString()));
        admDao.insertAdmin(a);
        assignRoles(a.getId(), body.get("roles"));
        return RESP.ok(toMap(admDao.selectById(a.getId())));
    }

    @PutMapping("/{id}")
    public RESP update(@PathVariable int id, @RequestBody Map<String, Object> body, HttpSession session) {
        if (!isSuper(session)) return RESP.error(403, "无权限");
        Admin a = admDao.selectById(id);
        if (a == null) return RESP.error("管理员不存在");
        if (body.get("phone") != null) a.setPhone((String) body.get("phone"));
        if (body.get("status") != null) a.setStatus(Integer.parseInt(body.get("status").toString()));
        if (body.get("pwd") != null && !body.get("pwd").toString().isEmpty()) {
            a.setPwd(SysFun.md5(body.get("pwd").toString()));
        }
        admDao.updateAdmin(a);
        if (body.get("roles") != null) {
            adminRoleDao.deleteByAdminId(id);
            assignRoles(id, body.get("roles"));
        }
        return RESP.ok(toMap(admDao.selectById(id)));
    }

    @PutMapping("/{id}/status")
    public RESP status(@PathVariable int id, @RequestBody Map<String, Object> body, HttpSession session) {
        if (!isSuper(session)) return RESP.error(403, "无权限");
        int st = Integer.parseInt(body.get("status").toString());
        if (st == 0 && adminRoleDao.countSuperAdminByAdmin(id) > 0) {
            return RESP.error(403, "超级管理员账号不可禁用");
        }
        admDao.updateStatus(id, st);
        return RESP.ok("true");
    }

    @DeleteMapping("/{id}")
    public RESP delete(@PathVariable int id, HttpSession session) {
        if (!isSuper(session)) return RESP.error(403, "无权限");
        if (adminRoleDao.countSuperAdminByAdmin(id) > 0) {
            return RESP.error(403, "超级管理员账号不可删除");
        }
        adminRoleDao.deleteByAdminId(id);
        admDao.deleteById(id);
        return RESP.ok("true");
    }

    @GetMapping("/{id}/roles")
    public RESP roles(@PathVariable int id) {
        return RESP.ok(adminRoleDao.selectRoleCodesByAdminId(id));
    }

    @PutMapping("/{id}/roles")
    public RESP assignRoles(@PathVariable int id, @RequestBody Map<String, Object> body, HttpSession session) {
        if (!isSuper(session)) return RESP.error(403, "无权限");
        if (adminRoleDao.countSuperAdminByAdmin(id) > 0 && body.get("roles") != null) {
            List<?> roles = (List<?>) body.get("roles");
            if (roles == null || !roles.contains("super_admin")) {
                return RESP.error(403, "超级管理员必须保留 super_admin 角色");
            }
        }
        adminRoleDao.deleteByAdminId(id);
        assignRoles(id, body.get("roles"));
        return RESP.ok("true");
    }

    private void assignRoles(int adminId, Object roles) {
        if (roles instanceof List) {
            for (Object rc : (List<?>) roles) {
                Role r = roleDao.selectByCode(rc.toString());
                if (r != null) {
                    adminRoleDao.insert(adminId, r.getRoleId());
                }
            }
        }
    }

    private Map<String, Object> toMap(Admin a) {
        Map<String, Object> m = new HashMap<>();
        m.put("id", a.getId());
        m.put("name", a.getName());
        m.put("phone", a.getPhone());
        m.put("status", a.getStatus());
        m.put("createTime", a.getCreateTime());
        m.put("roles", adminRoleDao.selectRoleCodesByAdminId(a.getId()));
        return m;
    }

    private boolean isSuper(HttpSession session) {
        List<String> roles = (List<String>) session.getAttribute("adminRoles");
        return roles != null && roles.contains("super_admin");
    }
}
