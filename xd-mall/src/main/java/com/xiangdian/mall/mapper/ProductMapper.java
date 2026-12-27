package com.xiangdian.mall.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.xiangdian.mall.entity.Product;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

/**
 * t_product 数据访问接口（单表增删改查继承 BaseMapper）
 */
@Mapper
public interface ProductMapper extends BaseMapper<Product> {

    /** 售后退货入库：商品总库存回增 */
    @Update("UPDATE t_product SET total_stock = total_stock + #{qty} WHERE product_id = #{productId}")
    int addStock(@Param("productId") Long productId, @Param("qty") int qty);
}
