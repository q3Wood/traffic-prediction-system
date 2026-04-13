package com.acha.project.model.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;

@Data
@Schema(description = "经费统计汇总数据")
public class FundSummaryVO implements Serializable {

    private static final long serialVersionUID = 1L;

    @Schema(description = "项目数量")
    private Long projectCount;

    @Schema(description = "项目总预算(元)")
    private BigDecimal totalBudget;

    @Schema(description = "待审核报销笔数")
    private Long pendingCount;

    @Schema(description = "待审核金额(元)")
    private BigDecimal pendingAmount;

    @Schema(description = "已审核通过总金额(元)")
    private BigDecimal approvedAmount;
}
