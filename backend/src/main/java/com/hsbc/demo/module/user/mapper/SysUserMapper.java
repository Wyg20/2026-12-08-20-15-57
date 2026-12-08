package com.hsbc.demo.module.user.mapper;

import com.hsbc.demo.module.user.entity.SysUser;
import java.util.List;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

/** 用户数据访问。 */
@Mapper
public interface SysUserMapper {

    @Select("SELECT * FROM sys_user WHERE id = #{id}")
    SysUser selectById(@Param("id") Long id);

    @Select("SELECT * FROM sys_user WHERE username = #{username}")
    SysUser selectByUsername(@Param("username") String username);

    @Select("SELECT * FROM sys_user ORDER BY id LIMIT #{offset}, #{size}")
    List<SysUser> selectPage(@Param("offset") int offset, @Param("size") int size);

    @Select("SELECT COUNT(*) FROM sys_user")
    long countAll();

    @Insert("INSERT INTO sys_user(username, password_hash, real_name, id_card, phone, role_code, kyc_status, status) "
            + "VALUES(#{username}, #{passwordHash}, #{realName}, #{idCard}, #{phone}, #{roleCode}, #{kycStatus}, #{status})")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(SysUser user);

    @Update("UPDATE sys_user SET real_name = #{realName}, id_card = #{idCard}, phone = #{phone}, "
            + "kyc_status = 'VERIFIED' WHERE id = #{id}")
    int updateKyc(@Param("id") Long id, @Param("realName") String realName,
                  @Param("idCard") String idCard, @Param("phone") String phone);

    @Update("UPDATE sys_user SET status = #{status} WHERE id = #{id}")
    int updateStatus(@Param("id") Long id, @Param("status") String status);

    @Update("UPDATE sys_user SET password_hash = #{hash} WHERE id = #{id}")
    int updatePassword(@Param("id") Long id, @Param("hash") String hash);

    /** DataSeeder 兜底：重置演示账号的用户名、密码、角色与 KYC/状态。 */
    @Update("UPDATE sys_user SET username = #{username}, password_hash = #{hash}, real_name = #{realName}, "
            + "id_card = #{idCard}, phone = #{phone}, role_code = #{roleCode}, "
            + "kyc_status = 'VERIFIED', status = 'ACTIVE' WHERE id = #{id}")
    int resetDemoAccount(@Param("id") Long id, @Param("username") String username,
                         @Param("hash") String hash, @Param("realName") String realName,
                         @Param("idCard") String idCard, @Param("phone") String phone,
                         @Param("roleCode") String roleCode);
}
