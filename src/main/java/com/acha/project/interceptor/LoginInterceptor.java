package com.acha.project.interceptor;

import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONUtil;

import com.acha.project.common.BaseResponse;
import com.acha.project.common.ErrorCode;
import com.acha.project.common.UserContext;
import com.acha.project.config.SecurityProperties;
import com.acha.project.constant.RedisConstant;
import com.acha.project.constant.UserConstant;
import com.acha.project.model.dto.user.LoginUserDTO;
import com.acha.project.model.entity.User;

import jakarta.annotation.Resource;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;

import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.lang.NonNull;
import org.springframework.lang.Nullable;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import java.util.concurrent.TimeUnit;

/**
 * 登录拦截器 (UUID Token + Redis 版本)
 */
@Component
@Slf4j
public class LoginInterceptor implements HandlerInterceptor {

    @Resource
    private StringRedisTemplate stringRedisTemplate;

    @Resource
    private SecurityProperties securityProperties;

    @Override
    public boolean preHandle(@NonNull HttpServletRequest request, @NonNull HttpServletResponse response, @NonNull Object handler) throws Exception {
        String token = request.getHeader(UserConstant.TOKEN_HEADER);

        if (StrUtil.isBlank(token) || !token.startsWith(UserConstant.TOKEN_PREFIX)) {
            returnUnauthorized(response, "Token 格式错误或为空，请重新登录");
            return false;
        }

        token = token.substring(UserConstant.TOKEN_PREFIX.length()); 
        String redisKey = RedisConstant.LOGIN_TOKEN_KEY + token;
        String userJson = stringRedisTemplate.opsForValue().get(redisKey);

        if (StrUtil.isBlank(userJson)) {
            returnUnauthorized(response, "Token 已过期或无效，请重新登录");
            return false;
        }

        User user = JSONUtil.toBean(userJson, User.class);

        LoginUserDTO loginUserDTO = new LoginUserDTO();
        loginUserDTO.setId(user.getId());
        loginUserDTO.setUsername(user.getUsername());
        loginUserDTO.setRealName(user.getRealName());
        loginUserDTO.setRole(user.getRole());
        loginUserDTO.setToken(token); 

        // 可选加强：校验当前 token 是否为该 userId 的映射 token，防止旧 token 在被踢后仍可用
        try {
            String userIdKey = RedisConstant.LOGIN_USER_ID_KEY + user.getId();
            String mappedToken = stringRedisTemplate.opsForValue().get(userIdKey);
            // 若映射为空或不匹配，则视为已被强制下线
            if (mappedToken == null || !mappedToken.equals(token)) {
                returnUnauthorized(response, "Token 已失效或被强制下线，请重新登录");
                return false;
            }
        } catch (Exception e) {
            // 遇到 Redis 等问题时降级为宽松模式，仍允许通过（避免因 Redis 问题导致全部请求失败）
            log.warn("校验 userId->token 映射时发生异常，降级放行", e);
        }

        UserContext.set(loginUserDTO);

        Integer ttl = securityProperties.getTokenTtlHours();
        stringRedisTemplate.expire(redisKey, ttl, TimeUnit.HOURS);

        return true; 
    }

    @Override
    public void afterCompletion(@NonNull HttpServletRequest request, @NonNull HttpServletResponse response, @NonNull Object handler,@Nullable Exception ex) throws Exception {
        UserContext.remove();
    }

    private void returnUnauthorized(HttpServletResponse response, String message) throws Exception {
        response.setStatus(401);
        response.setContentType("application/json;charset=utf-8");
        String json = JSONUtil.toJsonStr(BaseResponse.error(ErrorCode.NOT_LOGIN_ERROR.getCode(), message));
        response.getWriter().write(json);
    }
}