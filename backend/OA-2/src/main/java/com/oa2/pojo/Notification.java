package com.oa2.pojo;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.util.Date;

/**
 * 通知公告实体（对应 day.notification 表）
 * read 字段由员工端查询时联表计算，非表字段
 */
@Data
public class Notification {
    private String id;
    private String title;
    private String content;
    private String publisher;
    private int is_top;
    private int is_urgent;
    private String attachment;
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date create_time;
    private boolean read;
}
