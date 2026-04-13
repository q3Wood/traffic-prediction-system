package com.acha.project.model.dto.project.info;

import com.acha.project.common.PageRequest;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;

@EqualsAndHashCode(callSuper = true)
@Data
public class ProjectFundQueryRequestDTO extends PageRequest {

    @Schema(description = "项目名称或负责人模糊搜索(可选)")
    private String searchText;

    @Schema(description = "目标用户ID(用于查询某用户关联的项目)(可选)")
    private Long userId;

}
