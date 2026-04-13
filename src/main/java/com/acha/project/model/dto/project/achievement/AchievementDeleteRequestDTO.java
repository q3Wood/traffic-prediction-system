package com.acha.project.model.dto.project.achievement;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 删除被驳回的科研成果请求DTO
 */
@Data
@Schema(description = "删除被驳回的科研成果请求入参")
public class AchievementDeleteRequestDTO {

    /**
     * 成果ID（必填，必须为被驳回成果）
     */
    @Schema(description = "成果ID（必须是被驳回的成果）")
    @NotNull(message = "成果ID不能为空")
    private Long achievementId;
}
