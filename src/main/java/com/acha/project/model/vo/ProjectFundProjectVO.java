package com.acha.project.model.vo;

import lombok.Data;

import java.math.BigDecimal;

/**
 * 项目级别的经费聚合视图
 */
@Data
public class ProjectFundProjectVO {
    private Long projectId;
    private String projectName;
    private Long leaderId;
    private String leaderName;
    private BigDecimal totalBudget;
    private Long pendingCount;
    private BigDecimal pendingAmount;
    private BigDecimal approvedAmount;
    private BigDecimal availableAmount;
}
