package com.xiangdian.mall.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.xiangdian.mall.common.BizException;
import com.xiangdian.mall.dto.LoginDTO;
import com.xiangdian.mall.dto.RegisterDTO;
import com.xiangdian.mall.entity.User;
import com.xiangdian.mall.mapper.UserMapper;
import com.xiangdian.mall.service.UserService;
import com.xiangdian.mall.vo.LoginVO;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Service
public class UserServiceImpl extends ServiceImpl<UserMapper, User> implements UserService {

    @Override
    public LoginVO login(LoginDTO dto) {
        User user = lambdaQuery().eq(User::getPhone, dto.getPhone()).one();
        if (user == null) {
            throw new BizException(40412, "账号不存在，请先注册");
        }
        if (user.getStatus() == null || user.getStatus() != 1) {
            throw new BizException(40301, "账号已被禁用");
        }
        return new LoginVO("xd-token-" + user.getUserId(), user.getUserId(), user.getNickname(), user.getRole());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public LoginVO register(RegisterDTO dto) {
        User exist = lambdaQuery().eq(User::getPhone, dto.getPhone()).one();
        if (exist != null) {
            throw new BizException(40901, "该手机号已注册，请直接登录");
        }
        User user = new User();
        user.setPhone(dto.getPhone());
        user.setNickname(dto.getNickname().trim());
        user.setRole("SELLER".equalsIgnoreCase(dto.getRole()) ? "SELLER" : "BUYER");
        user.setStatus(1);
        user.setCreatedAt(LocalDateTime.now());
        save(user);
        return new LoginVO("xd-token-" + user.getUserId(), user.getUserId(), user.getNickname(), user.getRole());
    }
}
