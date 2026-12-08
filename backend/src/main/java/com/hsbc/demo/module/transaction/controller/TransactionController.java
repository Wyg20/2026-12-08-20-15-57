package com.hsbc.demo.module.transaction.controller;

import com.hsbc.demo.common.PageResult;
import com.hsbc.demo.common.Result;
import com.hsbc.demo.module.transaction.dto.TransactionQueryRequest;
import com.hsbc.demo.module.transaction.service.TransactionService;
import com.hsbc.demo.module.transaction.vo.TransactionVO;
import com.hsbc.demo.security.UserPrincipal;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** 交易流水与对账单接口。 */
@RestController
@RequestMapping("/api/transactions")
@RequiredArgsConstructor
public class TransactionController {

    private final TransactionService transactionService;

    /** 分页筛选流水。 */
    @GetMapping
    public Result<PageResult<TransactionVO>> list(@AuthenticationPrincipal UserPrincipal principal,
                                                  TransactionQueryRequest request) {
        return Result.ok(transactionService.query(request, principal.getUserId()));
    }

    /** 月对账单（P1）。 */
    @GetMapping("/statement")
    public Result<List<TransactionVO>> statement(@AuthenticationPrincipal UserPrincipal principal,
                                                 @RequestParam Long accountId,
                                                 @RequestParam(required = false) String month) {
        return Result.ok(transactionService.statement(accountId, month, principal.getUserId()));
    }

    /** CSV 导出（P1，UTF-8 BOM）。 */
    @GetMapping("/statement/export")
    public void export(@AuthenticationPrincipal UserPrincipal principal,
                       @RequestParam Long accountId,
                       @RequestParam(required = false) String month,
                       HttpServletResponse response) throws IOException {
        byte[] csv = transactionService.exportCsv(accountId, month, principal.getUserId());
        String safeMonth = month == null || month.isBlank() ? "current" : month;
        String filename = URLEncoder.encode("对账单_" + accountId + "_" + safeMonth + ".csv",
                StandardCharsets.UTF_8.name());
        response.setStatus(HttpServletResponse.SC_OK);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.setContentType("text/csv;charset=UTF-8");
        response.setHeader("Content-Disposition", "attachment; filename=\"" + filename + "\"");
        response.setContentLength(csv.length);
        response.getOutputStream().write(csv);
        response.flushBuffer();
    }
}
