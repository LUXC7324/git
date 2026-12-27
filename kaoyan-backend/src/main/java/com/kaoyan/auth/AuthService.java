package com.kaoyan.auth;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.kaoyan.common.BusinessException;
import com.kaoyan.user.User;
import com.kaoyan.user.UserMapper;
import com.kaoyan.user.dto.AuthResponse;
import com.kaoyan.user.dto.LoginRequest;
import com.kaoyan.user.dto.RegisterRequest;
import com.kaoyan.user.dto.UserVO;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

@Service
public class AuthService {

    private final UserMapper userMapper;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public AuthService(UserMapper userMapper, PasswordEncoder passwordEncoder, JwtService jwtService) {
        this.userMapper = userMapper;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
    }

    public AuthResponse register(RegisterRequest request) {
        String username = request.username().trim();
        if (username.length() < 3 || username.length() > 20) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "用户名长度需为 3-20 位");
        }
        User existing = findByUsername(username);
        if (existing != null) {
            throw new BusinessException(HttpStatus.CONFLICT, "用户名已存在，请换一个");
        }

        LocalDateTime now = LocalDateTime.now();
        User user = new User();
        user.setUsername(username);
        user.setPassword(passwordEncoder.encode(request.password()));
        String nickname = request.nickname() == null ? "" : request.nickname().trim();
        user.setNickname(nickname.isEmpty() ? username : nickname);
        user.setRole("USER");
        user.setStatus(1);
        user.setCreatedAt(now);
        user.setUpdatedAt(now);
        userMapper.insert(user);

        return buildAuthResponse(user);
    }

    public AuthResponse login(LoginRequest request) {
        String username = request.username().trim();
        User user = findByUsername(username);
        if (user == null || !passwordEncoder.matches(request.password(), user.getPassword())) {
            throw new BusinessException(HttpStatus.UNAUTHORIZED, "用户名或密码错误");
        }
        if (!Integer.valueOf(1).equals(user.getStatus())) {
            throw new BusinessException(HttpStatus.FORBIDDEN, "账号已被禁用，请联系管理员");
        }
        return buildAuthResponse(user);
    }

    public UserVO currentUser() {
        return UserVO.from(currentUserEntity());
    }

    /**
     * 返回当前登录用户实体，供个人中心、档案等业务模块复用。
     */
    public User currentUserEntity() {
        String username = currentUsername();
        User user = findByUsername(username);
        if (user == null || !Integer.valueOf(1).equals(user.getStatus())) {
            throw new BusinessException(HttpStatus.UNAUTHORIZED, "未登录或登录已过期");
        }
        return user;
    }

    public String currentUsername() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null
                || !authentication.isAuthenticated()
                || authentication instanceof AnonymousAuthenticationToken) {
            throw new BusinessException(HttpStatus.UNAUTHORIZED, "未登录或登录已过期");
        }
        return authentication.getName();
    }

    private User findByUsername(String username) {
        return userMapper.selectOne(
                new LambdaQueryWrapper<User>().eq(User::getUsername, username)
        );
    }

    private AuthResponse buildAuthResponse(User user) {
        String token = jwtService.generateToken(user.getUsername(), user.getRole());
        return new AuthResponse(token, UserVO.from(user));
    }
}
