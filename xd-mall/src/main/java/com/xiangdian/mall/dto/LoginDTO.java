package com.xiangdian.mall.dto;

import lombok.Data;

import javax.validation.constraints.NotBlank;

/**
 * 登录请求：手机号 + 角色由库里的用户决定
 */
@Data
public class LoginDTO {

    @NotBlank(message = "手机号不能为空")
    private String phone;
}
