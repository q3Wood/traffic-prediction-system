package com.acha.project.model.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;

@Data
@Schema(description = "项目预算统计信息")
public class ProjectFundBudgetVO implements Serializable {

    private static final long serialVersionUID = 1L;

    @Schema(description = "项目ID")
    private Long projectId;

    @Schema(description = "项目名称")
    private String projectName;

    @Schema(description = "总预算（元）")
    private BigDecimal totalBudget;

    @Schema(description = "已报销金额（已通过的报销）（元）")
    private BigDecimal approvedAmount;

    @Schema(description = "审批中的金额（待审批的报销）（元）")
    private BigDecimal pendingAmount;

    @Schema(description = "被驳回的金额（已驳回的报销）（元）")
    private BigDecimal rejectedAmount;

    @Schema(description = "剩余可用预算（总预算 - 已报销总金额）（元）")
    private BigDecimal availableBudget;
}
