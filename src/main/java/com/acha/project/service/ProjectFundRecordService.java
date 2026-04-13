package com.acha.project.service;

import com.acha.project.model.dto.project.fund.FundApplyRequestDTO;
import com.acha.project.model.dto.project.fund.FundUpdateRequestDTO;
import com.acha.project.model.dto.project.fund.FundDeleteRequestDTO;
import com.acha.project.model.dto.project.fund.FundAuditRequestDTO;
import com.acha.project.model.dto.project.fund.FundQueryRequestDTO;
import com.acha.project.model.dto.project.fund.FundGlobalQueryDTO;
import com.acha.project.model.vo.FundStatVO;
import com.acha.project.model.vo.FundSummaryVO;
import com.acha.project.model.vo.ProjectFundProjectVO;
import com.acha.project.model.vo.ProjectFundBudgetVO;
import com.acha.project.model.vo.project.fund.FundVO;
import java.util.List;
import com.acha.project.model.entity.ProjectFundRecord;
import com.baomidou.mybatisplus.extension.service.IService;
import com.acha.project.model.dto.project.fund.FundGlobalQueryDTO;

import com.acha.project.model.dto.user.LoginUserDTO;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;


/**
 * 项目经费报销服务接口
 */
public interface ProjectFundRecordService extends IService<ProjectFundRecord> {

    /**
     * 提交经费报销申请
     *
     * @param requestDTO 申请参数
     * @return 报销记录ID
     */
    Long applyFund(FundApplyRequestDTO requestDTO);

    /**
     * 更新被驳回的经费申请（重新申请）
     *
     * @param requestDTO 更新参数（包含被驳回申请的ID）
     * @return 是否更新成功
     */
    boolean updateFund(FundUpdateRequestDTO requestDTO);

    /**
     * 删除被驳回的经费申请
     *
     * @param requestDTO 删除参数（包含被驳回申请的ID）
     * @return 是否删除成功
     */
    boolean deleteFund(FundDeleteRequestDTO requestDTO);

    /**
     * 审核经费报销记录 (手写SQL处理并发扣减)
     * @param requestDTO 审核参数
     * @return 成功与否
     */
    boolean auditFund(com.acha.project.model.dto.project.fund.FundAuditRequestDTO requestDTO);

    /**
     * 分页查询项目经费申请记录
     * @param projectId 项目ID
     * @param requestDTO 查询参数
     * @return 分页结果
     */
    com.baomidou.mybatisplus.extension.plugins.pagination.Page<com.acha.project.model.vo.project.fund.FundVO> pageFunds(
            Long projectId, com.acha.project.model.dto.project.fund.FundQueryRequestDTO requestDTO);

    /**
     * 按经费类型统计系统内所有已批准的申请（管理员权限）
     * @return 经费统计数据列表
     */
    List<FundStatVO> sumApprovedGroupAll();

    /**
     * 按经费类型统计某项目负责人的申请
     * @param userId 项目负责人ID
     * @return 经费统计数据列表
     */
    List<FundStatVO> sumApprovedGroupByLeader(Long userId);

    /**
     * 按经费类型统计某成员参与的项目申请
     * @param userId 成员ID
     * @return 经费统计数据列表
     */
    List<FundStatVO> sumApprovedGroupByMember(Long userId);

    /**
     * 按经费类型统计某人的所有申请（含负责和参与）
     * @param userId 用户ID
     * @return 经费统计数据列表
     */
    List<FundStatVO> sumApprovedGroupByUserAll(Long userId);

    /**
     * 获取系统内所有经费统计汇总
     * @return 经费汇总信息
     */
    com.acha.project.model.vo.FundSummaryVO summaryAll();

    /**
     * 获取某人的经费统计汇总（含负责和参与）
     * @param userId 用户ID
     * @return 经费汇总信息
     */
    com.acha.project.model.vo.FundSummaryVO summaryByUserAll(Long userId);

    /**
     * 获取某项目负责人的经费统计汇总
     * @param userId 项目负责人ID
     * @return 经费汇总信息
     */
    com.acha.project.model.vo.FundSummaryVO summaryByLeader(Long userId);

    /**
     * 获取某成员参与的项目经费统计汇总
     * @param userId 成员ID
     * @return 经费汇总信息
     */
    com.acha.project.model.vo.FundSummaryVO summaryByMember(Long userId);

    /**
     * 分页查询所有项目的经费统计
     * @param page 分页信息
     * @param keyword 项目名称关键词
     * @return 项目经费分页列表
     */
    Page<com.acha.project.model.vo.ProjectFundProjectVO> pageProjectsAll(
            com.baomidou.mybatisplus.extension.plugins.pagination.Page<?> page,
            String keyword
        );

    /**
     * 分页查询某人的项目经费统计（含负责和参与）
     * @param page 分页信息
     * @param userId 用户ID
     * @param keyword 项目名称关键词
     * @return 项目经费分页列表
     */
    com.baomidou.mybatisplus.extension.plugins.pagination.Page<com.acha.project.model.vo.ProjectFundProjectVO> pageProjectsByUserAll(
            com.baomidou.mybatisplus.extension.plugins.pagination.Page<?> page,
            Long userId,
            String keyword
        );

    /**
     * 分页查询某项目负责人的项目经费统计
     * @param page 分页信息
     * @param userId 项目负责人ID
     * @param keyword 项目名称关键词
     * @return 项目经费分页列表
     */
    com.baomidou.mybatisplus.extension.plugins.pagination.Page<com.acha.project.model.vo.ProjectFundProjectVO> pageProjectsByLeader(
            com.baomidou.mybatisplus.extension.plugins.pagination.Page<?> page,
            Long userId,
            String keyword
        );

    /**
     * 分页查询某成员参与的项目经费统计
     * @param page 分页信息
     * @param userId 成员ID
     * @param keyword 项目名称关键词
     * @return 项目经费分页列表
     */
    com.baomidou.mybatisplus.extension.plugins.pagination.Page<com.acha.project.model.vo.ProjectFundProjectVO> pageProjectsByMember(
            com.baomidou.mybatisplus.extension.plugins.pagination.Page<?> page,
            Long userId,
            String keyword
        );

    /**
     * 分页查询系统内所有经费申请流水
     * @param page 分页信息
     * @param requestDTO 查询条件
     * @return 经费申请分页列表
     */
    com.baomidou.mybatisplus.extension.plugins.pagination.Page<com.acha.project.model.vo.project.fund.FundVO> pageFundFlowAll(
                com.baomidou.mybatisplus.extension.plugins.pagination.Page<?> page,
                FundGlobalQueryDTO requestDTO
        );
    
    /**
     * 分页查询某人的经费申请流水
     * @param page 分页信息
     * @param userId 用户ID
     * @param requestDTO 查询条件
     * @return 经费申请分页列表
     */
    Page<FundVO> pageFundFlowByUser(
                Page<?> page,
                Long userId,
                FundGlobalQueryDTO requestDTO
        );

    /**
     * 获取项目的预算统计信息
     * @param projectId 项目ID
     * @return 项目预算统计数据
     */
    com.acha.project.model.vo.ProjectFundBudgetVO getProjectBudgetInfo(Long projectId);
}