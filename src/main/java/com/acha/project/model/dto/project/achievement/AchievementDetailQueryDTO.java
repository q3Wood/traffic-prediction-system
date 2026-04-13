package com.acha.project.model.dto.project.achievement;

import com.acha.project.common.PageRequest;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;

@EqualsAndHashCode(callSuper = true)
@Data
public class AchievementDetailQueryDTO extends PageRequest {

    @Schema(description = "成果标题(模糊查询，可选)")
    private String title;

    @Schema(description = "成果类型(精确匹配，可选)")
    private String achievementType;

    @Schema(description = "项目名称(模糊查询，可选)")
    private String projectName;

    @Schema(description = "开始日期(YYYY-MM-DD，可选)")
    private String startDate;

    @Schema(description = "结束日期(YYYY-MM-DD，可选)")
    private String endDate;

    @Schema(description = "是否包括自己的成果提交(仅/projects/approved使用，可选，默认true)")
    private Boolean includeSelf = true;

    // 内部字段，用于MyBatis参数传递
    private long offset;
    private long limit;
}
