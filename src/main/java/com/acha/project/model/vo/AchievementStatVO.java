package com.acha.project.model.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serializable;

@Data
@Schema(description = "按成果类型统计的数量（name: 类型, value: 成果数量）")
public class AchievementStatVO implements Serializable {

    private static final long serialVersionUID = 1L;

    @Schema(description = "成果类型名称")
    private String name;

    @Schema(description = "成果数量")
    private Long value;
}
