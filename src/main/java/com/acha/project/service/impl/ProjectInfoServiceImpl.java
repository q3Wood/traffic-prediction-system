package com.acha.project.service.impl;

import com.acha.project.model.entity.ProjectInfo;
import com.acha.project.model.entity.ProjectAuditLog;

import org.springframework.stereotype.Service;
import com.acha.project.model.dto.project.info.ProjectAuditRequestDTO;
import com.acha.project.model.dto.project.info.ProjectCloseRequestDTO;
import com.acha.project.model.dto.project.info.ProjectDeleteRequestDTO;
import com.acha.project.model.dto.project.info.ProjectResubmitRequestDTO;
import com.acha.project.model.vo.project.ProjectResubmitVO;
import com.acha.project.common.ErrorCode;
import com.acha.project.common.UserContext;
import com.acha.project.exception.BusinessException;
import com.acha.project.mapper.ProjectInfoMapper;
import com.acha.project.service.ProjectInfoService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.acha.project.mapper.ProjectAuditLogMapper;

import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.transaction.annotation.Transactional;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.acha.project.common.PageRequest;
import com.acha.project.model.dto.project.info.ProjectQueryRequestDTO;
import com.acha.project.model.vo.project.ProjectInfoVO;
import com.acha.project.model.dto.user.LoginUserDTO;
import java.util.List;
import java.util.ArrayList;

import com.acha.project.model.vo.project.task.ProjectTaskVO;
import com.acha.project.model.dto.project.fund.FundQueryRequestDTO;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.acha.project.mapper.ProjectFundRecordMapper;
import com.acha.project.mapper.ProjectAchievementMapper;
import com.acha.project.model.entity.ProjectAchievement;

@Service
@Slf4j
public class ProjectInfoServiceImpl extends ServiceImpl<ProjectInfoMapper, ProjectInfo> implements ProjectInfoService {

    @Resource
    private ProjectInfoMapper projectInfoMapper;

    @Resource
    private ProjectAuditLogMapper projectAuditLogMapper;

    @Resource
    private com.acha.project.mapper.ProjectMemberMapper projectMemberMapper;
    
    @Resource
    private com.acha.project.mapper.ProjectTaskMapper projectTaskMapper;

    @Resource
    private com.acha.project.mapper.ProjectFundRecordMapper projectFundRecordMapper;

    @Resource
    private com.acha.project.mapper.ProjectAchievementMapper projectAchievementMapper;

    /**
     * 项目申报
     * @param projectName 项目名称
     * @param description 项目描述
     * @param budget 项目预算
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void addProject(String projectName, String description, java.math.BigDecimal budget) {
        if (UserContext.get() == null || UserContext.get().getId() == null) {
            throw new BusinessException(ErrorCode.NOT_LOGIN_ERROR, "请先登录后再申报项目");
        }
        Long currentUserId = UserContext.get().getId();
        // 1. 构建 ProjectInfo 实体对象
        ProjectInfo projectInfo = new ProjectInfo();
        projectInfo.setProjectName(projectName);
        projectInfo.setDescription(description);
        projectInfo.setBudget(budget);
        projectInfo.setStatus(0); // 0 - 待审批
        projectInfo.setLeaderId(currentUserId);
        projectInfo.setBalance(budget);
        
        // 2. 保存到数据库
        projectInfoMapper.addProject(projectInfo);

        // 3. 记录初始提交日志
        ProjectAuditLog auditLog = new ProjectAuditLog();
        auditLog.setProjectId(projectInfo.getId());
        auditLog.setModuleType(1); // 1-项目申报
        auditLog.setBusinessId(projectInfo.getId());
        auditLog.setOperatorId(currentUserId);
        auditLog.setAction("提交申请");
        auditLog.setRemark("项目初次申报");
        projectAuditLogMapper.insertAuditLog(auditLog);
    }
    
    /**
     * 审核项目
     * @param request 项目审核请求DTO
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void auditProject(ProjectAuditRequestDTO request) {
        // 1. 获取当前登录用户（审核人）
         if (UserContext.get() == null || UserContext.get().getId() == null) {
            throw new BusinessException(ErrorCode.NOT_LOGIN_ERROR);
        }
        Long operatorId = UserContext.get().getId();
        Integer operatorRole = UserContext.get().getRole();
        if (operatorRole == null || operatorRole < 1) {
            throw new BusinessException(ErrorCode.NO_AUTH_ERROR, "仅管理员可执行项目审核");
        }

        // 2. 获取项目信息
        ProjectInfo project = projectInfoMapper.getProjectById(request.getProjectId());
        if (project == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND_ERROR, "项目不存在");
        }

        // 3. 校验状态流转 (支持：申报审核 0/2，以及结题审核 4)
        if (project.getStatus() != 0 && project.getStatus() != 2 && project.getStatus() != 4) {
            throw new BusinessException(ErrorCode.OPERATION_ERROR, "该项目当前状态不可审核");
        }

        // 4. 校验审核结果状态 (校验参数合法性)
        Integer newStatus = request.getAuditStatus();
        if (newStatus != 1 && newStatus != 2) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "审核状态不合法，仅支持通过(1)或驳回(2)");
        }

        int targetStatus;
        if (project.getStatus() == 4) {
            // 结题申请审核：通过->已结题(3)，驳回->执行中(1)
            targetStatus = (newStatus == 1) ? 3 : 1;
        } else {
            // 立项审核：通过->执行中(1)，驳回->已驳回(2)
            targetStatus = newStatus;
        }

        // 5. 更新项目状态
        projectInfoMapper.updateProjectStatus(project.getId(), targetStatus);
        
        // 5.5 如果审核通过，自动将项目负责人加入到项目成员表
        if (newStatus == 1 && project.getStatus() != 4) {
            com.acha.project.model.entity.ProjectMember member = new com.acha.project.model.entity.ProjectMember();
            member.setProjectId(project.getId());
            member.setUserId(project.getLeaderId());
            member.setMemberRole("项目负责人"); // 设置角色名称
            member.setJoinTime(new java.util.Date()); // 设置加入时间
            // 当需要恢复已退出的成员时，insertOrUpdateMember 中会对 del_flag 和 member_role 进行更新，因此不需要显式设置 delFlag=0（Mapper的SQL层会强制设为0）
            projectMemberMapper.insertOrUpdateMember(member);
        }

        // 6. 记录审核日志
        ProjectAuditLog auditLog = new ProjectAuditLog();
        auditLog.setProjectId(project.getId());
        auditLog.setModuleType(1); // 1-项目申报
        auditLog.setBusinessId(project.getId());
        auditLog.setOperatorId(operatorId);
        
        String action;
        if (project.getStatus() == 4) {
            action = (newStatus == 1) ? "结题审核通过" : "结题审核驳回";
        } else {
            action = (newStatus == 1) ? "审核通过" : "审核驳回";
        }
        auditLog.setAction(action);
        auditLog.setRemark(request.getRemark());
        
        projectAuditLogMapper.insertAuditLog(auditLog);
    }

    /**
     * 分页查询项目列表
     * @param request 项目查询请求DTO
     * @return 项目信息分页对象
     */
    @Override
    public Page<ProjectInfoVO> pageProjects(ProjectQueryRequestDTO request) {
        
        // 1. 获取当前登录用户
        LoginUserDTO currentUser = UserContext.get();
        if (currentUser == null) {
            throw new BusinessException(ErrorCode.NOT_LOGIN_ERROR);
        }

        // 2. 取出分页参数
        long limit = request.getPageSize();
        long current = request.getCurrent();
        long offset = (current - 1) * limit;

        Long userId = currentUser.getId();
        Integer role = currentUser.getRole();

        // 3. 手写SQL统计满足条件的总数
        long total = projectInfoMapper.countProjects(request, userId, role);

        // 4. 判断是否有数据，有则手写SQL查询记录 
        List<ProjectInfoVO> pList = new ArrayList<>();
        if (total > 0) {
            pList = projectInfoMapper.listProjectsByPage(request, userId, role, offset, limit);
        }

        // 5. 组装并返回带分页的 VO 列表
        Page<ProjectInfoVO> voPage = new Page<>(current, limit, total);
        voPage.setRecords(pList);

        return voPage;
    }

    /**
     * 获取项目详情
     * @param id 项目ID
     * @return 项目信息VO
     */
    @Override
    public com.acha.project.model.vo.project.ProjectInfoVO getProjectDetailById(Long id) {
        if (id == null || id <= 0) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "非法的项目ID");
        }
        com.acha.project.model.vo.project.ProjectInfoVO vo = projectInfoMapper.getProjectVOById(id);
        if (vo == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND_ERROR, "项目不存在或已被删除");
        }
        return vo;
    }

    /**
     * 删除项目
     * @param request 项目删除请求DTO
     * @return 是否删除成功
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean deleteProject(ProjectDeleteRequestDTO request) {
        if (request == null || request.getProjectId() == null) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "请求参数不能为空");
        }
        if (UserContext.get() == null || UserContext.get().getId() == null) {
            throw new BusinessException(ErrorCode.NOT_LOGIN_ERROR);
        }

        Long currentUserId = UserContext.get().getId();
        Integer role = UserContext.get().getRole();
        boolean isAdmin = role != null && role >= 1;

        ProjectInfo project = projectInfoMapper.getProjectById(request.getProjectId());
        if (project == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND_ERROR, "项目不存在");
        }

        boolean isLeader = currentUserId.equals(project.getLeaderId());
        if (!isAdmin && !isLeader) {
            throw new BusinessException(ErrorCode.NO_AUTH_ERROR, "仅项目负责人或管理员可删除项目");
        }

        Integer status = project.getStatus();
        if (!Integer.valueOf(0).equals(status) && !Integer.valueOf(2).equals(status)) {
            throw new BusinessException(ErrorCode.OPERATION_ERROR, "仅待审或驳回状态的项目可删除");
        }

        int rows = projectInfoMapper.logicalDeleteProject(project.getId());
        if (rows <= 0) {
            throw new BusinessException(ErrorCode.OPERATION_ERROR, "项目删除失败，请稍后重试");
        }

        ProjectAuditLog auditLog = new ProjectAuditLog();
        auditLog.setProjectId(project.getId());
        auditLog.setModuleType(1);
        auditLog.setBusinessId(project.getId());
        auditLog.setOperatorId(currentUserId);
        auditLog.setAction("项目删除");
        auditLog.setRemark(request.getDeleteReason());
        projectAuditLogMapper.insertAuditLog(auditLog);

        return true;
    }

    /**
     * 项目重提
     * @param request 项目重提请求DTO
     * @return 项目重提结果VO
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public ProjectResubmitVO resubmitProject(ProjectResubmitRequestDTO request) {
        if (request == null) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "请求参数不能为空");
        }
        if (UserContext.get() == null || UserContext.get().getId() == null) {
            throw new BusinessException(ErrorCode.NOT_LOGIN_ERROR);
        }

        Long currentUserId = UserContext.get().getId();

        ProjectInfo project = projectInfoMapper.getProjectById(request.getProjectId());
        if (project == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND_ERROR, "项目不存在");
        }

        boolean isLeader = currentUserId.equals(project.getLeaderId());
        if (!isLeader) {
            throw new BusinessException(ErrorCode.NO_AUTH_ERROR, "无权限操作该项目");
        }

        if (!Integer.valueOf(2).equals(project.getStatus())) {
            throw new BusinessException(ErrorCode.OPERATION_ERROR, "当前项目状态不允许重提");
        }

        int rows = projectInfoMapper.resubmitProject(
                request.getProjectId(),
                request.getProjectName(),
                request.getDescription(),
                request.getBudget()
        );
        if (rows <= 0) {
            throw new BusinessException(ErrorCode.OPERATION_ERROR, "重提失败，请稍后重试");
        }

        ProjectAuditLog auditLog = new ProjectAuditLog();
        auditLog.setProjectId(project.getId());
        auditLog.setModuleType(1);
        auditLog.setBusinessId(project.getId());
        auditLog.setOperatorId(currentUserId);
        auditLog.setAction("项目重提");
        auditLog.setRemark(request.getResubmitReason());
        projectAuditLogMapper.insertAuditLog(auditLog);

        ProjectResubmitVO vo = new ProjectResubmitVO();
        vo.setProjectId(project.getId());
        vo.setStatus(0);
        vo.setStatusText("申报待审");
        return vo;
    }

    /**
     * 项目结题
     * @param request 项目结题请求DTO
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void closeProject(ProjectCloseRequestDTO request) {
        if (request == null || request.getProjectId() == null) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "请求参数不能为空");
        }
        if (UserContext.get() == null || UserContext.get().getId() == null) {
            throw new BusinessException(ErrorCode.NOT_LOGIN_ERROR);
        }

        Long currentUserId = UserContext.get().getId();

        ProjectInfo project = projectInfoMapper.getProjectById(request.getProjectId());
        if (project == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND_ERROR, "项目不存在");
        }

        boolean isLeader = currentUserId.equals(project.getLeaderId());
        if (!isLeader) {
            throw new BusinessException(ErrorCode.NO_AUTH_ERROR, "仅项目负责人可提交结题申请");
        }

        if (!Integer.valueOf(1).equals(project.getStatus())) {
            throw new BusinessException(ErrorCode.OPERATION_ERROR, "仅执行中项目可提交结题申请");
        }

        // 检查是否存在未完成的任务
        try {
            List<ProjectTaskVO> tasks = projectTaskMapper.listTasksWithNamesByProjectId(project.getId());
            if (tasks != null) {
                for (ProjectTaskVO t : tasks) {
                    if (t != null && t.getStatus() != null && t.getStatus() != 2) {
                        throw new BusinessException(ErrorCode.OPERATION_ERROR, "存在未完成的任务，无法提交结题");
                    }
                }
            }
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.warn("检查未完成任务时出错，忽略并继续", e);
        }

        // 检查是否存在未审核的经费申请
        try {
            FundQueryRequestDTO fundQuery = new FundQueryRequestDTO();
            fundQuery.setStatus(0); // 待审批
            long pendingFunds = projectFundRecordMapper.countFunds(project.getId(), fundQuery);
            if (pendingFunds > 0) {
                throw new BusinessException(ErrorCode.OPERATION_ERROR, "存在未审核的经费申请，无法提交结题");
            }
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.warn("检查未审核经费申请时出错，忽略并继续", e);
        }

        // 检查是否存在未审核的成果验收申请
        try {
            // 使用 Mapper 的 selectCount 组合条件查询 status=0 的成果数
            QueryWrapper<ProjectAchievement> qw = new QueryWrapper<>();
            qw.eq("project_id", project.getId()).eq("status", 0);
            long pendingAchievements = projectAchievementMapper.selectCount(qw);
            if (pendingAchievements > 0) {
                throw new BusinessException(ErrorCode.OPERATION_ERROR, "存在未审核的成果验收申请，无法提交结题");
            }
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.warn("检查未审核成果时出错，忽略并继续", e);
        }

        // 发起结题申请，进入“结题待审”状态(4)
        int rows = projectInfoMapper.updateProjectStatus(project.getId(), 4);
        if (rows <= 0) {
            throw new BusinessException(ErrorCode.OPERATION_ERROR, "结题申请提交失败，请稍后重试");
        }

        ProjectAuditLog auditLog = new ProjectAuditLog();
        auditLog.setProjectId(project.getId());
        auditLog.setModuleType(1);
        auditLog.setBusinessId(project.getId());
        auditLog.setOperatorId(currentUserId);
        auditLog.setAction("发起结题申请");
        auditLog.setRemark(request.getCloseRemark());
        projectAuditLogMapper.insertAuditLog(auditLog);
    }
}