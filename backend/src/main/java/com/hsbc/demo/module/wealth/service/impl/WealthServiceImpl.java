package com.hsbc.demo.module.wealth.service.impl;

import com.hsbc.demo.common.BusinessException;
import com.hsbc.demo.common.MoneyUtil;
import com.hsbc.demo.common.ResultCode;
import com.hsbc.demo.module.account.entity.Account;
import com.hsbc.demo.module.account.mapper.AccountMapper;
import com.hsbc.demo.module.transaction.entity.TransactionRecord;
import com.hsbc.demo.module.transaction.service.TransactionService;
import com.hsbc.demo.module.wealth.dto.PurchaseRequest;
import com.hsbc.demo.module.wealth.entity.WealthHolding;
import com.hsbc.demo.module.wealth.entity.WealthProduct;
import com.hsbc.demo.module.wealth.mapper.WealthMapper;
import com.hsbc.demo.module.wealth.service.WealthService;
import com.hsbc.demo.module.wealth.vo.WealthHoldingVO;
import com.hsbc.demo.module.wealth.vo.WealthVO;
import java.math.BigDecimal;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** 理财服务实现。 */
@Service
@RequiredArgsConstructor
public class WealthServiceImpl implements WealthService {

    private static final SecureRandom RANDOM = new SecureRandom();
    private static final DateTimeFormatter TX_TIME = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");

    private final WealthMapper wealthMapper;
    private final AccountMapper accountMapper;
    private final TransactionService transactionService;

    @Override
    public List<WealthVO> products() {
        return wealthMapper.selectOnSaleProducts().stream()
                .map(this::toProductVO)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void purchase(Long userId, PurchaseRequest request) {
        WealthProduct product = wealthMapper.selectProductById(request.getProductId());
        if (product == null || !"ON_SALE".equals(product.getStatus())) {
            throw new BusinessException(ResultCode.WEALTH_ERROR, "理财产品不在售");
        }
        BigDecimal amount = MoneyUtil.requireValidAmount(request.getAmount());
        if (amount.compareTo(MoneyUtil.scale(product.getMinAmount())) < 0) {
            throw new BusinessException(ResultCode.WEALTH_ERROR, "低于起购金额");
        }

        Account account = requireActiveDebitAccount(userId);
        Account locked = accountMapper.selectForUpdate(account.getId());
        if (locked == null || locked.getBalance().compareTo(amount) < 0) {
            throw new BusinessException(ResultCode.INSUFFICIENT_BALANCE);
        }
        if (accountMapper.updateBalance(account.getId(), amount.negate()) != 1) {
            throw new BusinessException(ResultCode.ACCOUNT_NOT_FOUND, "扣款失败");
        }
        Account latest = accountMapper.selectById(account.getId());

        WealthHolding holding = new WealthHolding();
        holding.setUserId(userId);
        holding.setProductId(product.getId());
        holding.setAmount(amount);
        holding.setPurchaseTime(LocalDateTime.now());
        holding.setStatus("HOLDING");
        wealthMapper.insertHolding(holding);

        transactionService.record(buildRecord(generateTxNo(), account.getId(), product.getProductCode(),
                "WEALTH_PURCHASE", amount, latest.getBalance(), "DEBIT", "购买理财：" + product.getName()));
    }

    @Override
    public List<WealthHoldingVO> holdings(Long userId) {
        return wealthMapper.selectHoldingsByUserId(userId).stream()
                .map(this::toHoldingVO)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void redeem(Long userId, Long holdingId) {
        WealthHolding holding = wealthMapper.selectHoldingById(holdingId);
        if (holding == null || !userId.equals(holding.getUserId()) || !"HOLDING".equals(holding.getStatus())) {
            throw new BusinessException(ResultCode.WEALTH_ERROR, "持仓不存在或已赎回");
        }
        if (wealthMapper.redeemHolding(holdingId, userId) != 1) {
            throw new BusinessException(ResultCode.WEALTH_ERROR, "赎回失败");
        }
        Account account = requireActiveDebitAccount(userId);
        if (accountMapper.updateBalance(account.getId(), MoneyUtil.scale(holding.getAmount())) != 1) {
            throw new BusinessException(ResultCode.ACCOUNT_NOT_FOUND, "赎回入账失败");
        }
        Account latest = accountMapper.selectById(account.getId());
        WealthProduct product = wealthMapper.selectProductById(holding.getProductId());
        transactionService.record(buildRecord(generateTxNo(), account.getId(),
                product == null ? null : product.getProductCode(),
                "WEALTH_REDEEM", holding.getAmount(), latest.getBalance(), "CREDIT", "理财赎回"));
    }

    private Account requireActiveDebitAccount(Long userId) {
        Account account = accountMapper.selectByUserId(userId).stream()
                .filter(item -> "DEBIT".equals(item.getAccountType()) && "ACTIVE".equals(item.getStatus()))
                .findFirst().orElse(null);
        if (account == null) {
            throw new BusinessException(ResultCode.ACCOUNT_NOT_FOUND, "无可用借记账户");
        }
        return account;
    }

    private TransactionRecord buildRecord(String txNo, Long accountId, String counterparty,
                                          String type, BigDecimal amount, BigDecimal balanceAfter,
                                          String direction, String remark) {
        TransactionRecord record = new TransactionRecord();
        record.setTxNo(txNo);
        record.setAccountId(accountId);
        record.setCounterpartyAccount(counterparty);
        record.setType(type);
        record.setAmount(MoneyUtil.scale(amount));
        record.setBalanceAfter(MoneyUtil.scale(balanceAfter));
        record.setDirection(direction);
        record.setRemark(remark);
        record.setCreateTime(LocalDateTime.now());
        return record;
    }

    private String generateTxNo() {
        return "TX" + LocalDateTime.now().format(TX_TIME)
                + String.format("%06d", RANDOM.nextInt(1_000_000));
    }

    private WealthVO toProductVO(WealthProduct product) {
        WealthVO vo = new WealthVO();
        vo.setId(product.getId());
        vo.setProductCode(product.getProductCode());
        vo.setName(product.getName());
        vo.setAnnualRate(product.getAnnualRate());
        vo.setTermDays(product.getTermDays());
        vo.setMinAmount(MoneyUtil.scale(product.getMinAmount()));
        vo.setRiskLevel(product.getRiskLevel());
        vo.setStatus(product.getStatus());
        return vo;
    }

    private WealthHoldingVO toHoldingVO(WealthHolding holding) {
        WealthHoldingVO vo = new WealthHoldingVO();
        vo.setId(holding.getId());
        vo.setProductId(holding.getProductId());
        WealthProduct product = wealthMapper.selectProductById(holding.getProductId());
        vo.setProductName(product == null ? null : product.getName());
        vo.setAmount(MoneyUtil.scale(holding.getAmount()));
        vo.setPurchaseTime(holding.getPurchaseTime());
        vo.setStatus(holding.getStatus());
        return vo;
    }
}
