package com.acha.project.utils;

import java.io.InputStream;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import com.aliyun.oss.OSS;
import com.aliyun.oss.OSSClientBuilder;


@Component
public class AliOssUtil {

    // 自动从 yml 读取配置
    @Value("${aliyun.oss.endpoint}")
    private String endpoint;
    @Value("${aliyun.oss.accessKeyId}")
    private String accessKeyId;
    @Value("${aliyun.oss.accessKeySecret}")
    private String accessKeySecret;
    @Value("${aliyun.oss.bucketName}")
    private String bucketName;

    public String uploadFile(String objectName, InputStream in) throws Exception {
        // 使用通用的 OSSClient 构造方式，避免依赖 V4 特有类
        OSS ossClient = new OSSClientBuilder().build(endpoint, accessKeyId, accessKeySecret);

        try {
            ossClient.putObject(bucketName, objectName, in);
            // 拼接并返回完整 URL
            return "https://" + bucketName + "." + endpoint.replace("https://", "") + "/" + objectName;
        } finally {
            if (ossClient != null) {
                ossClient.shutdown();
            }
        }
    }

    /**
     * 从阿里云 OSS 下载文件
     * @param objectName 对象名称（例如：achievements/xxx.pdf）
     * @return 文件输入流
     */
    public InputStream downloadFile(String objectName) throws Exception {
        OSS ossClient = new OSSClientBuilder().build(endpoint, accessKeyId, accessKeySecret);
        try {
            return ossClient.getObject(bucketName, objectName).getObjectContent();
        } catch (Exception e) {
            if (ossClient != null) {
                ossClient.shutdown();
            }
            throw e;
        }
    }
}