package com.acha.project.model.dto.project.fund;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 删除被驳回的经费申请请求DTO
 */
@Data
@Schema(description = "删除被驳回的经费申请请求入参")
public class FundDeleteRequestDTO {

    /**
     * 经费申请记录ID（必填，必须为被驳回申请）
     */
    @Schema(description = "经费申请记录ID（必须是被驳回的申请）")
    @NotNull(message = "申请ID不能为空")
    private Long recordId;
}
