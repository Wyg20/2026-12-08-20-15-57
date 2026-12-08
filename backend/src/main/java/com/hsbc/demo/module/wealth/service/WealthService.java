package com.hsbc.demo.module.wealth.service;

import com.hsbc.demo.module.wealth.dto.PurchaseRequest;
import com.hsbc.demo.module.wealth.vo.WealthHoldingVO;
import com.hsbc.demo.module.wealth.vo.WealthVO;
import java.util.List;

/** 理财产品目录、购买、持仓与赎回服务。 */
public interface WealthService {

    List<WealthVO> products();

    /** 购买：校验起购额 → 扣余额 + 记持仓 + 流水（单事务）。 */
    void purchase(Long userId, PurchaseRequest request);

    List<WealthHoldingVO> holdings(Long userId);

    /** 赎回（P1）。 */
    void redeem(Long userId, Long holdingId);
}
