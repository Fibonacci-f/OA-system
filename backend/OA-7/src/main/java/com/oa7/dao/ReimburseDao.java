package com.oa7.dao;

import com.oa7.pojo.Reimburse;
import org.apache.ibatis.annotations.*;
import org.springframework.stereotype.Repository;

import java.util.List;

@Mapper
@Repository
public interface ReimburseDao {

    @Results(id = "reimburseMap", value = {
            @Result(column = "id", property = "id"),
            @Result(column = "number", property = "number"),
            @Result(column = "name", property = "name"),
            @Result(column = "dept_name", property = "dept_name"),
            @Result(column = "type", property = "type"),
            @Result(column = "amount", property = "amount"),
            @Result(column = "reason", property = "reason"),
            @Result(column = "invoice", property = "invoice"),
            @Result(column = "status", property = "status"),
            @Result(column = "apply_time", property = "apply_time"),
            @Result(column = "approver", property = "approver"),
            @Result(column = "approve_time", property = "approve_time"),
            @Result(column = "remark", property = "remark")
    })
    @Select("select * from day.reimburse order by apply_time desc")
    List<Reimburse> selectAll();

    @Select("<script>" +
            "select * from day.reimburse " +
            "<where>" +
            "<if test='status != null and status != \"\"'>status = #{status}</if>" +
            "</where>" +
            "order by apply_time desc" +
            "</script>")
    @ResultMap("reimburseMap")
    List<Reimburse> selectByStatus(@Param("status") String status);

    @Select("select * from day.reimburse where id = #{id}")
    @ResultMap("reimburseMap")
    Reimburse selectById(String id);

    @Update("update day.reimburse set status = #{status}, approver = #{approver}, approve_time = #{approve_time}, remark = #{remark} where id = #{id}")
    int updateStatus(Reimburse reimburse);
}
