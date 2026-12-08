package com.hsbc.demo.module.account.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.hsbc.demo.common.BusinessException;
import com.hsbc.demo.common.ResultCode;
import com.hsbc.demo.module.account.dto.DepositRequest;
import com.hsbc.demo.module.account.dto.TransferRequest;
import com.hsbc.demo.module.account.dto.WithdrawRequest;
import com.hsbc.demo.module.account.entity.Account;
import com.hsbc.demo.module.account.mapper.AccountMapper;
import com.hsbc.demo.module.account.vo.AccountVO;
import com.hsbc.demo.module.card.entity.BankCard;
import com.hsbc.demo.module.card.mapper.CardMapper;
import com.hsbc.demo.module.transaction.entity.TransactionRecord;
import com.hsbc.demo.module.transaction.service.TransactionService;
import com.hsbc.demo.module.user.mapper.SysUserMapper;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

/**
 * 账务一致性单元测试（Mock 数据访问层）。
 *
 * <p>真实 MySQL 实例不属于本 Demo，无法落库；此处验证资金变动的领域逻辑：
 * 余额增减、流水方向、双流水共用 txNo、余额不足与冻结卡时不做任何扣账操作。</p>
 */
class AccountServiceTest {

    private AccountMapper accountMapper;
    private CardMapper cardMapper;
    private SysUserMapper sysUserMapper;
    private TransactionService transactionService;
    private AccountServiceImpl service;

    @BeforeEach
    void setUp() {
        accountMapper = mock(AccountMapper.class);
        cardMapper = mock(CardMapper.class);
        sysUserMapper = mock(SysUserMapper.class);
        transactionService = mock(TransactionService.class);
        service = new AccountServiceImpl(accountMapper, cardMapper, sysUserMapper, transactionService);
    }

    private Account account(long id, long userId, String balance, String status) {
        Account account = new Account();
        account.setId(id);
        account.setUserId(userId);
        account.setAccountNo("6222021234567890" + String.format("%04d", id));
        account.setAccountType("DEBIT");
        account.setBalance(new BigDecimal(balance));
        account.setStatus(status);
        return account;
    }

    private void activeCard(long accountId) {
        BankCard card = new BankCard();
        card.setAccountId(accountId);
        card.setStatus("ACTIVE");
        when(cardMapper.selectByAccountId(accountId)).thenReturn(List.of(card));
    }

    @Test
    @DisplayName("存款：余额 +1000 且写入一条 CREDIT 流水，balanceAfter 正确")
    void depositAddsBalanceAndRecordsCredit() {
        Account before = account(1L, 1L, "1000.00", "ACTIVE");
        Account after = account(1L, 1L, "2000.00", "ACTIVE");
        when(accountMapper.selectById(1L)).thenReturn(before, after);
        when(accountMapper.updateBalance(1L, new BigDecimal("1000.00"))).thenReturn(1);

        DepositRequest request = new DepositRequest();
        request.setAccountId(1L);
        request.setAmount(new BigDecimal("1000"));

        AccountVO result = service.deposit(1L, request);

        assertEquals(new BigDecimal("2000.00"), result.getBalance());
        verify(accountMapper).updateBalance(1L, new BigDecimal("1000.00"));
        ArgumentCaptor<TransactionRecord> captor = ArgumentCaptor.forClass(TransactionRecord.class);
        verify(transactionService).record(captor.capture());
        TransactionRecord record = captor.getValue();
        assertEquals("CREDIT", record.getDirection());
        assertEquals("DEPOSIT", record.getType());
        assertEquals(new BigDecimal("1000.00"), record.getAmount());
        assertEquals(new BigDecimal("2000.00"), record.getBalanceAfter());
    }

    @Test
    @DisplayName("取款：余额 -500 且写入一条 DEBIT 流水")
    void withdrawSubtractsBalanceAndRecordsDebit() {
        Account before = account(1L, 1L, "1000.00", "ACTIVE");
        Account after = account(1L, 1L, "500.00", "ACTIVE");
        when(accountMapper.selectById(1L)).thenReturn(before, after);
        when(accountMapper.selectForUpdate(1L)).thenReturn(before);
        when(accountMapper.updateBalance(1L, new BigDecimal("-500.00"))).thenReturn(1);
        activeCard(1L);

        WithdrawRequest request = new WithdrawRequest();
        request.setAccountId(1L);
        request.setAmount(new BigDecimal("500"));

        AccountVO result = service.withdraw(1L, request);

        assertEquals(new BigDecimal("500.00"), result.getBalance());
        verify(accountMapper).updateBalance(1L, new BigDecimal("-500.00"));
        ArgumentCaptor<TransactionRecord> captor = ArgumentCaptor.forClass(TransactionRecord.class);
        verify(transactionService).record(captor.capture());
        assertEquals("DEBIT", captor.getValue().getDirection());
        assertEquals("WITHDRAW", captor.getValue().getType());
    }

    @Test
    @DisplayName("余额不足取款：抛 INSUFFICIENT_BALANCE，不扣账不记流水（事务回滚语义）")
    void withdrawInsufficientBalanceDoesNotDebit() {
        Account account = account(1L, 1L, "100.00", "ACTIVE");
        when(accountMapper.selectById(1L)).thenReturn(account);
        when(accountMapper.selectForUpdate(1L)).thenReturn(account);
        activeCard(1L);

        WithdrawRequest request = new WithdrawRequest();
        request.setAccountId(1L);
        request.setAmount(new BigDecimal("500"));

        BusinessException ex = assertThrows(BusinessException.class, () -> service.withdraw(1L, request));
        assertEquals(ResultCode.INSUFFICIENT_BALANCE.getCode(), ex.getCode());
        verify(accountMapper, never()).updateBalance(anyLong(), any());
        verify(transactionService, never()).record(any());
    }

    @Test
    @DisplayName("冻结卡取款：抛 CARD_STATUS_ERROR，不扣账不记流水")
    void frozenCardRejectsWithdraw() {
        Account account = account(1L, 1L, "1000.00", "ACTIVE");
        when(accountMapper.selectById(1L)).thenReturn(account);
        BankCard frozen = new BankCard();
        frozen.setAccountId(1L);
        frozen.setStatus("FROZEN");
        when(cardMapper.selectByAccountId(1L)).thenReturn(List.of(frozen));

        WithdrawRequest request = new WithdrawRequest();
        request.setAccountId(1L);
        request.setAmount(new BigDecimal("500"));

        BusinessException ex = assertThrows(BusinessException.class, () -> service.withdraw(1L, request));
        assertEquals(ResultCode.CARD_STATUS_ERROR.getCode(), ex.getCode());
        verify(accountMapper, never()).updateBalance(anyLong(), any());
        verify(transactionService, never()).record(any());
    }

    @Test
    @DisplayName("同行转账：双方余额同增同减，两条流水共用同一 txNo")
    void transferWritesTwoRecordsSharingTxNo() {
        Account from = account(1L, 1L, "5000.00", "ACTIVE");
        Account to = account(2L, 2L, "1000.00", "ACTIVE");
        when(accountMapper.selectById(1L)).thenReturn(from);
        when(accountMapper.selectById(2L)).thenReturn(to);
        when(accountMapper.selectByAccountNo(to.getAccountNo())).thenReturn(to);
        when(accountMapper.selectForUpdate(1L)).thenReturn(from);
        when(accountMapper.selectForUpdate(2L)).thenReturn(to);
        when(accountMapper.updateBalance(anyLong(), any())).thenReturn(1);
        activeCard(1L);
        activeCard(2L);

        TransferRequest request = new TransferRequest();
        request.setFromAccountId(1L);
        request.setToAccountNo(to.getAccountNo());
        request.setAmount(new BigDecimal("2000"));

        service.transfer(1L, request);

        verify(accountMapper).updateBalance(1L, new BigDecimal("-2000.00"));
        verify(accountMapper).updateBalance(2L, new BigDecimal("2000.00"));
        ArgumentCaptor<TransactionRecord> captor = ArgumentCaptor.forClass(TransactionRecord.class);
        verify(transactionService, times(2)).record(captor.capture());
        List<TransactionRecord> records = captor.getAllValues();
        assertEquals(records.get(0).getTxNo(), records.get(1).getTxNo(), "双流水必须共用 txNo");
        assertEquals("DEBIT", records.get(0).getDirection());
        assertEquals("CREDIT", records.get(1).getDirection());
        assertEquals("TRANSFER_OUT", records.get(0).getType());
        assertEquals("TRANSFER_IN", records.get(1).getType());
    }

    @Test
    @DisplayName("余额不足转账：抛 INSUFFICIENT_BALANCE，双方账户均不更新")
    void transferInsufficientBalanceRollsBack() {
        Account from = account(1L, 1L, "100.00", "ACTIVE");
        Account to = account(2L, 2L, "1000.00", "ACTIVE");
        when(accountMapper.selectById(1L)).thenReturn(from);
        when(accountMapper.selectByAccountNo(to.getAccountNo())).thenReturn(to);
        when(accountMapper.selectForUpdate(1L)).thenReturn(from);
        when(accountMapper.selectForUpdate(2L)).thenReturn(to);
        activeCard(1L);
        activeCard(2L);

        TransferRequest request = new TransferRequest();
        request.setFromAccountId(1L);
        request.setToAccountNo(to.getAccountNo());
        request.setAmount(new BigDecimal("500"));

        BusinessException ex = assertThrows(BusinessException.class, () -> service.transfer(1L, request));
        assertEquals(ResultCode.INSUFFICIENT_BALANCE.getCode(), ex.getCode());
        verify(accountMapper, never()).updateBalance(anyLong(), any());
        verify(transactionService, never()).record(any());
    }

    @Test
    @DisplayName("冻结账户存款：抛 ACCOUNT_NOT_FOUND，不更新余额")
    void frozenAccountRejectsDeposit() {
        Account frozen = account(1L, 1L, "1000.00", "FROZEN");
        when(accountMapper.selectById(1L)).thenReturn(frozen);

        DepositRequest request = new DepositRequest();
        request.setAccountId(1L);
        request.setAmount(new BigDecimal("100"));

        BusinessException ex = assertThrows(BusinessException.class, () -> service.deposit(1L, request));
        assertEquals(ResultCode.ACCOUNT_NOT_FOUND.getCode(), ex.getCode());
        verify(accountMapper, never()).updateBalance(anyLong(), any());
        verify(transactionService, never()).record(any());
    }
}
