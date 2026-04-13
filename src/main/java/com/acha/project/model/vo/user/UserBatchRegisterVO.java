package com.acha.project.model.vo.user;

import lombok.Data;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

@Data
public class UserBatchRegisterVO implements Serializable {

    private static final long serialVersionUID = 1L;

    //总处理行数
    private Integer totalLines = 0;

    //有效行数
    private Integer validLines = 0;

    //成功注册数
    private Integer successCount = 0;

    //已存在/重复数
    private Integer existedCount = 0;

    //失败行数
    private Integer failedCount = 0;

    //失败详情列表
    private List<String> failedDetails = new ArrayList<>();
}
