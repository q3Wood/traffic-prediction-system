package com.acha.project.model.dto.project.fund;

import com.acha.project.common.PageRequest;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;

@EqualsAndHashCode(callSuper = true)
@Data
public class FundGlobalQueryDTO extends PageRequest {

    @Schema(description = "项目名称(模糊查询，可选)")
    private String projectName;

    @Schema(description = "经费类型(精确匹配，可选)")
    private String fundType;

    @Schema(description = "状态:0-待审批，1-通过，2-驳回(可选)")
    private Integer status;

    @Schema(description = "开始日期(YYYY-MM-DD，可选)")
    private String startDate;

    @Schema(description = "结束日期(YYYY-MM-DD，可选)")
    private String endDate;
}