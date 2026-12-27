package com.kaoyan.profile;

import com.kaoyan.auth.AuthService;
import com.kaoyan.common.ApiResponse;
import com.kaoyan.profile.dto.ChangePasswordRequest;
import com.kaoyan.profile.dto.UpdateProfileRequest;
import com.kaoyan.user.dto.UserVO;
import jakarta.validation.Valid;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/profile")
public class ProfileController {

    private final AuthService authService;
    private final ProfileService profileService;

    public ProfileController(AuthService authService, ProfileService profileService) {
        this.authService = authService;
        this.profileService = profileService;
    }

    @GetMapping
    public ApiResponse<UserVO> getProfile() {
        return ApiResponse.ok(authService.currentUser());
    }

    @PutMapping
    public ApiResponse<UserVO> updateProfile(@Valid @RequestBody UpdateProfileRequest request) {
        return ApiResponse.ok(profileService.updateProfile(request.nickname()));
    }

    @PutMapping("/password")
    public ApiResponse<Void> changePassword(@Valid @RequestBody ChangePasswordRequest request) {
        profileService.changePassword(request);
        return ApiResponse.ok();
    }

    @PostMapping(value = "/avatar", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ApiResponse<UserVO> uploadAvatar(@RequestParam("file") MultipartFile file) {
        return ApiResponse.ok(profileService.updateAvatar(file));
    }
}
