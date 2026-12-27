package com.xiangdian.mall.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.xiangdian.mall.common.AuthContext;
import com.xiangdian.mall.common.BizException;
import com.xiangdian.mall.entity.Notification;
import com.xiangdian.mall.mapper.NotificationMapper;
import com.xiangdian.mall.service.NotificationService;
import com.xiangdian.mall.vo.NotificationPageVO;
import com.xiangdian.mall.vo.NotificationVO;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

@Service
public class NotificationServiceImpl extends ServiceImpl<NotificationMapper, Notification>
        implements NotificationService {

    @Override
    public void create(Long userId, String type, String title, String content) {
        Notification n = new Notification();
        n.setUserId(userId);
        n.setType(type);
        n.setTitle(title);
        n.setContent(content);
        n.setIsRead(0);
        n.setCreatedAt(LocalDateTime.now());
        save(n);
    }

    @Override
    public NotificationPageVO page(Boolean unreadOnly, int page, int size) {
        Long userId = AuthContext.requireUserId();
        LambdaQueryWrapper<Notification> qw = new LambdaQueryWrapper<Notification>()
                .eq(Notification::getUserId, userId);
        if (Boolean.TRUE.equals(unreadOnly)) {
            qw.eq(Notification::getIsRead, 0);
        }
        qw.orderByDesc(Notification::getCreatedAt).orderByDesc(Notification::getNotificationId);
        Page<Notification> p = page(new Page<>(page, size), qw);
        List<NotificationVO> list = new ArrayList<>();
        for (Notification n : p.getRecords()) {
            list.add(new NotificationVO(n.getNotificationId(), n.getType(), n.getTitle(), n.getContent(),
                    n.getIsRead() != null && n.getIsRead() == 1, n.getCreatedAt()));
        }
        long unreadCount = count(new LambdaQueryWrapper<Notification>()
                .eq(Notification::getUserId, userId)
                .eq(Notification::getIsRead, 0));
        return new NotificationPageVO(list, p.getTotal(), p.getCurrent(), p.getSize(), unreadCount);
    }

    @Override
    public Map<String, Object> markRead(Long notificationId) {
        Long userId = AuthContext.requireUserId();
        Notification n = getById(notificationId);
        if (n == null || !n.getUserId().equals(userId)) {
            throw new BizException(40411, "通知不存在");
        }
        n.setIsRead(1);
        updateById(n);
        return Collections.<String, Object>singletonMap("read", true);
    }
}
