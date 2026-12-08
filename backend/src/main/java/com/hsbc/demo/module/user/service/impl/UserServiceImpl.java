package com.hsbc.demo.module.user.service.impl;

import com.hsbc.demo.common.BusinessException;
import com.hsbc.demo.common.MaskUtil;
import com.hsbc.demo.common.PageResult;
import com.hsbc.demo.common.ResultCode;
import com.hsbc.demo.module.user.dto.ChangePasswordRequest;
import com.hsbc.demo.module.user.dto.KycRequest;
import com.hsbc.demo.module.user.dto.LoginRequest;
import com.hsbc.demo.module.user.dto.RegisterRequest;
import com.hsbc.demo.module.user.entity.SysRole;
import com.hsbc.demo.module.user.entity.SysUser;
import com.hsbc.demo.module.user.mapper.SysRoleMapper;
import com.hsbc.demo.module.user.mapper.SysUserMapper;
import com.hsbc.demo.module.user.service.UserService;
import com.hsbc.demo.module.user.vo.LoginVO;
import com.hsbc.demo.module.user.vo.UserInfoVO;
import com.hsbc.demo.security.JwtAuthenticationFilter;
import com.hsbc.demo.security.JwtTokenProvider;
import com.hsbc.demo.security.UserPrincipal;
import java.time.Duration;
import java.util.List;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

/** 用户、认证、KYC 与管理服务实现。 */
@Service
@RequiredArgsConstructor
public class UserServiceImpl implements UserService {

    private final SysUserMapper sysUserMapper;
    private final SysRoleMapper sysRoleMapper;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenProvider jwtTokenProvider;
    private final StringRedisTemplate stringRedisTemplate;

    @Override
    public Long register(RegisterRequest request) {
        if (sysUserMapper.selectByUsername(request.getUsername()) != null) {
            throw new BusinessException(ResultCode.PARAM_ERROR, "用户名已存在");
        }
        SysUser user = new SysUser();
        user.setUsername(request.getUsername());
        user.setPasswordHash(passwordEncoder.encode(request.getPassword()));
        user.setRealName(request.getRealName());
        user.setIdCard(request.getIdCard());
        user.setPhone(request.getPhone());
        user.setRoleCode("CUSTOMER");
        user.setKycStatus("UNVERIFIED");
        user.setStatus("ACTIVE");
        sysUserMapper.insert(user);
        return user.getId();
    }

    @Override
    public LoginVO login(LoginRequest request) {
        SysUser user = sysUserMapper.selectByUsername(request.getUsername());
        if (user == null || !passwordEncoder.matches(request.getPassword(), user.getPasswordHash())) {
            throw new BusinessException(ResultCode.USER_OR_PASSWORD_ERROR);
        }
        if ("DISABLED".equals(user.getStatus())) {
            throw new BusinessException(ResultCode.USER_DISABLED);
        }
        UserPrincipal principal = new UserPrincipal(user.getId(), user.getUsername(),
                user.getRoleCode(), user.getPasswordHash());
        LoginVO vo = new LoginVO();
        vo.setToken(jwtTokenProvider.createToken(principal));
        vo.setUserInfo(toUserInfoVO(user));
        vo.setRole(user.getRoleCode());
        return vo;
    }

    @Override
    public void logout(String token) {
        if (token == null || token.isEmpty()) {
            return;
        }
        long remaining = jwtTokenProvider.remainingMillis(token);
        if (remaining > 0) {
            stringRedisTemplate.opsForValue().set(
                    JwtAuthenticationFilter.BLACKLIST_PREFIX + token, "1", Duration.ofMillis(remaining));
        }
    }

    @Override
    public UserInfoVO getCurrentUser(Long userId) {
        SysUser user = sysUserMapper.selectById(userId);
        if (user == null) {
            throw new BusinessException(ResultCode.USER_OR_PASSWORD_ERROR, "用户不存在");
        }
        return toUserInfoVO(user);
    }

    @Override
    public void kyc(Long userId, KycRequest request) {
        SysUser user = sysUserMapper.selectById(userId);
        if (user == null) {
            throw new BusinessException(ResultCode.USER_OR_PASSWORD_ERROR, "用户不存在");
        }
        int updated = sysUserMapper.updateKyc(userId, request.getRealName(), request.getIdCard(), request.getPhone());
        if (updated == 0) {
            throw new BusinessException(ResultCode.SYSTEM_ERROR, "实名认证失败");
        }
    }

    @Override
    public void changePassword(Long userId, ChangePasswordRequest request) {
        SysUser user = sysUserMapper.selectById(userId);
        if (user == null || !passwordEncoder.matches(request.getOldPassword(), user.getPasswordHash())) {
            throw new BusinessException(ResultCode.USER_OR_PASSWORD_ERROR, "原密码不正确");
        }
        sysUserMapper.updatePassword(userId, passwordEncoder.encode(request.getNewPassword()));
    }

    @Override
    public PageResult<UserInfoVO> listUsers(int page, int size) {
        int safePage = Math.max(page, 1);
        int safeSize = Math.min(Math.max(size, 1), 100);
        int offset = (safePage - 1) * safeSize;
        List<UserInfoVO> users = sysUserMapper.selectPage(offset, safeSize).stream()
                .map(this::toUserInfoVO)
                .collect(Collectors.toList());
        return PageResult.of(users, sysUserMapper.countAll(), safePage, safeSize);
    }

    @Override
    public void updateStatus(Long id, String status) {
        if (!"ACTIVE".equals(status) && !"DISABLED".equals(status)) {
            throw new BusinessException(ResultCode.PARAM_ERROR, "状态仅支持 ACTIVE/DISABLED");
        }
        if (sysUserMapper.selectById(id) == null) {
            throw new BusinessException(ResultCode.USER_OR_PASSWORD_ERROR, "用户不存在");
        }
        sysUserMapper.updateStatus(id, status);
    }

    @Override
    public List<SysRole> listRoles() {
        return sysRoleMapper.selectAll();
    }

    /** 组装展示对象并在展示层脱敏身份证与手机号。 */
    private UserInfoVO toUserInfoVO(SysUser user) {
        UserInfoVO vo = new UserInfoVO();
        vo.setId(user.getId());
        vo.setUsername(user.getUsername());
        vo.setRealName(user.getRealName());
        vo.setIdCard(MaskUtil.maskIdCard(user.getIdCard()));
        vo.setPhone(MaskUtil.maskPhone(user.getPhone()));
        vo.setRoleCode(user.getRoleCode());
        vo.setKycStatus(user.getKycStatus());
        vo.setStatus(user.getStatus());
        vo.setCreateTime(user.getCreateTime());
        return vo;
    }
}
