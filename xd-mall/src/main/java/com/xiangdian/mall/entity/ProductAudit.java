package com.xiangdian.mall.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 商品审核记录表（t_product_audit）
 */
@Data
@TableName("t_product_audit")
public class ProductAudit {

    /** 审核ID */
    @TableId(type = IdType.AUTO)
    private Long auditId;

    /** 商品ID */
    private Long productId;

    /** 审核状态:PENDING/APPROVED/REJECTED */
    private String auditStatus;

    /** 审核意见(驳回原因) */
    private String auditReason;

    /** 审核人 */
    private String auditor;

    /** 审核时间 */
    private LocalDateTime auditTime;

}
