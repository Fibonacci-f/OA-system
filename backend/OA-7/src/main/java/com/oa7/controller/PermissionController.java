package com.oa7.controller;

import com.oa7.dao.PermissionDao;
import com.oa7.pojo.Permission;
import com.oa7.util.RESP;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.*;

/**
 * 权限查询（菜单权限 / 按钮权限 / 树形）
 */
@RestController
@RequestMapping("/permissions")
public class PermissionController {

    @Autowired
    private PermissionDao permissionDao;

    @GetMapping
    public RESP tree() {
        return RESP.ok(buildTree(permissionDao.selectAll()));
    }

    @GetMapping("/menu")
    public RESP menu() {
        return RESP.ok(permissionDao.selectByType(1));
    }

    @GetMapping("/button")
    public RESP button() {
        return RESP.ok(permissionDao.selectByType(2));
    }

    private List<Permission> buildTree(List<Permission> all) {
        Map<Integer, Permission> map = new HashMap<>();
        for (Permission p : all) {
            map.put(p.getPermId(), p);
        }
        List<Permission> roots = new ArrayList<>();
        for (Permission p : all) {
            if (p.getParentId() != null && p.getParentId() != 0 && map.containsKey(p.getParentId())) {
                Permission parent = map.get(p.getParentId());
                if (parent.getChildren() == null) {
                    parent.setChildren(new ArrayList<>());
                }
                parent.getChildren().add(p);
            } else {
                roots.add(p);
            }
        }
        return roots;
    }
}
