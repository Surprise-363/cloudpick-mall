package com.mall.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.mall.common.BusinessException;
import com.mall.dto.CartAddReq;
import com.mall.dto.CartUpdateReq;
import com.mall.entity.CartItem;
import com.mall.entity.Product;
import com.mall.entity.ProductSku;
import com.mall.mapper.CartItemMapper;
import com.mall.mapper.ProductMapper;
import com.mall.mapper.ProductSkuMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class CartService {

    private final CartItemMapper cartItemMapper;
    private final ProductMapper productMapper;
    private final ProductSkuMapper skuMapper;

    public List<Map<String, Object>> list(Long userId) {
        List<CartItem> carts = cartItemMapper.selectList(Wrappers.<CartItem>lambdaQuery()
                .eq(CartItem::getUserId, userId)
                .orderByDesc(CartItem::getUpdatedAt));
        if (carts.isEmpty()) {
            return List.of();
        }
        Map<Long, Product> products = loadProducts(carts);
        Map<Long, ProductSku> skus = loadSkus(carts);
        List<Map<String, Object>> result = new ArrayList<>();
        for (CartItem cart : carts) {
            Product product = products.get(cart.getProductId());
            ProductSku sku = skus.get(cart.getSkuId());
            boolean available = product != null && sku != null && product.getStatus() == 1;
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("id", cart.getId());
            row.put("productId", cart.getProductId());
            row.put("skuId", cart.getSkuId());
            row.put("name", product == null ? "商品已下架" : product.getName());
            row.put("subtitle", product == null ? "" : nullToEmpty(product.getSubtitle()));
            row.put("cover", product == null ? "" : product.getCover());
            row.put("skuName", sku == null ? "" : sku.getName());
            row.put("price", sku == null ? BigDecimal.ZERO : sku.getPrice());
            row.put("stock", sku == null ? 0 : sku.getStock());
            row.put("quantity", cart.getQuantity());
            row.put("selected", available && cart.getSelected() == 1);
            row.put("available", available);
            result.add(row);
        }
        return result;
    }

    public void add(Long userId, CartAddReq req) {
        Product product = productMapper.selectById(req.productId());
        ProductSku sku = skuMapper.selectById(req.skuId());
        if (product == null || product.getStatus() != 1 || sku == null
                || !sku.getProductId().equals(product.getId())) {
            throw new BusinessException("商品不存在或已下架");
        }
        CartItem existing = cartItemMapper.selectOne(Wrappers.<CartItem>lambdaQuery()
                .eq(CartItem::getUserId, userId)
                .eq(CartItem::getSkuId, req.skuId()));
        int target = req.quantity();
        if (existing != null) {
            target += existing.getQuantity();
        }
        if (target > sku.getStock()) {
            throw new BusinessException("库存不足，当前仅剩 " + sku.getStock() + " 件");
        }
        LocalDateTime now = LocalDateTime.now();
        if (existing == null) {
            CartItem item = new CartItem();
            item.setUserId(userId);
            item.setProductId(req.productId());
            item.setSkuId(req.skuId());
            item.setQuantity(target);
            item.setSelected(1);
            item.setCreatedAt(now);
            item.setUpdatedAt(now);
            cartItemMapper.insert(item);
        } else {
            existing.setQuantity(target);
            existing.setSelected(1);
            existing.setUpdatedAt(now);
            cartItemMapper.updateById(existing);
        }
    }

    public void update(Long userId, Long id, CartUpdateReq req) {
        CartItem item = getOwned(userId, id);
        if (req.quantity() != null) {
            ProductSku sku = skuMapper.selectById(item.getSkuId());
            if (sku != null && req.quantity() > sku.getStock()) {
                throw new BusinessException("库存不足，当前仅剩 " + sku.getStock() + " 件");
            }
            item.setQuantity(req.quantity());
        }
        if (req.selected() != null) {
            item.setSelected(req.selected() == 1 ? 1 : 0);
        }
        item.setUpdatedAt(LocalDateTime.now());
        cartItemMapper.updateById(item);
    }

    public void selectAll(Long userId, Integer selected) {
        CartItem item = new CartItem();
        item.setSelected(selected != null && selected == 1 ? 1 : 0);
        item.setUpdatedAt(LocalDateTime.now());
        cartItemMapper.update(item, Wrappers.<CartItem>lambdaUpdate().eq(CartItem::getUserId, userId));
    }

    public void remove(Long userId, Long id) {
        getOwned(userId, id);
        cartItemMapper.deleteById(id);
    }

    public int count(Long userId) {
        List<CartItem> items = cartItemMapper.selectList(Wrappers.<CartItem>lambdaQuery()
                .eq(CartItem::getUserId, userId));
        return items.stream().mapToInt(CartItem::getQuantity).sum();
    }

    private CartItem getOwned(Long userId, Long id) {
        CartItem item = cartItemMapper.selectById(id);
        if (item == null || !item.getUserId().equals(userId)) {
            throw new BusinessException("购物车项不存在");
        }
        return item;
    }

    private Map<Long, Product> loadProducts(List<CartItem> carts) {
        List<Long> ids = carts.stream().map(CartItem::getProductId).distinct().toList();
        return productMapper.selectBatchIds(ids).stream()
                .collect(Collectors.toMap(Product::getId, Function.identity()));
    }

    private Map<Long, ProductSku> loadSkus(List<CartItem> carts) {
        List<Long> ids = carts.stream().map(CartItem::getSkuId).distinct().toList();
        return skuMapper.selectBatchIds(ids).stream()
                .collect(Collectors.toMap(ProductSku::getId, Function.identity()));
    }

    private String nullToEmpty(String value) {
        return value == null ? "" : value;
    }
}