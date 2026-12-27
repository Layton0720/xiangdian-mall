package com.xiangdian.mall.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 评价表（t_evaluation）
 */
@Data
@TableName("t_evaluation")
public class Evaluation {

    /** 评价ID */
    @TableId(type = IdType.AUTO)
    private Long evaluationId;

    /** 订单明细ID */
    private Long orderItemId;

    /** 评分:1~5 */
    private Integer score;

    /** 评价内容 */
    private String content;

    /** 晒图URL列表 */
    private String images;

    /** 是否匿名:1是 0否 */
    private Integer isAnonymous;

    /** 评价时间 */
    private LocalDateTime createdAt;

}
