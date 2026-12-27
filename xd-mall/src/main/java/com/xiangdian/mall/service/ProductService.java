package com.xiangdian.mall.service;

import com.xiangdian.mall.common.PageResult;
import com.xiangdian.mall.dto.AuditDTO;
import com.xiangdian.mall.dto.ProductPublishDTO;
import com.xiangdian.mall.vo.ProductAuditVO;
import com.xiangdian.mall.vo.ProductDetailVO;
import com.xiangdian.mall.vo.ProductListVO;
import com.xiangdian.mall.vo.ProductPublishVO;
import com.xiangdian.mall.vo.SellerProductVO;

public interface ProductService {

    /** 搜索在售商品：keyword、categoryId、sort(price_asc/price_desc/new) */
    PageResult<ProductListVO> pageOnShelf(String keyword, Long categoryId, String sort, int page, int size);

    /** 新品首发：在售商品按上架时间倒序 */
    PageResult<ProductListVO> newArrivals(int page, int size);

    /** 商品详情：图片 + SKU */
    ProductDetailVO getDetail(Long productId);

    /** 卖家发布商品 / 提交审核 */
    ProductPublishVO publish(ProductPublishDTO dto);

    /** 卖家商品列表 */
    PageResult<SellerProductVO> sellerPage(String status, int page, int size);

    /** 商品审核结果回调（内部）：通过上架，驳回退回草稿 */
    ProductAuditVO audit(Long productId, AuditDTO dto);
}
