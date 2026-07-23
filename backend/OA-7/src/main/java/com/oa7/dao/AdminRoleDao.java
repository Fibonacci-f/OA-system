package com.oa7.dao;

import org.apache.ibatis.annotations.*;

import java.util.List;

@Mapper
public interface AdminRoleDao {

    @Select("SELECT r.role_code FROM admin_role ar " +
            "JOIN sys_role r ON ar.role_id=r.role_id WHERE ar.admin_id=#{adminId}")
    List<String> selectRoleCodesByAdminId(@Param("adminId") int adminId);

    @Select("SELECT DISTINCT p.perm_code FROM admin_role ar " +
            "JOIN sys_role_permission rp ON ar.role_id=rp.role_id " +
            "JOIN sys_permission p ON rp.perm_id=p.perm_id WHERE ar.admin_id=#{adminId}")
    List<String> selectPermCodesByAdminId(@Param("adminId") int adminId);

    @Insert("INSERT INTO admin_role(admin_id, role_id) VALUES(#{adminId}, #{roleId})")
    int insert(@Param("adminId") int adminId, @Param("roleId") int roleId);

    @Delete("DELETE FROM admin_role WHERE admin_id=#{adminId}")
    int deleteByAdminId(@Param("adminId") int adminId);

    @Select("SELECT COUNT(1) FROM admin_role ar " +
            "JOIN sys_role r ON ar.role_id=r.role_id " +
            "WHERE ar.admin_id=#{adminId} AND r.role_code='super_admin'")
    int countSuperAdminByAdmin(@Param("adminId") int adminId);

    @Select("SELECT admin_id FROM admin_role ar " +
            "JOIN sys_role r ON ar.role_id=r.role_id WHERE r.role_code='super_admin'")
    List<Integer> selectSuperAdminAdminIds();
}
