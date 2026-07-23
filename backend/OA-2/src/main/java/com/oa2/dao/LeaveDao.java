package com.oa2.dao;

import com.oa2.pojo.Leave;
import org.apache.ibatis.annotations.*;
import org.springframework.stereotype.Repository;

import java.util.List;

@Mapper
@Repository
public interface LeaveDao {

    @Insert("insert into day.leave(id, number, name, dept_name, start_date, end_date, reason, attachment, status) " +
            "values(#{id}, #{number}, #{name}, #{dept_name}, #{start_date}, #{end_date}, #{reason}, #{attachment}, #{status})")
    int insert(Leave leave);

    @Select("select * from day.leave where number = #{number} order by start_date desc")
    List<Leave> selectByNumber(int number);
}
