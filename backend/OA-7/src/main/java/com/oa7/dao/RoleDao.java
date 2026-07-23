package com.oa7.dao;

import com.oa7.pojo.Role;
import org.apache.ibatis.annotations.*;

import java.util.List;

@Mapper
public interface RoleDao {

    @Select("SELECT * FROM sys_role ORDER BY role_id")
    List<Role> selectAll();

    @Select("SELECT * FROM sys_role WHERE role_id=#{roleId}")
    Role selectById(@Param("roleId") int roleId);

    @Select("SELECT * FROM sys_role WHERE role_code=#{roleCode}")
    Role selectByCode(@Param("roleCode") String roleCode);

    @Insert("INSERT INTO sys_role(role_name, role_code, description, status) " +
            "VALUES(#{roleName}, #{roleCode}, #{description}, #{status})")
    @Options(useGeneratedKeys = true, keyProperty = "roleId")
    int insert(Role role);

    @Update("UPDATE sys_role SET role_name=#{roleName}, description=#{description}, status=#{status} " +
            "WHERE role_id=#{roleId}")
    int update(Role role);

    @Delete("DELETE FROM sys_role WHERE role_id=#{roleId}")
    int deleteById(@Param("roleId") int roleId);

    @Select("SELECT p.perm_code FROM sys_role_permission rp " +
            "JOIN sys_permission p ON rp.perm_id=p.perm_id WHERE rp.role_id=#{roleId}")
    List<String> selectPermCodesByRoleId(@Param("roleId") int roleId);

    @Delete("DELETE FROM sys_role_permission WHERE role_id=#{roleId}")
    int deleteRolePerms(@Param("roleId") int roleId);

    @Insert("INSERT INTO sys_role_permission(role_id, perm_id) VALUES(#{roleId}, #{permId})")
    int insertRolePerm(@Param("roleId") int roleId, @Param("permId") int permId);
}
