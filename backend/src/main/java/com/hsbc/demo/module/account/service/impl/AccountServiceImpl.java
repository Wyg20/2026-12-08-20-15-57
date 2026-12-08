package com.hsbc.demo.module.account.service.impl;

import com.hsbc.demo.common.BusinessException;
import com.hsbc.demo.common.MoneyUtil;
import com.hsbc.demo.common.ResultCode;
import com.hsbc.demo.module.account.dto.DepositRequest;
import com.hsbc.demo.module.account.dto.OpenAccountRequest;
import com.hsbc.demo.module.account.dto.TransferRequest;
import com.hsbc.demo.module.account.dto.WithdrawRequest;
import com.hsbc.demo.module.account.entity.Account;
import com.hsbc.demo.module.account.mapper.AccountMapper;
import com.hsbc.demo.module.account.service.AccountService;
import com.hsbc.demo.module.account.vo.AccountVO;
import com.hsbc.demo.module.card.entity.BankCard;
import com.hsbc.demo.module.card.mapper.CardMapper;
import com.hsbc.demo.module.transaction.entity.TransactionRecord;
import com.hsbc.demo.module.transaction.service.TransactionService;
import com.hsbc.demo.module.user.entity.SysUser;
import com.hsbc.demo.module.user.mapper.SysUserMapper;
import java.math.BigDecimal;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** 账户服务实现：所有资金变动均在同一事务内完成余额更新与流水写入。 */
@Service
@RequiredArgsConstructor
public class AccountServiceImpl implements AccountService {

    private static final SecureRandom RANDOM = new SecureRandom();
    private static final DateTimeFormatter TX_TIME = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");

    private final AccountMapper accountMapper;
    private final CardMapper cardMapper;
    private final SysUserMapper sysUserMapper;
    private final TransactionService transactionService;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public AccountVO openAccount(Long userId, OpenAccountRequest request) {
        SysUser user = sysUserMapper.selectById(userId);
        if (user == null) {
            throw new BusinessException(ResultCode.USER_OR_PASSWORD_ERROR, "用户不存在");
        }
        if (!"VERIFIED".equals(user.getKycStatus())) {
            throw new BusinessException(ResultCode.KYC_NOT_VERIFIED);
        }
        String cardNo = generateCardNo();
        String cardType = request == null || request.getCardType() == null || request.getCardType().isBlank()
                ? "DEBIT" : request.getCardType().toUpperCase();

        Account account = new Account();
        account.setAccountNo(cardNo);
        account.setUserId(userId);
        account.setAccountType("DEBIT");
        account.setBalance(BigDecimal.ZERO.setScale(2));
        account.setCurrency("CNY");
        account.setStatus("ACTIVE");
        account.setCreateTime(LocalDateTime.now());
        accountMapper.insert(account);

        BankCard card = new BankCard();
        card.setCardNo(cardNo);
        card.setAccountId(account.getId());
        card.setUserId(userId);
        card.setCardType(cardType);
        card.setStatus("ACTIVE");
        card.setBindTime(LocalDateTime.now());
        cardMapper.insert(card);
        return toVO(account);
    }

    @Override
    public List<AccountVO> listMyAccounts(Long userId) {
        return accountMapper.selectByUserId(userId).stream()
                .map(this::toVO)
                .collect(Collectors.toList());
    }

    @Override
    public AccountVO getAccount(Long userId, Long accountId) {
        return toVO(resolveOwnedAccount(userId, accountId, null));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public AccountVO deposit(Long userId, DepositRequest request) {
        BigDecimal amount = MoneyUtil.requireValidAmount(request.getAmount());
        Account account = resolveOwnedAccount(userId, request.getAccountId(), request.getCardNo());
        if (request.getCardNo() != null) {
            requireActiveCard(account.getId());
        }
        int rows = accountMapper.updateBalance(account.getId(), amount);
        if (rows != 1) {
            throw new BusinessException(ResultCode.ACCOUNT_NOT_FOUND, "账户状态异常，无法入账");
        }
        Account latest = accountMapper.selectById(account.getId());
        transactionService.record(buildRecord(generateTxNo(), account.getId(), null,
                "DEPOSIT", amount, latest.getBalance(), "CREDIT", "存款"));
        return toVO(latest);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public AccountVO withdraw(Long userId, WithdrawRequest request) {
        BigDecimal amount = MoneyUtil.requireValidAmount(request.getAmount());
        Account account = resolveOwnedAccount(userId, request.getAccountId(), request.getCardNo());
        requireActiveCard(account.getId());

        // 行锁读取余额，避免并发透支
        Account locked = accountMapper.selectForUpdate(account.getId());
        if (locked == null || !"ACTIVE".equals(locked.getStatus())) {
            throw new BusinessException(ResultCode.ACCOUNT_NOT_FOUND, "账户状态异常");
        }
        if (locked.getBalance().compareTo(amount) < 0) {
            throw new BusinessException(ResultCode.INSUFFICIENT_BALANCE);
        }
        int rows = accountMapper.updateBalance(account.getId(), amount.negate());
        if (rows != 1) {
            throw new BusinessException(ResultCode.ACCOUNT_NOT_FOUND, "账户状态异常，无法扣账");
        }
        Account latest = accountMapper.selectById(account.getId());
        transactionService.record(buildRecord(generateTxNo(), account.getId(), null,
                "WITHDRAW", amount, latest.getBalance(), "DEBIT", "取款"));
        return toVO(latest);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void transfer(Long userId, TransferRequest request) {
        doTransfer(userId, request, false);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void transferCross(Long userId, TransferRequest request) {
        doTransfer(userId, request, true);
    }

    /** 同行/跨行共用账务逻辑：双账户原子更新 + 双流水，共用同一 txNo。 */
    private void doTransfer(Long userId, TransferRequest request, boolean cross) {
        BigDecimal amount = MoneyUtil.requireValidAmount(request.getAmount());
        Account from = resolveOwnedAccount(userId, request.getFromAccountId(), request.getFromCardNo());
        Account to = resolveTargetAccount(request);
        if (from.getId().equals(to.getId())) {
            throw new BusinessException(ResultCode.PARAM_ERROR, "转出与转入账户不能相同");
        }
        requireActiveCard(from.getId());
        requireActiveCard(to.getId());

        // 按账户 ID 顺序加锁，避免并发互转死锁
        Long firstId = Math.min(from.getId(), to.getId());
        Long secondId = Math.max(from.getId(), to.getId());
        Account firstLocked = accountMapper.selectForUpdate(firstId);
        Account secondLocked = accountMapper.selectForUpdate(secondId);
        Account fromLocked = from.getId().equals(firstId) ? firstLocked : secondLocked;
        Account toLocked = to.getId().equals(firstId) ? firstLocked : secondLocked;
        if (fromLocked == null || toLocked == null
                || !"ACTIVE".equals(fromLocked.getStatus()) || !"ACTIVE".equals(toLocked.getStatus())) {
            throw new BusinessException(ResultCode.ACCOUNT_NOT_FOUND, "账户状态异常，无法转账");
        }
        if (fromLocked.getBalance().compareTo(amount) < 0) {
            throw new BusinessException(ResultCode.INSUFFICIENT_BALANCE);
        }

        if (accountMapper.updateBalance(from.getId(), amount.negate()) != 1) {
            throw new BusinessException(ResultCode.ACCOUNT_NOT_FOUND, "转出账户更新失败");
        }
        if (accountMapper.updateBalance(to.getId(), amount) != 1) {
            throw new BusinessException(ResultCode.ACCOUNT_NOT_FOUND, "转入账户更新失败");
        }
        Account fromLatest = accountMapper.selectById(from.getId());
        Account toLatest = accountMapper.selectById(to.getId());
        String txNo = generateTxNo();
        String remark = cross ? "跨行转账(模拟)" : (request.getRemark() == null ? "同行转账" : request.getRemark());
        transactionService.record(buildRecord(txNo, from.getId(), to.getAccountNo(),
                "TRANSFER_OUT", amount, fromLatest.getBalance(), "DEBIT", remark));
        transactionService.record(buildRecord(txNo, to.getId(), from.getAccountNo(),
                "TRANSFER_IN", amount, toLatest.getBalance(), "CREDIT", remark));
    }

    /** 解析当前用户可用的账户。 */
    private Account resolveOwnedAccount(Long userId, Long accountId, String cardNo) {
        Account account;
        if (accountId != null) {
            account = accountMapper.selectById(accountId);
        } else if (cardNo != null && !cardNo.isBlank()) {
            BankCard card = cardMapper.selectByCardNo(cardNo);
            account = card == null ? null : accountMapper.selectById(card.getAccountId());
        } else {
            throw new BusinessException(ResultCode.PARAM_ERROR, "请提供账户 ID 或卡号");
        }
        if (account == null) {
            throw new BusinessException(ResultCode.ACCOUNT_NOT_FOUND);
        }
        if (!userId.equals(account.getUserId())) {
            throw new BusinessException(ResultCode.FORBIDDEN, "无权操作该账户");
        }
        if (!"ACTIVE".equals(account.getStatus())) {
            throw new BusinessException(ResultCode.ACCOUNT_NOT_FOUND, "账户已冻结，不可交易");
        }
        return account;
    }

    /** 解析转入账户（允许非本人账户）。 */
    private Account resolveTargetAccount(TransferRequest request) {
        Account account;
        if (request.getToAccountNo() != null && !request.getToAccountNo().isBlank()) {
            account = accountMapper.selectByAccountNo(request.getToAccountNo());
        } else if (request.getToCardNo() != null && !request.getToCardNo().isBlank()) {
            BankCard card = cardMapper.selectByCardNo(request.getToCardNo());
            account = card == null ? null : accountMapper.selectById(card.getAccountId());
        } else {
            throw new BusinessException(ResultCode.PARAM_ERROR, "请提供转入账户号或转入卡号");
        }
        if (account == null) {
            throw new BusinessException(ResultCode.ACCOUNT_NOT_FOUND, "转入账户不存在");
        }
        return account;
    }

    /** 交易前置校验：账户至少有一张 ACTIVE 卡。 */
    private void requireActiveCard(Long accountId) {
        List<BankCard> cards = cardMapper.selectByAccountId(accountId);
        boolean hasActive = cards.stream().anyMatch(card -> "ACTIVE".equals(card.getStatus()));
        if (!hasActive) {
            throw new BusinessException(ResultCode.CARD_STATUS_ERROR);
        }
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
        return "TX" + LocalDateTime.now().format(TX_TIME) + String.format("%06d", RANDOM.nextInt(1_000_000));
    }

    /** 生成 622202 开头的 19 位卡号，确保账户号与卡号均不重复。 */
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

    private AccountVO toVO(Account account) {
        AccountVO vo = new AccountVO();
        vo.setId(account.getId());
        vo.setAccountNo(account.getAccountNo());
        vo.setUserId(account.getUserId());
        vo.setAccountType(account.getAccountType());
        vo.setBalance(MoneyUtil.scale(account.getBalance()));
        vo.setCurrency(account.getCurrency());
        vo.setStatus(account.getStatus());
        vo.setCreateTime(account.getCreateTime());
        return vo;
    }
}
