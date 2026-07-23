package com.oa7.dao;

import com.oa7.pojo.Notification;
import org.apache.ibatis.annotations.*;
import org.springframework.stereotype.Repository;

import java.util.List;

@Mapper
@Repository
public interface NotificationDao {

    /** 管理端分页列表（含已读人数统计） */
    @Select("<script>" +
            "select n.id, n.title, n.content, n.publisher, n.is_top, n.is_urgent, n.attachment, n.create_time, " +
            "(select count(*) from day.notification_read r where r.notification_id = n.id) as read_count " +
            "from day.notification n " +
            "<where>" +
            "<if test='keyword != null and keyword != \"\"'>" +
            "and (n.title like concat('%', #{keyword}, '%') or n.content like concat('%', #{keyword}, '%'))" +
            "</if>" +
            "</where>" +
            "order by n.is_top desc, n.create_time desc" +
            "</script>")
    @Results(id = "adminNotiMap", value = {
            @Result(column = "id", property = "id"),
            @Result(column = "title", property = "title"),
            @Result(column = "content", property = "content"),
            @Result(column = "publisher", property = "publisher"),
            @Result(column = "is_top", property = "is_top"),
            @Result(column = "is_urgent", property = "is_urgent"),
            @Result(column = "attachment", property = "attachment"),
            @Result(column = "create_time", property = "create_time"),
            @Result(column = "read_count", property = "readCount")
    })
    List<Notification> selectPage(@Param("keyword") String keyword);

    @Select("select * from day.notification where id = #{id}")
    Notification selectById(@Param("id") String id);

    @Insert("insert into day.notification(id, title, content, publisher, is_top, is_urgent, attachment) " +
            "values(#{id}, #{title}, #{content}, #{publisher}, #{is_top}, #{is_urgent}, #{attachment})")
    int insert(Notification n);

    @Update("update day.notification set title=#{title}, content=#{content}, is_top=#{is_top}, is_urgent=#{is_urgent}, attachment=#{attachment} where id=#{id}")
    int update(Notification n);

    @Update("update day.notification set is_top = #{is_top} where id = #{id}")
    int updateTop(@Param("id") String id, @Param("is_top") int is_top);

    @Delete("delete from day.notification where id = #{id}")
    int deleteById(@Param("id") String id);

    @Delete("delete from day.notification_read where notification_id = #{id}")
    int deleteReads(@Param("id") String id);
}
