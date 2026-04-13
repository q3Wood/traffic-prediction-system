package com.acha.project.model.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import java.time.LocalDateTime;

/**
 * 成果详细信息 VO（包含项目、提交者、审核信息）
 */
@Data
public class AchievementDetailVO {

    @Schema(description = "成果ID")
    private Long id;

    @Schema(description = "项目ID")
    private Long projectId;

    @Schema(description = "项目名称")
    private String projectName;

    @Schema(description = "项目负责人ID")
    private Long leaderId;

    @Schema(description = "项目负责人姓名")
    private String leaderName;

    @Schema(description = "成果提交者ID")
    private Long submitterId;

    @Schema(description = "成果提交者姓名")
    private String submitterName;

    @Schema(description = "成果标题")
    private String title;

    @Schema(description = "成果类型（如：论文、专利、软件）")
    private String achievementType;

    @Schema(description = "成果质量等级（如：优秀、良好、一般、未评级）")
    private String qualityGrade;

    @Schema(description = "成果附件URL")
    private String fileUrl;

    @Schema(description = "验收状态：0-待验收，1-已通过，2-已驳回")
    private Integer status;

    @Schema(description = "提交时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime createTime;

    @Schema(description = "最新的审核备注")
    private String auditRemark;

    @Schema(description = "创建时间（用于排序和筛选）")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime updateTime;
}
