package com.acha.project.service;

public interface BackupService {
    /**
     * 导出核心表为 SQL 文本
     * @return 完整 SQL 文本
     */
    String exportSql();
}
