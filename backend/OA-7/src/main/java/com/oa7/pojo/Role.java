package com.oa7.pojo;

import lombok.Data;

import java.util.Date;

/**
 * 系统角色表
 */
@Data
public class Role {
    private Integer roleId;
    private String roleName;
    private String roleCode;
    private String description;
    private Integer status;
    private Date createTime;
    private Date updateTime;
}
