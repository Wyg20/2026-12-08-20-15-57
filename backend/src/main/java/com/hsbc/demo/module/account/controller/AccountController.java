package com.hsbc.demo.module.account.controller;

import com.hsbc.demo.common.Result;
import com.hsbc.demo.module.account.dto.DepositRequest;
import com.hsbc.demo.module.account.dto.OpenAccountRequest;
import com.hsbc.demo.module.account.dto.TransferRequest;
import com.hsbc.demo.module.account.dto.WithdrawRequest;
import com.hsbc.demo.module.account.service.AccountService;
import com.hsbc.demo.module.account.vo.AccountVO;
import com.hsbc.demo.security.UserPrincipal;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** 账户开户、余额查询、存取款与转账接口。 */
@RestController
@RequestMapping("/api/accounts")
@RequiredArgsConstructor
public class AccountController {

    private final AccountService accountService;

    /** 开户（需先完成 KYC）。 */
    @PostMapping("/open")
    @PreAuthorize("hasRole('CUSTOMER')")
    public Result<AccountVO> open(@AuthenticationPrincipal UserPrincipal principal,
                                  @RequestBody(required = false) OpenAccountRequest request) {
        return Result.ok(accountService.openAccount(principal.getUserId(), request));
    }

    /** 我的账户列表。 */
    @GetMapping
    public Result<List<AccountVO>> list(@AuthenticationPrincipal UserPrincipal principal) {
        return Result.ok(accountService.listMyAccounts(principal.getUserId()));
    }

    /** 账户详情。 */
    @GetMapping("/{id}")
    public Result<AccountVO> detail(@AuthenticationPrincipal UserPrincipal principal,
                                    @PathVariable Long id) {
        return Result.ok(accountService.getAccount(principal.getUserId(), id));
    }

    /** 存款：加余额并记流水。 */
    @PostMapping("/deposit")
    public Result<AccountVO> deposit(@AuthenticationPrincipal UserPrincipal principal,
                                     @RequestBody DepositRequest request) {
        return Result.ok(accountService.deposit(principal.getUserId(), request));
    }

    /** 取款：校验卡状态与余额。 */
    @PostMapping("/withdraw")
    public Result<AccountVO> withdraw(@AuthenticationPrincipal UserPrincipal principal,
                                      @RequestBody WithdrawRequest request) {
        return Result.ok(accountService.withdraw(principal.getUserId(), request));
    }

    /** 同行转账：双账户 + 双流水共用 txNo，单事务。 */
    @PostMapping("/transfer")
    public Result<Void> transfer(@AuthenticationPrincipal UserPrincipal principal,
                                 @RequestBody TransferRequest request) {
        accountService.transfer(principal.getUserId(), request);
        return Result.ok();
    }

    /** 跨行转账模拟（P1）。 */
    @PostMapping("/transfer-cross")
    public Result<Void> transferCross(@AuthenticationPrincipal UserPrincipal principal,
                                      @RequestBody TransferRequest request) {
        accountService.transferCross(principal.getUserId(), request);
        return Result.ok();
    }
}
