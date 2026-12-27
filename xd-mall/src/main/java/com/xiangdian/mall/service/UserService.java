package com.xiangdian.mall.service;

import com.xiangdian.mall.dto.LoginDTO;
import com.xiangdian.mall.dto.RegisterDTO;
import com.xiangdian.mall.vo.LoginVO;

public interface UserService {

    /** 手机号登录，返回 token（演示用：xd-token-{userId}） */
    LoginVO login(LoginDTO dto);

    /** 注册新账号（默认买家角色），注册成功后直接返回 token */
    LoginVO register(RegisterDTO dto);
}
