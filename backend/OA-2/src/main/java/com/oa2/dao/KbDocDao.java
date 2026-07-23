package com.oa2.dao;

import com.oa2.pojo.KbDoc;
import org.apache.ibatis.annotations.*;

import java.util.List;

@Mapper
public interface KbDocDao {

    /** 热门问题（对话页首屏推荐） */
    @Select("select question from day.kb_doc where enabled = 1 and hot = 1 order by id asc")
    List<String> selectHotQuestions();

    /** 关键词/问题相似检索（取前 5 条候选） */
    @Select("<script>" +
            "select * from day.kb_doc where enabled = 1 " +
            "and (question like concat('%', #{q}, '%') " +
            "or keywords like concat('%', #{q}, '%') " +
            "or answer like concat('%', #{q}, '%')) " +
            "order by hot desc, id asc limit 5" +
            "</script>")
    List<KbDoc> search(@Param("q") String q);
}
