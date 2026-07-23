package com.oa2.dao;

import com.oa2.pojo.Reimburse;
import org.apache.ibatis.annotations.*;
import org.springframework.stereotype.Repository;

import java.util.List;

@Mapper
@Repository
public interface ReimburseDao {

    @Insert("insert into day.reimburse(id, number, name, dept_name, type, amount, reason, invoice, status, apply_time) " +
            "values(#{id}, #{number}, #{name}, #{dept_name}, #{type}, #{amount}, #{reason}, #{invoice}, #{status}, #{apply_time})")
    int insert(Reimburse reimburse);

    @Select("select * from day.reimburse where number = #{number} order by apply_time desc")
    List<Reimburse> selectByNumber(int number);
}
