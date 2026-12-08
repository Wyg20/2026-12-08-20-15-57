package com.hsbc.demo.module.transaction.service.impl;

import com.hsbc.demo.common.BusinessException;
import com.hsbc.demo.common.PageResult;
import com.hsbc.demo.common.ResultCode;
import com.hsbc.demo.module.account.entity.Account;
import com.hsbc.demo.module.account.mapper.AccountMapper;
import com.hsbc.demo.module.transaction.dto.TransactionQueryRequest;
import com.hsbc.demo.module.transaction.entity.TransactionRecord;
import com.hsbc.demo.module.transaction.mapper.TransactionMapper;
import com.hsbc.demo.module.transaction.service.TransactionService;
import com.hsbc.demo.module.transaction.vo.TransactionVO;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/** 交易流水服务实现。 */
@Service
@RequiredArgsConstructor
public class TransactionServiceImpl implements TransactionService {

    private static final byte[] UTF8_BOM = {(byte) 0xEF, (byte) 0xBB, (byte) 0xBF};

    private final TransactionMapper transactionMapper;
    private final AccountMapper accountMapper;

    @Override
    public PageResult<TransactionVO> query(TransactionQueryRequest request, Long userId) {
        int page = Math.max(request.getPage(), 1);
        int size = Math.min(Math.max(request.getSize(), 1), 200);
        Long accountId = request.getAccountId();
        if (accountId != null) {
            requireOwnedAccount(accountId, userId);
        }
        int offset = (page - 1) * size;
        List<TransactionVO> records = transactionMapper.selectByCondition(
                accountId, request.getStartDate(), request.getEndDate(), request.getType(), offset, size)
                .stream().map(this::toVO).collect(Collectors.toList());
        long total = transactionMapper.countByCondition(
                accountId, request.getStartDate(), request.getEndDate(), request.getType());
        return PageResult.of(records, total, page, size);
    }

    @Override
    public List<TransactionVO> statement(Long accountId, String month, Long userId) {
        requireOwnedAccount(accountId, userId);
        LocalDateTime[] range = monthRange(month);
        return transactionMapper.selectByAccountAndMonth(accountId, range[0], range[1])
                .stream().map(this::toVO).collect(Collectors.toList());
    }

    @Override
    public byte[] exportCsv(Long accountId, String month, Long userId) {
        List<TransactionVO> records = statement(accountId, month, userId);
        StringBuilder csv = new StringBuilder();
        csv.append("流水号,账户ID,对方账户,类型,金额,变动后余额,方向,备注,交易时间\n");
        for (TransactionVO record : records) {
            csv.append(escapeCsv(record.getTxNo())).append(',')
                    .append(record.getAccountId()).append(',')
                    .append(escapeCsv(record.getCounterpartyAccount())).append(',')
                    .append(escapeCsv(record.getType())).append(',')
                    .append(record.getAmount() == null ? "" : record.getAmount().toPlainString()).append(',')
                    .append(record.getBalanceAfter() == null ? "" : record.getBalanceAfter().toPlainString()).append(',')
                    .append(escapeCsv(record.getDirection())).append(',')
                    .append(escapeCsv(record.getRemark())).append(',')
                    .append(escapeCsv(record.getCreateTime() == null ? "" : record.getCreateTime().toString()))
                    .append('\n');
        }
        byte[] body = csv.toString().getBytes(StandardCharsets.UTF_8);
        byte[] result = new byte[UTF8_BOM.length + body.length];
        System.arraycopy(UTF8_BOM, 0, result, 0, UTF8_BOM.length);
        System.arraycopy(body, 0, result, UTF8_BOM.length, body.length);
        return result;
    }

    @Override
    public void record(TransactionRecord record) {
        transactionMapper.insert(record);
    }

    /** 校验账户归属，避免越权查询他人流水。 */
    private void requireOwnedAccount(Long accountId, Long userId) {
        Account account = accountMapper.selectById(accountId);
        if (account == null) {
            throw new BusinessException(ResultCode.ACCOUNT_NOT_FOUND);
        }
        if (!account.getUserId().equals(userId)) {
            throw new BusinessException(ResultCode.FORBIDDEN, "无权访问该账户流水");
        }
    }

    private LocalDateTime[] monthRange(String month) {
        YearMonth yearMonth;
        try {
            yearMonth = (month == null || month.isBlank()) ? YearMonth.now() : YearMonth.parse(month.trim());
        } catch (Exception ex) {
            throw new BusinessException(ResultCode.PARAM_ERROR, "月份格式应为 yyyy-MM");
        }
        return new LocalDateTime[]{
                yearMonth.atDay(1).atStartOfDay(),
                yearMonth.plusMonths(1).atDay(1).atStartOfDay()
        };
    }

    private TransactionVO toVO(TransactionRecord record) {
        TransactionVO vo = new TransactionVO();
        vo.setId(record.getId());
        vo.setTxNo(record.getTxNo());
        vo.setAccountId(record.getAccountId());
        vo.setCounterpartyAccount(record.getCounterpartyAccount());
        vo.setType(record.getType());
        vo.setAmount(record.getAmount());
        vo.setBalanceAfter(record.getBalanceAfter());
        vo.setDirection(record.getDirection());
        vo.setRemark(record.getRemark());
        vo.setCreateTime(record.getCreateTime());
        return vo;
    }

    private String escapeCsv(String value) {
        if (value == null) {
            return "";
        }
        if (value.contains(",") || value.contains("\"") || value.contains("\n")) {
            return "\"" + value.replace("\"", "\"\"") + "\"";
        }
        return value;
    }
}
