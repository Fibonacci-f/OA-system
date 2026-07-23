package com.oa2.pojo;

import com.fasterxml.jackson.annotation.JsonFormat;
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
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date start_date;
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date end_date;
    private String reason;
    private String status;
    private String approver;
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date approve_time;
    private String remark;
    private String attachment;
}
