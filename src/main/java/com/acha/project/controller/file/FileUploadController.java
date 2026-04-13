package com.acha.project.controller.file;

import com.acha.project.common.BaseResponse;
import com.acha.project.common.ErrorCode;
import com.acha.project.utils.AliOssUtil;

import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.InputStream;
import java.io.OutputStream;
import java.net.URLEncoder;
import java.util.UUID;

@RestController
@RequestMapping("/file")
public class FileUploadController {

    @Autowired
    private AliOssUtil aliOssUtil; // 注入工具类

    @PostMapping("/upload")
    public BaseResponse<String> uploadFile(@RequestParam("file") MultipartFile file) {
        try {
            // 1. 生成文件名
            String originalFilename = file.getOriginalFilename();
            String fileName = UUID.randomUUID().toString().replace("-", "") 
                            + originalFilename.substring(originalFilename.lastIndexOf("."));

            // 2. 调用工具类上传 (传入路径名和文件流)
            String url = aliOssUtil.uploadFile("achievements/" + fileName, file.getInputStream());

            return BaseResponse.success(url);
        } catch (Exception e) {
            return BaseResponse.error(ErrorCode.SYSTEM_ERROR.getCode(), "上传失败");
        }
    }

    /**
     * 上传用户头像
     * @param file 头像文件
     */
    @PostMapping("/upload/avatar")
    public BaseResponse<String> uploadAvatar(@RequestParam("file") MultipartFile file) {
        try {
            // 1. 验证文件类型
            String originalFilename = file.getOriginalFilename();
            String extension = originalFilename.substring(originalFilename.lastIndexOf(".")).toLowerCase();
            if (!extension.matches("\\.(jpg|jpeg|png|gif|webp)$")) {
                return BaseResponse.error(ErrorCode.PARAMS_ERROR.getCode(), "仅支持jpg、png、gif、webp格式");
            }

            // 2. 生成文件名
            String fileName = "avatar_" + UUID.randomUUID().toString().replace("-", "") + extension;

            // 3. 调用工具类上传
            String url = aliOssUtil.uploadFile("avatars/" + fileName, file.getInputStream());

            return BaseResponse.success(url);
        } catch (Exception e) {
            return BaseResponse.error(ErrorCode.SYSTEM_ERROR.getCode(), "头像上传失败");
        }
    }

    /**
     * 下载成果附件
     * @param fileUrl 完整文件 URL 或对象名称（例如：achievements/xxx.pdf）
     */
    @GetMapping("/download")
    public void downloadFile(@RequestParam("fileUrl") String fileUrl, HttpServletResponse response) {
        try {
            // 提取对象名称（如果传入的是完整 URL）
            String objectName = extractObjectName(fileUrl);
            
            // 获取文件流
            InputStream inputStream = aliOssUtil.downloadFile(objectName);

            // 设置响应头
            response.setContentType("application/octet-stream");
            String filename = objectName.substring(objectName.lastIndexOf("/") + 1);
            response.setHeader("Content-Disposition", 
                "attachment; filename=" + URLEncoder.encode(filename, "UTF-8"));

            // 输出到响应
            OutputStream outputStream = response.getOutputStream();
            byte[] buffer = new byte[1024];
            int len;
            while ((len = inputStream.read(buffer)) > 0) {
                outputStream.write(buffer, 0, len);
            }
            outputStream.flush();
            inputStream.close();
        } catch (Exception e) {
            response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
        }
    }

    /**
     * 从完整 URL 中提取对象名称
     * 例如：https://bucket.oss-cn.../achievements/xxx.pdf -> achievements/xxx.pdf
     */
    private String extractObjectName(String fileUrl) {
        // 如果是完整 URL，提取路径部分
        if (fileUrl.startsWith("https://") || fileUrl.startsWith("http://")) {
            int lastSlashIndex = fileUrl.lastIndexOf('/');
            int thirdSlashIndex = fileUrl.indexOf('/', 8); // 跳过 "https://"
            return fileUrl.substring(thirdSlashIndex + 1);
        }
        // 如果已经是对象名称，直接返回
        return fileUrl;
    }
}