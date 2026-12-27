package com.xiangdian.mall.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.xiangdian.mall.entity.Sku;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

/**
 * t_sku 数据访问接口（单表增删改查继承 BaseMapper）
 */
@Mapper
public interface SkuMapper extends BaseMapper<Sku> {

    /** 锁定库存：可售库存足够才更新，影响行数为 0 表示库存不足 */
    @Update("UPDATE t_sku SET available_stock = available_stock - #{qty}, "
            + "locked_stock = locked_stock + #{qty} "
            + "WHERE sku_id = #{skuId} AND available_stock >= #{qty}")
    int lockStock(@Param("skuId") Long skuId, @Param("qty") int qty);

    /** 支付回调：锁定库存转为已扣减 */
    @Update("UPDATE t_sku SET locked_stock = locked_stock - #{qty} "
            + "WHERE sku_id = #{skuId} AND locked_stock >= #{qty}")
    int deductStock(@Param("skuId") Long skuId, @Param("qty") int qty);

    /** 取消或超时：释放锁定库存 */
    @Update("UPDATE t_sku SET locked_stock = locked_stock - #{qty}, "
            + "available_stock = available_stock + #{qty} "
            + "WHERE sku_id = #{skuId} AND locked_stock >= #{qty}")
    int releaseStock(@Param("skuId") Long skuId, @Param("qty") int qty);

    /** 售后退货入库：可售库存回增 */
    @Update("UPDATE t_sku SET available_stock = available_stock + #{qty} WHERE sku_id = #{skuId}")
    int addStock(@Param("skuId") Long skuId, @Param("qty") int qty);
}
