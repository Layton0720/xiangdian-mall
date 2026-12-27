package com.xiangdian.mall.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 退货物流表（t_return_logistics）
 */
@Data
@TableName("t_return_logistics")
public class ReturnLogistics {

    /** 物流ID */
    @TableId(type = IdType.AUTO)
    private Long logisticsId;

    /** 售后ID */
    private Long afterSaleId;

    /** 物流公司 */
    private String company;

    /** 物流单号 */
    private String trackingNo;

    /** 寄回时间 */
    private LocalDateTime shipTime;

}
