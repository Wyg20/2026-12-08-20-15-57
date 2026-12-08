package com.hsbc.demo.module.loan.controller;

import com.hsbc.demo.common.Result;
import com.hsbc.demo.module.loan.dto.LoanApplyRequest;
import com.hsbc.demo.module.loan.dto.LoanApproveRequest;
import com.hsbc.demo.module.loan.entity.RepaymentSchedule;
import com.hsbc.demo.module.loan.service.LoanService;
import com.hsbc.demo.module.loan.vo.LoanVO;
import com.hsbc.demo.security.UserPrincipal;
import jakarta.validation.Valid;
import java.math.BigDecimal;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** 贷款申请、审批放款与还款计划接口。 */
@RestController
@RequestMapping("/api/loans")
@RequiredArgsConstructor
public class LoanController {

    private final LoanService loanService;

    /** 客户提交贷款申请。 */
    @PostMapping("/apply")
    @PreAuthorize("hasRole('CUSTOMER')")
    public Result<LoanVO> apply(@AuthenticationPrincipal UserPrincipal principal,
                                @Valid @RequestBody LoanApplyRequest request) {
        return Result.ok(loanService.apply(principal.getUserId(), request));
    }

    /** 我的贷款。 */
    @GetMapping("/my")
    @PreAuthorize("hasRole('CUSTOMER')")
    public Result<List<LoanVO>> myLoans(@AuthenticationPrincipal UserPrincipal principal) {
        return Result.ok(loanService.myLoans(principal.getUserId()));
    }

    /** 等额本息还款计划（本人或经理/管理员）。 */
    @GetMapping("/{id}/schedule")
    public Result<List<RepaymentSchedule>> schedule(@AuthenticationPrincipal UserPrincipal principal,
                                                    @PathVariable Long id) {
        return Result.ok(loanService.schedule(principal.getUserId(), principal.getRoleCode(), id));
    }

    /** 待审批列表（经理/管理员）。 */
    @GetMapping("/pending")
    @PreAuthorize("hasAnyRole('MANAGER','ADMIN')")
    public Result<List<LoanVO>> pending() {
        return Result.ok(loanService.pending());
    }

    /** 审批通过并放款。 */
    @PostMapping("/{id}/approve")
    @PreAuthorize("hasAnyRole('MANAGER','ADMIN')")
    public Result<Void> approve(@PathVariable Long id,
                                @AuthenticationPrincipal UserPrincipal principal,
                                @RequestBody(required = false) LoanApproveRequest request) {
        loanService.approve(id, principal.getUsername());
        return Result.ok();
    }

    /** 审批拒绝。 */
    @PostMapping("/{id}/reject")
    @PreAuthorize("hasAnyRole('MANAGER','ADMIN')")
    public Result<Void> reject(@PathVariable Long id,
                               @AuthenticationPrincipal UserPrincipal principal,
                               @RequestBody(required = false) LoanApproveRequest request) {
        loanService.reject(id, principal.getUsername());
        return Result.ok();
    }

    /** 主动还款（P1）。 */
    @PostMapping("/{id}/repay")
    public Result<Void> repay(@AuthenticationPrincipal UserPrincipal principal,
                              @PathVariable Long id,
                              @RequestParam BigDecimal amount) {
        loanService.repay(principal.getUserId(), id, amount);
        return Result.ok();
    }
}
