package com.acha.project.model.dto.project.fund;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 经费申请更新 DTO - 用于被驳回后的重新申请
 */
@Data
@Schema(description = "经费申请更新请求入参（驳回后重新申请）")
public class FundUpdateRequestDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    @Schema(description = "经费申请记录ID（必须是被驳回的申请）")
    @NotNull(message = "申请ID不能为空")
    private Long recordId;

    @Schema(description = "申请金额(元)")
    @NotNull(message = "申请金额不能为空")
    @DecimalMin(value = "0.01", message = "报销金额必须大于0")
    private BigDecimal amount;

    @Schema(description = "经费类型")
    @NotBlank(message = "经费类型不能为空")
    private String fundType;

    @Schema(description = "资金用途详细说明")
    @NotBlank(message = "资金用途不能为空")
    private String usageDesc;

    @Schema(description = "报销凭证/发票链接(多张图用逗号隔开)")
    private String receiptUrls;
}
