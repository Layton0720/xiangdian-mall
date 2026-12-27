package com.xiangdian.mall.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

/**
 * 收货地址表（t_address）
 */
@Data
@TableName("t_address")
public class Address {

    /** 地址ID */
    @TableId(type = IdType.AUTO)
    private Long addressId;

    /** 所属用户ID */
    private Long userId;

    /** 收件人 */
    private String receiver;

    /** 收件人手机号 */
    private String phone;

    /** 省 */
    private String province;

    /** 市 */
    private String city;

    /** 区/县 */
    private String district;

    /** 详细地址 */
    private String detail;

    /** 是否默认:1是 0否 */
    private Integer isDefault;

}
