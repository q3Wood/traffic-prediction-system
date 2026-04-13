package com.acha.project.model.dto.project.achievement;

import com.acha.project.common.PageRequest;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;

@EqualsAndHashCode(callSuper = true)
@Data
public class AchievementFlowQueryDTO extends PageRequest {

    @Schema(description = "项目名称(模糊查询，可选)")
    private String projectName;

    @Schema(description = "成果标题(模糊查询，可选)")
    private String title;

    @Schema(description = "成果类型(精确匹配，可选)")
    private String achievementType;

    @Schema(description = "验收状态:0-待验收，1-已通过，2-已驳回(可选)")
    private Integer status;

    @Schema(description = "开始日期(YYYY-MM-DD，可选)")
    private String startDate;

    @Schema(description = "结束日期(YYYY-MM-DD，可选)")
    private String endDate;

    // 内部字段，用于MyBatis参数传递
    private long offset;
    private long limit;
}

