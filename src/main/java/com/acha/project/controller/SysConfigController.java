package com.acha.project.controller;

import com.acha.project.common.BaseResponse;
import com.acha.project.common.ErrorCode;
import com.acha.project.model.entity.SysConfig;
import com.acha.project.model.vo.SysConfigVO;
import com.acha.project.service.SysConfigService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import jakarta.annotation.Resource;
import java.util.List;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/config")
@Tag(name = "系统配置", description = "字典/配置查询接口")
public class SysConfigController {

    @Resource
    private SysConfigService sysConfigService;

    /**
     * 根据配置键获取字典项列表
     * @param key 配置键名콢：fund_type, achievement_type等
     * @return 返回字典项列表
     */
    @GetMapping("/list")
    @Operation(summary = "获取字典项列表", description = "根据 configKey（如 fund_type, achievement_type）返回可用字典项")
    public BaseResponse<List<SysConfigVO>> listByKey(@RequestParam("key") String key) {
        List<SysConfig> list = sysConfigService.listByKey(key);
        List<SysConfigVO> voList = list.stream().map(s -> {
            SysConfigVO vo = new SysConfigVO();
            vo.setId(s.getId());
            vo.setConfigKey(s.getConfigKey());
            vo.setConfigLabel(s.getConfigLabel());
            vo.setConfigValue(s.getConfigValue());
            vo.setStatus(s.getStatus());
            vo.setSortOrder(s.getSortOrder());
            return vo;
        }).collect(Collectors.toList());
        return BaseResponse.success(voList);
    }

    /**
     * 新增字典项
     * @param request 字典项请求幅，包含配置键、标签、值、排序等信息
     * @return 返回是否成功
     */
    @PostMapping
    @Operation(summary = "新增字典项")
    public BaseResponse<Boolean> create(@RequestBody @Validated com.acha.project.model.dto.config.SysConfigRequestDTO request) {
        com.acha.project.model.entity.SysConfig e = new com.acha.project.model.entity.SysConfig();
        e.setConfigKey(request.getConfigKey());
        e.setConfigLabel(request.getConfigLabel());
        e.setConfigValue(request.getConfigValue());
        e.setSortOrder(request.getSortOrder());
        e.setStatus(request.getStatus());
        boolean ok = sysConfigService.saveConfig(e);
        return BaseResponse.success(ok);
    }

    /**
     * 更新字典项
     * @param request 字典项请求幅，字段id不能为NULL
     * @return 返回是否成功
     */
    @PutMapping
    @Operation(summary = "更新字典项")
    public BaseResponse<Boolean> update(@RequestBody @Validated com.acha.project.model.dto.config.SysConfigRequestDTO request) {
        if (request.getId() == null) return BaseResponse.error(ErrorCode.PARAMS_ERROR.getCode(),"id 不能为空");
        com.acha.project.model.entity.SysConfig e = new com.acha.project.model.entity.SysConfig();
        e.setId(request.getId());
        e.setConfigKey(request.getConfigKey());
        e.setConfigLabel(request.getConfigLabel());
        e.setConfigValue(request.getConfigValue());
        e.setSortOrder(request.getSortOrder());
        e.setStatus(request.getStatus());
        boolean ok = sysConfigService.updateConfig(e);
        return BaseResponse.success(ok);
    }

    /**
     * 删除字典项
     * @param id 字典项ID
     * @return 返回是否成功
     */
    @DeleteMapping("/{id}")
    @Operation(summary = "删除字典项")
    public BaseResponse<Boolean> delete(@PathVariable("id") Long id) {
        boolean ok = sysConfigService.deleteConfig(id);
        return BaseResponse.success(ok);
    }

    /**
     * 获取所有配置键
     * @return 返回配置键列表
     */
    @GetMapping("/keys")
    @Operation(summary = "获取所有配置键")
    public BaseResponse<java.util.List<String>> keys() {
        java.util.List<String> keys = sysConfigService.listAllKeys();
        return BaseResponse.success(keys);
    }
}
