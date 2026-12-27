package com.xiangdian.mall.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.xiangdian.mall.common.AuthContext;
import com.xiangdian.mall.common.BizException;
import com.xiangdian.mall.common.JsonUtil;
import com.xiangdian.mall.dto.CartItemAddDTO;
import com.xiangdian.mall.dto.CartItemUpdateDTO;
import com.xiangdian.mall.entity.Cart;
import com.xiangdian.mall.entity.CartItem;
import com.xiangdian.mall.entity.Product;
import com.xiangdian.mall.entity.Sku;
import com.xiangdian.mall.mapper.CartItemMapper;
import com.xiangdian.mall.mapper.CartMapper;
import com.xiangdian.mall.mapper.ProductMapper;
import com.xiangdian.mall.mapper.SkuMapper;
import com.xiangdian.mall.service.CartService;
import com.xiangdian.mall.vo.CartItemAddVO;
import com.xiangdian.mall.vo.CartItemUpdateVO;
import com.xiangdian.mall.vo.CartItemVO;
import com.xiangdian.mall.vo.CartVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class CartServiceImpl extends ServiceImpl<CartMapper, Cart> implements CartService {

    private final CartItemMapper cartItemMapper;
    private final SkuMapper skuMapper;
    private final ProductMapper productMapper;

    private Cart getOrCreateCart(Long userId) {
        Cart cart = lambdaQuery().eq(Cart::getUserId, userId).one();
        if (cart == null) {
            cart = new Cart();
            cart.setUserId(userId);
            cart.setCreatedAt(LocalDateTime.now());
            save(cart);
        }
        return cart;
    }

    private CartItem getOwnItem(Long userId, Long cartItemId) {
        Cart cart = getOrCreateCart(userId);
        CartItem item = cartItemMapper.selectById(cartItemId);
        if (item == null || !cart.getCartId().equals(item.getCartId()) || !"VALID".equals(item.getStatus())) {
            throw new BizException(40403, "购物车项不存在");
        }
        return item;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public CartItemAddVO addItem(CartItemAddDTO dto) {
        Long userId = AuthContext.requireUserId();
        Sku sku = skuMapper.selectById(dto.getSkuId());
        if (sku == null || sku.getStatus() == null || sku.getStatus() != 1) {
            throw new BizException(40401, "该规格不存在或已停用");
        }
        Product product = productMapper.selectById(sku.getProductId());
        if (product == null || !"ON_SHELF".equals(product.getStatus())) {
            throw new BizException(40402, "商品已下架");
        }
        int available = sku.getAvailableStock() == null ? 0 : sku.getAvailableStock();
        if (available < dto.getQuantity()) {
            if (available == 0) {
                throw new BizException(40001, "该规格已售罄", Collections.singletonMap("availableStock", 0));
            }
            throw new BizException(40001, "库存不足，仅剩 " + available + " 件",
                    Collections.singletonMap("availableStock", available));
        }
        Cart cart = getOrCreateCart(userId);
        CartItem item = cartItemMapper.selectOne(new LambdaQueryWrapper<CartItem>()
                .eq(CartItem::getCartId, cart.getCartId())
                .eq(CartItem::getSkuId, sku.getSkuId())
                .eq(CartItem::getStatus, "VALID")
                .last("LIMIT 1"));
        if (item == null) {
            item = new CartItem();
            item.setCartId(cart.getCartId());
            item.setSkuId(sku.getSkuId());
            item.setQuantity(dto.getQuantity());
            item.setSelected(1);
            item.setStatus("VALID");
            item.setCreatedAt(LocalDateTime.now());
            cartItemMapper.insert(item);
        } else {
            int newQuantity = item.getQuantity() + dto.getQuantity();
            if (newQuantity > available) {
                throw new BizException(40001, "库存不足，仅剩 " + available + " 件",
                        Collections.singletonMap("availableStock", available));
            }
            item.setQuantity(newQuantity);
            cartItemMapper.updateById(item);
        }
        return new CartItemAddVO(item.getCartItemId(), item.getSkuId(), item.getQuantity(), "ENOUGH");
    }

    @Override
    public CartVO getCart() {
        Long userId = AuthContext.requireUserId();
        Cart cart = getOrCreateCart(userId);
        List<CartItem> items = cartItemMapper.selectList(new LambdaQueryWrapper<CartItem>()
                .eq(CartItem::getCartId, cart.getCartId())
                .eq(CartItem::getStatus, "VALID")
                .orderByAsc(CartItem::getCartItemId));
        List<CartItemVO> vos = new ArrayList<>();
        int selectedAmount = 0;
        int totalAmount = 0;
        for (CartItem ci : items) {
            Sku sku = skuMapper.selectById(ci.getSkuId());
            if (sku == null) {
                continue;
            }
            Product product = productMapper.selectById(sku.getProductId());
            CartItemVO vo = new CartItemVO();
            vo.setCartItemId(ci.getCartItemId());
            vo.setSkuId(sku.getSkuId());
            vo.setProductId(sku.getProductId());
            vo.setTitle(product == null ? null : product.getTitle());
            vo.setMainImage(product == null ? null : product.getMainImage());
            Map<String, Object> specs = JsonUtil.toMap(sku.getSpecs());
            vo.setSpecs(specs);
            vo.setPrice(sku.getPrice());
            vo.setQuantity(ci.getQuantity());
            boolean selected = ci.getSelected() != null && ci.getSelected() == 1;
            vo.setSelected(selected);
            vo.setAvailableStock(sku.getAvailableStock());
            int amount = sku.getPrice() * ci.getQuantity();
            vo.setAmount(amount);
            totalAmount += amount;
            if (selected) {
                selectedAmount += amount;
            }
            vos.add(vo);
        }
        return new CartVO(vos, selectedAmount, totalAmount);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public CartItemUpdateVO updateItem(Long cartItemId, CartItemUpdateDTO dto) {
        Long userId = AuthContext.requireUserId();
        CartItem item = getOwnItem(userId, cartItemId);
        Sku sku = skuMapper.selectById(item.getSkuId());
        if (sku == null) {
            throw new BizException(40401, "该规格不存在或已停用");
        }
        if (dto.getQuantity() != null) {
            if (dto.getQuantity() < 1) {
                throw new BizException(40000, "数量必须大于 0");
            }
            int available = sku.getAvailableStock() == null ? 0 : sku.getAvailableStock();
            if (dto.getQuantity() > available) {
                throw new BizException(40001, "库存不足，仅剩 " + available + " 件",
                        Collections.singletonMap("availableStock", available));
            }
            item.setQuantity(dto.getQuantity());
        }
        if (dto.getSelected() != null) {
            item.setSelected(dto.getSelected() ? 1 : 0);
        }
        cartItemMapper.updateById(item);
        boolean selected = item.getSelected() != null && item.getSelected() == 1;
        return new CartItemUpdateVO(item.getCartItemId(), item.getQuantity(), selected,
                sku.getPrice() * item.getQuantity());
    }

    @Override
    public Map<String, Object> deleteItem(Long cartItemId) {
        Long userId = AuthContext.requireUserId();
        CartItem item = getOwnItem(userId, cartItemId);
        item.setStatus("DELETED");
        cartItemMapper.updateById(item);
        return Collections.<String, Object>singletonMap("deleted", true);
    }
}
