package com.acha.project.controller;

import com.acha.project.service.BackupService;
import jakarta.annotation.Resource;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

@RestController
@RequestMapping("/backup")
public class BackupController {

    @Resource
    private BackupService backupService;

    /**
     * 导出数据库备份SQL文件
     * @param response HTTP响应，用于下载SQL文件
     * @throws Exception 导出过程中发生的异常
     */
    @GetMapping("/export-sql")
    public void exportSql(HttpServletResponse response) throws Exception {
        String sql = backupService.exportSql();
        String filename = "backup_" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss")) + ".sql";
        response.setContentType("application/sql;charset=UTF-8");
        response.setHeader("Content-Disposition", "attachment; filename=\"" + filename + "\"");
        byte[] bytes = sql.getBytes(StandardCharsets.UTF_8);
        response.setContentLength(bytes.length);
        try (OutputStream out = response.getOutputStream()) {
            out.write(bytes);
            out.flush();
        }
    }
}
