package com.oa7.pojo;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.util.Date;

/**
 * 通知公告实体（对应 day.notification 表）
 * readCount 由管理端列表查询时统计，非表字段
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
    private int readCount;
}
