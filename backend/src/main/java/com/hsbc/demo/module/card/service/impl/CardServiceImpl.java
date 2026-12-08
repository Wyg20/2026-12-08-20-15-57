package com.hsbc.demo.module.card.service.impl;

import com.hsbc.demo.common.BusinessException;
import com.hsbc.demo.common.MaskUtil;
import com.hsbc.demo.common.ResultCode;
import com.hsbc.demo.module.account.entity.Account;
import com.hsbc.demo.module.account.mapper.AccountMapper;
import com.hsbc.demo.module.card.dto.BindCardRequest;
import com.hsbc.demo.module.card.entity.BankCard;
import com.hsbc.demo.module.card.mapper.CardMapper;
import com.hsbc.demo.module.card.service.CardService;
import com.hsbc.demo.module.card.vo.CardVO;
import com.hsbc.demo.module.transaction.entity.TransactionRecord;
import com.hsbc.demo.module.transaction.mapper.TransactionMapper;
import com.hsbc.demo.module.transaction.vo.TransactionVO;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** 银行卡服务实现。 */
@Service
@RequiredArgsConstructor
public class CardServiceImpl implements CardService {

    private static final SecureRandom RANDOM = new SecureRandom();

    private final CardMapper cardMapper;
    private final AccountMapper accountMapper;
    private final TransactionMapper transactionMapper;

    @Override
    public List<CardVO> listMyCards(Long userId) {
        return cardMapper.selectByUserId(userId).stream()
                .map(this::toVO)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public CardVO bindCard(Long userId, BindCardRequest request) {
        Account account = resolveAccount(userId, request.getAccountId());
        String cardNo = request.getCardNo() == null || request.getCardNo().isBlank()
                ? generateCardNo() : request.getCardNo();
        if (cardMapper.selectByCardNo(cardNo) != null) {
            throw new BusinessException(ResultCode.PARAM_ERROR, "卡号已存在");
        }
        String cardType = request.getCardType() == null || request.getCardType().isBlank()
                ? "DEBIT" : request.getCardType().toUpperCase();
        BankCard card = new BankCard();
        card.setCardNo(cardNo);
        card.setAccountId(account.getId());
        card.setUserId(userId);
        card.setCardType(cardType);
        card.setStatus("ACTIVE");
        card.setBindTime(LocalDateTime.now());
        cardMapper.insert(card);
        return toVO(card);
    }

    @Override
    public void freeze(Long userId, Long cardId) {
        changeStatus(userId, cardId, "FROZEN");
    }

    @Override
    public void lost(Long userId, Long cardId) {
        changeStatus(userId, cardId, "LOST");
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public CardVO applyCreditCard(Long userId, BindCardRequest request) {
        Account account = resolveAccount(userId, request.getAccountId());
        BankCard card = new BankCard();
        card.setCardNo(generateCardNo());
        card.setAccountId(account.getId());
        card.setUserId(userId);
        card.setCardType("CREDIT");
        card.setStatus("ACTIVE");
        card.setBindTime(LocalDateTime.now());
        cardMapper.insert(card);
        return toVO(card);
    }

    @Override
    public List<TransactionVO> bill(Long userId, Long cardId) {
        BankCard card = requireOwnedCard(userId, cardId);
        return transactionMapper.selectByCondition(card.getAccountId(), null, null, null, 0, 200)
                .stream().map(this::toTransactionVO).collect(Collectors.toList());
    }

    private void changeStatus(Long userId, Long cardId, String status) {
        BankCard card = requireOwnedCard(userId, cardId);
        if (cardMapper.updateStatus(card.getId(), status) != 1) {
            throw new BusinessException(ResultCode.SYSTEM_ERROR, "卡状态更新失败");
        }
    }

    private BankCard requireOwnedCard(Long userId, Long cardId) {
        BankCard card = cardMapper.selectById(cardId);
        if (card == null || !userId.equals(card.getUserId())) {
            throw new BusinessException(ResultCode.CARD_STATUS_ERROR, "银行卡不存在或不属于当前用户");
        }
        return card;
    }

    private Account resolveAccount(Long userId, Long accountId) {
        List<Account> accounts = accountMapper.selectByUserId(userId);
        Account target = null;
        if (accountId != null) {
            target = accounts.stream()
                    .filter(account -> accountId.equals(account.getId()) && "ACTIVE".equals(account.getStatus()))
                    .findFirst().orElse(null);
        } else {
            target = accounts.stream()
                    .filter(account -> "DEBIT".equals(account.getAccountType()) && "ACTIVE".equals(account.getStatus()))
                    .findFirst().orElse(null);
        }
        if (target == null) {
            throw new BusinessException(ResultCode.ACCOUNT_NOT_FOUND);
        }
        return target;
    }

    private String generateCardNo() {
        while (true) {
            StringBuilder builder = new StringBuilder("622202");
            for (int i = 0; i < 13; i++) {
                builder.append(RANDOM.nextInt(10));
            }
            String candidate = builder.toString();
            if (cardMapper.selectByCardNo(candidate) == null
                    && accountMapper.selectByAccountNo(candidate) == null) {
                return candidate;
            }
        }
    }

    private CardVO toVO(BankCard card) {
        CardVO vo = new CardVO();
        vo.setId(card.getId());
        vo.setCardNo(MaskUtil.maskCardNo(card.getCardNo()));
        vo.setAccountId(card.getAccountId());
        Account account = accountMapper.selectById(card.getAccountId());
        vo.setAccountNo(account == null ? null : account.getAccountNo());
        vo.setCardType(card.getCardType());
        vo.setStatus(card.getStatus());
        vo.setBindTime(card.getBindTime());
        return vo;
    }

    private TransactionVO toTransactionVO(TransactionRecord record) {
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
}
