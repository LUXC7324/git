package com.kaoyan.profile;

import com.kaoyan.auth.AuthService;
import com.kaoyan.common.BusinessException;
import com.kaoyan.profile.dto.ChangePasswordRequest;
import com.kaoyan.user.User;
import com.kaoyan.user.UserMapper;
import com.kaoyan.user.dto.UserVO;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDateTime;

@Service
public class ProfileService {

    private final AuthService authService;
    private final UserMapper userMapper;
    private final PasswordEncoder passwordEncoder;
    private final FileStorageService fileStorageService;

    public ProfileService(
            AuthService authService,
            UserMapper userMapper,
            PasswordEncoder passwordEncoder,
            FileStorageService fileStorageService
    ) {
        this.authService = authService;
        this.userMapper = userMapper;
        this.passwordEncoder = passwordEncoder;
        this.fileStorageService = fileStorageService;
    }

    public UserVO updateProfile(String nickname) {
        User user = authService.currentUserEntity();
        String name = nickname == null ? "" : nickname.trim();
        if (name.isEmpty()) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "昵称不能为空");
        }
        if (name.length() > 20) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "昵称不能超过20个字符");
        }
        if (name.equals(user.getNickname())) {
            return UserVO.from(user);
        }
        user.setNickname(name);
        user.setUpdatedAt(LocalDateTime.now());
        userMapper.updateById(user);
        return UserVO.from(user);
    }

    public void changePassword(ChangePasswordRequest request) {
        User user = authService.currentUserEntity();
        if (!passwordEncoder.matches(request.oldPassword(), user.getPassword())) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "原密码不正确");
        }
        if (request.newPassword().equals(request.oldPassword())) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "新密码不能与原密码相同");
        }
        user.setPassword(passwordEncoder.encode(request.newPassword()));
        user.setUpdatedAt(LocalDateTime.now());
        userMapper.updateById(user);
    }

    public UserVO updateAvatar(MultipartFile file) {
        User user = authService.currentUserEntity();
        String oldAvatar = user.getAvatar();
        String newAvatar = fileStorageService.storeAvatar(file);
        user.setAvatar(newAvatar);
        user.setUpdatedAt(LocalDateTime.now());
        userMapper.updateById(user);
        if (oldAvatar != null && !oldAvatar.equals(newAvatar)) {
            fileStorageService.deleteAvatarIfLocal(oldAvatar);
        }
        return UserVO.from(user);
    }
}
