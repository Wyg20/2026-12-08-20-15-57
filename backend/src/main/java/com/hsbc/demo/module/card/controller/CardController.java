package com.hsbc.demo.module.card.controller;

import com.hsbc.demo.common.Result;
import com.hsbc.demo.module.card.dto.BindCardRequest;
import com.hsbc.demo.module.card.service.CardService;
import com.hsbc.demo.module.card.vo.CardVO;
import com.hsbc.demo.module.transaction.vo.TransactionVO;
import com.hsbc.demo.security.UserPrincipal;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** 银行卡接口：列表脱敏、绑卡、冻结、挂失与账单。 */
@RestController
@RequestMapping("/api/cards")
@RequiredArgsConstructor
public class CardController {

    private final CardService cardService;

    /** 我的卡列表（卡号脱敏）。 */
    @GetMapping
    public Result<List<CardVO>> list(@AuthenticationPrincipal UserPrincipal principal) {
        return Result.ok(cardService.listMyCards(principal.getUserId()));
    }

    /** 绑定银行卡。 */
    @PostMapping("/bind")
    public Result<CardVO> bind(@AuthenticationPrincipal UserPrincipal principal,
                               @RequestBody BindCardRequest request) {
        return Result.ok(cardService.bindCard(principal.getUserId(), request));
    }

    /** 冻结：冻结后不可交易。 */
    @PutMapping("/{id}/freeze")
    public Result<Void> freeze(@AuthenticationPrincipal UserPrincipal principal, @PathVariable Long id) {
        cardService.freeze(principal.getUserId(), id);
        return Result.ok();
    }

    /** 挂失：挂失后不可交易。 */
    @PutMapping("/{id}/lost")
    public Result<Void> lost(@AuthenticationPrincipal UserPrincipal principal, @PathVariable Long id) {
        cardService.lost(principal.getUserId(), id);
        return Result.ok();
    }

    /** 信用卡申请（P1）。 */
    @PostMapping("/credit")
    public Result<CardVO> credit(@AuthenticationPrincipal UserPrincipal principal,
                                 @RequestBody BindCardRequest request) {
        return Result.ok(cardService.applyCreditCard(principal.getUserId(), request));
    }

    /** 信用卡账单（P1）。 */
    @GetMapping("/{id}/bill")
    public Result<List<TransactionVO>> bill(@AuthenticationPrincipal UserPrincipal principal,
                                            @PathVariable Long id) {
        return Result.ok(cardService.bill(principal.getUserId(), id));
    }
}
