package com.acha.project.service.impl;

import com.acha.project.mapper.StatisticsMapper;
import com.acha.project.model.dto.statistics.StatisticsQueryRequestDTO;
import com.acha.project.model.vo.statistics.AchievementTrendVO;
import com.acha.project.model.vo.statistics.FundTrendVO;
import com.acha.project.model.vo.statistics.OverviewVO;
import com.acha.project.service.StatisticsService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import jakarta.annotation.Resource;
import java.util.List;

@Service
@Slf4j
public class StatisticsServiceImpl implements StatisticsService {

    @Resource
    private StatisticsMapper statisticsMapper;

    @Override
    /**
     * 获取系统数据总览
     * @param requestDTO 统计查询参数
     * @return 系统数据概述
     */
    public OverviewVO getOverview(StatisticsQueryRequestDTO requestDTO) {
        OverviewVO vo = statisticsMapper.getOverviewStatistic(requestDTO);
        if (vo == null) {
            vo = new OverviewVO();
        }
        return vo;
    }

    @Override
    /**
     * 获取经费控控趋势数据
     * @param requestDTO 统计查询参数
     * @return 经费趋势数据列表
     */
    public List<FundTrendVO> getFundTrend(StatisticsQueryRequestDTO requestDTO) {
        return statisticsMapper.getFundTrend(requestDTO);
    }

    @Override
    /**
     * 获取成果提交趋势数据
     * @param requestDTO 统计查询参数
     * @return 成果趋势数据列表
     */
    public List<AchievementTrendVO> getAchievementTrend(StatisticsQueryRequestDTO requestDTO) {
        return statisticsMapper.getAchievementTrend(requestDTO);
    }
}