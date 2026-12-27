package com.xiangdian.mall.dto;

import lombok.Data;

import javax.validation.Valid;
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotEmpty;
import javax.validation.constraints.NotNull;
import java.util.List;

/**
 * 发布商品 / 提交审核
 */
@Data
public class ProductPublishDTO {

    @NotBlank(message = "商品标题不能为空")
    private String title;

    @NotNull(message = "categoryId 不能为空")
    private Long categoryId;

    private Long brandId;

    @Valid
    @NotEmpty(message = "至少填写一个规格")
    private List<ProductSkuDTO> skus;

    /** 主图 URL 列表，第一张作为主图 */
    private List<String> mainImages;

    /** 详情图 URL 列表 */
    private List<String> detailImages;

    private String detail;

    /** true 立即提交审核（默认），false 仅存草稿 */
    private Boolean publishNow;
}
