package com.xiangdian.mall.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.xiangdian.mall.entity.ProductAudit;
import org.apache.ibatis.annotations.Mapper;

/**
 * t_product_audit 数据访问接口（单表增删改查继承 BaseMapper）
 */
@Mapper
public interface ProductAuditMapper extends BaseMapper<ProductAudit> {
}
