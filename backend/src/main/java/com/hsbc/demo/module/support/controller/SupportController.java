package com.hsbc.demo.module.support.controller;

import com.hsbc.demo.common.Result;
import com.hsbc.demo.module.support.dto.CallbackRequest;
import com.hsbc.demo.module.support.entity.CallbackTicket;
import com.hsbc.demo.module.support.service.SupportService;
import com.hsbc.demo.security.UserPrincipal;
import jakarta.validation.Valid;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** 电话银行接口（P1）。 */
@RestController
@RequestMapping("/api/support")
@RequiredArgsConstructor
public class SupportController {

    private final SupportService supportService;

    /** 客服热线信息。 */
    @GetMapping("/hotline")
    public Result<Map<String, Object>> hotline() {
        return Result.ok(supportService.hotline());
    }

    /** 预约回拨，生成 PENDING 工单。 */
    @PostMapping("/callback")
    public Result<Void> callback(@AuthenticationPrincipal UserPrincipal principal,
                                 @Valid @RequestBody CallbackRequest request) {
        supportService.callback(principal.getUserId(), request);
        return Result.ok();
    }

    /** 回拨工单列表（经理/管理员）。 */
    @GetMapping("/callbacks")
    @PreAuthorize("hasAnyRole('MANAGER','ADMIN')")
    public Result<List<CallbackTicket>> callbacks() {
        return Result.ok(supportService.callbacks());
    }
}
