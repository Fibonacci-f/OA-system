package com.oa2.pojo;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.math.BigDecimal;
import java.util.Date;

/**
 * 报销申请实体（对应 day.reimburse 表）
 */
@Data
public class Reimburse {
    private String id;
    private int number;
    private String name;
    private String dept_name;
    private String type;
    private BigDecimal amount;
    private String reason;
    private String invoice;
    private String status;
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date apply_time;
    private String approver;
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date approve_time;
    private String remark;
}
