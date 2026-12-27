package com.xiangdian.mall.vo;

import lombok.AllArgsConstructor;
import lombok.Data;

import java.util.List;
import java.util.Map;

@Data
@AllArgsConstructor
public class OrderPreviewVO {

    /** 收货地址（手机号中间四位脱敏） */
    private Map<String, Object> address;

    private List<OrderPreviewItemVO> items;

    private Integer totalAmount;

    private Integer payAmount;

    /** 库存校验结果：PASS 通过 */
    private String stockCheck;
}
