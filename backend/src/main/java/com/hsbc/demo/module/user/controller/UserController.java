package com.hsbc.demo.module.user.controller;

import com.hsbc.demo.common.PageResult;
import com.hsbc.demo.common.Result;
import com.hsbc.demo.module.user.dto.ChangePasswordRequest;
import com.hsbc.demo.module.user.dto.KycRequest;
import com.hsbc.demo.module.user.dto.LoginRequest;
import com.hsbc.demo.module.user.dto.RegisterRequest;
import com.hsbc.demo.module.user.entity.SysRole;
import com.hsbc.demo.module.user.service.UserService;
import com.hsbc.demo.module.user.vo.LoginVO;
import com.hsbc.demo.module.user.vo.UserInfoVO;
import com.hsbc.demo.security.UserPrincipal;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** 用户认证、KYC 与管理接口。 */
@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;

    /** 注册：默认 CUSTOMER 且 KYC 未认证。 */
    @PostMapping("/auth/register")
    public Result<Long> register(@Valid @RequestBody RegisterRequest request) {
        return Result.ok(userService.register(request));
    }

    /** 登录：签发 2 小时 JWT。 */
    @PostMapping("/auth/login")
    public Result<LoginVO> login(@Valid @RequestBody LoginRequest request) {
        return Result.ok(userService.login(request));
    }

    /** 退出登录：Token 写入 Redis 黑名单。 */
    @PostMapping("/auth/logout")
    public Result<Void> logout(HttpServletRequest request) {
        String header = request.getHeader("Authorization");
        if (header != null && header.startsWith("Bearer ")) {
            userService.logout(header.substring(7).trim());
        }
        return Result.ok();
    }

    /** 当前登录用户信息。 */
    @GetMapping("/auth/me")
    public Result<UserInfoVO> me(@AuthenticationPrincipal UserPrincipal principal) {
        return Result.ok(userService.getCurrentUser(principal.getUserId()));
    }

    /** 模拟实名认证。 */
    @PostMapping("/user/kyc")
    @PreAuthorize("hasRole('CUSTOMER')")
    public Result<Void> kyc(@AuthenticationPrincipal UserPrincipal principal,
                            @Valid @RequestBody KycRequest request) {
        userService.kyc(principal.getUserId(), request);
        return Result.ok();
    }

    /** 修改密码（P1）。 */
    @PutMapping("/user/password")
    @PreAuthorize("isAuthenticated()")
    public Result<Void> changePassword(@AuthenticationPrincipal UserPrincipal principal,
                                       @Valid @RequestBody ChangePasswordRequest request) {
        userService.changePassword(principal.getUserId(), request);
        return Result.ok();
    }

    /** 用户分页列表。 */
    @GetMapping("/admin/users")
    @PreAuthorize("hasRole('ADMIN')")
    public Result<PageResult<UserInfoVO>> users(@RequestParam(defaultValue = "1") int page,
                                                @RequestParam(defaultValue = "10") int size) {
        return Result.ok(userService.listUsers(page, size));
    }

    /** 启用/禁用用户。 */
    @PutMapping("/admin/users/{id}/status")
    @PreAuthorize("hasRole('ADMIN')")
    public Result<Void> updateStatus(@PathVariable Long id, @RequestParam String status) {
        userService.updateStatus(id, status);
        return Result.ok();
    }

    /** 角色字典。 */
    @GetMapping("/roles")
    @PreAuthorize("hasRole('ADMIN')")
    public Result<List<SysRole>> roles() {
        return Result.ok(userService.listRoles());
    }
}
