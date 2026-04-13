package com.acha.project.model.dto.project.achievement;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.io.Serializable;

/**
 * 成果更新请求 DTO - 用于被驳回后的重新提交
 */
@Data
@Schema(description = "成果更新请求入参（驳回后重新提交）")
public class AchievementUpdateRequestDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    @Schema(description = "成果ID（必须是被驳回的成果）")
    @NotNull(message = "成果ID不能为空")
    private Long achievementId;

    @Schema(description = "成果标题")
    @NotBlank(message = "成果标题不能为空")
    private String title;

    @Schema(description = "成果类型(如:论文 / 专利 / 软著等)")
    @NotBlank(message = "成果类型不能为空")
    private String achievementType;

    @Schema(description = "成果质量级别(如:优秀 / 良好 / 一般等，可选)")
    private String qualityGrade;

    @Schema(description = "附件文件名称(前期上传接口返回的名字)")
    @NotBlank(message = "附件不能为空")
    private String fileUrl;
}
