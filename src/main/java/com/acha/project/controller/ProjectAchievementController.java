package com.acha.project.controller;

import com.acha.project.common.BaseResponse;
import com.acha.project.model.dto.project.achievement.AchievementAddRequestDTO;
import com.acha.project.model.dto.project.achievement.AchievementAuditRequestDTO;
import com.acha.project.model.dto.project.achievement.AchievementUpdateRequestDTO;
import com.acha.project.model.dto.project.achievement.AchievementDeleteRequestDTO;
import com.acha.project.model.dto.project.achievement.AchievementFlowQueryDTO;
import com.acha.project.model.dto.project.achievement.AchievementDetailQueryDTO;
import com.acha.project.model.vo.ProjectAchievementVO;
import com.acha.project.model.vo.AchievementStatVO;
import com.acha.project.model.vo.ProjectAchievementStatVO;
import com.acha.project.model.vo.AchievementDetailVO;
import com.acha.project.service.ProjectAchievementService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.extern.slf4j.Slf4j;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.acha.project.common.PageRequest;
import com.acha.project.model.dto.project.info.ProjectFundQueryRequestDTO;
import com.acha.project.common.UserContext;
import com.acha.project.exception.BusinessException;
import com.acha.project.common.ErrorCode;

import java.util.List;

/**
 * 项目成果管理接口
 */
@RestController
@RequestMapping("/project/achievement")
@Slf4j
@Tag(name = "项目管理-科研成果", description = "成果归档、验收、查询接口")
public class ProjectAchievementController {

    private final ProjectAchievementService projectAchievementService;

    public ProjectAchievementController(ProjectAchievementService projectAchievementService) {
        this.projectAchievementService = projectAchievementService;
    }

    /**
     * 提交科研成果
     * @param requestDTO 包含项目ID、标题、成果类型、附件等信息
     * @return 返回创建的成果记录ID
     */
    @PostMapping("/submit")
    @Operation(summary = "提交科研成果(包含表单信息与附件名称)")
    public BaseResponse<Long> submitAchievement(@Validated @RequestBody AchievementAddRequestDTO requestDTO) {
        Long achievementId = projectAchievementService.submitAchievement(requestDTO);
        return BaseResponse.success(achievementId);
    }

    /**
     * 审核验收科研成果
     * @param requestDTO 包含成果ID、审核状态(1=通过/2=驳回)、备注等信息
     * @return 返回审核是否成功
     */
    @PostMapping("/audit")
    @Operation(summary = "指导老师/管理员：审核验收科研成果")
    public BaseResponse<Boolean> auditAchievement(@Validated @RequestBody AchievementAuditRequestDTO requestDTO) {
        boolean result = projectAchievementService.auditAchievement(requestDTO);
        return BaseResponse.success(result);
    }

    /**
     * 提交人更新被驳回的成果
     * @param requestDTO 包含成果ID、新标题、新类型、新附件等信息（仅驳回状态可更新）
     * @return 返回更新是否成功
     */
    @PostMapping("/update")
    @Operation(summary = "提交人更新被驳回的成果（重新提交）")
    public BaseResponse<Boolean> updateAchievement(@Validated @RequestBody AchievementUpdateRequestDTO requestDTO) {
        boolean result = projectAchievementService.updateAchievement(requestDTO);
        return BaseResponse.success(result);
    }

    /**
     * 提交人删除被驳回的成果
     * @param requestDTO 包含成果ID（仅驳回状态可删除）
     * @return 返回删除是否成功
     */
    @PostMapping("/delete")
    @Operation(summary = "提交人删除被驳回的成果")
    public BaseResponse<Boolean> deleteAchievement(@Validated @RequestBody AchievementDeleteRequestDTO requestDTO) {
        boolean result = projectAchievementService.deleteAchievement(requestDTO);
        return BaseResponse.success(result);
    }

    /**
     * 分页查询项目所有科研成果
     * @param projectId 项目ID
     * @param pageRequest 包含分页参数和查询条件
     * @return 返回分页的成果列表（含提交人信息）
     */
    @PostMapping("/list/page/{projectId}")
    @Operation(summary = "分页查询项目下的科研成果(带提交人姓名)")
    public BaseResponse<Page<ProjectAchievementVO>> listAchievementsByPage(
            @PathVariable("projectId") Long projectId,
            @RequestBody PageRequest pageRequest) {
        if (pageRequest == null) {
            pageRequest = new com.acha.project.common.PageRequest();
        }
        Page<ProjectAchievementVO> result = 
            projectAchievementService.listAchievementsByPage(projectId, pageRequest);
        return BaseResponse.success(result);
    }

    // ========== 成果统计接口 ==========

    private void checkAdminRole() {
        com.acha.project.model.dto.user.LoginUserDTO currentUser = UserContext.get();
        if (currentUser == null || currentUser.getRole() == null || currentUser.getRole() == 0) {
            throw new BusinessException(ErrorCode.NO_AUTH_ERROR, "仅管理员可查看统计数据");
        }
    }

    /**
     * 成果类型统计
     * @param scope 查询范围：all(全部)/user_all(用户所有)/user_leader(用户主导)/user_member(用户成员)
     * @param userId 用户ID（不传则为当前用户）
     * @return 返回成果类型统计列表
     */
    @GetMapping("/stats")
    @Operation(summary = "成果类型统计(通用接口，支持多个scope)")
    public BaseResponse<List<AchievementStatVO>> achievementStats(
            @RequestParam(value = "scope", defaultValue = "all") String scope,
            @RequestParam(value = "userId", required = false) Long userId) {
        
        // 权限校验
        if ("all".equals(scope)) {
            checkAdminRole();
            return BaseResponse.success(projectAchievementService.sumAchievementsByTypeAll());
        }
        
        // user_all, user_leader, user_member scope 需要登录
        if (userId == null) {
            com.acha.project.model.dto.user.LoginUserDTO cur = UserContext.get();
            if (cur == null) throw new BusinessException(ErrorCode.NO_AUTH_ERROR, "请先登录");
            userId = cur.getId();
        }
        
        switch (scope) {
            case "user_all":
                return BaseResponse.success(projectAchievementService.sumAchievementsByTypeByUserAll(userId));
            case "user_leader":
                return BaseResponse.success(projectAchievementService.sumAchievementsByTypeByLeader(userId));
            case "user_member":
                return BaseResponse.success(projectAchievementService.sumAchievementsByTypeByMember(userId));
            default:
                throw new BusinessException(ErrorCode.PARAMS_ERROR, "无效的scope参数，支持: all, user_all, user_leader, user_member");
        }
    }

    /**
     * 项目成果统计分页查询
     * @param scope 查询范围：all(全部)/user_all(用户所有)/user_leader(用户主导)/user_member(用户成员)
     * @param userId 用户ID（不传则为当前用户）
     * @param pageRequest 包含分页参数
     * @return 返回项目成果统计分页列表
     */
    @PostMapping("/projects")
    @Operation(summary = "项目成果统计(通用接口，支持多个scope)")
    public BaseResponse<Page<ProjectAchievementStatVO>> achievementProjects(
            @RequestParam(value = "scope", defaultValue = "user_all") String scope,
            @RequestParam(value = "userId", required = false) Long userId,
            @RequestBody PageRequest pageRequest) {
        
        if (pageRequest == null) {
            pageRequest = new PageRequest();
        }
        
        // all scope 需要管理员权限
        if ("all".equals(scope)) {
            checkAdminRole();
            Page<ProjectAchievementStatVO> page = projectAchievementService.pageProjectsWithAchievementStatsAll(
                pageRequest.getMyBatisPage()
            );
            return BaseResponse.success(page);
        }
        
        // user_all, user_leader, user_member scope 需要登录
        if (userId == null) {
            com.acha.project.model.dto.user.LoginUserDTO cur = UserContext.get();
            if (cur == null) throw new BusinessException(ErrorCode.NO_AUTH_ERROR, "请先登录");
            userId = cur.getId();
        }
        
        Page<ProjectAchievementStatVO> page;
        switch (scope) {
            case "user_all":
                page = projectAchievementService.pageProjectsWithAchievementStatsByUserAll(
                    pageRequest.getMyBatisPage(), userId
                );
                break;
            case "user_leader":
                page = projectAchievementService.pageProjectsWithAchievementStatsByLeader(
                    pageRequest.getMyBatisPage(), userId
                );
                break;
            case "user_member":
                page = projectAchievementService.pageProjectsWithAchievementStatsByMember(
                    pageRequest.getMyBatisPage(), userId
                );
                break;
            default:
                throw new BusinessException(ErrorCode.PARAMS_ERROR, "无效的scope参数，支持: all, user_all, user_leader, user_member");
        }
        return BaseResponse.success(page);
    }

    // ========== 成果流水查询相关接口 ==========

    /**
     * 全局成果流水分页查询（管理员权限）
     * @param requestDTO 包含分页、时间范围、状态等筛选条件
     * @return 返回成果流水分页列表
     */
    @PostMapping("/flow/all")
    @Operation(summary = "管理员：全局成果流水分页查询（条件筛选）")
    public BaseResponse<Page<ProjectAchievementVO>> achievementFlowAll(@RequestBody AchievementFlowQueryDTO requestDTO) {
        if (requestDTO == null) {
            requestDTO = new AchievementFlowQueryDTO();
        }
        Long userId = UserContext.get().getId();
        if (userId == null) throw new BusinessException(ErrorCode.NO_AUTH_ERROR, "请先登录");
        
        // 检查管理员权限
        Integer userRole = UserContext.get().getRole();
        if (userRole == null || userRole < 1) {
            throw new BusinessException(ErrorCode.NO_AUTH_ERROR, "仅管理员可以查看全局流水");
        }
        
        Page<ProjectAchievementVO> page = projectAchievementService.pageAchievementFlowAll(
            requestDTO.getMyBatisPage(), requestDTO
        );
        return BaseResponse.success(page);
    }

    /**
     * 用户成果流水分页查询
     * @param requestDTO 包含分页、时间范围、状态等筛选条件
     * @return 返回用户参与项目的成果流水分页列表
     */
    @PostMapping("/flow/user")
    @Operation(summary = "用户：成果流水分页查询（自己负责/参与的项目 + 自己的成果提交）")
    public BaseResponse<Page<ProjectAchievementVO>> achievementFlowUser(@RequestBody AchievementFlowQueryDTO requestDTO) {
        if (requestDTO == null) {
            requestDTO = new AchievementFlowQueryDTO();
        }
        Long userId = UserContext.get().getId();
        if (userId == null) throw new BusinessException(ErrorCode.NO_AUTH_ERROR, "请先登录");
        
        Page<ProjectAchievementVO> page = projectAchievementService.pageAchievementFlowByUser(
            requestDTO.getMyBatisPage(), userId, requestDTO
        );
        return BaseResponse.success(page);
    }

    // ========== 用户成果查询相关接口 ==========

    /**
     * 查询用户提交的所有成果
     * @param requestDTO 包含分页参数和成果类型、状态等筛选条件
     * @return 返回用户提交的成果分页列表（所有状态）
     */
    @PostMapping("/my/approved")
    @Operation(summary = "我的成果：查询我提交的所有成果（所有状态，分页+过滤）")
    public BaseResponse<Page<AchievementDetailVO>> myAllAchievements(@RequestBody AchievementDetailQueryDTO requestDTO) {
        if (requestDTO == null) {
            requestDTO = new AchievementDetailQueryDTO();
        }
        Long userId = UserContext.get().getId();
        if (userId == null) throw new BusinessException(ErrorCode.NO_AUTH_ERROR, "请先登录");
        
        Page<AchievementDetailVO> page = projectAchievementService.pageMyAllAchievements(
            requestDTO.getMyBatisPage(), userId, requestDTO
        );
        return BaseResponse.success(page);
    }

    /**
     * 查询用户参与项目中的所有成果
     * @param requestDTO 包含分页参数和成果类型、状态等筛选条件，可选包含自己的成果
     * @return 返回项目成果分页列表
     */
    @PostMapping("/projects/approved")
    @Operation(summary = "项目成果：查询我参与或主导的项目中的成果（分页+过滤，可选包含自己）")
    public BaseResponse<Page<AchievementDetailVO>> projectApprovedAchievements(@RequestBody AchievementDetailQueryDTO requestDTO) {
        if (requestDTO == null) {
            requestDTO = new AchievementDetailQueryDTO();
        }
        Long userId = UserContext.get().getId();
        if (userId == null) throw new BusinessException(ErrorCode.NO_AUTH_ERROR, "请先登录");
        
        Page<AchievementDetailVO> page = projectAchievementService.pageProjectAchievementsByUser(
            requestDTO.getMyBatisPage(), userId, requestDTO
        );
        return BaseResponse.success(page);
    }
}
