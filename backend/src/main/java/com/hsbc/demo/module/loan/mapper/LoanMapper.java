package com.hsbc.demo.module.loan.mapper;

import com.hsbc.demo.module.loan.entity.Loan;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/** 贷款数据访问；SQL 统一定义在 resources/mapper/LoanMapper.xml。 */
@Mapper
public interface LoanMapper {

    Loan selectById(@Param("id") Long id);

    List<Loan> selectByUserId(@Param("userId") Long userId);

    List<Loan> selectPending();

    int insert(Loan loan);

    int updateStatus(@Param("id") Long id, @Param("status") String status);

    /** 审批通过：更新状态、贷款账户、审批人与审批时间。 */
    int updateApproval(@Param("id") Long id, @Param("status") String status,
                       @Param("loanAccountId") Long loanAccountId, @Param("approveBy") String approveBy);

    int updateReject(@Param("id") Long id, @Param("status") String status, @Param("approveBy") String approveBy);
}
