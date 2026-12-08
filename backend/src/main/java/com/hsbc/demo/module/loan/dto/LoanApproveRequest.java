package com.hsbc.demo.module.loan.dto;

import lombok.Data;

/** 贷款审批请求（remark 可选，approve/reject 由路径区分）。 */
@Data
public class LoanApproveRequest {

    private String remark;
    private Boolean approved;
}
