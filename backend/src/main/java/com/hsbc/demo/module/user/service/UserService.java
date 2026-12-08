package com.hsbc.demo.module.user.service;

import com.hsbc.demo.common.PageResult;
import com.hsbc.demo.module.user.dto.ChangePasswordRequest;
import com.hsbc.demo.module.user.dto.KycRequest;
import com.hsbc.demo.module.user.dto.LoginRequest;
import com.hsbc.demo.module.user.dto.RegisterRequest;
import com.hsbc.demo.module.user.entity.SysRole;
import com.hsbc.demo.module.user.vo.LoginVO;
import com.hsbc.demo.module.user.vo.UserInfoVO;
import java.util.List;

/** 用户、认证、KYC 与管理服务。 */
public interface UserService {

    Long register(RegisterRequest request);

    LoginVO login(LoginRequest request);

    void logout(String token);

    UserInfoVO getCurrentUser(Long userId);

    void kyc(Long userId, KycRequest request);

    void changePassword(Long userId, ChangePasswordRequest request);

    PageResult<UserInfoVO> listUsers(int page, int size);

    void updateStatus(Long id, String status);

    List<SysRole> listRoles();
}
