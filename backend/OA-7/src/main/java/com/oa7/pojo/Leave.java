package com.oa7.pojo;

import lombok.Data;

import java.util.Date;

/**
 * 请假申请实体（对应 day.leave 表）
 */
@Data
public class Leave {
    private String id;
    private int number;
    private String name;
    private String dept_name;
    private Date start_date;
    private Date end_date;
    private String reason;
    private String status;
    private String approver;
    private Date approve_time;
    private String remark;
    private String attachment;
}
