package com.xiangdian.mall.dto;

import lombok.Data;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.Pattern;

/**
 * 注册：手机号 + 昵称（演示系统不设密码，登录也仅凭手机号）
 */
@Data
public class RegisterDTO {

    @NotBlank(message = "手机号不能为空")
    @Pattern(regexp = "^1\\d{10}$", message = "手机号格式不正确")
    private String phone;

    @NotBlank(message = "昵称不能为空")
    private String nickname;

    /** 可选：BUYER（默认）/ SELLER */
    private String role;
}
