package com.oa7.interceptor;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.web.servlet.HandlerInterceptor;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;
import java.util.*;

/**
 * 权限拦截器：根据「请求方法 + 路径」匹配所需权限编码，
 * 再校验当前登录管理员是否拥有该权限（超级管理员直接放行）。
 */
public class PermissionInterceptor implements HandlerInterceptor {

    /** key = "METHOD:/path"  value = 所需权限编码；支持 * (单段) 与 ** (余下全部) 通配 */
    private static final Map<String, String> URL_PERM = new LinkedHashMap<>();

    static {
        // 员工管理
        URL_PERM.put("GET:/employees", "emp:view");
        URL_PERM.put("POST:/employees", "emp:add");
        URL_PERM.put("PUT:/employees/*", "emp:edit");
        URL_PERM.put("DELETE:/employees/*", "emp:delete");
        URL_PERM.put("GET:/employees/departments", "emp:view");
        URL_PERM.put("GET:/employees/duties", "emp:view");
        // 部门管理
        URL_PERM.put("GET:/departments", "dept:view");
        URL_PERM.put("POST:/departments", "dept:add");
        URL_PERM.put("PUT:/departments/*", "dept:edit");
        // 职务管理
        URL_PERM.put("GET:/duties", "duty:view");
        URL_PERM.put("POST:/duties", "duty:add");
        URL_PERM.put("PUT:/duties/*", "duty:edit");
        // 知识库管理
        URL_PERM.put("GET:/kb-docs", "kb:view");
        URL_PERM.put("POST:/kb-docs", "kb:add");
        URL_PERM.put("PUT:/kb-docs/*", "kb:edit");
        URL_PERM.put("DELETE:/kb-docs/*", "kb:delete");
        URL_PERM.put("POST:/kb-docs/reload-index", "kb:reload");
        // 考勤管理
        URL_PERM.put("GET:/attendance/**", "att:view");
        URL_PERM.put("PUT:/attendance/*/approve", "att:approve");
        // 角色管理
        URL_PERM.put("GET:/roles", "role:view");
        URL_PERM.put("POST:/roles", "role:add");
        URL_PERM.put("PUT:/roles/*", "role:edit");
        URL_PERM.put("DELETE:/roles/*", "role:delete");
        URL_PERM.put("GET:/roles/*/permissions", "role:view");
        URL_PERM.put("PUT:/roles/*/permissions", "role:perm");
        // 权限管理
        URL_PERM.put("GET:/permissions/**", "role:view");
        // 管理员管理
        URL_PERM.put("GET:/admins", "admin:view");
        URL_PERM.put("GET:/admins/**", "admin:view");
        URL_PERM.put("POST:/admins", "admin:add");
        URL_PERM.put("PUT:/admins/*", "admin:edit");
        URL_PERM.put("DELETE:/admins/*", "admin:delete");
        URL_PERM.put("PUT:/admins/*/status", "admin:edit");
        URL_PERM.put("GET:/admins/*/roles", "admin:view");
        URL_PERM.put("PUT:/admins/*/roles", "admin:role");
        // 报销管理
        URL_PERM.put("GET:/reimburse", "reimburse:view");
        URL_PERM.put("GET:/reimburse/*", "reimburse:view");
        URL_PERM.put("PUT:/reimburse/*/approve", "reimburse:approve");
        URL_PERM.put("PUT:/reimburse/*/reject", "reimburse:reject");
        // 请假管理
        URL_PERM.put("GET:/leave", "leave:view");
        URL_PERM.put("GET:/leave/*", "leave:view");
        URL_PERM.put("PUT:/leave/*/approve", "leave:approve");
        URL_PERM.put("PUT:/leave/*/reject", "leave:reject");
    }

    @Override
    @SuppressWarnings("unchecked")
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        if (!(handler instanceof org.springframework.web.method.HandlerMethod)) {
            return true;
        }

        // 去掉 context-path，得到应用内部路径（如 /employees）
        String path = request.getRequestURI().substring(request.getContextPath().length());
        String method = request.getMethod();
        String required = match(path, method);
        if (required == null) {
            return true; // 无映射的接口默认放行（仍受登录拦截器保护）
        }

        HttpSession session = request.getSession();
        // 未登录：交由登录拦截器返回 401（此处直接返回 401，避免与登录拦截器顺序相关的问题）
        if (session.getAttribute("admin") == null) {
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            response.setContentType("application/json;charset=UTF-8");
            Map<String, Object> result = new HashMap<>();
            result.put("code", 401);
            result.put("message", "未登录或登录已过期，请重新登录");
            result.put("data", null);
            response.getWriter().write(new ObjectMapper().writeValueAsString(result));
            return false;
        }

        List<String> roles = (List<String>) session.getAttribute("adminRoles");
        if (roles != null && roles.contains("super_admin")) {
            return true; // 超级管理员拥有全部权限
        }

        List<String> perms = (List<String>) session.getAttribute("adminPermissions");
        if (perms == null || !perms.contains(required)) {
            response.setStatus(HttpServletResponse.SC_FORBIDDEN);
            response.setContentType("application/json;charset=UTF-8");
            Map<String, Object> result = new HashMap<>();
            result.put("code", 403);
            result.put("message", "您没有权限执行该操作");
            result.put("data", null);
            response.getWriter().write(new ObjectMapper().writeValueAsString(result));
            return false;
        }
        return true;
    }

    private String match(String path, String method) {
        String key = method + ":" + path;
        if (URL_PERM.containsKey(key)) {
            return URL_PERM.get(key);
        }
        for (Map.Entry<String, String> e : URL_PERM.entrySet()) {
            if (matchPattern(e.getKey(), method, path)) {
                return e.getValue();
            }
        }
        return null;
    }

    /** 支持 * 匹配单段、 ** 匹配剩余全部（仅允许出现在末尾） */
    private boolean matchPattern(String pattern, String method, String path) {
        int idx = pattern.indexOf(':');
        String pm = pattern.substring(0, idx);
        String pp = pattern.substring(idx + 1);
        if (!pm.equals(method)) {
            return false;
        }
        String[] pSeg = pp.split("/");
        String[] aSeg = path.split("/");
        if (!pp.endsWith("/**") && pSeg.length != aSeg.length) {
            return false;
        }
        for (int i = 0; i < pSeg.length; i++) {
            String ps = pSeg[i];
            if (ps.equals("**")) {
                return true;
            }
            if (i >= aSeg.length) {
                return false;
            }
            if (ps.equals("*")) {
                continue;
            }
            if (!ps.equals(aSeg[i])) {
                return false;
            }
        }
        return pSeg.length == aSeg.length || pp.endsWith("/**");
    }
}
