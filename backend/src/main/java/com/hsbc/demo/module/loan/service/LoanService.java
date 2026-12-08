package com.hsbc.demo.module.loan.service;

import com.hsbc.demo.module.loan.dto.LoanApplyRequest;
import com.hsbc.demo.module.loan.entity.Loan;
import com.hsbc.demo.module.loan.entity.RepaymentSchedule;
import com.hsbc.demo.module.loan.vo.LoanVO;
import java.math.BigDecimal;
import java.util.List;

/** 贷款申请、审批放款、还款计划与还款服务。 */
public interface LoanService {

    LoanVO apply(Long userId, LoanApplyRequest request);

    List<LoanVO> myLoans(Long userId);

    /** 还款计划：贷款本人或经理/管理员可查看。 */
    List<RepaymentSchedule> schedule(Long userId, String roleCode, Long loanId);

    List<LoanVO> pending();

    /** 审批通过：生成贷款账户 + 放款 + 还款计划，单事务。 */
    void approve(Long loanId, String approveBy);

    void reject(Long loanId, String approveBy);

    /** 主动还款（P1）。 */
    void repay(Long userId, Long loanId, BigDecimal amount);

    /** 等额本息计划表计算（年利率为百分数，如 6.00 表示 6%）。 */
    List<RepaymentSchedule> buildSchedule(Loan loan);
}
