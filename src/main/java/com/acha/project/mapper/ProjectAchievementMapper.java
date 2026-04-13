package com.acha.project.mapper;

import com.acha.project.model.entity.ProjectAchievement;
import com.acha.project.model.vo.ProjectAchievementVO;
import com.acha.project.model.vo.AchievementStatVO;
import com.acha.project.model.vo.ProjectAchievementStatVO;
import com.acha.project.model.vo.AchievementDetailVO;
import com.acha.project.model.dto.project.achievement.AchievementFlowQueryDTO;
import com.acha.project.model.dto.project.achievement.AchievementDetailQueryDTO;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Param;
import java.util.List;

/**
 * 科研项目成果表数据库操作接口
 */
public interface ProjectAchievementMapper extends BaseMapper<ProjectAchievement> {

    /**
     * 查询项目状态并校验用户是否为该项目成员或负责人
     * @param projectId 项目ID
     * @param userId 用户ID
     * @return 返回项目状态(如果不是成员或项目不存在则返回null)
     */
    Integer checkProjectStatusForMember(@Param("projectId") Long projectId, @Param("userId") Long userId);

    /**
     * 根据成果ID查询其对应项目的负责人ID
     * @param achievementId 成果ID
     * @return 负责人ID
     */
    Long getProjectLeaderIdByAchievementId(@Param("achievementId") Long achievementId);

    /**
     * 查询指定项目下的成果列表（带分页和提交人姓名左连接）
     */
    List<ProjectAchievementVO> listAchievementsWithSubmitterName(
            @Param("projectId") Long projectId, 
            @Param("offset") long offset, 
            @Param("limit") long limit
    );

    /**
     * 查询指定项目下的成果总数
     */
    long countAchievements(@Param("projectId") Long projectId);

    int updateAchievementStatus(@Param("id") Long id, @Param("status") Integer status);

    ProjectAchievement getAchievementById(@Param("id") Long id);

    // ========== 成果统计相关方法 ==========

    /**
     * 管理员：按成果类型统计系统内所有成果
     */
    List<AchievementStatVO> sumAchievementsByTypeAll();

    /**
     * 某人：其负责或参与的所有项目中的成果（按类型汇总）
     */
    List<AchievementStatVO> sumAchievementsByTypeByUserAll(@Param("userId") Long userId);

    /**
     * 某人：其负责的所有项目中的成果（按类型汇总）
     */
    List<AchievementStatVO> sumAchievementsByTypeByLeader(@Param("userId") Long userId);

    /**
     * 某人：作为成员但非负责人的项目中的成果（按类型汇总）
     */
    List<AchievementStatVO> sumAchievementsByTypeByMember(@Param("userId") Long userId);

    /**
     * 分页查询：所有项目的成果统计
     */
    List<ProjectAchievementStatVO> selectProjectsWithAchievementStatsAll(
            @Param("offset") long offset, 
            @Param("limit") long limit
    );

    /**
     * 统计所有项目数（用于分页）
     */
    Long countProjectsForAchievementStats();

    /**
     * 分页查询：某人负责或参与的项目成果统计
     */
    List<ProjectAchievementStatVO> selectProjectsWithAchievementStatsByUserAll(
            @Param("userId") Long userId,
            @Param("offset") long offset, 
            @Param("limit") long limit
    );

    /**
     * 统计某人负责或参与的项目数（用于分页）
     */
    Long countProjectsForAchievementStatsByUserAll(@Param("userId") Long userId);

    /**
     * 分页查询：某人负责的项目成果统计
     */
    List<ProjectAchievementStatVO> selectProjectsWithAchievementStatsByLeader(
            @Param("userId") Long userId,
            @Param("offset") long offset, 
            @Param("limit") long limit
    );

    /**
     * 统计某人负责的项目数（用于分页）
     */
    Long countProjectsForAchievementStatsByLeader(@Param("userId") Long userId);

    /**
     * 分页查询：某人作为成员但非负责人的项目成果统计
     */
    List<ProjectAchievementStatVO> selectProjectsWithAchievementStatsByMember(
            @Param("userId") Long userId,
            @Param("offset") long offset, 
            @Param("limit") long limit
    );

    /**
     * 统计某人作为成员但非负责人的项目数（用于分页）
     */
    Long countProjectsForAchievementStatsByMember(@Param("userId") Long userId);

    // ========== 成果流水查询相关方法 ==========

    /**
     * 管理员：全局成果流水分页查询（条件筛选）
     */
    List<ProjectAchievementVO> selectAchievementFlowAll(@Param("queryDTO") AchievementFlowQueryDTO queryDTO);

    /**
     * 统计全局成果流水总数（用于分页）
     */
    Long countAchievementFlowAll(@Param("queryDTO") AchievementFlowQueryDTO queryDTO);

    /**
     * 用户：成果流水分页查询（自己负责/参与的项目 + 自己的成果提交）
     */
    List<ProjectAchievementVO> selectAchievementFlowByUser(
            @Param("userId") Long userId,
            @Param("queryDTO") AchievementFlowQueryDTO queryDTO
    );

    /**
     * 统计用户成果流水总数（用于分页）
     */
    Long countAchievementFlowByUser(@Param("userId") Long userId, @Param("queryDTO") AchievementFlowQueryDTO queryDTO);

    // ========== 用户成果查询相关方法 ==========

    /**
     * 查询：某人提交的所有成果（包含所有状态，分页+过滤）
     */
    List<AchievementDetailVO> selectMyAllAchievements(
            @Param("userId") Long userId,
            @Param("queryDTO") AchievementDetailQueryDTO queryDTO
    );

    /**
     * 统计：某人提交的所有成果总数（包含所有状态）
     */
    Long countMyAllAchievements(@Param("userId") Long userId, @Param("queryDTO") AchievementDetailQueryDTO queryDTO);

    /**
     * 查询：某人参与或主导的项目中的成果（分页+过滤，可选包含自己的提交）
     */
    List<AchievementDetailVO> selectProjectAchievementsByUser(
            @Param("userId") Long userId,
            @Param("queryDTO") AchievementDetailQueryDTO queryDTO
    );

    /**
     * 统计：某人参与或主导的项目中的成果总数
     */
    Long countProjectAchievementsByUser(@Param("userId") Long userId, @Param("queryDTO") AchievementDetailQueryDTO queryDTO);
}


