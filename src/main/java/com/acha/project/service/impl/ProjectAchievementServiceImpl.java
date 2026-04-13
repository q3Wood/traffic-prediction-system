package com.acha.project.service.impl;

import com.acha.project.common.ErrorCode;
import com.acha.project.common.UserContext;
import com.acha.project.exception.BusinessException;
import com.acha.project.mapper.ProjectAchievementMapper;
import com.acha.project.model.dto.project.achievement.AchievementAddRequestDTO;
import com.acha.project.model.dto.project.achievement.AchievementAuditRequestDTO;
import com.acha.project.model.dto.project.achievement.AchievementUpdateRequestDTO;
import com.acha.project.model.dto.project.achievement.AchievementDeleteRequestDTO;
import com.acha.project.model.dto.project.achievement.AchievementFlowQueryDTO;
import com.acha.project.model.dto.project.achievement.AchievementDetailQueryDTO;
import com.acha.project.model.entity.ProjectAchievement;
import com.acha.project.model.entity.ProjectAuditLog;
import com.acha.project.mapper.ProjectAuditLogMapper;
import com.acha.project.model.dto.user.LoginUserDTO;
import com.acha.project.model.vo.ProjectAchievementVO;
import com.acha.project.model.vo.AchievementStatVO;
import com.acha.project.model.vo.ProjectAchievementStatVO;
import com.acha.project.model.vo.AchievementDetailVO;
import com.acha.project.service.ProjectAchievementService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.acha.project.common.PageRequest;
import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;


@Service
public class ProjectAchievementServiceImpl extends ServiceImpl<ProjectAchievementMapper, ProjectAchievement>
        implements ProjectAchievementService {

    @Autowired
    private ProjectAuditLogMapper projectAuditLogMapper;

    // 提交成果
    /**
     * 提交项目成果
     * @param requestDTO 成果提交请求DTO
     * @return 成果ID
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long submitAchievement(AchievementAddRequestDTO requestDTO) {
        if (requestDTO == null) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "请求参数为空");
        }

        // 1. 获取当前登录用户
        Long currentUserId = UserContext.get().getId();

        // 2. 权限与前置校验：是否存在该项目且该用户是成员/负责人，且项目处于执行中(1)
        Integer projectStatus = this.baseMapper.checkProjectStatusForMember(requestDTO.getProjectId(), currentUserId);
        if (projectStatus == null) {
            throw new BusinessException(ErrorCode.NO_AUTH_ERROR, "您不是该项目成员或该项目不存在");
        }
        if (projectStatus != 1) { // 1-执行中
            throw new BusinessException(ErrorCode.OPERATION_ERROR, "只有执行中的项目才能提交成果");
        }

        // 3. 构造实体并拷贝属性
        ProjectAchievement achievement = new ProjectAchievement();
        BeanUtils.copyProperties(requestDTO, achievement);
        
        // 3. 补充系统字段
        achievement.setSubmitterId(currentUserId);
        // 0-待验收 
        achievement.setStatus(0);

        // 4. 插入数据库
        boolean result = this.save(achievement);
        if (!result) {
            throw new BusinessException(ErrorCode.SYSTEM_ERROR, "成果提交失败，数据库异常");
        }

        // 5. 插入流水表记录
        ProjectAuditLog auditLog = new ProjectAuditLog();
        auditLog.setProjectId(requestDTO.getProjectId());
        auditLog.setModuleType(3); // 3-成果验收
        auditLog.setBusinessId(achievement.getId());
        auditLog.setOperatorId(currentUserId);
        auditLog.setAction("提交成果");
        auditLog.setRemark("成果初次提交待审");
        projectAuditLogMapper.insertAuditLog(auditLog);

        return achievement.getId();
    }

    // 审核成果
    /**
     * 审核项目成果
     * @param requestDTO 成果审核请求DTO
     * @return 审核是否成功
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean auditAchievement(AchievementAuditRequestDTO requestDTO) {
        if (requestDTO == null) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "请求参数为空");
        }

        Long achievementId = requestDTO.getId();
        Integer status = requestDTO.getStatus();

        if (status != 1 && status != 2) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "非法的审核状态");
        }

        // 1. 检查成果是否存在
        ProjectAchievement achievement = this.getById(achievementId);
        if (achievement == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND_ERROR, "成果不存在");
        }

        // 2. 判断成果状态是否允许审核 (必须是 0 待验收)
        if (achievement.getStatus() != 0) {
            throw new BusinessException(ErrorCode.OPERATION_ERROR, "该成果已被审核，不能重复操作");
        }

        // 3. 权限校验：获取当前用户
        LoginUserDTO currentUser = UserContext.get();
        Long currentUserId = currentUser.getId();
        Integer role = currentUser.getRole();

        // 4. 找出项目的负责人
        Long leaderId = this.baseMapper.getProjectLeaderIdByAchievementId(achievementId);
        if (leaderId == null) {
            throw new BusinessException(ErrorCode.SYSTEM_ERROR, "成果对应的项目数据异常");
        }

        // 5. 判断权限：只有该项目的负责人，或者角色 >= 1 (管理员) 的人才可以验收
        boolean hasAuth = currentUserId.equals(leaderId) || (role != null && role >= 1);
        if (!hasAuth) {
            throw new BusinessException(ErrorCode.NO_AUTH_ERROR, "您不是该项目负责人或管理员，无权验收");
        }

        // 6. 更新状态
        achievement.setStatus(status);
        boolean updateResult = this.updateById(achievement);
        
        if (!updateResult) {
            throw new BusinessException(ErrorCode.SYSTEM_ERROR, "审核失败");
        }

        // 7. 写入审计流水表
        String actionName = (status == 1) ? "验收通过" : "验收打回";
        ProjectAuditLog auditLog = new ProjectAuditLog();
        auditLog.setProjectId(achievement.getProjectId());
        auditLog.setModuleType(3); // 3-成果验收
        auditLog.setBusinessId(achievementId);
        auditLog.setOperatorId(currentUserId);
        auditLog.setAction(actionName);
        auditLog.setRemark(requestDTO.getRemark());
        projectAuditLogMapper.insertAuditLog(auditLog);

        return true;
    }

    /**
     * 更新项目成果
     * @param requestDTO 成果更新请求DTO
     * @return 更新是否成功
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean updateAchievement(AchievementUpdateRequestDTO requestDTO) {
        if (requestDTO == null || requestDTO.getAchievementId() == null) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "更新参数为空");
        }

        Long achievementId = requestDTO.getAchievementId();
        Long currentUserId = UserContext.get().getId();

        // 1. 查询原成果记录
        ProjectAchievement achievement = this.getById(achievementId);
        if (achievement == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND_ERROR, "成果不存在");
        }

        // 2. 检查权限：只能更新自己的成果
        if (!achievement.getSubmitterId().equals(currentUserId)) {
            throw new BusinessException(ErrorCode.NO_AUTH_ERROR, "只能更新自己的成果");
        }

        // 3. 检查状态：只能更新被驳回状态的成果（status=2）
        if (achievement.getStatus() != 2) {
            throw new BusinessException(ErrorCode.OPERATION_ERROR, "只能更新被驳回的成果，当前状态无法更新");
        }

        // 4. 更新成果记录
        achievement.setTitle(requestDTO.getTitle());
        achievement.setAchievementType(requestDTO.getAchievementType());
        achievement.setQualityGrade(requestDTO.getQualityGrade());
        achievement.setFileUrl(requestDTO.getFileUrl());
        achievement.setStatus(0); // 重置为待验收状态
        
        if (!this.updateById(achievement)) {
            throw new BusinessException(ErrorCode.SYSTEM_ERROR, "成果记录更新失败");
        }

        // 5. 插入审计日志
        ProjectAuditLog auditLog = new ProjectAuditLog();
        auditLog.setProjectId(achievement.getProjectId());
        auditLog.setModuleType(3); // 成果验收
        auditLog.setBusinessId(achievementId);
        auditLog.setOperatorId(currentUserId);
        auditLog.setAction("重新提交成果");
        auditLog.setRemark("调整标题: " + requestDTO.getTitle() + "，成果类型: " + requestDTO.getAchievementType());
        projectAuditLogMapper.insertAuditLog(auditLog);

        return true;
    }

    /**
     * 删除项目成果
     * @param requestDTO 成果删除请求DTO
     * @return 删除是否成功
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean deleteAchievement(AchievementDeleteRequestDTO requestDTO) {
        if (requestDTO == null || requestDTO.getAchievementId() == null) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "删除参数为空");
        }

        Long achievementId = requestDTO.getAchievementId();
        Long currentUserId = UserContext.get().getId();

        // 1. 查询成果记录
        ProjectAchievement achievement = this.getById(achievementId);
        if (achievement == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND_ERROR, "成果不存在");
        }

        // 2. 检查权限：只能删除自己的成果
        if (!achievement.getSubmitterId().equals(currentUserId)) {
            throw new BusinessException(ErrorCode.NO_AUTH_ERROR, "只能删除自己的成果");
        }

        // 3. 检查状态：只能删除被驳回状态的成果（status=2）
        if (achievement.getStatus() != 2) {
            throw new BusinessException(ErrorCode.OPERATION_ERROR, "只能删除被驳回的成果，当前状态无法删除");
        }

        // 4. 执行删除
        boolean deleteResult = this.removeById(achievementId);
        if (!deleteResult) {
            throw new BusinessException(ErrorCode.SYSTEM_ERROR, "成果记录删除失败");
        }

        // 5. 插入审计日志
        ProjectAuditLog auditLog = new ProjectAuditLog();
        auditLog.setProjectId(achievement.getProjectId());
        auditLog.setModuleType(3); // 成果验收
        auditLog.setBusinessId(achievementId);
        auditLog.setOperatorId(currentUserId);
        auditLog.setAction("删除被驳回的成果");
        auditLog.setRemark("提交人删除了标题为 " + achievement.getTitle() + " 的被驳回成果");
        projectAuditLogMapper.insertAuditLog(auditLog);

        return true;
    }

    // 分页查询成果列表
    /**
     * 分页查询项目成果列表
     * @param projectId 项目ID
     * @param request 分页请求
     * @return 分页成果列表
     */
    @Override
    public Page<ProjectAchievementVO> listAchievementsByPage(
            Long projectId, PageRequest request) {
        
        if (projectId == null || projectId <= 0) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "项目ID非法");
        }

        // 1. 获取分页参数 (手写 SQL 分页，通过 LIMIT 和 OFFSET 实现)
        long current = request.getCurrent();
        long size = request.getPageSize();
        long offset = (current - 1) * size;

        // 2. 先查是否存在数据总和
        long total = this.baseMapper.countAchievements(projectId);
        
        Page<ProjectAchievementVO> pageResult 
            = new Page<>(current, size, total);
        
        if (total == 0) {
            return pageResult; // 没有记录直接返回空页
        }

        // 3. 查出当前页的明细 
        List<ProjectAchievementVO> records = this.baseMapper.listAchievementsWithSubmitterName(projectId, offset, size);
        pageResult.setRecords(records);

        return pageResult;
    }

    // ========== 成果统计相关方法实现 ==========

    /**
     * 统计全部成果按类型分类
     * @return 成果类型统计列表
     */
    @Override
    public List<AchievementStatVO> sumAchievementsByTypeAll() {
        return this.baseMapper.sumAchievementsByTypeAll();
    }

    /**
     * 统计指定用户全部成果按类型分类
     * @param userId 用户ID
     * @return 成果类型统计列表
     */
    @Override
    public List<AchievementStatVO> sumAchievementsByTypeByUserAll(Long userId) {
        if (userId == null) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "用户ID不能为空");
        }
        return this.baseMapper.sumAchievementsByTypeByUserAll(userId);
    }

    /**
     * 统计用户作为项目负责人的成果按类型分类
     * @param userId 项目负责人ID
     * @return 成果类型统计列表
     */
    @Override
    public List<AchievementStatVO> sumAchievementsByTypeByLeader(Long userId) {
        if (userId == null) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "用户ID不能为空");
        }
        return this.baseMapper.sumAchievementsByTypeByLeader(userId);
    }

    /**
     * 统计用户作为项目成员的成果按类型分类
     * @param userId 项目成员ID
     * @return 成果类型统计列表
     */
    @Override
    public List<AchievementStatVO> sumAchievementsByTypeByMember(Long userId) {
        if (userId == null) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "用户ID不能为空");
        }
        return this.baseMapper.sumAchievementsByTypeByMember(userId);
    }

    /**
     * 分页查询全部项目成果统计
     * @param page 分页参数
     * @return 项目成果统计分页列表
     */
    @Override
    public Page<ProjectAchievementStatVO> pageProjectsWithAchievementStatsAll(Page<?> page) {
        if (page == null) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "分页参数不能为空");
        }

        long offset = (page.getCurrent() - 1) * page.getSize();
        long limit = page.getSize();

        // 查询数据总数
        Long total = this.baseMapper.countProjectsForAchievementStats();
        
        Page<ProjectAchievementStatVO> result = new Page<>(page.getCurrent(), page.getSize(), total);
        
        if (total > 0) {
            List<ProjectAchievementStatVO> records = 
                this.baseMapper.selectProjectsWithAchievementStatsAll(offset, limit);
            result.setRecords(records);
        }
        
        return result;
    }

    /**
     * 分页查询指定用户项目成果统计
     * @param page 分页参数
     * @param userId 用户ID
     * @return 项目成果统计分页列表
     */
    @Override
    public Page<ProjectAchievementStatVO> pageProjectsWithAchievementStatsByUserAll(Page<?> page, Long userId) {
        if (page == null || userId == null) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "分页或用户参数不能为空");
        }

        long offset = (page.getCurrent() - 1) * page.getSize();
        long limit = page.getSize();

        // 查询数据总数
        Long total = this.baseMapper.countProjectsForAchievementStatsByUserAll(userId);
        
        Page<ProjectAchievementStatVO> result = new Page<>(page.getCurrent(), page.getSize(), total);
        
        if (total > 0) {
            List<ProjectAchievementStatVO> records = 
                this.baseMapper.selectProjectsWithAchievementStatsByUserAll(userId, offset, limit);
            result.setRecords(records);
        }
        
        return result;
    }

    /**
     * 分页查询用户作为负责人的项目成果统计
     * @param page 分页参数
     * @param userId 项目负责人ID
     * @return 项目成果统计分页列表
     */
    @Override
    public Page<ProjectAchievementStatVO> pageProjectsWithAchievementStatsByLeader(Page<?> page, Long userId) {
        if (page == null || userId == null) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "分页或用户参数不能为空");
        }

        long offset = (page.getCurrent() - 1) * page.getSize();
        long limit = page.getSize();

        // 查询数据总数
        Long total = this.baseMapper.countProjectsForAchievementStatsByLeader(userId);
        
        Page<ProjectAchievementStatVO> result = new Page<>(page.getCurrent(), page.getSize(), total);
        
        if (total > 0) {
            List<ProjectAchievementStatVO> records = 
                this.baseMapper.selectProjectsWithAchievementStatsByLeader(userId, offset, limit);
            result.setRecords(records);
        }
        
        return result;
    }

    /**
     * 分页查询用户作为成员的项目成果统计
     * @param page 分页参数
     * @param userId 项目成员ID
     * @return 项目成果统计分页列表
     */
    @Override
    public Page<ProjectAchievementStatVO> pageProjectsWithAchievementStatsByMember(Page<?> page, Long userId) {
        if (page == null || userId == null) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "分页或用户参数不能为空");
        }

        long offset = (page.getCurrent() - 1) * page.getSize();
        long limit = page.getSize();

        // 查询数据总数
        Long total = this.baseMapper.countProjectsForAchievementStatsByMember(userId);
        
        Page<ProjectAchievementStatVO> result = new Page<>(page.getCurrent(), page.getSize(), total);
        
        if (total > 0) {
            List<ProjectAchievementStatVO> records = 
                this.baseMapper.selectProjectsWithAchievementStatsByMember(userId, offset, limit);
            result.setRecords(records);
        }
        
        return result;
    }

    /**
     * 分页查询全部成果审核流水
     * @param page 分页参数
     * @param queryDTO 查询条件
     * @return 成果审核流水分页列表
     */
    @Override
    public Page<ProjectAchievementVO> pageAchievementFlowAll(Page<?> page, AchievementFlowQueryDTO queryDTO) {
        if (page == null || queryDTO == null) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "分页或查询参数不能为空");
        }

        long offset = (page.getCurrent() - 1) * page.getSize();
        long limit = page.getSize();

        // 查询数据总数
        Long total = this.baseMapper.countAchievementFlowAll(queryDTO);
        
        Page<ProjectAchievementVO> result = new Page<>(page.getCurrent(), page.getSize(), total);
        
        if (total > 0) {
            // 创建参数Map，包含分页和过滤参数
            queryDTO.setOffset(offset);
            queryDTO.setLimit(limit);
            List<ProjectAchievementVO> records = 
                this.baseMapper.selectAchievementFlowAll(queryDTO);
            result.setRecords(records);
        }
        
        return result;
    }

    /**
     * 分页查询指定用户成果审核流水
     * @param page 分页参数
     * @param userId 用户ID
     * @param queryDTO 查询条件
     * @return 成果审核流水分页列表
     */
    @Override
    public Page<ProjectAchievementVO> pageAchievementFlowByUser(Page<?> page, Long userId, AchievementFlowQueryDTO queryDTO) {
        if (page == null || userId == null || queryDTO == null) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "分页、用户或查询参数不能为空");
        }

        long offset = (page.getCurrent() - 1) * page.getSize();
        long limit = page.getSize();

        // 查询数据总数
        Long total = this.baseMapper.countAchievementFlowByUser(userId, queryDTO);
        
        Page<ProjectAchievementVO> result = new Page<>(page.getCurrent(), page.getSize(), total);
        
        if (total > 0) {
            // 创建参数对象，包含用户ID、分页和过滤参数
            queryDTO.setOffset(offset);
            queryDTO.setLimit(limit);
            List<ProjectAchievementVO> records = 
                this.baseMapper.selectAchievementFlowByUser(userId, queryDTO);
            result.setRecords(records);
        }
        
        return result;
    }

    /**
     * 分页查询用户全部成果详情
     * @param page 分页参数
     * @param userId 用户ID
     * @param queryDTO 查询条件
     * @return 成果详情分页列表
     */
    @Override
    public Page<AchievementDetailVO> pageMyAllAchievements(Page<?> page, Long userId, AchievementDetailQueryDTO queryDTO) {
        if (page == null || userId == null || queryDTO == null) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "分页、用户或查询参数不能为空");
        }

        long offset = (page.getCurrent() - 1) * page.getSize();
        long limit = page.getSize();

        // 查询数据总数
        Long total = this.baseMapper.countMyAllAchievements(userId, queryDTO);
        
        Page<AchievementDetailVO> result = new Page<>(page.getCurrent(), page.getSize(), total);
        
        if (total > 0) {
            queryDTO.setOffset(offset);
            queryDTO.setLimit(limit);
            List<AchievementDetailVO> records = 
                this.baseMapper.selectMyAllAchievements(userId, queryDTO);
            result.setRecords(records);
        }
        
        return result;
    }

    /**
     * 分页查询用户项目成果详情
     * @param page 分页参数
     * @param userId 用户ID
     * @param queryDTO 查询条件
     * @return 成果详情分页列表
     */
    @Override
    public Page<AchievementDetailVO> pageProjectAchievementsByUser(Page<?> page, Long userId, AchievementDetailQueryDTO queryDTO) {
        if (page == null || userId == null || queryDTO == null) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "分页、用户或查询参数不能为空");
        }

        long offset = (page.getCurrent() - 1) * page.getSize();
        long limit = page.getSize();

        // 查询数据总数
        Long total = this.baseMapper.countProjectAchievementsByUser(userId, queryDTO);
        
        Page<AchievementDetailVO> result = new Page<>(page.getCurrent(), page.getSize(), total);
        
        if (total > 0) {
            queryDTO.setOffset(offset);
            queryDTO.setLimit(limit);
            List<AchievementDetailVO> records = 
                this.baseMapper.selectProjectAchievementsByUser(userId, queryDTO);
            result.setRecords(records);
        }
        
        return result;
    }
}
