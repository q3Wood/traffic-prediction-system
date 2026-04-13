package com.acha.project.controller;

import com.acha.project.common.BaseResponse;
import com.acha.project.model.dto.user.UserLoginRequestDTO;
import com.acha.project.model.dto.user.UserRegisterRequestDTO;
import com.acha.project.model.dto.user.UserDeleteRequestDTO;
import com.acha.project.model.dto.user.UserUpdateMyRequestDTO;
import com.acha.project.model.dto.user.UserUpdatePasswordRequestDTO;
import com.acha.project.model.dto.user.UserUpdateRoleRequestDTO;
import com.acha.project.model.vo.user.UserBatchRegisterVO;
import com.acha.project.model.vo.user.UserVO;
import com.acha.project.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;
import com.acha.project.model.dto.user.UserQueryRequestDTO;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/user")
@Tag(name = "用户管理", description = "用户注册、登录接口")
public class UserController {

    @Resource
    private UserService userService;

    /**
     * 用户注册
     *
     * @param request 注册请求体
     * @return 新用户 ID
     */
    @PostMapping("/register")
    @Operation(summary = "用户注册")
    // 关键点：@Valid 会自动根据 DTO 里的注解进行校验
    // 如果校验不通过，Spring 会自动抛出异常
    public BaseResponse<Long> userRegister(@RequestBody @Valid UserRegisterRequestDTO request) {
        // 1. 调用 Service 层逻辑
        long newUserId = userService.userRegister(
                request.getUsername(),
                request.getPassword(),
                request.getCheckPassword()
        );

        // 2. 返回统一的响应格式
        return BaseResponse.success(newUserId, "注册成功");
    }

    /**
     * 用户登录
     *
     * @param request       登录请求参数
     * @param httpServletRequest 请求上下文 (用来存 Session)
     * @return 脱敏后的用户信息
     */
    @PostMapping("/login")
    @Operation(summary = "用户登录")
    public BaseResponse<UserVO> userLogin(@RequestBody @Valid UserLoginRequestDTO request) {

        String username = request.getUsername();
        String password = request.getPassword();

        // 2. 调用 Service
        UserVO userVO = userService.userLogin(username, password);

        // 3. 返回成功
        return BaseResponse.success(userVO, "登录成功");
    }

    /**
     * 获取当前登录用户
     *
     * @return 这里的 UserVO 是从数据库查出来的最新版
     */
    @GetMapping("/current")
    @Operation(summary = "获取当前登录用户")
    public BaseResponse<UserVO> getLoginUser() {
        UserVO userVO = userService.getLoginUser();
        return BaseResponse.success(userVO, "获取当前登录用户成功");
    }

    /**
     * 用户注销
     *
     * @param request 请求上下文
     * @return 成功
     */
    @PostMapping("/logout")
    @Operation(summary = "用户注销")
    public BaseResponse<Boolean> userLogout(HttpServletRequest request) {
        String token = request.getHeader("Authorization");
        boolean result = userService.userLogout(token);
        return BaseResponse.success(result, "注销成功");
    }

    /**
     * 修改用户密码
     * @param request 包含旧密码、新密码等信息
     * @return 修改是否成功
     */
    @PostMapping("/update/password")
    @Operation(summary = "修改密码")
    public BaseResponse<Boolean> updatePassword(@RequestBody @Valid UserUpdatePasswordRequestDTO request) {
        boolean result = userService.updatePassword(
                request.getOldPassword(),
                request.getNewPassword(),
                request.getCheckPassword()
        );
        return BaseResponse.success(result, "修改密码成功");
    }

    /**
     * 更新个人信息
     *
     * @param request 请求参数
     * @return 是否更新成功
     */
    @PostMapping("/update")
    @Operation(summary = "更新个人信息")
    public BaseResponse<Boolean> updateUserInfo(@RequestBody @Valid UserUpdateMyRequestDTO request) {
        boolean result = userService.updateUserInfo(request);
        return BaseResponse.success(result, "更新个人信息成功");
    }

    /**
     * 修改用户角色
     * @param request 用户ID、新角色值
     * @return 修改是否成功
     */
    @PostMapping("/update/role")
    @Operation(summary = "修改用户角色 (管理员)")
    public BaseResponse<Boolean> updateUserRole(@RequestBody @Valid UserUpdateRoleRequestDTO request) {
        boolean result = userService.updateUserRole(request.getId(), request.getRole());
        return BaseResponse.success(result, "修改角色成功");
    }

    /**
     * 删除用户
     * @param request 用户ID
     * @return 是否删除成功
     */
    @PostMapping("/delete")
    @Operation(summary = "删除用户 (管理员)")
    public BaseResponse<Boolean> deleteUser(@RequestBody @Valid UserDeleteRequestDTO request) {
        boolean result = userService.deleteUser(request.getId());
        return BaseResponse.success(result, "删除用户成功");
    }

    /**
     * 管理员批量注册用户
     * @param file TXT文件，每行一条，格式为 学号,姓名
     * @return 批量注册的结果统计
     */
    @PostMapping("/batch/register")
    @Operation(summary = "管理员批量注册", description = "上传txt文件，按 学号,姓名 批量生成账号；默认密码=学号")
    public BaseResponse<UserBatchRegisterVO> batchRegisterByTxt(@RequestPart("file") MultipartFile file) {
        UserBatchRegisterVO result = userService.batchRegisterByTxt(file);
        return BaseResponse.success(result, "批量注册完成");
    }

    /**
     * 分页获取所有用户列表
     * @param request 分页与查询条件
     * @return 用户分页列表
     */
    @PostMapping("/list")
    @Operation(summary = "分页获取所有用户列表", description = "供管理员管理和普通用户组队搜索使用")
    public BaseResponse<Page<UserVO>> listAllUsers(@RequestBody UserQueryRequestDTO request) {
        Page<UserVO> userPage = userService.pageUsers(request);
        return BaseResponse.success(userPage, "分页获取用户列表成功");
    }
}