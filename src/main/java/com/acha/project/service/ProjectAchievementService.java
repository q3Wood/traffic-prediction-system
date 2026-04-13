package com.acha.project.service;

import com.acha.project.model.dto.project.achievement.AchievementAddRequestDTO;
import com.acha.project.model.dto.project.achievement.AchievementAuditRequestDTO;
import com.acha.project.model.dto.project.achievement.AchievementUpdateRequestDTO;
import com.acha.project.model.dto.project.achievement.AchievementDeleteRequestDTO;
import com.acha.project.model.dto.project.achievement.AchievementFlowQueryDTO;
import com.acha.project.model.dto.project.achievement.AchievementDetailQueryDTO;
import com.acha.project.model.entity.ProjectAchievement;
import com.acha.project.model.vo.ProjectAchievementVO;
import com.acha.project.model.vo.AchievementStatVO;
import com.acha.project.model.vo.ProjectAchievementStatVO;
import com.acha.project.model.vo.AchievementDetailVO;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.acha.project.common.PageRequest;
import com.baomidou.mybatisplus.extension.service.IService;
import java.util.List;

public interface ProjectAchievementService extends IService<ProjectAchievement> {

    /**
     * 提交成果
     *
     * @param requestDTO 提交成果信息
     * @return 提交成功返回成果的id
     */
    Long submitAchievement(AchievementAddRequestDTO requestDTO);

    /**
     * 审核验收成果
     *
     * @param requestDTO 审核信息
     * @return 审核是否成功
     */
    boolean auditAchievement(AchievementAuditRequestDTO requestDTO);

    /**
     * 更新被驳回的成果提交（重新提交）
     *
     * @param requestDTO 更新参数（包含被驳回成果的ID）
     * @return 是否更新成功
     */
    boolean updateAchievement(AchievementUpdateRequestDTO requestDTO);

    /**
     * 删除被驳回的成果提交
     *
     * @param requestDTO 删除参数（包含被驳回成果的ID）
     * @return 是否删除成功
     */
    boolean deleteAchievement(AchievementDeleteRequestDTO requestDTO);

    /**
     * 分页查询某项目下的所有成果 (联合查询提交人姓名)
     *
     * @param projectId 项目ID
     * @param request 分页请求及其它查询条件
     * @return 包含成果列表的分页结果
     */
    Page<ProjectAchievementVO> listAchievementsByPage(
            Long projectId, PageRequest request);

    // ========== 成果统计相关方法 ==========

    /**
     * 管理员：按成果类型统计系统内所有成果
     */
    List<AchievementStatVO> sumAchievementsByTypeAll();

    /**
     * 某人：其负责或参与的所有项目中的成果（按类型汇总）
     */
    List<AchievementStatVO> sumAchievementsByTypeByUserAll(Long userId);

    /**
     * 某人：其负责的所有项目中的成果（按类型汇总）
     */
    List<AchievementStatVO> sumAchievementsByTypeByLeader(Long userId);

    /**
     * 某人：作为成员但非负责人的项目中的成果（按类型汇总）
     */
    List<AchievementStatVO> sumAchievementsByTypeByMember(Long userId);

    /**
     * 分页查询：所有项目的成果统计
     */
    Page<ProjectAchievementStatVO> pageProjectsWithAchievementStatsAll(Page<?> page);

    /**
     * 分页查询：某人负责或参与的项目成果统计
     */
    Page<ProjectAchievementStatVO> pageProjectsWithAchievementStatsByUserAll(Page<?> page, Long userId);

    /**
     * 分页查询：某人负责的项目成果统计
     */
    Page<ProjectAchievementStatVO> pageProjectsWithAchievementStatsByLeader(Page<?> page, Long userId);

    /**
     * 分页查询：某人作为成员但非负责人的项目成果统计
     */
    Page<ProjectAchievementStatVO> pageProjectsWithAchievementStatsByMember(Page<?> page, Long userId);

    // ========== 成果流水查询相关方法 ==========

    /**
     * 管理员：全局成果流水分页查询（条件筛选）
     */
    Page<ProjectAchievementVO> pageAchievementFlowAll(Page<?> page, AchievementFlowQueryDTO queryDTO);

    /**
     * 用户：成果流水分页查询（自己负责/参与的项目 + 自己的成果提交）
     */
    Page<ProjectAchievementVO> pageAchievementFlowByUser(Page<?> page, Long userId, AchievementFlowQueryDTO queryDTO);

    // ========== 用户成果查询相关方法 ==========

    /**
     * 查询：某人提交的所有成果（包含所有状态，分页+过滤）
     */
    Page<AchievementDetailVO> pageMyAllAchievements(Page<?> page, Long userId, AchievementDetailQueryDTO queryDTO);

    /**
     * 查询：某人参与或主导的项目中的成果（分页+过滤，可选包含自己的提交）
     */
    Page<AchievementDetailVO> pageProjectAchievementsByUser(Page<?> page, Long userId, AchievementDetailQueryDTO queryDTO);
}

