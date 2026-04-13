package com.acha.project.controller;

import com.acha.project.common.BaseResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import com.acha.project.common.UserContext;
import com.acha.project.model.dto.user.LoginUserDTO;
import com.acha.project.exception.BusinessException;
import com.acha.project.common.ErrorCode;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;
import com.acha.project.model.dto.project.fund.FundApplyRequestDTO;
import com.acha.project.model.dto.project.fund.FundAuditRequestDTO;
import com.acha.project.model.dto.project.fund.FundUpdateRequestDTO;
import com.acha.project.model.dto.project.fund.FundDeleteRequestDTO;
import com.acha.project.model.dto.project.info.ProjectFundQueryRequestDTO;
import com.acha.project.model.dto.project.fund.FundQueryRequestDTO;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.acha.project.model.vo.project.fund.FundVO;
import com.acha.project.model.vo.ProjectFundProjectVO;
import com.acha.project.model.vo.FundStatVO;
import com.acha.project.model.vo.ProjectFundBudgetVO;
import java.util.List;
import com.acha.project.service.ProjectFundRecordService;
import org.springframework.validation.annotation.Validated;
import com.acha.project.model.dto.project.fund.FundGlobalQueryDTO;

/**
 * 项目经费管理接口
 */
@RestController
@RequestMapping("/project/fund")
@Slf4j
@Tag(name = "项目管理-经费报销", description = "经费申请、审批、记录查询接口")
public class ProjectFundController {

    private final ProjectFundRecordService projectFundRecordService;

    public ProjectFundController(ProjectFundRecordService projectFundRecordService) {
        this.projectFundRecordService = projectFundRecordService;
    }

    /**
     * 项目成员提交报销申请
     * @param requestDTO 包含项目ID、金额、类型、用途、凭证等信息
     * @return 返回创建的报销记录ID
     */
    @PostMapping("/apply")
    @Operation(summary = "项目成员提交报销申请")
    public BaseResponse<Long> applyFund(@Validated @RequestBody FundApplyRequestDTO requestDTO) {
        Long recordId = projectFundRecordService.applyFund(requestDTO);
        return BaseResponse.success(recordId);
    }

    /**
     * 负责人/管理员审批报销
     * @param requestDTO 包含报销ID、审批状态(1=通过/2=驳回)、备注等信息
     * @return 返回审批是否成功
     */
    @PostMapping("/audit")
    @Operation(summary = "负责人审批报销 (通过后触发自动扣款)")
    public BaseResponse<Boolean> auditFund(@Validated @RequestBody FundAuditRequestDTO requestDTO) {
        boolean result = projectFundRecordService.auditFund(requestDTO);
        return BaseResponse.success(result);
    }

    /**
     * 申请人更新被驳回的报销申请
     * @param requestDTO 包含报销ID、新金额、类型、用途、凭证等信息（仅驳回状态可更新）
     * @return 返回更新是否成功
     */
    @PostMapping("/update")
    @Operation(summary = "申请人更新被驳回的报销申请（重新申请）")
    public BaseResponse<Boolean> updateFund(@Validated @RequestBody FundUpdateRequestDTO requestDTO) {
        boolean result = projectFundRecordService.updateFund(requestDTO);
        return BaseResponse.success(result);
    }

    /**
     * 申请人删除被驳回的报销申请
     * @param requestDTO 包含报销ID（仅驳回状态可删除）
     * @return 返回删除是否成功
     */
    @PostMapping("/delete")
    @Operation(summary = "申请人删除被驳回的报销申请")
    public BaseResponse<Boolean> deleteFund(@Validated @RequestBody FundDeleteRequestDTO requestDTO) {
        boolean result = projectFundRecordService.deleteFund(requestDTO);
        return BaseResponse.success(result);
    }

    /**
     * 分页查询项目所有经费申请
     * @param projectId 项目ID
     * @param requestDTO 包含分页参数和查询条件
     * @return 返回分页的报销记录列表
     */
    @PostMapping("/list/page/{projectId}")
    @Operation(summary = "分页查询项目所有经费申请")
    public BaseResponse<Page<FundVO>> pageFundRecords(
            @PathVariable("projectId") Long projectId,
            @RequestBody FundQueryRequestDTO requestDTO) {
                Page<FundVO> page = 
                projectFundRecordService.pageFunds(projectId, requestDTO);
        return BaseResponse.success(page);
    }

    private void checkAdminRole() {
        LoginUserDTO currentUser = UserContext.get();
        if (currentUser == null || currentUser.getRole() == null || currentUser.getRole() == 0) {
            throw new BusinessException(ErrorCode.NO_AUTH_ERROR, "仅管理员可查看统计数据");
        }
    }

    /**
     * 按经费类型统计系统内所有已通过的金额（管理员权限）
     * @return 返回经费类型统计列表
     */
    @GetMapping("/stats/all")
    @Operation(summary = "管理员：按经费类型统计系统内所有已通过的金额")
    public BaseResponse<List<FundStatVO>> statsAll() {
        checkAdminRole();
        return BaseResponse.success(projectFundRecordService.sumApprovedGroupAll());
    }

    /**
     * 统计某人负责或参与的所有项目中已通过的经费
     * @param userId 用户ID（不传则为当前用户）
     * @return 返回经费类型统计列表
     */
    @GetMapping("/stats/user/all")
    @Operation(summary = "某人：其负责或参与的所有项目中已通过的经费（按类型汇总）")
    public BaseResponse<List<FundStatVO>> statsUserAll(@RequestParam(value = "userId", required = false) Long userId) {
        if (userId == null) {
            LoginUserDTO cur = UserContext.get();
            if (cur == null) throw new BusinessException(ErrorCode.NO_AUTH_ERROR, "请先登录");
            userId = cur.getId();
        }
        return BaseResponse.success(projectFundRecordService.sumApprovedGroupByUserAll(userId));
    }

    /**
     * 统计某人作为负责人项目中已通过的经费
     * @param userId 用户ID（不传则为当前用户）
     * @return 返回经费类型统计列表
     */
    @GetMapping("/stats/user/leader")
    @Operation(summary = "某人：其负责的所有项目中已通过的经费（按类型汇总）")
    public BaseResponse<java.util.List<com.acha.project.model.vo.FundStatVO>> statsUserLeader(@RequestParam(value = "userId", required = false) Long userId) {
        if (userId == null) {
            LoginUserDTO cur = UserContext.get();
            if (cur == null) throw new BusinessException(ErrorCode.NO_AUTH_ERROR, "请先登录");
            userId = cur.getId();
        }
        return BaseResponse.success(projectFundRecordService.sumApprovedGroupByLeader(userId));
    }

    /**
     * 统计某人作为成员（非负责人）项目中已通过的经费
     * @param userId 用户ID（不传则为当前用户）
     * @return 返回经费类型统计列表
     */
    @GetMapping("/stats/user/member")
    @Operation(summary = "某人：作为成员但非负责人的项目中已通过的经费（按类型汇总）")
    public BaseResponse<java.util.List<com.acha.project.model.vo.FundStatVO>> statsUserMember(@RequestParam(value = "userId", required = false) Long userId) {
        if (userId == null) {
            LoginUserDTO cur = UserContext.get();
            if (cur == null) throw new BusinessException(ErrorCode.NO_AUTH_ERROR, "请先登录");
            userId = cur.getId();
        }
        return BaseResponse.success(projectFundRecordService.sumApprovedGroupByMember(userId));
    }

    /**
     * 分页列出所有项目及其经费聚合（管理员权限）
     * @param requestDTO 包含分页参数和搜索条件
     * @return 返回项目经费汇总分页列表
     */
    @PostMapping("/projects/all")
    @Operation(summary = "管理员：分页列出所有项目及其经费聚合")
    public BaseResponse<Page<ProjectFundProjectVO>> pageProjectsAll(@RequestBody ProjectFundQueryRequestDTO requestDTO) {
        checkAdminRole();
        Page<ProjectFundProjectVO> page = projectFundRecordService.pageProjectsAll(requestDTO.getMyBatisPage(), requestDTO.getSearchText());
        return BaseResponse.success(page);
    }

    /**
     * 分页列出某人负责或参与的项目及其经费聚合
     * @param requestDTO 包含分页参数、搜索条件、用户ID
     * @return 返回项目经费汇总分页列表
     */
    @PostMapping("/projects/user/all")
    @Operation(summary = "某人：分页列出其负责或参与的项目及其经费聚合")
    public BaseResponse<Page<ProjectFundProjectVO>> pageProjectsUserAll(@RequestBody ProjectFundQueryRequestDTO requestDTO) {
        Long userId = requestDTO.getUserId();
        if (userId == null) {
            com.acha.project.model.dto.user.LoginUserDTO cur = UserContext.get();
            if (cur == null) throw new BusinessException(ErrorCode.NO_AUTH_ERROR, "请先登录");
            userId = cur.getId();
        }
        Page<ProjectFundProjectVO> page = projectFundRecordService.pageProjectsByUserAll(requestDTO.getMyBatisPage(), userId, requestDTO.getSearchText());
        return BaseResponse.success(page);
    }

    /**
     * 分页列出某人作为负责人的项目及其经费聚合
     * @param requestDTO 包含分页参数、搜索条件、用户ID
     * @return 返回项目经费汇总分页列表
     */
    @PostMapping("/projects/user/leader")
    @Operation(summary = "某人：分页列出其作为负责人项目及其经费聚合")
    public BaseResponse<Page<ProjectFundProjectVO>> pageProjectsUserLeader(@RequestBody ProjectFundQueryRequestDTO requestDTO) {
        Long userId = requestDTO.getUserId();
        if (userId == null) {
            com.acha.project.model.dto.user.LoginUserDTO cur = UserContext.get();
            if (cur == null) throw new BusinessException(ErrorCode.NO_AUTH_ERROR, "请先登录");
            userId = cur.getId();
        }
        Page<ProjectFundProjectVO> page = projectFundRecordService.pageProjectsByLeader(requestDTO.getMyBatisPage(), userId, requestDTO.getSearchText());
        return BaseResponse.success(page);
    }

    /**
     * 分页列出某人作为成员（非负责人）的项目及其经费聚合
     * @param requestDTO 包含分页参数、搜索条件、用户ID
     * @return 返回项目经费汇总分页列表
     */
    @PostMapping("/projects/user/member")
    @Operation(summary = "某人：分页列出其作为成员(非负责人)的项目及其经费聚合")
    public BaseResponse<Page<ProjectFundProjectVO>> pageProjectsUserMember(@RequestBody ProjectFundQueryRequestDTO requestDTO) {
        Long userId = requestDTO.getUserId();
        if (userId == null) {
            com.acha.project.model.dto.user.LoginUserDTO cur = UserContext.get();
            if (cur == null) throw new BusinessException(ErrorCode.NO_AUTH_ERROR, "请先登录");
            userId = cur.getId();
        }
        Page<ProjectFundProjectVO> page = projectFundRecordService.pageProjectsByMember(requestDTO.getMyBatisPage(), userId, requestDTO.getSearchText());
        return BaseResponse.success(page);
    }

    /**
     * 全局经费流水分页查询（管理员权限）
     * @param requestDTO 包含分页、时间范围、状态等筛选条件
     * @return 返回经费流水分页列表
     */
    @PostMapping("/flow/all")
    @Operation(summary = "管理员：全局经费流水分页查询（条件筛选）")
    public BaseResponse<Page<FundVO>> fundFlowAll(@RequestBody FundGlobalQueryDTO requestDTO) {
        checkAdminRole();
        Page<FundVO> page = projectFundRecordService.pageFundFlowAll(requestDTO.getMyBatisPage(), requestDTO);
        return BaseResponse.success(page);
    }

    /**
     * 用户经费流水分页查询（自己参与项目+自己申请）
     * @param requestDTO 包含分页、时间范围、状态等筛选条件
     * @return 返回经费流水分页列表
     */
    @PostMapping("/flow/user")
    @Operation(summary = "用户：经费流水分页查询（自己负责/参与的项目 + 自己的申请）")
    public BaseResponse<Page<FundVO>> fundFlowUser(@RequestBody FundGlobalQueryDTO requestDTO) {
        Long userId = UserContext.get().getId();
        if (userId == null) throw new BusinessException(ErrorCode.NO_AUTH_ERROR, "请先登录");
        Page<FundVO> page = projectFundRecordService.pageFundFlowByUser(requestDTO.getMyBatisPage(), userId, requestDTO);
        return BaseResponse.success(page);
    }

    /**
     * 获取项目的预算统计信息
     * @param projectId 项目ID
     * @return 返回项目预算统计信息
     */
    @GetMapping("/budget/{projectId}")
    @Operation(summary = "获取项目的预算统计信息")
    public BaseResponse<com.acha.project.model.vo.ProjectFundBudgetVO> getProjectBudgetInfo(
            @PathVariable("projectId") Long projectId) {
        com.acha.project.model.vo.ProjectFundBudgetVO budgetInfo = projectFundRecordService.getProjectBudgetInfo(projectId);
        return BaseResponse.success(budgetInfo);
    }
}
