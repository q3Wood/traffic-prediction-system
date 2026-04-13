package com.acha.project.model.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serializable;

@Data
@Schema(description = "系统配置字典项返回视图")
public class SysConfigVO implements Serializable {

    private static final long serialVersionUID = 1L;

    @Schema(description = "配置ID")
    private Long id;

    @Schema(description = "配置键（分组标识，如 fund_type）")
    private String configKey;

    @Schema(description = "显示文本")
    private String configLabel;

    @Schema(description = "配置值")
    private String configValue;

    @Schema(description = "状态：0-禁用，1-启用")
    private Integer status;

    @Schema(description = "排序号")
    private Integer sortOrder;
}
