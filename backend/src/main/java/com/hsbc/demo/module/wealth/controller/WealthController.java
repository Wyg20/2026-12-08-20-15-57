package com.hsbc.demo.module.wealth.controller;

import com.hsbc.demo.common.Result;
import com.hsbc.demo.module.wealth.dto.PurchaseRequest;
import com.hsbc.demo.module.wealth.service.WealthService;
import com.hsbc.demo.module.wealth.vo.WealthHoldingVO;
import com.hsbc.demo.module.wealth.vo.WealthVO;
import com.hsbc.demo.security.UserPrincipal;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** 理财产品与持仓接口。 */
@RestController
@RequestMapping("/api/wealth")
@RequiredArgsConstructor
public class WealthController {

    private final WealthService wealthService;

    /** 在售产品列表。 */
    @GetMapping("/products")
    public Result<List<WealthVO>> products() {
        return Result.ok(wealthService.products());
    }

    /** 购买理财。 */
    @PostMapping("/purchase")
    public Result<Void> purchase(@AuthenticationPrincipal UserPrincipal principal,
                                 @Valid @RequestBody PurchaseRequest request) {
        wealthService.purchase(principal.getUserId(), request);
        return Result.ok();
    }

    /** 我的持仓。 */
    @GetMapping("/holdings")
    public Result<List<WealthHoldingVO>> holdings(@AuthenticationPrincipal UserPrincipal principal) {
        return Result.ok(wealthService.holdings(principal.getUserId()));
    }

    /** 赎回（P1）。 */
    @PostMapping("/{id}/redeem")
    public Result<Void> redeem(@AuthenticationPrincipal UserPrincipal principal, @PathVariable Long id) {
        wealthService.redeem(principal.getUserId(), id);
        return Result.ok();
    }
}
