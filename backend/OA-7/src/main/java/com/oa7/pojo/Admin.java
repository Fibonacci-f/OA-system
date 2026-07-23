package com.oa7.pojo;

import lombok.Data;

import java.util.Date;

/**
 * 管理员表（扩展：phone / status / create_time）
 */
@Data
public class Admin {
    private int id;
    private String name;
    private String pwd;
    private String phone;
    private Integer status;
    private Date createTime;
}
