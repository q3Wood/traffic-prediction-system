package com.acha.project.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * 安全配置属性读取类
 * 对应 application.yml 中的 acha.security 前缀
 */
@Component
@ConfigurationProperties(prefix = "acha.security")
@Data 
public class SecurityProperties {
    /**
     * JWT 秘钥
     */
    private String jwtKey;

    /**
     * Token 过期时间 (小时)
     */
    private Integer tokenTtlHours = 24; 
}