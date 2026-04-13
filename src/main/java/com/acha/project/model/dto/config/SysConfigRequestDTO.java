package com.acha.project.model.dto.config;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.io.Serializable;

@Data
@Schema(description = "系统配置字典项请求")
public class SysConfigRequestDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    @Schema(description = "主键，更新时传入")
    private Long id;

    @Schema(description = "配置键（如 fund_type）")
    @NotBlank(message = "configKey 不能为空")
    private String configKey;

    @Schema(description = "显示文本")
    @NotBlank(message = "configLabel 不能为空")
    private String configLabel;

    @Schema(description = "配置值")
    @NotBlank(message = "configValue 不能为空")
    private String configValue;

    @Schema(description = "排序号")
    private Integer sortOrder;

    @Schema(description = "状态：1 可用，0 不可用")
    private Integer status = 1;

}
