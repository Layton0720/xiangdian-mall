package com.xiangdian.mall.dto;

import lombok.Data;

/**
 * 库存锁定的明细项
 */
@Data
public class InventoryItemDTO {

    private Long skuId;

    private Integer quantity;
}
