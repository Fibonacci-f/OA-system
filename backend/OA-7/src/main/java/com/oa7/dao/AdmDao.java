package com.oa7.dao;

import com.oa7.pojo.Admin;
import org.apache.ibatis.annotations.*;
import org.springframework.scheduling.annotation.Scheduled;

import java.util.List;

@Mapper
public interface AdmDao {

    //通过名字查询管理员信息
    @Select("select * from day.admin where name=#{name} ")
    Admin selectByName(Admin admin);

    //管理员注册（旧逻辑，仅 name + pwd）
    @Insert("insert into day.admin (name, pwd) VALUES (#{name} ,#{pwd} )")
    int insertAdm(Admin admin);

    // ============ 管理员管理（RBAC） ============

    @Select("SELECT * FROM day.admin WHERE id=#{id}")
    Admin selectById(@Param("id") int id);

    @Select("<script>" +
            "SELECT * FROM day.admin " +
            "<where>" +
            "<if test='keyword != null and keyword != \"\"'>AND name LIKE CONCAT('%',#{keyword},'%')</if>" +
            "</where> ORDER BY id" +
            "</script>")
    List<Admin> selectAdmins(@Param("keyword") String keyword);

    @Update("UPDATE day.admin SET status=#{status} WHERE id=#{id}")
    int updateStatus(@Param("id") int id, @Param("status") int status);

    @Delete("DELETE FROM day.admin WHERE id=#{id}")
    int deleteById(@Param("id") int id);

    @Insert("INSERT INTO day.admin(name, pwd, phone, status) VALUES(#{name}, #{pwd}, #{phone}, #{status})")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insertAdmin(Admin admin);

    @Update("<script>" +
            "UPDATE day.admin <set>" +
            "<if test='phone != null'>phone=#{phone},</if>" +
            "<if test='status != null'>status=#{status},</if>" +
            "<if test='pwd != null'>pwd=#{pwd},</if>" +
            "</set> WHERE id=#{id}" +
            "</script>")
    int updateAdmin(Admin admin);
}
