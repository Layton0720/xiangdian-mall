package com.xiangdian.mall.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.xiangdian.mall.common.AuthContext;
import com.xiangdian.mall.common.BizException;
import com.xiangdian.mall.common.JsonUtil;
import com.xiangdian.mall.common.PageResult;
import com.xiangdian.mall.dto.AuditDTO;
import com.xiangdian.mall.dto.ProductPublishDTO;
import com.xiangdian.mall.dto.ProductSkuDTO;
import com.xiangdian.mall.entity.Product;
import com.xiangdian.mall.entity.ProductAudit;
import com.xiangdian.mall.entity.ProductImage;
import com.xiangdian.mall.entity.Sku;
import com.xiangdian.mall.mapper.ProductAuditMapper;
import com.xiangdian.mall.mapper.ProductImageMapper;
import com.xiangdian.mall.mapper.ProductMapper;
import com.xiangdian.mall.mapper.SkuMapper;
import com.xiangdian.mall.service.NotificationService;
import com.xiangdian.mall.service.ProductService;
import com.xiangdian.mall.vo.ProductAuditVO;
import com.xiangdian.mall.vo.ProductDetailVO;
import com.xiangdian.mall.vo.ProductListVO;
import com.xiangdian.mall.vo.ProductPublishVO;
import com.xiangdian.mall.vo.SellerProductVO;
import com.xiangdian.mall.vo.SkuVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class ProductServiceImpl extends ServiceImpl<ProductMapper, Product> implements ProductService {

    private final SkuMapper skuMapper;
    private final ProductImageMapper imageMapper;
    private final ProductAuditMapper auditMapper;
    private final NotificationService notificationService;

    @Override
    public PageResult<ProductListVO> pageOnShelf(String keyword, Long categoryId, String sort, int page, int size) {
        LambdaQueryWrapper<Product> qw = new LambdaQueryWrapper<Product>()
                .eq(Product::getStatus, "ON_SHELF")
                .like(StringUtils.hasText(keyword), Product::getTitle, keyword)
                .eq(categoryId != null, Product::getCategoryId, categoryId);
        if ("price_asc".equalsIgnoreCase(sort)) {
            qw.orderByAsc(Product::getPrice).orderByAsc(Product::getProductId);
        } else if ("price_desc".equalsIgnoreCase(sort)) {
            qw.orderByDesc(Product::getPrice).orderByDesc(Product::getProductId);
        } else {
            qw.orderByDesc(Product::getCreatedAt).orderByDesc(Product::getProductId);
        }
        Page<Product> p = page(new Page<>(page, size), qw);
        return PageResult.of(toListVO(p.getRecords()), p.getTotal(), p.getCurrent(), p.getSize());
    }

    @Override
    public PageResult<ProductListVO> newArrivals(int page, int size) {
        Page<Product> p = page(new Page<>(page, size), new LambdaQueryWrapper<Product>()
                .eq(Product::getStatus, "ON_SHELF")
                .orderByDesc(Product::getCreatedAt)
                .orderByDesc(Product::getProductId));
        return PageResult.of(toListVO(p.getRecords()), p.getTotal(), p.getCurrent(), p.getSize());
    }

    private List<ProductListVO> toListVO(List<Product> list) {
        List<ProductListVO> vos = new ArrayList<>();
        for (Product x : list) {
            vos.add(new ProductListVO(x.getProductId(), x.getTitle(), x.getPrice(), x.getMainImage()));
        }
        return vos;
    }

    @Override
    public ProductDetailVO getDetail(Long productId) {
        Product p = getById(productId);
        if (p == null) {
            throw new BizException(40404, "商品不存在");
        }
        if (!"ON_SHELF".equals(p.getStatus())) {
            throw new BizException(40405, "商品已下架");
        }
        List<ProductImage> images = imageMapper.selectList(new LambdaQueryWrapper<ProductImage>()
                .eq(ProductImage::getProductId, productId)
                .orderByAsc(ProductImage::getSort));
        List<String> mainImages = new ArrayList<>();
        List<String> detailImages = new ArrayList<>();
        for (ProductImage img : images) {
            if (img.getType() != null && img.getType() == 1) {
                mainImages.add(img.getUrl());
            } else {
                detailImages.add(img.getUrl());
            }
        }
        if (mainImages.isEmpty()) {
            mainImages.add(p.getMainImage());
        }
        List<Sku> skus = skuMapper.selectList(new LambdaQueryWrapper<Sku>()
                .eq(Sku::getProductId, productId)
                .eq(Sku::getStatus, 1)
                .orderByAsc(Sku::getSkuId));
        List<SkuVO> skuVOs = new ArrayList<>();
        for (Sku s : skus) {
            skuVOs.add(new SkuVO(s.getSkuId(), s.getColor(), s.getSize(), JsonUtil.toMap(s.getSpecs()),
                    s.getPrice(), s.getAvailableStock()));
        }
        ProductDetailVO vo = new ProductDetailVO();
        vo.setProductId(p.getProductId());
        vo.setSellerId(p.getSellerId());
        vo.setTitle(p.getTitle());
        vo.setCategoryId(p.getCategoryId());
        vo.setBrandId(p.getBrandId());
        vo.setPrice(p.getPrice());
        vo.setMainImage(p.getMainImage());
        vo.setDetail(p.getDetail());
        vo.setTotalStock(p.getTotalStock());
        vo.setStatus(p.getStatus());
        vo.setMainImages(mainImages);
        vo.setDetailImages(detailImages);
        vo.setSkus(skuVOs);
        return vo;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ProductPublishVO publish(ProductPublishDTO dto) {
        Long sellerId = AuthContext.requireUserId();
        List<String> mainImages = dto.getMainImages() == null ? new ArrayList<String>() : dto.getMainImages();
        if (mainImages.isEmpty()) {
            throw new BizException(40000, "请至少上传一张商品主图");
        }
        List<Sku> skus = new ArrayList<>();
        int minPrice = Integer.MAX_VALUE;
        int totalStock = 0;
        for (ProductSkuDTO s : dto.getSkus()) {
            if (s.getPrice() == null || s.getPrice() <= 0) {
                throw new BizException(40000, "规格价格必须大于 0（单位：分）");
            }
            if (s.getStock() == null || s.getStock() < 0) {
                throw new BizException(40000, "规格库存不能为负数");
            }
            Map<String, Object> specs = new LinkedHashMap<>();
            if (s.getSpecs() != null && !s.getSpecs().isEmpty()) {
                specs.putAll(s.getSpecs());
            } else {
                if (StringUtils.hasText(s.getColor())) {
                    specs.put("颜色", s.getColor());
                }
                if (StringUtils.hasText(s.getSize())) {
                    specs.put("尺码", s.getSize());
                }
            }
            if (specs.isEmpty()) {
                throw new BizException(40000, "请填写规格（颜色 / 尺码）");
            }
            Sku sku = new Sku();
            sku.setColor(s.getColor());
            sku.setSize(s.getSize());
            sku.setSpecs(JsonUtil.toJson(specs));
            sku.setPrice(s.getPrice());
            sku.setAvailableStock(s.getStock());
            sku.setLockedStock(0);
            sku.setStatus(1);
            skus.add(sku);
            minPrice = Math.min(minPrice, s.getPrice());
            totalStock += s.getStock();
        }
        boolean submitAudit = dto.getPublishNow() == null || dto.getPublishNow();
        Product p = new Product();
        p.setSellerId(sellerId);
        p.setTitle(dto.getTitle().trim());
        p.setCategoryId(dto.getCategoryId());
        p.setBrandId(dto.getBrandId());
        p.setMainImage(mainImages.get(0));
        p.setDetail(dto.getDetail());
        p.setPrice(minPrice);
        p.setTotalStock(totalStock);
        p.setStatus(submitAudit ? "PENDING_AUDIT" : "DRAFT");
        p.setAuditStatus("PENDING");
        p.setCreatedAt(LocalDateTime.now());
        save(p);
        for (Sku sku : skus) {
            sku.setProductId(p.getProductId());
            skuMapper.insert(sku);
        }
        int sort = 1;
        for (String url : mainImages) {
            insertImage(p.getProductId(), url, 1, sort++);
        }
        sort = 1;
        if (dto.getDetailImages() != null) {
            for (String url : dto.getDetailImages()) {
                insertImage(p.getProductId(), url, 2, sort++);
            }
        }
        if (submitAudit) {
            ProductAudit audit = new ProductAudit();
            audit.setProductId(p.getProductId());
            audit.setAuditStatus("PENDING");
            auditMapper.insert(audit);
        }
        return new ProductPublishVO(p.getProductId(), p.getStatus(), p.getAuditStatus());
    }

    private void insertImage(Long productId, String url, int type, int sort) {
        ProductImage img = new ProductImage();
        img.setProductId(productId);
        img.setUrl(url);
        img.setType(type);
        img.setSort(sort);
        imageMapper.insert(img);
    }

    @Override
    public PageResult<SellerProductVO> sellerPage(String status, int page, int size) {
        Long sellerId = AuthContext.requireUserId();
        Page<Product> p = page(new Page<>(page, size), new LambdaQueryWrapper<Product>()
                .eq(Product::getSellerId, sellerId)
                .eq(StringUtils.hasText(status), Product::getStatus, status)
                .orderByDesc(Product::getCreatedAt)
                .orderByDesc(Product::getProductId));
        List<SellerProductVO> vos = new ArrayList<>();
        for (Product x : p.getRecords()) {
            vos.add(new SellerProductVO(x.getProductId(), x.getTitle(), x.getMainImage(), x.getPrice(),
                    x.getTotalStock(), x.getStatus(), x.getAuditStatus(), x.getCreatedAt()));
        }
        return PageResult.of(vos, p.getTotal(), p.getCurrent(), p.getSize());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ProductAuditVO audit(Long productId, AuditDTO dto) {
        Product p = getById(productId);
        if (p == null) {
            throw new BizException(40404, "商品不存在");
        }
        if (!"PENDING_AUDIT".equals(p.getStatus())) {
            throw new BizException(40901, "当前商品不在待审核状态");
        }
        String auditStatus = dto.getAuditStatus().toUpperCase();
        boolean approved = "APPROVED".equals(auditStatus);
        if (!approved && !"REJECTED".equals(auditStatus)) {
            throw new BizException(40000, "auditStatus 只能为 APPROVED 或 REJECTED");
        }
        String reason = dto.getReason();
        if (!approved && !StringUtils.hasText(reason)) {
            reason = "审核未通过";
        }
        String newStatus = approved ? "ON_SHELF" : "DRAFT";
        p.setAuditStatus(auditStatus);
        p.setStatus(newStatus);
        updateById(p);
        // 更新最近一条待审核记录，没有则补一条
        ProductAudit auditRecord = auditMapper.selectOne(new LambdaQueryWrapper<ProductAudit>()
                .eq(ProductAudit::getProductId, productId)
                .orderByDesc(ProductAudit::getAuditId)
                .last("LIMIT 1"));
        if (auditRecord == null || !"PENDING".equals(auditRecord.getAuditStatus())) {
            auditRecord = new ProductAudit();
            auditRecord.setProductId(productId);
            auditMapper.insert(auditRecord);
        }
        auditRecord.setAuditStatus(auditStatus);
        auditRecord.setAuditReason(approved ? null : reason);
        auditRecord.setAuditor("系统审核");
        auditRecord.setAuditTime(LocalDateTime.now());
        auditMapper.updateById(auditRecord);
        if (approved) {
            notificationService.create(p.getSellerId(), "PRODUCT_AUDIT", "商品审核通过",
                    "商品《" + p.getTitle() + "》审核通过，已上架");
        } else {
            notificationService.create(p.getSellerId(), "PRODUCT_AUDIT", "商品审核未通过",
                    "商品《" + p.getTitle() + "》审核未通过：" + reason);
        }
        return new ProductAuditVO(productId, auditStatus, newStatus, approved ? null : reason);
    }
}
