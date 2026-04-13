package com.acha.project.service.impl;

import com.acha.project.model.entity.SysConfig;
import com.acha.project.mapper.SysConfigMapper;
import com.acha.project.service.SysConfigService;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.springframework.stereotype.Service;

import jakarta.annotation.Resource;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

@Service
public class SysConfigServiceImpl extends ServiceImpl<SysConfigMapper, SysConfig> implements SysConfigService {

    @Resource
    private SysConfigMapper sysConfigMapper;

    @Override
    /**
     * 根据配置键获取字典项列表
     * @param configKey 配置键
     * @return 字典项列表
     */
    public List<SysConfig> listByKey(String configKey) {
        QueryWrapper<SysConfig> qw = new QueryWrapper<>();
        qw.eq("config_key", configKey).eq("status", 1).orderByAsc("sort_order");
        return sysConfigMapper.selectList(qw);
    }

    @Override
    /**
     * 新增字典项
     * @param sysConfig 字典项信息
     * @return 是否保存成功
     */
    public boolean saveConfig(SysConfig sysConfig) {
        return this.save(sysConfig);
    }

    @Override
    /**
     * 更新字典项
     * @param sysConfig 字典项信息
     * @return 是否更新成功
     */
    public boolean updateConfig(SysConfig sysConfig) {
        return this.updateById(sysConfig);
    }

    @Override
    /**
     * 删除字典项
     * @param id 字典项ID
     * @return 是否删除成功
     */
    public boolean deleteConfig(Long id) {
        return this.removeById(id);
    }

    @Override
    /**
     * 获取所有配置键列表
     * @return 配置键列表
     */
    public List<String> listAllKeys() {
        QueryWrapper<SysConfig> qw = new QueryWrapper<>();
        qw.select("distinct config_key").eq("status", 1);
        List<Object> objs = sysConfigMapper.selectObjs(qw);
        return objs.stream().filter(Objects::nonNull).map(Object::toString).collect(Collectors.toList());
    }
}
