package com.kaoyan.user.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RegisterRequest(
        @NotBlank(message = "请输入用户名")
        @Size(min = 3, max = 20, message = "用户名长度需为 3-20 位")
        String username,

        @NotBlank(message = "请输入密码")
        @Size(min = 6, max = 32, message = "密码长度需为 6-32 位")
        String password,

        @Size(max = 20, message = "昵称不能超过 20 个字符")
        String nickname
) {
}
