package com.acha.project.service.impl;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.util.IdUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.crypto.digest.BCrypt;
import cn.hutool.json.JSONUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.acha.project.common.ErrorCode;
import com.acha.project.model.dto.user.UserQueryRequestDTO;
import com.acha.project.common.UserContext;
import com.acha.project.constant.RedisConstant;
import com.acha.project.constant.UserConstant;
import com.acha.project.exception.BusinessException;
import com.acha.project.config.SecurityProperties;
import com.acha.project.mapper.UserMapper;
import com.acha.project.model.dto.user.LoginUserDTO;
import com.acha.project.model.entity.User;
import com.acha.project.model.dto.user.UserUpdateMyRequestDTO; // 记得导入DTO
import com.acha.project.model.vo.user.UserBatchRegisterVO;
import com.acha.project.model.vo.user.UserVO;
import com.acha.project.service.UserService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.Objects;
import java.util.concurrent.TimeUnit;

/**
 * 用户服务实现类 (JWT + Redis + Hutool 版本)
 */
@Service
@Slf4j
public class UserServiceImpl extends ServiceImpl<UserMapper, User> implements UserService {

    @Resource
    private StringRedisTemplate stringRedisTemplate;

    @Resource
    private UserMapper userMapper;
    // 🧂 盐值：混在密码里，防止被彩虹表破解

    @Resource
    private SecurityProperties securityProperties;

    /**
     * 用户注册
     * @param username 用户名
     * @param password 密码
     * @param checkPassword 确认密码
     * @return 新注册用户ID
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public long userRegister(String username, String password, String checkPassword) {
        // 1. 基础校验
        if (StrUtil.hasBlank(username, password, checkPassword)) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "参数为空");
        }
        if (!password.equals(checkPassword)) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "两次密码不一致");
        }
        if (username.length() < 3) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "账号过短，至少 3 位");
        }
        if (password.length() < 6) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "密码过短，至少 6 位");
        }
        // 2. 检查账号重复
        // 使用 LambdaQueryWrapper，防止手写字段名拼错
        // LambdaQueryWrapper<User> queryWrapper = new LambdaQueryWrapper<>();
        // queryWrapper.eq(User::getUsername, username);
        // Long count = this.baseMapper.selectCount(queryWrapper);
        Long count = userMapper.countByUsername(username);
        if (count > 0) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "账号已存在");
        }

        // 3. 🔐 密码加密 (Hutool MD5)
        // 最终存进数据库的是：MD5(盐 + 原密码)
        String encryptPassword = BCrypt.hashpw(password);//DigestUtil.md5Hex(salt + userPassword);

        // 4. 插入数据
        User user = new User();
        user.setUsername(username);
        user.setPassword(encryptPassword); // 存密文
        user.setRealName("普通用户");
        user.setRole(0); // 默认 0-科研人员

        // boolean saveResult = this.save(user);
        int rows = userMapper.insertUser(user);
        if (rows <= 0) {
            throw new BusinessException(ErrorCode.SYSTEM_ERROR, "注册失败，数据库错误");
        }

        return user.getId();
    }

    /**
     * 用户登录
     * @param username 用户名
     * @param password 密码
     * @return 登录用户信息
     */
    @Override
    public UserVO userLogin(String username, String password) {
        // 1. 校验
        if (StrUtil.hasBlank(username, password)) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "参数为空");
        }
        if (username.length() < 3 || password.length() < 6) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "账号或密码错误");
        }

        // LambdaQueryWrapper<User> queryWrapper = new LambdaQueryWrapper<>();
        // queryWrapper.eq(User::getUsername, username);
        // User user = this.getOne(queryWrapper);
        User user = userMapper.selectByUsername(username);

        if (user == null) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "用户不存在或密码错误");
        }

        // 3. 🔐 校验密码
        // 把用户输入的密码同样加密一次，跟数据库里的密文比对

        if (!BCrypt.checkpw(password, user.getPassword())) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "用户不存在或密码错误");
        }

        // 4. 🎟️ 生成 Token (UUID 方案)
        // 优点：短小精悍、不浪费 Redis 内存、后端完全可控
        String token = IdUtil.simpleUUID();

        // 5. 💾 存入 Redis (RedisConstant.LOGIN_TOKEN_KEY + token => UserJSON)
        String redisKey = RedisConstant.LOGIN_TOKEN_KEY + token;
        
        // Hutool JSONUtil 对象转字符串
        user.setPassword(null);
        String userJson = JSONUtil.toJsonStr(user);
        
        // 存入 Redis，设置过期时间
        Integer ttl = securityProperties.getTokenTtlHours();
        stringRedisTemplate.opsForValue().set(
            redisKey,
            Objects.requireNonNull(userJson),
            ttl,
            TimeUnit.HOURS
        );
        // 保存 userId -> token 映射（用于管理员强制下线）
        String userIdKey = RedisConstant.LOGIN_USER_ID_KEY + user.getId();
        try {
            // 如果已存在旧 token，删除旧 token 的缓存
            String oldToken = stringRedisTemplate.opsForValue().get(userIdKey);
            if (StrUtil.isNotBlank(oldToken) && !oldToken.equals(token)) {
                stringRedisTemplate.delete(RedisConstant.LOGIN_TOKEN_KEY + oldToken);
            }
            stringRedisTemplate.opsForValue().set(userIdKey, token, ttl, TimeUnit.HOURS);
        } catch (Exception e) {
            log.warn("保存 userId->token 映射失败", e);
        }
        // 6. 返回 VO (包含 Token)
        UserVO userVO = new UserVO();
        BeanUtil.copyProperties(user, userVO); // Hutool 的 BeanUtil
        userVO.setToken(token); // 🚨 记得在 UserVO 里加这个字段！
        //System.out.println("登录成功，生成的 Token: " + userVO.getRole());
        return userVO;
    }

    /**
     * 获取登录用户信息
     * @return 登录用户信息下VO
     */
    @Override
    public UserVO getLoginUser() {
        // 1. 直接从 ThreadLocal 获取 (拦截器已经帮我们从 Redis 取出来放进去了)
        LoginUserDTO currentUser = UserContext.get();

        if (currentUser == null) {
            throw new BusinessException(ErrorCode.NOT_LOGIN_ERROR);
        }

        // 2. 兜底策略：建议再去数据库查一次最新状态
        // 防止用户在 Redis 缓存期间被管理员封号或修改了角色
        // User user = this.getById(currentUser.getId());
        User user = userMapper.selectUserById(currentUser.getId());
        if (user == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND_ERROR, "用户不存在");
        }

        // 3. 转 VO
        UserVO userVO = new UserVO();
        BeanUtil.copyProperties(user, userVO);
        return userVO;
    }

    /**
     * 用户登出
     * @param token 登录令牌
     * @return 是否登出成功
     */
    @Override
    public boolean userLogout(String token) {
        // 1. 校验 Token
        if (StrUtil.isNotBlank(token) && token.startsWith(UserConstant.TOKEN_PREFIX)) {
            // 2. 去除 Bearer 前缀
            token = token.substring( UserConstant.TOKEN_PREFIX.length());
            String redisKey = RedisConstant.LOGIN_TOKEN_KEY + token;
            stringRedisTemplate.delete(redisKey);
            return true;
        }
        return false;
    }

    /**
     * 更新用户密码
     * @param oldPassword 旧密码
     * @param newPassword 新密码
     * @param checkPassword 确认密码
     * @return 是否更新成功
     */
    @Override
    public boolean updatePassword(String oldPassword, String newPassword, String checkPassword) {
        // 1. 校验参数
        LoginUserDTO currentUser = UserContext.get();
        if (currentUser == null) {
            throw new BusinessException(ErrorCode.NOT_LOGIN_ERROR);
        }
        if (StrUtil.hasBlank(oldPassword, newPassword, checkPassword)) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "参数不能为空");
        }
        if (!newPassword.equals(checkPassword)) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "两次新密码不一致");
        }
        if (newPassword.length() < 6) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "新密码长度不能少于 6 位");
        }

        // 2. 查询数据库最新信息
        // User user = this.getById(currentUser.getId());
        User user = userMapper.selectUserById(currentUser.getId());
        if (user == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND_ERROR, "用户不存在");
        }

        // 3. 校验旧密码
        if (!BCrypt.checkpw(oldPassword, user.getPassword())) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "旧密码错误");
        }

        // 4. 加密新密码并更新
        String encryptPassword = BCrypt.hashpw(newPassword);
        user.setPassword(encryptPassword);
        
        // boolean updateResult = this.updateById(user);
        int rows = userMapper.updateUser(user);
        if (rows <= 0) {
            throw new BusinessException(ErrorCode.SYSTEM_ERROR, "修改密码失败");
        }

        // 5. 修改密码成功后，强制清除 Token
        try {
            // 直接从 UserContext 获取 Token，不需要再去解析 Request 了
            String token = currentUser.getToken();
            if (StrUtil.isNotBlank(token)) {
                String redisKey = RedisConstant.LOGIN_TOKEN_KEY + token;
                stringRedisTemplate.delete(redisKey);
            }
        } catch (Exception e) {
            log.error("修改密码后清除Token失败", e);
        }
        
        return true;
    }

    /**
     * 更新用户信息
     * @param request 用户信息更新请求
     * @return 是否更新成功
     */
    @Override
    public boolean updateUserInfo(UserUpdateMyRequestDTO request) {
        // 1. 获取当前登录用户
        LoginUserDTO currentUser = UserContext.get();
        if (currentUser == null) {
            throw new BusinessException(ErrorCode.NOT_LOGIN_ERROR);
        }

        // 2. 补全更新对象
        User user = new User();
        user.setId(currentUser.getId());
        // Hutool: DTO -> Entity，会自动忽略 null 值
        // 注意：前端如果想清空某个字段，不要传 null，而应该传空字符串 ""
        BeanUtil.copyProperties(request, user);
// boolean result = this.updateById(user);
        int rows = userMapper.updateUser(user);
        if (rows <= 0) {
            throw new BusinessException(ErrorCode.SYSTEM_ERROR, "更新用户信息失败");
        }
        
        return true;
    }

    /**
     * 更新用户角色
     * @param id 用户ID
     * @param role 新角色
     * @return 是否更新成功
     */
    @Override
    public boolean updateUserRole(Long id, Integer role) {
        // 1. 校验参数
        if (id == null || role == null) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "参数不能为空");
        }
        if (role < 0 || role > 2) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "角色值不合法");
        }

        LoginUserDTO currentUser = UserContext.get();
        if (currentUser == null || currentUser.getRole() < 1) {
            throw new BusinessException(ErrorCode.NO_AUTH_ERROR, "只有管理员可以修改用户角色");
        }
        // 2. 获取用户
        User user = userMapper.selectUserById(id);
        if (user == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND_ERROR, "用户不存在");
        }

        // 普通管理员(1)不能操作超级管理员，也不能授予超级管理员
        if (currentUser.getRole() == 1) {
            if (Objects.equals(user.getRole(), 2)) {
                throw new BusinessException(ErrorCode.NO_AUTH_ERROR, "普通管理员不能修改超级管理员角色");
            }
            if (role == 2) {
                throw new BusinessException(ErrorCode.NO_AUTH_ERROR, "普通管理员不能授予超级管理员角色");
            }
        }
       
        // 3. 更新角色
        user.setRole(role);
        int rows = userMapper.updateUser(user);
        if (rows <= 0) {
            throw new BusinessException(ErrorCode.SYSTEM_ERROR, "更新用户角色失败");
        }
        // 更新角色成功后，尝试强制删除对应用户的 token（如果在线）
        try {
            kickOutUser(id);
        } catch (Exception e) {
            log.warn("更新角色后强制下线失败", e);
        }
        
        return true;

    }

    /**
     * 强制踢人下线 (内部复用)
     */
    private void kickOutUser(Long userId) {
        try {
            String userIdKey = RedisConstant.LOGIN_USER_ID_KEY + userId;
            String tokenToDelete = stringRedisTemplate.opsForValue().get(userIdKey);
            if (StrUtil.isNotBlank(tokenToDelete)) {
                stringRedisTemplate.delete(RedisConstant.LOGIN_TOKEN_KEY + tokenToDelete);
                stringRedisTemplate.delete(userIdKey);
            }
        } catch (Exception e) {
            log.warn("强制用户下线失败, userId: {}", userId, e);
        }
    }

    /**
     * 删除用户
     * @param id 用户ID
     * @return 是否删除成功
     */
    @Override
    public boolean deleteUser(Long id) {
        if (id == null || id <= 0) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "用户ID不合法");
        }

        LoginUserDTO currentUser = UserContext.get();
        if (currentUser == null || currentUser.getRole() < 1) {
            throw new BusinessException(ErrorCode.NO_AUTH_ERROR, "只有管理员可以删除用户");
        }

        if (Objects.equals(currentUser.getId(), id)) {
            throw new BusinessException(ErrorCode.OPERATION_ERROR, "不允许删除当前登录账号");
        }

        User targetUser = userMapper.selectUserById(id);
        if (targetUser == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND_ERROR, "用户不存在");
        }

        // 普通管理员(1)不能删除超级管理员(2)
        if (currentUser.getRole() == 1 && Objects.equals(targetUser.getRole(), 2)) {
            throw new BusinessException(ErrorCode.NO_AUTH_ERROR, "普通管理员不能删除超级管理员");
        }

        int rows = userMapper.logicalDeleteUser(id);
        if (rows <= 0) {
            throw new BusinessException(ErrorCode.SYSTEM_ERROR, "删除用户失败");
        }

        return true;
    }

    /**
     * 批量注册用户
     * @param file TXT文件
     * @return 批量注册结果
     */
    @Override
    public UserBatchRegisterVO batchRegisterByTxt(MultipartFile file) {
        LoginUserDTO currentUser = UserContext.get();
        if (currentUser == null || currentUser.getRole() < 1) {
            throw new BusinessException(ErrorCode.NO_AUTH_ERROR, "只有管理员可以批量注册");
        }

        if (file == null || file.isEmpty()) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "请上传txt文件");
        }

        String originalName = file.getOriginalFilename();
        if (StrUtil.isBlank(originalName) || !originalName.toLowerCase().endsWith(".txt")) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "仅支持txt文件");
        }

        UserBatchRegisterVO result = new UserBatchRegisterVO();
        HashSet<String> usernameSetInFile = new HashSet<>();

        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(file.getInputStream(), StandardCharsets.UTF_8))) {

            String line;
            //行号
            int lineNo = 0;
            while ((line = reader.readLine()) != null) {
                lineNo++;
                String trimmed = line == null ? "" : line.trim();
                if (trimmed.isEmpty()) {
                    continue;
                }

                result.setTotalLines(result.getTotalLines() + 1);

                String normalized = trimmed.replace('，', ',').replace('\t', ',');
                String[] parts = normalized.split(",");
                if (parts.length < 2) {
                    result.setFailedCount(result.getFailedCount() + 1);
                    result.getFailedDetails().add("第" + lineNo + "行格式错误，需为：学号,姓名");
                    continue;
                }

                String studentId = parts[0] == null ? "" : parts[0].trim();
                String realName = parts[1] == null ? "" : parts[1].trim();

                if (StrUtil.hasBlank(studentId, realName)) {
                    result.setFailedCount(result.getFailedCount() + 1);
                    result.getFailedDetails().add("第" + lineNo + "行学号或姓名为空");
                    continue;
                }

                if (studentId.length() < 3) {
                    result.setFailedCount(result.getFailedCount() + 1);
                    result.getFailedDetails().add("第" + lineNo + "行学号长度需至少3位");
                    continue;
                }

                result.setValidLines(result.getValidLines() + 1);

                if (usernameSetInFile.contains(studentId)) {
                    result.setExistedCount(result.getExistedCount() + 1);
                    result.getFailedDetails().add("第" + lineNo + "行学号重复（文件内）：" + studentId);
                    continue;
                }
                usernameSetInFile.add(studentId);

                Long exists = userMapper.countByUsername(studentId);
                if (exists != null && exists > 0) {
                    result.setExistedCount(result.getExistedCount() + 1);
                    result.getFailedDetails().add("第" + lineNo + "行学号已存在：" + studentId);
                    continue;
                }

                User user = new User();
                user.setUsername(studentId);
                user.setPassword(BCrypt.hashpw(studentId));
                user.setRealName(realName);
                user.setRole(0);

                int rows = userMapper.insertUser(user);
                if (rows <= 0) {
                    result.setFailedCount(result.getFailedCount() + 1);
                    result.getFailedDetails().add("第" + lineNo + "行注册失败：" + studentId);
                    continue;
                }

                result.setSuccessCount(result.getSuccessCount() + 1);
            }
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("批量注册解析失败", e);
            throw new BusinessException(ErrorCode.SYSTEM_ERROR, "批量注册失败，请检查文件格式");
        }

        return result;
    }

    /**
     * 查询全部用户列表
     * @return 用户信息列表
     */
    @Override
    public java.util.List<UserVO> listAllUsers() {
        // 1. 权限校验
        LoginUserDTO currentUser = UserContext.get();
        if (currentUser == null || currentUser.getRole() == 0) { // 假设0是普通用户，无权查看
           throw new BusinessException(ErrorCode.NO_AUTH_ERROR, "无权查看用户列表");
        }
        
        // 2. 查询所有用户 (XML)
        java.util.List<User> userList = userMapper.selectAllUsers();
        
        // 3. 转 VO 列表
        return BeanUtil.copyToList(userList, UserVO.class);
    }

    /**
     * 分页查询用户列表
     * @param request 用户查询请求DTO
     * @return 用户分页列表
     */
    @Override
    public Page<UserVO> pageUsers(UserQueryRequestDTO request) {
        // 1. 权限校验：只要登录就可以查看(因为普通科研人员需要搜索其他人拉入项目组)
        LoginUserDTO currentUser = UserContext.get();
        if (currentUser == null) {
            throw new BusinessException(ErrorCode.NOT_LOGIN_ERROR, "请先登录");
        }

        // 2. 取出分页参数
        long limit = request.getPageSize();
        long current = request.getCurrent();
        long offset = (current - 1) * limit;

        // 3. 手写SQL统计满足条件的总记录数 (对应Mapper中的 countUsers)
        long total = this.baseMapper.countUsers(request, currentUser.getId());

        // 4. 判断是否有数据，有则手写SQL查询记录 (对应Mapper中的 listUsersByPage)
        java.util.List<User> userList = new java.util.ArrayList<>();
        if (total > 0) {
            userList = this.baseMapper.listUsersByPage(request, currentUser.getId(), offset, limit);
        }

        // 5. 组装并返回带分页的 VO 列表
        Page<UserVO> voPage = new Page<>(current, limit, total);
        voPage.setRecords(BeanUtil.copyToList(userList, UserVO.class));

        return voPage;
    }
}