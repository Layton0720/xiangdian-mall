package com.xiangdian.mall.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 用户表（t_user）
 */
@Data
@TableName("t_user")
public class User {

    /** 用户ID */
    @TableId(type = IdType.AUTO)
    private Long userId;

    /** 手机号 */
    private String phone;

    /** 昵称 */
    private String nickname;

    /** 角色:BUYER买家 SELLER卖家 */
    private String role;

    /** 状态:1正常 0禁用 */
    private Integer status;

    /** 微信openid */
    private String openid;

    /** 注册时间 */
    private LocalDateTime createdAt;

}
