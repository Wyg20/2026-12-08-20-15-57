package com.hsbc.demo.module.user.mapper;

import com.hsbc.demo.module.user.entity.SysRole;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

/** 角色字典数据访问。 */
@Mapper
public interface SysRoleMapper {

    @Select("SELECT * FROM sys_role ORDER BY role_code")
    List<SysRole> selectAll();

    @Select("SELECT * FROM sys_role WHERE role_code = #{roleCode}")
    SysRole selectByCode(String roleCode);
}
