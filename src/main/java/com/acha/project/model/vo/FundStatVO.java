package com.acha.project.model.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;

@Data
@Schema(description = "按经费类型统计的金额（name: 类型, value: 金额）")
public class FundStatVO implements Serializable {

    private static final long serialVersionUID = 1L;

    @Schema(description = "类型名称")
    private String name;

    @Schema(description = "金额（元）")
    private BigDecimal value;
}
