package com.oa7.pojo;

import lombok.Data;

import java.util.Date;
import java.util.List;

/**
 * 系统权限表（菜单权限 / 按钮-接口权限）
 */
@Data
public class Permission {
    private Integer permId;
    private String permName;
    private String permCode;
    private Integer permType;   // 1=菜单 2=按钮/接口
    private Integer parentId;
    private String path;        // 前端路由
    private String apiUrl;      // 后端接口
    private String apiMethod;   // GET/POST/PUT/DELETE
    private String icon;
    private Integer sortOrder;
    private Integer status;
    private Date createTime;

    // 非持久化：构建树时使用
    private List<Permission> children;
}
