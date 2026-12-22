package com.kaoyan.user.dto;

import com.kaoyan.user.User;

public record UserVO(
        Long id,
        String username,
        String nickname,
        String avatar,
        String role
) {
    public static UserVO from(User user) {
        return new UserVO(
                user.getId(),
                user.getUsername(),
                user.getNickname(),
                user.getAvatar(),
                user.getRole()
        );
    }
}
