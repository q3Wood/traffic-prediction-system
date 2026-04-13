package com.acha.project.service;

import com.acha.project.model.entity.SysConfig;
import java.util.List;

public interface SysConfigService {

    /**
     * 根据配置键获取字典项列表
     * @param configKey 配置键(如fund_type, achievement_type等)
     * @return 字典项列表
     */
    List<SysConfig> listByKey(String configKey);

    /**
     * 新增字典项
     * @param sysConfig 字典项信息
     * @return 是否保存成功
     */
    boolean saveConfig(SysConfig sysConfig);

    /**
     * 更新字典项
     * @param sysConfig 字典项信息
     * @return 是否更新成功
     */
    boolean updateConfig(SysConfig sysConfig);

    /**
     * 删除字典项
     * @param id 字典项ID
     * @return 是否删除成功
     */
    boolean deleteConfig(Long id);

    /**
     * 获取所有配置键列表
     * @return 配置键列表
     */
    java.util.List<String> listAllKeys();

}
