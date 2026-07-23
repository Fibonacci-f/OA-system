package com.oa2.dao;

import com.oa2.pojo.Notification;
import org.apache.ibatis.annotations.*;
import org.springframework.stereotype.Repository;

import java.util.List;

@Mapper
@Repository
public interface NotificationDao {

    /**
     * 查询当前员工可见的全部通知，并标记是否已读
     * 排序：置顶优先，其次按发布时间倒序
     */
    @Select("select n.id, n.title, n.content, n.publisher, n.is_top, n.is_urgent, n.attachment, n.create_time, " +
            "CASE WHEN r.emp_number IS NOT NULL THEN 1 ELSE 0 END AS is_read " +
            "from day.notification n " +
            "left join day.notification_read r on r.notification_id = n.id and r.emp_number = #{number} " +
            "order by n.is_top desc, n.create_time desc")
    @Results(id = "empNotiMap", value = {
            @Result(column = "id", property = "id"),
            @Result(column = "title", property = "title"),
            @Result(column = "content", property = "content"),
            @Result(column = "publisher", property = "publisher"),
            @Result(column = "is_top", property = "is_top"),
            @Result(column = "is_urgent", property = "is_urgent"),
            @Result(column = "attachment", property = "attachment"),
            @Result(column = "create_time", property = "create_time"),
            @Result(column = "is_read", property = "read")
    })
    List<Notification> selectForEmp(@Param("number") int number);

    /** 当前员工未读数量 */
    @Select("select count(*) from day.notification n " +
            "left join day.notification_read r on r.notification_id = n.id and r.emp_number = #{number} " +
            "where r.emp_number is null")
    int countUnread(@Param("number") int number);

    /** 标记单条已读（幂等） */
    @Insert("insert ignore into day.notification_read(notification_id, emp_number) values(#{nid}, #{number})")
    int markRead(@Param("nid") String nid, @Param("number") int number);

    /** 全部标记为已读（幂等） */
    @Insert("insert ignore into day.notification_read(notification_id, emp_number) " +
            "select id, #{number} from day.notification " +
            "where id not in (select notification_id from day.notification_read where emp_number = #{number})")
    int markAllRead(@Param("number") int number);
}
