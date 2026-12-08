package com.hsbc.demo.module.loan.mapper;

import com.hsbc.demo.module.loan.entity.RepaymentSchedule;
import java.util.List;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

/** 还款计划数据访问。 */
@Mapper
public interface RepaymentMapper {

    @Select("SELECT * FROM repayment_schedule WHERE loan_id = #{loanId} ORDER BY term_index")
    List<RepaymentSchedule> selectByLoanId(@Param("loanId") Long loanId);

    /** 批量插入等额本息分期计划。 */
    @Insert("<script>"
            + "INSERT INTO repayment_schedule(loan_id, term_index, principal, interest, total_payment, "
            + "remaining_principal, due_date, status) VALUES "
            + "<foreach collection='list' item='item' separator=',' >"
            + "(#{item.loanId}, #{item.termIndex}, #{item.principal}, #{item.interest}, "
            + "#{item.totalPayment}, #{item.remainingPrincipal}, #{item.dueDate}, #{item.status})"
            + "</foreach>"
            + "</script>")
    int insertBatch(@Param("list") List<RepaymentSchedule> list);

    @Insert("INSERT INTO repayment_schedule(loan_id, term_index, principal, interest, total_payment, "
            + "remaining_principal, due_date, status) VALUES(#{loanId}, #{termIndex}, #{principal}, #{interest}, "
            + "#{totalPayment}, #{remainingPrincipal}, #{dueDate}, #{status})")
    int insert(RepaymentSchedule schedule);

    @org.apache.ibatis.annotations.Update("UPDATE repayment_schedule SET status = 'PAID' WHERE id = #{id}")
    int markPaid(@Param("id") Long id);
}
