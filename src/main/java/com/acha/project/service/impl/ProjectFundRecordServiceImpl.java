package com.acha.project.service.impl;

import com.acha.project.common.ErrorCode;
import com.acha.project.common.UserContext;
import com.acha.project.exception.BusinessException;
import com.acha.project.mapper.ProjectAuditLogMapper;
import com.acha.project.mapper.ProjectFundRecordMapper;
import com.acha.project.mapper.ProjectInfoMapper;
import com.acha.project.model.dto.project.fund.FundApplyRequestDTO;
import com.acha.project.model.dto.project.fund.FundUpdateRequestDTO;
import com.acha.project.model.dto.project.fund.FundDeleteRequestDTO;
import com.acha.project.model.entity.ProjectAuditLog;
import com.acha.project.model.entity.ProjectFundRecord;
import com.acha.project.model.entity.ProjectInfo;
import com.acha.project.service.ProjectFundRecordService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.acha.project.common.PageRequest;
import com.acha.project.model.dto.project.fund.FundAuditRequestDTO;
import com.acha.project.model.dto.project.fund.FundQueryRequestDTO;
import com.acha.project.model.dto.project.fund.FundGlobalQueryDTO;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.acha.project.model.vo.project.fund.FundVO;
import java.math.BigDecimal;
import java.util.List;
import java.util.Collections;
import java.util.Map;
import java.util.stream.Collectors;
import com.acha.project.model.vo.FundStatVO;
import org.springframework.beans.factory.annotation.Autowired;


@Service
public class ProjectFundRecordServiceImpl extends ServiceImpl<ProjectFundRecordMapper, ProjectFundRecord> 
    implements ProjectFundRecordService {

    @Autowired
    private ProjectInfoMapper projectInfoMapper;
    
    @Autowired
    private ProjectAuditLogMapper projectAuditLogMapper;

    /**
     * 提交经费报销申请
     * @param requestDTO 申请参数
     * @return 申请记录ID
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long applyFund(FundApplyRequestDTO requestDTO) {
        if (requestDTO == null) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "报销参数为空");
        }

        Long projectId = requestDTO.getProjectId();
        Long currentUserId = UserContext.get().getId();

        // 1. 检查项目是否存在以及状态是否处于"执行中"(1)
        ProjectInfo projectInfo = projectInfoMapper.selectById(projectId);
        if (projectInfo == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND_ERROR, "项目不存在");
        }
        if (projectInfo.getStatus() != 1) {
            throw new BusinessException(ErrorCode.OPERATION_ERROR, "项目未处于执行阶段，无法报销经费");
        }

        // 2. 检查余额是否充足 (防止明明没钱了还提交一大笔报销申请)
        if (projectInfo.getBalance().compareTo(requestDTO.getAmount()) < 0) {
            throw new BusinessException(ErrorCode.OPERATION_ERROR, "项目可用余额不足，申请金额超过当前余额");
        }

        // 如果严格一点，这里可以复用 ProjectAchievementMapper 的 checkProjectStatusForMember 判断，必须是项目组成员才能把钱花出去。

        // 3. 构造报销流水记录
        ProjectFundRecord fundRecord = new ProjectFundRecord();
        BeanUtils.copyProperties(requestDTO, fundRecord);
        fundRecord.setApplicantId(currentUserId);
        fundRecord.setStatus(0); // 0-待审核

        // 改用手写SQL插入报销申请记录
        int rows = this.baseMapper.insertFundRecord(fundRecord);
        if (rows <= 0) {
            throw new BusinessException(ErrorCode.SYSTEM_ERROR, "提交报销申请失败");
        }

        // 4. 插入通用审核流转日志
        ProjectAuditLog auditLog = new ProjectAuditLog();
        auditLog.setProjectId(projectId);
        auditLog.setModuleType(2); // 2-经费报销
        auditLog.setBusinessId(fundRecord.getId());
        auditLog.setOperatorId(currentUserId);
        auditLog.setAction("提交报销申请");
        auditLog.setRemark("申请金额: " + requestDTO.getAmount() + "元，用途: " + requestDTO.getUsageDesc());
        projectAuditLogMapper.insertAuditLog(auditLog);

        return fundRecord.getId();
    }

    /**
     * 审核经费申请
     * @param requestDTO 审核参数
     * @return 是否成功
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean auditFund(FundAuditRequestDTO requestDTO) {
        if (requestDTO == null || requestDTO.getId() == null) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "审批参数为空");
        }

        Long recordId = requestDTO.getId();
        Integer auditStatus = requestDTO.getStatus(); // 1-通过, 2-驳回
        Long currentUserId = UserContext.get().getId();

        ProjectFundRecord fundRecord = this.baseMapper.getFundRecordById(recordId);
        if (fundRecord == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND_ERROR, "报销记录不存在");
        }
        if (fundRecord.getStatus() != 0) {
            throw new BusinessException(ErrorCode.OPERATION_ERROR, "该报销记录已处理，请勿重复审批");
        }

        Long projectId = fundRecord.getProjectId();

        // 校验权限 (只有项目负责人能审批)
        Long leaderId = this.baseMapper.getProjectLeaderIdByFundId(recordId);
        if (leaderId == null || !leaderId.equals(currentUserId)) {
            throw new BusinessException(ErrorCode.NO_AUTH_ERROR, "仅项目负责人可以审核经费报销");
        }

        // if (auditStatus == 1) { // 审核通过，并发扣款
        //     BigDecimal amount = fundRecord.getAmount();
        //     //手写SQL同时兼顾并发查询和更新扣款: UPDATE project_info SET balance = balance - #{amount} WHERE balance >= #{amount}
        //     int deductRows = projectInfoMapper.deductProjectBalance(projectId, amount);
        //     if (deductRows <= 0) {
        //         throw new BusinessException(ErrorCode.OPERATION_ERROR, "项目可用金额不足或状态异常，扣费失败");
        //     }
        // }

        // 手写SQL更新报销单状态
        int updateRows = this.baseMapper.updateFundRecordStatus(recordId, auditStatus);
        if (updateRows <= 0) {
            throw new BusinessException(ErrorCode.SYSTEM_ERROR, "报销状态更新失败");
        }

        // 插入审计日志
        ProjectAuditLog auditLog = new ProjectAuditLog();
        auditLog.setProjectId(projectId);
        auditLog.setModuleType(2); // 经费
        auditLog.setBusinessId(recordId);
        auditLog.setOperatorId(currentUserId);
        auditLog.setAction(auditStatus == 1 ? "经费审批通过" : "经费审批驳回");
        auditLog.setRemark(requestDTO.getAuditRemark());
        projectAuditLogMapper.insertAuditLog(auditLog);

        return true;
    }

    /**
     * 更新被驳回的经费申请
     * @param requestDTO 更新参数
     * @return 是否成功
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean updateFund(FundUpdateRequestDTO requestDTO) {
        if (requestDTO == null || requestDTO.getRecordId() == null) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "更新参数为空");
        }

        Long recordId = requestDTO.getRecordId();
        Long currentUserId = UserContext.get().getId();

        // 1. 查询原申请记录
        ProjectFundRecord fundRecord = this.baseMapper.getFundRecordById(recordId);
        if (fundRecord == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND_ERROR, "报销记录不存在");
        }

        // 2. 检查权限：只能更新自己的申请
        if (!fundRecord.getApplicantId().equals(currentUserId)) {
            throw new BusinessException(ErrorCode.NO_AUTH_ERROR, "只能更新自己的申请记录");
        }

        // 3. 检查状态：只能更新被驳回状态的申请（status=2）
        if (fundRecord.getStatus() != 2) {
            throw new BusinessException(ErrorCode.OPERATION_ERROR, "只能更新被驳回的申请，当前状态无法更新");
        }

        // 4. 检查项目状态
        ProjectInfo projectInfo = projectInfoMapper.selectById(fundRecord.getProjectId());
        if (projectInfo == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND_ERROR, "项目不存在");
        }
        if (projectInfo.getStatus() != 1) {
            throw new BusinessException(ErrorCode.OPERATION_ERROR, "项目未处于执行阶段，无法重新申请");
        }

        // 5. 检查新的金额是否超过项目余额
        if (projectInfo.getBalance().compareTo(requestDTO.getAmount()) < 0) {
            throw new BusinessException(ErrorCode.OPERATION_ERROR, "项目可用余额不足，申请金额超过当前余额");
        }

        // 6. 更新申请记录
        fundRecord.setAmount(requestDTO.getAmount());
        fundRecord.setFundType(requestDTO.getFundType());
        fundRecord.setUsageDesc(requestDTO.getUsageDesc());
        fundRecord.setReceiptUrls(requestDTO.getReceiptUrls());
        fundRecord.setStatus(0); // 重置为待审核状态
        
        int updateRows = this.baseMapper.updateById(fundRecord);
        if (updateRows <= 0) {
            throw new BusinessException(ErrorCode.SYSTEM_ERROR, "申请记录更新失败");
        }

        // 7. 插入审计日志
        ProjectAuditLog auditLog = new ProjectAuditLog();
        auditLog.setProjectId(fundRecord.getProjectId());
        auditLog.setModuleType(2); // 经费报销
        auditLog.setBusinessId(recordId);
        auditLog.setOperatorId(currentUserId);
        auditLog.setAction("重新提交报销申请");
        auditLog.setRemark("调整金额: " + requestDTO.getAmount() + "元，用途: " + requestDTO.getUsageDesc());
        projectAuditLogMapper.insertAuditLog(auditLog);

        return true;
    }

    /**
     * 删除被驳回的经费申请
     * @param requestDTO 删除参数
     * @return 是否成功
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean deleteFund(FundDeleteRequestDTO requestDTO) {
        if (requestDTO == null || requestDTO.getRecordId() == null) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "删除参数为空");
        }

        Long recordId = requestDTO.getRecordId();
        Long currentUserId = UserContext.get().getId();

        // 1. 查询申请记录
        ProjectFundRecord fundRecord = this.baseMapper.getFundRecordById(recordId);
        if (fundRecord == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND_ERROR, "报销记录不存在");
        }

        // 2. 检查权限：只能删除自己的申请
        if (!fundRecord.getApplicantId().equals(currentUserId)) {
            throw new BusinessException(ErrorCode.NO_AUTH_ERROR, "只能删除自己的申请记录");
        }

        // 3. 检查状态：只能删除被驳回状态的申请（status=2）
        if (fundRecord.getStatus() != 2) {
            throw new BusinessException(ErrorCode.OPERATION_ERROR, "只能删除被驳回的申请，当前状态无法删除");
        }

        // 4. 执行删除
        int deleteRows = this.baseMapper.deleteById(recordId);
        if (deleteRows <= 0) {
            throw new BusinessException(ErrorCode.SYSTEM_ERROR, "申请记录删除失败");
        }

        // 5. 插入审计日志
        ProjectAuditLog auditLog = new ProjectAuditLog();
        auditLog.setProjectId(fundRecord.getProjectId());
        auditLog.setModuleType(2); // 经费报销
        auditLog.setBusinessId(recordId);
        auditLog.setOperatorId(currentUserId);
        auditLog.setAction("删除被驳回的报销申请");
        auditLog.setRemark("申请人删除了金额为 " + fundRecord.getAmount() + " 元的被驳回申请");
        projectAuditLogMapper.insertAuditLog(auditLog);

        return true;
    }

    /**
     * 分页查询项目经费申请
     * @param projectId 项目ID
     * @param requestDTO 查询参数
     * @return 分页结果
     */
    @Override
    public Page<FundVO> pageFunds(Long projectId, FundQueryRequestDTO requestDTO) {
        
        long limit = requestDTO.getPageSize();
        long current = requestDTO.getCurrent();
        long offset = (current - 1) * limit;

        long total = this.baseMapper.countFunds(projectId, requestDTO);
        List<FundVO> records;
        if (total > 0) {
            records = this.baseMapper.listFundsByPage(projectId, offset, limit, requestDTO);
        } else {
            records = Collections.emptyList();
        }

        Page<FundVO> page = new Page<>(current, limit, total);
        page.setRecords(records);
        return page;
    }

    /**
     * 统计所有已批准的经费，按类别分组
     * @return 统计结果列表
     */
    @Override
    public java.util.List<FundStatVO> sumApprovedGroupAll() {
        List<Map<String, Object>> rows = this.baseMapper.sumApprovedGroupAll();
        if (rows == null) return Collections.emptyList();
        return rows.stream().map(m -> {
            FundStatVO vo = new FundStatVO();
            vo.setName(m.get("name") == null ? null : m.get("name").toString());
            Object v = m.get("value");
            vo.setValue(v == null ? BigDecimal.ZERO : new BigDecimal(v.toString()));
            return vo;
        }).collect(Collectors.toList());
    }

    /**
     * 统计项目负责人已批准的经费，按类别分组
     * @param userId 项目负责人ID
     * @return 统计结果列表
     */
    @Override
    public java.util.List<FundStatVO> sumApprovedGroupByLeader(Long userId) {
        if (userId == null) return Collections.emptyList();
        List<Map<String, Object>> rows = this.baseMapper.sumApprovedGroupByLeader(userId);
        if (rows == null) return Collections.emptyList();
        return rows.stream().map(m -> {
            FundStatVO vo = new FundStatVO();
            vo.setName(m.get("name") == null ? null : m.get("name").toString());
            Object v = m.get("value");
            vo.setValue(v == null ? BigDecimal.ZERO : new BigDecimal(v.toString()));
            return vo;
        }).collect(Collectors.toList());
    }

    /**
     * 统计项目成员已批准的经费，按类别分组
     * @param userId 项目成员ID
     * @return 统计结果列表
     */
    @Override
    public java.util.List<FundStatVO> sumApprovedGroupByMember(Long userId) {
        if (userId == null) return Collections.emptyList();
        List<Map<String, Object>> rows = this.baseMapper.sumApprovedGroupByMember(userId);
        if (rows == null) return Collections.emptyList();
        return rows.stream().map(m -> {
            FundStatVO vo = new FundStatVO();
            vo.setName(m.get("name") == null ? null : m.get("name").toString());
            Object v = m.get("value");
            vo.setValue(v == null ? BigDecimal.ZERO : new BigDecimal(v.toString()));
            return vo;
        }).collect(Collectors.toList());
    }

    /**
     * 统计所有项目的经费汇总信息
     * @return 经费汇总数据
     */
    @Override
    public com.acha.project.model.vo.FundSummaryVO summaryAll() {
        java.util.Map<String, Object> m = this.baseMapper.summaryAll();
        if (m == null) return new com.acha.project.model.vo.FundSummaryVO();
        com.acha.project.model.vo.FundSummaryVO vo = new com.acha.project.model.vo.FundSummaryVO();
        vo.setProjectCount(m.get("projectCount") == null ? 0L : Long.parseLong(m.get("projectCount").toString()));
        vo.setTotalBudget(m.get("totalBudget") == null ? java.math.BigDecimal.ZERO : new java.math.BigDecimal(m.get("totalBudget").toString()));
        vo.setPendingCount(m.get("pendingCount") == null ? 0L : Long.parseLong(m.get("pendingCount").toString()));
        vo.setPendingAmount(m.get("pendingAmount") == null ? java.math.BigDecimal.ZERO : new java.math.BigDecimal(m.get("pendingAmount").toString()));
        vo.setApprovedAmount(m.get("approvedAmount") == null ? java.math.BigDecimal.ZERO : new java.math.BigDecimal(m.get("approvedAmount").toString()));
        return vo;
    }

    /**
     * 统计指定用户所有角色的经费汇总信息
     * @param userId 用户ID
     * @return 经费汇总数据
     */
    @Override
    public com.acha.project.model.vo.FundSummaryVO summaryByUserAll(Long userId) {
        java.util.Map<String, Object> m = this.baseMapper.summaryByUserAll(userId);
        if (m == null) return new com.acha.project.model.vo.FundSummaryVO();
        com.acha.project.model.vo.FundSummaryVO vo = new com.acha.project.model.vo.FundSummaryVO();
        vo.setProjectCount(m.get("projectCount") == null ? 0L : Long.parseLong(m.get("projectCount").toString()));
        vo.setTotalBudget(m.get("totalBudget") == null ? java.math.BigDecimal.ZERO : new java.math.BigDecimal(m.get("totalBudget").toString()));
        vo.setPendingCount(m.get("pendingCount") == null ? 0L : Long.parseLong(m.get("pendingCount").toString()));
        vo.setPendingAmount(m.get("pendingAmount") == null ? java.math.BigDecimal.ZERO : new java.math.BigDecimal(m.get("pendingAmount").toString()));
        vo.setApprovedAmount(m.get("approvedAmount") == null ? java.math.BigDecimal.ZERO : new java.math.BigDecimal(m.get("approvedAmount").toString()));
        return vo;
    }

    /**
     * 统计项目负责人的经费汇总信息
     * @param userId 项目负责人ID
     * @return 经费汇总数据
     */
    @Override
    public com.acha.project.model.vo.FundSummaryVO summaryByLeader(Long userId) {
        java.util.Map<String, Object> m = this.baseMapper.summaryByLeader(userId);
        if (m == null) return new com.acha.project.model.vo.FundSummaryVO();
        com.acha.project.model.vo.FundSummaryVO vo = new com.acha.project.model.vo.FundSummaryVO();
        vo.setProjectCount(m.get("projectCount") == null ? 0L : Long.parseLong(m.get("projectCount").toString()));
        vo.setTotalBudget(m.get("totalBudget") == null ? java.math.BigDecimal.ZERO : new java.math.BigDecimal(m.get("totalBudget").toString()));
        vo.setPendingCount(m.get("pendingCount") == null ? 0L : Long.parseLong(m.get("pendingCount").toString()));
        vo.setPendingAmount(m.get("pendingAmount") == null ? java.math.BigDecimal.ZERO : new java.math.BigDecimal(m.get("pendingAmount").toString()));
        vo.setApprovedAmount(m.get("approvedAmount") == null ? java.math.BigDecimal.ZERO : new java.math.BigDecimal(m.get("approvedAmount").toString()));
        return vo;
    }

    /**
     * 统计项目成员的经费汇总信息
     * @param userId 项目成员ID
     * @return 经费汇总数据
     */
    @Override
    public com.acha.project.model.vo.FundSummaryVO summaryByMember(Long userId) {
        java.util.Map<String, Object> m = this.baseMapper.summaryByMember(userId);
        if (m == null) return new com.acha.project.model.vo.FundSummaryVO();
        com.acha.project.model.vo.FundSummaryVO vo = new com.acha.project.model.vo.FundSummaryVO();
        vo.setProjectCount(m.get("projectCount") == null ? 0L : Long.parseLong(m.get("projectCount").toString()));
        vo.setTotalBudget(m.get("totalBudget") == null ? java.math.BigDecimal.ZERO : new java.math.BigDecimal(m.get("totalBudget").toString()));
        vo.setPendingCount(m.get("pendingCount") == null ? 0L : Long.parseLong(m.get("pendingCount").toString()));
        vo.setPendingAmount(m.get("pendingAmount") == null ? java.math.BigDecimal.ZERO : new java.math.BigDecimal(m.get("pendingAmount").toString()));
        vo.setApprovedAmount(m.get("approvedAmount") == null ? java.math.BigDecimal.ZERO : new java.math.BigDecimal(m.get("approvedAmount").toString()));
        return vo;
    }

    /**
     * 统计指定用户所有角色已批准的经费，按类别分组
     * @param userId 用户ID
     * @return 统计结果列表
     */
    @Override
    public java.util.List<FundStatVO> sumApprovedGroupByUserAll(Long userId) {
        if (userId == null) return Collections.emptyList();
        List<Map<String, Object>> rows = this.baseMapper.sumApprovedGroupByUserAll(userId);
        if (rows == null) return Collections.emptyList();
        return rows.stream().map(m -> {
            FundStatVO vo = new FundStatVO();
            vo.setName(m.get("name") == null ? null : m.get("name").toString());
            Object v = m.get("value");
            vo.setValue(v == null ? BigDecimal.ZERO : new BigDecimal(v.toString()));
            return vo;
        }).collect(Collectors.toList());
    }

    /**
     * 分页查询所有项目的经费统计信息
     * @param page 分页参数
     * @param keyword 搜索关键词
     * @return 分页结果
     */
    @Override
    public com.baomidou.mybatisplus.extension.plugins.pagination.Page<com.acha.project.model.vo.ProjectFundProjectVO> pageProjectsAll(
            com.baomidou.mybatisplus.extension.plugins.pagination.Page<?> page,
            String keyword) {
        com.baomidou.mybatisplus.extension.plugins.pagination.Page<com.acha.project.model.vo.ProjectFundProjectVO> result =
                new com.baomidou.mybatisplus.extension.plugins.pagination.Page<>(page.getCurrent(), page.getSize());
        com.baomidou.mybatisplus.core.metadata.IPage<com.acha.project.model.vo.ProjectFundProjectVO> r = this.baseMapper.selectProjectsAll(result, keyword);
        return (com.baomidou.mybatisplus.extension.plugins.pagination.Page<com.acha.project.model.vo.ProjectFundProjectVO>) r;
    }

    /**
     * 分页查询指定用户所有角色的项目经费统计信息
     * @param page 分页参数
     * @param userId 用户ID
     * @param keyword 搜索关键词
     * @return 分页结果
     */
    @Override
    public com.baomidou.mybatisplus.extension.plugins.pagination.Page<com.acha.project.model.vo.ProjectFundProjectVO> pageProjectsByUserAll(
            com.baomidou.mybatisplus.extension.plugins.pagination.Page<?> page,
            Long userId,
            String keyword) {
        com.baomidou.mybatisplus.extension.plugins.pagination.Page<com.acha.project.model.vo.ProjectFundProjectVO> result =
                new com.baomidou.mybatisplus.extension.plugins.pagination.Page<>(page.getCurrent(), page.getSize());
        com.baomidou.mybatisplus.core.metadata.IPage<com.acha.project.model.vo.ProjectFundProjectVO> r = this.baseMapper.selectProjectsByUserAll(result, userId, keyword);
        return (com.baomidou.mybatisplus.extension.plugins.pagination.Page<com.acha.project.model.vo.ProjectFundProjectVO>) r;
    }

    /**
     * 分页查询项目负责人的项目经费统计信息
     * @param page 分页参数
     * @param userId 项目负责人ID
     * @param keyword 搜索关键词
     * @return 分页结果
     */
    @Override
    public com.baomidou.mybatisplus.extension.plugins.pagination.Page<com.acha.project.model.vo.ProjectFundProjectVO> pageProjectsByLeader(
            com.baomidou.mybatisplus.extension.plugins.pagination.Page<?> page,
            Long userId,
            String keyword) {
        com.baomidou.mybatisplus.extension.plugins.pagination.Page<com.acha.project.model.vo.ProjectFundProjectVO> result =
                new com.baomidou.mybatisplus.extension.plugins.pagination.Page<>(page.getCurrent(), page.getSize());
        com.baomidou.mybatisplus.core.metadata.IPage<com.acha.project.model.vo.ProjectFundProjectVO> r = this.baseMapper.selectProjectsByLeader(result, userId, keyword);
        return (com.baomidou.mybatisplus.extension.plugins.pagination.Page<com.acha.project.model.vo.ProjectFundProjectVO>) r;
    }

    @Override
    public com.baomidou.mybatisplus.extension.plugins.pagination.Page<com.acha.project.model.vo.ProjectFundProjectVO> pageProjectsByMember(
            com.baomidou.mybatisplus.extension.plugins.pagination.Page<?> page,
            Long userId,
            String keyword) {
        com.baomidou.mybatisplus.extension.plugins.pagination.Page<com.acha.project.model.vo.ProjectFundProjectVO> result =
                new com.baomidou.mybatisplus.extension.plugins.pagination.Page<>(page.getCurrent(), page.getSize());
        com.baomidou.mybatisplus.core.metadata.IPage<com.acha.project.model.vo.ProjectFundProjectVO> r = this.baseMapper.selectProjectsByMember(result, userId, keyword);
        return (com.baomidou.mybatisplus.extension.plugins.pagination.Page<com.acha.project.model.vo.ProjectFundProjectVO>) r;
    }

    /**
     * 分页查询所有经费申请流水
     * @param page 分页参数
     * @param requestDTO 查询条件
     * @return 分页结果
     */
    @Override
    public com.baomidou.mybatisplus.extension.plugins.pagination.Page<FundVO> pageFundFlowAll(
            com.baomidou.mybatisplus.extension.plugins.pagination.Page<?> page,
            com.acha.project.model.dto.project.fund.FundGlobalQueryDTO requestDTO
    ) {
        com.baomidou.mybatisplus.extension.plugins.pagination.Page<FundVO> result =
                new com.baomidou.mybatisplus.extension.plugins.pagination.Page<>(page.getCurrent(), page.getSize());
        com.baomidou.mybatisplus.core.metadata.IPage<FundVO> r = this.baseMapper.selectFundFlowAll(
                result,
                requestDTO.getProjectName(),
                requestDTO.getFundType(),
                requestDTO.getStatus(),
                requestDTO.getStartDate(),
                requestDTO.getEndDate()
        );
        return (com.baomidou.mybatisplus.extension.plugins.pagination.Page<FundVO>) r;
    }

    /**
     * 分页查询指定用户的经费流水
     * @param page 分页参数
     * @param userId 用户ID
     * @param requestDTO 查询条件
     * @return 分页结果
     */
    @Override
    public Page<FundVO> pageFundFlowByUser(
            Page<?> page,
            Long userId,
            FundGlobalQueryDTO requestDTO
    ) {
        Page<FundVO> result =
                new Page<>(page.getCurrent(), page.getSize());
        IPage<FundVO> r = this.baseMapper.selectFundFlowByUser(
                result,
                userId,
                requestDTO.getProjectName(),
                requestDTO.getFundType(),
                requestDTO.getStatus(),
                requestDTO.getStartDate(),
                requestDTO.getEndDate()
        );
        return (Page<FundVO>) r;
    }

    /**
     * 获取项目的预算统计信息
     * @param projectId 项目ID
     * @return 项目预算统计数据
     */
    @Override
    public com.acha.project.model.vo.ProjectFundBudgetVO getProjectBudgetInfo(Long projectId) {
        if (projectId == null || projectId <= 0) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "项目ID不能为空");
        }

        // 检查项目是否存在
        ProjectInfo projectInfo = projectInfoMapper.selectById(projectId);
        if (projectInfo == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND_ERROR, "项目不存在");
        }

        // 调用Mapper获取预算统计信息
        Map<String, Object> budgetMap = this.baseMapper.getProjectBudgetInfo(projectId);
        
        if (budgetMap == null) {
            throw new BusinessException(ErrorCode.SYSTEM_ERROR, "获取项目预算信息失败");
        }

        // 将Map转换为VO
        com.acha.project.model.vo.ProjectFundBudgetVO budgetVO = new com.acha.project.model.vo.ProjectFundBudgetVO();
        budgetVO.setProjectId(projectId);
        budgetVO.setProjectName((String) budgetMap.get("projectName"));
        budgetVO.setTotalBudget((BigDecimal) budgetMap.get("totalBudget"));
        budgetVO.setApprovedAmount((BigDecimal) budgetMap.get("approvedAmount"));
        budgetVO.setPendingAmount((BigDecimal) budgetMap.get("pendingAmount"));
        budgetVO.setRejectedAmount((BigDecimal) budgetMap.get("rejectedAmount"));
        budgetVO.setAvailableBudget((BigDecimal) budgetMap.get("availableBudget"));

        return budgetVO;
    }
}
