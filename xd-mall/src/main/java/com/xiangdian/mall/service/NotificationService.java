package com.xiangdian.mall.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.xiangdian.mall.entity.Notification;
import com.xiangdian.mall.vo.NotificationPageVO;

import java.util.Map;

public interface NotificationService extends IService<Notification> {

    /** 给某个用户推送一条站内通知（系统内部调用） */
    void create(Long userId, String type, String title, String content);

    NotificationPageVO page(Boolean unreadOnly, int page, int size);

    Map<String, Object> markRead(Long notificationId);
}
