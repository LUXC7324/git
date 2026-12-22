package com.kaoyan.user.dto;

public record AuthResponse(
        String token,
        UserVO user
) {
}
