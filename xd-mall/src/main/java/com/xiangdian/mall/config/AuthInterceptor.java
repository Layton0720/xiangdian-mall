package com.xiangdian.mall.config;

import com.xiangdian.mall.common.AuthContext;
import com.xiangdian.mall.common.JsonUtil;
import com.xiangdian.mall.common.Result;
import com.xiangdian.mall.entity.User;
import com.xiangdian.mall.mapper.UserMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;

/**
 * 登录拦截器：
 * 1) 解析 Authorization: Bearer xd-token-{userId}，写入 AuthContext；
 * 2) /seller/** 要求卖家角色，否则返回 40301。
 * 浏览商品、支付回调、内部接口不校验登录；购物车、通知、地址、售后等接口在业务层要求登录。
 */
@Component
@RequiredArgsConstructor
public class AuthInterceptor implements HandlerInterceptor {

    private static final String TOKEN_PREFIX = "Bearer xd-token-";

    private final UserMapper userMapper;

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws IOException {
        String auth = request.getHeader("Authorization");
        if (auth != null && auth.startsWith(TOKEN_PREFIX)) {
            Long userId = parseUserId(auth.substring(TOKEN_PREFIX.length()).trim());
            if (userId != null) {
                User user = userMapper.selectById(userId);
                if (user != null && user.getStatus() != null && user.getStatus() == 1) {
                    AuthContext.set(user.getUserId(), user.getRole());
                }
            }
        }
        String uri = request.getRequestURI();
        String contextPath = request.getContextPath();
        if (contextPath != null && !contextPath.isEmpty() && uri.startsWith(contextPath)) {
            uri = uri.substring(contextPath.length());
        }
        if (uri.startsWith("/seller/") && !"SELLER".equals(AuthContext.getRole())) {
            response.setStatus(HttpServletResponse.SC_OK);
            response.setContentType("application/json;charset=UTF-8");
            response.getWriter().write(JsonUtil.toJson(Result.fail(40301, "需要卖家账号登录")));
            return false;
        }
        return true;
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler, Exception ex) {
        AuthContext.clear();
    }

    private Long parseUserId(String t) {
        if (t.isEmpty()) {
            return null;
        }
        try {
            return Long.parseLong(t);
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
