package com.acha.project.mapper;

import com.acha.project.model.entity.ProjectFundRecord;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Param;

public interface ProjectFundRecordMapper extends BaseMapper<ProjectFundRecord> {
    
    int insertFundRecord(ProjectFundRecord record);

    ProjectFundRecord getFundRecordById(@Param("id") Long id);

    int updateFundRecordStatus(@Param("id") Long id, @Param("status") Integer status);

    Long getProjectLeaderIdByFundId(@Param("fundId") Long fundId);

    long countFunds(@Param("projectId") Long projectId, @Param("requestDTO") com.acha.project.model.dto.project.fund.FundQueryRequestDTO requestDTO);

    java.util.List<com.acha.project.model.vo.project.fund.FundVO> listFundsByPage(
            @Param("projectId") Long projectId,
            @Param("offset") long offset,
            @Param("limit") long limit,
            @Param("requestDTO") com.acha.project.model.dto.project.fund.FundQueryRequestDTO requestDTO
    );

    java.util.List<java.util.Map<String, Object>> sumApprovedGroupAll();

    java.util.List<java.util.Map<String, Object>> sumApprovedGroupByLeader(@Param("userId") Long userId);

    java.util.List<java.util.Map<String, Object>> sumApprovedGroupByMember(@Param("userId") Long userId);

    java.util.List<java.util.Map<String, Object>> sumApprovedGroupByUserAll(@Param("userId") Long userId);

    java.util.Map<String, Object> summaryAll();

    java.util.Map<String, Object> summaryByUserAll(@Param("userId") Long userId);

    java.util.Map<String, Object> summaryByLeader(@Param("userId") Long userId);

    java.util.Map<String, Object> summaryByMember(@Param("userId") Long userId);

        com.baomidou.mybatisplus.core.metadata.IPage<com.acha.project.model.vo.ProjectFundProjectVO> selectProjectsAll(
            com.baomidou.mybatisplus.extension.plugins.pagination.Page<?> page,
            @Param("keyword") String keyword
        );

        com.baomidou.mybatisplus.core.metadata.IPage<com.acha.project.model.vo.ProjectFundProjectVO> selectProjectsByUserAll(
            com.baomidou.mybatisplus.extension.plugins.pagination.Page<?> page,
            @Param("userId") Long userId,
            @Param("keyword") String keyword
        );

        com.baomidou.mybatisplus.core.metadata.IPage<com.acha.project.model.vo.ProjectFundProjectVO> selectProjectsByLeader(
            com.baomidou.mybatisplus.extension.plugins.pagination.Page<?> page,
            @Param("userId") Long userId,
            @Param("keyword") String keyword
        );

        com.baomidou.mybatisplus.core.metadata.IPage<com.acha.project.model.vo.ProjectFundProjectVO> selectProjectsByMember(
            com.baomidou.mybatisplus.extension.plugins.pagination.Page<?> page,
            @Param("userId") Long userId,
            @Param("keyword") String keyword
        );

            com.baomidou.mybatisplus.core.metadata.IPage<com.acha.project.model.vo.project.fund.FundVO> selectFundFlowAll(
            com.baomidou.mybatisplus.extension.plugins.pagination.Page<?> page,
            @Param("projectName") String projectName,
            @Param("fundType") String fundType,
            @Param("status") Integer status,
            @Param("startDate") String startDate,
            @Param("endDate") String endDate
    );

    com.baomidou.mybatisplus.core.metadata.IPage<com.acha.project.model.vo.project.fund.FundVO> selectFundFlowByUser(
            com.baomidou.mybatisplus.extension.plugins.pagination.Page<?> page,
            @Param("userId") Long userId,
            @Param("projectName") String projectName,
            @Param("fundType") String fundType,
            @Param("status") Integer status,
            @Param("startDate") String startDate,
            @Param("endDate") String endDate
    );

    /**
     * 获取项目的预算统计信息
     * @param projectId 项目ID
     * @return 项目预算统计数据
     */
    java.util.Map<String, Object> getProjectBudgetInfo(@Param("projectId") Long projectId);
}
