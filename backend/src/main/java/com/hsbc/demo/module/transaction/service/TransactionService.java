package com.hsbc.demo.module.transaction.service;

import com.hsbc.demo.common.PageResult;
import com.hsbc.demo.module.transaction.dto.TransactionQueryRequest;
import com.hsbc.demo.module.transaction.entity.TransactionRecord;
import com.hsbc.demo.module.transaction.vo.TransactionVO;
import java.util.List;

/** 交易流水查询、对账单与流水写入服务。 */
public interface TransactionService {

    PageResult<TransactionVO> query(TransactionQueryRequest request, Long userId);

    List<TransactionVO> statement(Long accountId, String month, Long userId);

    /** 生成 UTF-8 with BOM 的 CSV 字节流，供 Excel 直接打开。 */
    byte[] exportCsv(Long accountId, String month, Long userId);

    /** 写入一条流水（由资金变动方在同一事务内调用）。 */
    void record(TransactionRecord record);
}
