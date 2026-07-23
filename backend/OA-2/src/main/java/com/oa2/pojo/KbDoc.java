package com.oa2.pojo;

import lombok.Data;
import java.util.Date;

/**
 * AI 客服知识库文档（对应 day.kb_doc 表）
 */
@Data
public class KbDoc {
    private int id;
    private String question;
    private String answer;
    private String keywords;
    private int hot;
    private int enabled;
    private Date create_time;
}
