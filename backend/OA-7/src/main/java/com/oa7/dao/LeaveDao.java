package com.oa7.dao;

import com.oa7.pojo.Leave;
import org.apache.ibatis.annotations.*;
import org.springframework.stereotype.Repository;

import java.util.List;

@Mapper
@Repository
public interface LeaveDao {

    @Results(id = "leaveMap", value = {
            @Result(column = "id", property = "id"),
            @Result(column = "number", property = "number"),
            @Result(column = "name", property = "name"),
            @Result(column = "dept_name", property = "dept_name"),
            @Result(column = "start_date", property = "start_date"),
            @Result(column = "end_date", property = "end_date"),
            @Result(column = "reason", property = "reason"),
            @Result(column = "status", property = "status"),
            @Result(column = "approver", property = "approver"),
            @Result(column = "approve_time", property = "approve_time"),
            @Result(column = "remark", property = "remark"),
            @Result(column = "attachment", property = "attachment")
    })
    @Select("select * from day.leave order by start_date desc")
    List<Leave> selectAll();

    @Select("<script>" +
            "select * from day.leave " +
            "<where>" +
            "<if test='status != null and status != \"\"'>status = #{status}</if>" +
            "</where>" +
            "order by start_date desc" +
            "</script>")
    @ResultMap("leaveMap")
    List<Leave> selectByStatus(@Param("status") String status);

    @Select("select * from day.leave where id = #{id}")
    @ResultMap("leaveMap")
    Leave selectById(String id);

    @Update("update day.leave set status = #{status}, approver = #{approver}, approve_time = #{approve_time}, remark = #{remark} where id = #{id}")
    int updateStatus(Leave leave);
}
