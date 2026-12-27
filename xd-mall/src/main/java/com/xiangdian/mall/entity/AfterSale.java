package com.xiangdian.mall.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 售后单表（t_after_sale）
 */
@Data
@TableName("t_after_sale")
public class AfterSale {

    /** 售后ID */
    @TableId(type = IdType.AUTO)
    private Long afterSaleId;

    /** 订单ID */
    private Long orderId;

    /** 订单明细ID */
    private Long orderItemId;

    /** 买家ID */
    private Long buyerId;

    /** 卖家ID */
    private Long sellerId;

    /** 类型:REFUND_ONLY仅退款 RETURN_REFUND退货退款 */
    private String type;

    /** 申请原因 */
    private String reason;

    /** 凭证图片URL列表 */
    private String evidenceImages;

    private String status;

    /** 驳回原因 */
    private String rejectReason;

    /** 申请时间 */
    private LocalDateTime applyTime;

    /** 售后期限(签收后15天) */
    private LocalDateTime deadline;

}
