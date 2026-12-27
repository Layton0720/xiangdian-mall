package com.xiangdian.mall.vo;

import lombok.AllArgsConstructor;
import lombok.Data;

import java.util.List;

@Data
@AllArgsConstructor
public class NotificationPageVO {

    private List<NotificationVO> list;

    private long total;

    private long page;

    private long size;

    private long unreadCount;
}
