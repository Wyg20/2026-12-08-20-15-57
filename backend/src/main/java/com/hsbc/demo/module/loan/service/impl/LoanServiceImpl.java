package com.hsbc.demo.module.loan.service.impl;

import com.hsbc.demo.common.BusinessException;
import com.hsbc.demo.common.MoneyUtil;
import com.hsbc.demo.common.ResultCode;
import com.hsbc.demo.module.account.entity.Account;
import com.hsbc.demo.module.account.mapper.AccountMapper;
import com.hsbc.demo.module.loan.dto.LoanApplyRequest;
import com.hsbc.demo.module.loan.entity.Loan;
import com.hsbc.demo.module.loan.entity.RepaymentSchedule;
import com.hsbc.demo.module.loan.mapper.LoanMapper;
import com.hsbc.demo.module.loan.mapper.RepaymentMapper;
import com.hsbc.demo.module.loan.service.LoanService;
import com.hsbc.demo.module.loan.vo.LoanVO;
import com.hsbc.demo.module.transaction.entity.TransactionRecord;
import com.hsbc.demo.module.transaction.service.TransactionService;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.security.SecureRandom;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** 贷款服务实现：审批放款为单事务，等额本息计划末期补齐尾差。 */
@Service
@RequiredArgsConstructor
public class LoanServiceImpl implements LoanService {

    private static final BigDecimal DEFAULT_ANNUAL_RATE = new BigDecimal("6.0000");
    private static final SecureRandom RANDOM = new SecureRandom();
    private static final DateTimeFormatter NO_TIME = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");

    private final LoanMapper loanMapper;
    private final RepaymentMapper repaymentMapper;
    private final AccountMapper accountMapper;
    private final TransactionService transactionService;

    @Override
    public LoanVO apply(Long userId, LoanApplyRequest request) {
        BigDecimal amount = MoneyUtil.requireValidAmount(request.getAmount());
        if (request.getTermMonths() == null || request.getTermMonths() < 1) {
            throw new BusinessException(ResultCode.PARAM_ERROR, "贷款期数必须大于 0");
        }
        Loan loan = new Loan();
        loan.setLoanNo(generateLoanNo("LOAN"));
        loan.setUserId(userId);
        loan.setAmount(amount);
        loan.setTermMonths(request.getTermMonths());
        loan.setPurpose(request.getPurpose());
        loan.setAnnualRate(DEFAULT_ANNUAL_RATE);
        loan.setStatus("PENDING");
        loan.setCreateTime(LocalDateTime.now());
        loanMapper.insert(loan);
        return toVO(loan);
    }

    @Override
    public List<LoanVO> myLoans(Long userId) {
        return loanMapper.selectByUserId(userId).stream()
                .map(this::toVO)
                .collect(Collectors.toList());
    }

    @Override
    public List<RepaymentSchedule> schedule(Long userId, String roleCode, Long loanId) {
        Loan loan = loanMapper.selectById(loanId);
        if (loan == null) {
            throw new BusinessException(ResultCode.LOAN_STATUS_ERROR, "贷款不存在");
        }
        boolean privileged = "MANAGER".equals(roleCode) || "ADMIN".equals(roleCode);
        if (!privileged && !loan.getUserId().equals(userId)) {
            throw new BusinessException(ResultCode.FORBIDDEN, "无权查看该贷款还款计划");
        }
        return repaymentMapper.selectByLoanId(loanId);
    }

    @Override
    public List<LoanVO> pending() {
        return loanMapper.selectPending().stream()
                .map(this::toVO)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void approve(Long loanId, String approveBy) {
        Loan loan = loanMapper.selectById(loanId);
        if (loan == null || !"PENDING".equals(loan.getStatus())) {
            throw new BusinessException(ResultCode.LOAN_STATUS_ERROR, "仅待审批贷款可以放款");
        }

        // 1. 生成贷款账户
        Account loanAccount = new Account();
        loanAccount.setAccountNo(generateLoanNo("LA"));
        loanAccount.setUserId(loan.getUserId());
        loanAccount.setAccountType("LOAN");
        loanAccount.setBalance(BigDecimal.ZERO.setScale(2));
        loanAccount.setCurrency("CNY");
        loanAccount.setStatus("ACTIVE");
        loanAccount.setCreateTime(LocalDateTime.now());
        accountMapper.insert(loanAccount);

        // 2. 客户借记账户放款（行锁校验）
        Account debit = accountMapper.selectByUserId(loan.getUserId()).stream()
                .filter(account -> "DEBIT".equals(account.getAccountType()) && "ACTIVE".equals(account.getStatus()))
                .findFirst().orElse(null);
        if (debit == null) {
            throw new BusinessException(ResultCode.ACCOUNT_NOT_FOUND, "客户无可用借记账户");
        }
        Account locked = accountMapper.selectForUpdate(debit.getId());
        if (locked == null || !"ACTIVE".equals(locked.getStatus())) {
            throw new BusinessException(ResultCode.ACCOUNT_NOT_FOUND, "借记账户状态异常");
        }
        if (accountMapper.updateBalance(debit.getId(), MoneyUtil.scale(loan.getAmount())) != 1) {
            throw new BusinessException(ResultCode.ACCOUNT_NOT_FOUND, "放款入账失败");
        }
        Account latest = accountMapper.selectById(debit.getId());

        // 3. 放款流水
        transactionService.record(buildRecord(generateTxNo(), debit.getId(), loanAccount.getAccountNo(),
                "LOAN_DISBURSE", loan.getAmount(), latest.getBalance(), "CREDIT", "贷款放款"));

        // 4. 等额本息还款计划
        List<RepaymentSchedule> schedules = buildSchedule(loan);
        schedules.forEach(schedule -> schedule.setLoanId(loan.getId()));
        repaymentMapper.insertBatch(schedules);

        // 5. 状态流转为 ACTIVE
        loanMapper.updateApproval(loan.getId(), "ACTIVE", loanAccount.getId(), approveBy);
    }

    @Override
    public void reject(Long loanId, String approveBy) {
        Loan loan = loanMapper.selectById(loanId);
        if (loan == null || !"PENDING".equals(loan.getStatus())) {
            throw new BusinessException(ResultCode.LOAN_STATUS_ERROR, "仅待审批贷款可以拒绝");
        }
        loanMapper.updateReject(loan.getId(), "REJECTED", approveBy);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void repay(Long userId, Long loanId, BigDecimal amount) {
        BigDecimal validAmount = MoneyUtil.requireValidAmount(amount);
        Loan loan = loanMapper.selectById(loanId);
        if (loan == null || !"ACTIVE".equals(loan.getStatus())) {
            throw new BusinessException(ResultCode.LOAN_STATUS_ERROR, "贷款当前状态不允许还款");
        }
        if (!loan.getUserId().equals(userId)) {
            throw new BusinessException(ResultCode.FORBIDDEN, "无权对该贷款还款");
        }
        Account debit = accountMapper.selectByUserId(userId).stream()
                .filter(account -> "DEBIT".equals(account.getAccountType()) && "ACTIVE".equals(account.getStatus()))
                .findFirst().orElse(null);
        if (debit == null) {
            throw new BusinessException(ResultCode.ACCOUNT_NOT_FOUND);
        }
        Account locked = accountMapper.selectForUpdate(debit.getId());
        if (locked == null || locked.getBalance().compareTo(validAmount) < 0) {
            throw new BusinessException(ResultCode.INSUFFICIENT_BALANCE);
        }
        if (accountMapper.updateBalance(debit.getId(), validAmount.negate()) != 1) {
            throw new BusinessException(ResultCode.ACCOUNT_NOT_FOUND, "扣款失败");
        }
        Account latest = accountMapper.selectById(debit.getId());
        transactionService.record(buildRecord(generateTxNo(), debit.getId(), loan.getLoanNo(),
                "LOAN_REPAY", validAmount, latest.getBalance(), "DEBIT", "贷款还款"));

        List<RepaymentSchedule> schedules = repaymentMapper.selectByLoanId(loanId);
        Optional<RepaymentSchedule> nextPending = schedules.stream()
                .filter(schedule -> "PENDING".equals(schedule.getStatus()))
                .findFirst();
        if (nextPending.isPresent() && validAmount.compareTo(nextPending.get().getTotalPayment()) >= 0) {
            repaymentMapper.markPaid(nextPending.get().getId());
            long remaining = schedules.stream()
                    .filter(schedule -> "PENDING".equals(schedule.getStatus())
                            && !schedule.getId().equals(nextPending.get().getId()))
                    .count();
            if (remaining == 0) {
                loanMapper.updateStatus(loanId, "REPAID");
            }
        }
    }

    @Override
    public List<RepaymentSchedule> buildSchedule(Loan loan) {
        Integer termValue = loan.getTermMonths();
        if (termValue == null || termValue < 1) {
            throw new BusinessException(ResultCode.PARAM_ERROR, "贷款期数必须大于 0");
        }
        int terms = termValue;
        BigDecimal principal = MoneyUtil.scale(loan.getAmount());
        BigDecimal annualRate = loan.getAnnualRate() == null ? DEFAULT_ANNUAL_RATE : loan.getAnnualRate();
        // 年利率为百分数：6.00 / 12 / 100 = 0.005
        BigDecimal monthlyRate = annualRate.divide(BigDecimal.valueOf(1200), 10, RoundingMode.HALF_UP);
        BigDecimal payment;
        if (monthlyRate.compareTo(BigDecimal.ZERO) == 0) {
            payment = principal.divide(BigDecimal.valueOf(terms), 2, RoundingMode.HALF_UP);
        } else {
            BigDecimal factor = BigDecimal.ONE.add(monthlyRate).pow(terms);
            payment = principal.multiply(monthlyRate).multiply(factor)
                    .divide(factor.subtract(BigDecimal.ONE), 2, RoundingMode.HALF_UP);
        }

        LocalDate startDate = LocalDate.now();
        BigDecimal remaining = principal;
        List<RepaymentSchedule> schedules = new ArrayList<>();
        for (int i = 1; i <= terms; i++) {
            BigDecimal interest = MoneyUtil.scale(remaining.multiply(monthlyRate));
            BigDecimal principalPart;
            if (i == terms) {
                // 最后一期补齐尾差，保证本金合计等于贷款本金
                principalPart = remaining;
            } else {
                principalPart = MoneyUtil.scale(payment.subtract(interest));
                if (principalPart.compareTo(BigDecimal.ZERO) < 0) {
                    principalPart = BigDecimal.ZERO.setScale(2);
                }
                if (principalPart.compareTo(remaining) > 0) {
                    principalPart = remaining;
                }
            }
            BigDecimal totalPayment = MoneyUtil.scale(principalPart.add(interest));
            remaining = MoneyUtil.scale(remaining.subtract(principalPart));

            RepaymentSchedule schedule = new RepaymentSchedule();
            schedule.setLoanId(loan.getId());
            schedule.setTermIndex(i);
            schedule.setPrincipal(principalPart);
            schedule.setInterest(interest);
            schedule.setTotalPayment(totalPayment);
            schedule.setRemainingPrincipal(remaining);
            schedule.setDueDate(startDate.plusMonths(i));
            schedule.setStatus("PENDING");
            schedules.add(schedule);
        }
        return schedules;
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

    private String generateLoanNo(String prefix) {
        return prefix + LocalDateTime.now().format(NO_TIME)
                + String.format("%06d", RANDOM.nextInt(1_000_000));
    }

    private String generateTxNo() {
        return generateLoanNo("TX");
    }

    private LoanVO toVO(Loan loan) {
        LoanVO vo = new LoanVO();
        vo.setId(loan.getId());
        vo.setLoanNo(loan.getLoanNo());
        vo.setUserId(loan.getUserId());
        vo.setLoanAccountId(loan.getLoanAccountId());
        vo.setAmount(MoneyUtil.scale(loan.getAmount()));
        vo.setTermMonths(loan.getTermMonths());
        vo.setPurpose(loan.getPurpose());
        vo.setAnnualRate(loan.getAnnualRate());
        vo.setStatus(loan.getStatus());
        vo.setApproveBy(loan.getApproveBy());
        vo.setApproveTime(loan.getApproveTime());
        vo.setCreateTime(loan.getCreateTime());
        return vo;
    }
}
