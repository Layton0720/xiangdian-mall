package com.xiangdian.mall.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 通知表（t_notification）
 */
@Data
@TableName("t_notification")
public class Notification {

    /** 通知ID */
    @TableId(type = IdType.AUTO)
    private Long notificationId;

    /** 接收用户ID */
    private Long userId;

    /** 类型:PAY_SUCCESS/ORDER_TIMEOUT_CANCEL/AFTER_SALE_APPLY/REFUND_SUCCESS等 */
    private String type;

    /** 标题 */
    private String title;

    /** 内容 */
    private String content;

    /** 是否已读:1是 0否 */
    private Integer isRead;

    /** 创建时间 */
    private LocalDateTime createdAt;

}
