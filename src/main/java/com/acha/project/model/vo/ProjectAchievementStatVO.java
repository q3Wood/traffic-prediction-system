package com.acha.project.model.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serializable;

@Data
@Schema(description = "项目成果统计汇总VO（包含项目基本信息和成果统计数据）")
public class ProjectAchievementStatVO implements Serializable {

    private static final long serialVersionUID = 1L;

    @Schema(description = "项目ID")
    private Long projectId;

    @Schema(description = "项目名称")
    private String projectName;

    @Schema(description = "项目负责人ID")
    private Long leaderId;

    @Schema(description = "项目负责人名称")
    private String leaderName;

    @Schema(description = "成果总数")
    private Long achievementCount;

    @Schema(description = "待审核成果数")
    private Long pendingCount;

    @Schema(description = "已通过成果数")
    private Long approvedCount;

    @Schema(description = "已驳回成果数")
    private Long rejectedCount;
}
