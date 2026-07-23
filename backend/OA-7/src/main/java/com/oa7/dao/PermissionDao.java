package com.oa7.dao;

import com.oa7.pojo.Permission;
import org.apache.ibatis.annotations.*;

import java.util.List;

@Mapper
public interface PermissionDao {

    @Select("SELECT * FROM sys_permission ORDER BY perm_id")
    List<Permission> selectAll();

    @Select("SELECT * FROM sys_permission WHERE perm_type=#{type} ORDER BY perm_id")
    List<Permission> selectByType(@Param("type") int type);

    @Select("SELECT * FROM sys_permission WHERE perm_code=#{code}")
    Permission selectByCode(@Param("code") String code);
}
