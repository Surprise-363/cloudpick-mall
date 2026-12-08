package com.mall.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.mall.common.BusinessException;
import com.mall.dto.ProductSaveReq;
import com.mall.entity.Admin;
import com.mall.entity.CartItem;
import com.mall.entity.Product;
import com.mall.entity.ProductAudit;
import com.mall.entity.ProductSku;
import com.mall.mapper.CartItemMapper;
import com.mall.mapper.ProductAuditMapper;
import com.mall.mapper.ProductMapper;
import com.mall.mapper.ProductSkuMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

@Service
@RequiredArgsConstructor
public class ProductService {

    private final ProductMapper productMapper;
    private final ProductSkuMapper skuMapper;
    private final CartItemMapper cartItemMapper;
    private final ProductAuditMapper auditMapper;
    private final OpLogService opLogService;
    private final ObjectMapper objectMapper;

    public Page<Product> page(int page, int size, String keyword, Long categoryId, Integer status) {
        var wrapper = Wrappers.<Product>lambdaQuery();
        if (StringUtils.hasText(keyword)) {
            wrapper.and(q -> q.like(Product::getName, keyword.trim())
                    .or().like(Product::getSubtitle, keyword.trim()));
        }
        if (categoryId != null) {
            wrapper.eq(Product::getCategoryId, categoryId);
        }
        if (status != null) {
            wrapper.eq(Product::getStatus, status);
        }
        wrapper.orderByDesc(Product::getId);
        return productMapper.selectPage(new Page<>(page, size), wrapper);
    }

    public Map<String, Object> detail(Long id) {
        Product product = mustGet(id);
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("product", product);
        result.put("skus", skus(id));
        return result;
    }

    public List<ProductSku> skus(Long productId) {
        return skuMapper.selectList(Wrappers.<ProductSku>lambdaQuery()
                .eq(ProductSku::getProductId, productId)
                .orderByAsc(ProductSku::getSort));
    }

    @Transactional
    public Long create(ProductSaveReq req) {
        validateSkus(req.skus());
        Product product = fromReq(new Product(), req);
        product.setSales(0);
        product.setCreatedAt(LocalDateTime.now());
        product.setUpdatedAt(LocalDateTime.now());
        productMapper.insert(product);
        int i = 0;
        for (ProductSaveReq.SkuItem item : req.skus()) {
            skuMapper.insert(toSku(product.getId(), item, i++));
        }
        opLogService.record("PRODUCT", "CREATE", product.getId(), product.getName(),
                Map.of("price", req.price(), "status", product.getStatus()));
        return product.getId();
    }

    @Transactional
    public void submitUpdate(Long id, ProductSaveReq req) {
        Product product = mustGet(id);
        validateSkus(req.skus());
        ensureNoPending(id);
        ProductAudit audit = createAudit(product, "UPDATE", writeJson(req));
        opLogService.record("PRODUCT", "SUBMIT_UPDATE", id, product.getName(),
                Map.of("auditId", audit.getId(), "price", req.price()));
    }

    @Transactional
    public void submitStatus(Long id, Integer status) {
        Product product = mustGet(id);
        ensureNoPending(id);
        int target = status != null && status == 1 ? 1 : 0;
        ProductAudit audit = createAudit(product, "STATUS", writeJson(Map.of("status", target)));
        opLogService.record("PRODUCT", "SUBMIT_STATUS", id, product.getName(),
                Map.of("auditId", audit.getId(), "status", target));
    }

    @Transactional
    public void submitDelete(Long id) {
        Product product = mustGet(id);
        ensureNoPending(id);
        ProductAudit audit = createAudit(product, "DELETE", "{}");
        opLogService.record("PRODUCT", "SUBMIT_DELETE", id, product.getName(),
                Map.of("auditId", audit.getId()));
    }

    @Transactional
    public void applyUpdate(Long id, ProductSaveReq req) {
        Product product = mustGet(id);
        validateSkus(req.skus());
        product = fromReq(product, req);
        product.setUpdatedAt(LocalDateTime.now());
        productMapper.updateById(product);

        Map<Long, ProductSku> existing = skuMapper.selectList(Wrappers.<ProductSku>lambdaQuery()
                        .eq(ProductSku::getProductId, id))
                .stream().collect(java.util.stream.Collectors.toMap(ProductSku::getId, s -> s));
        List<Long> keepIds = new ArrayList<>();
        int i = 0;
        for (ProductSaveReq.SkuItem item : req.skus()) {
            if (item.id() != null && existing.containsKey(item.id())) {
                ProductSku sku = existing.get(item.id());
                sku.setName(item.name());
                sku.setPrice(item.price());
                sku.setStock(item.stock());
                sku.setSort(i++);
                skuMapper.updateById(sku);
                keepIds.add(sku.getId());
            } else {
                ProductSku sku = toSku(id, item, i++);
                skuMapper.insert(sku);
                keepIds.add(sku.getId());
            }
        }
        List<Long> removed = existing.keySet().stream().filter(k -> !keepIds.contains(k)).toList();
        if (!removed.isEmpty()) {
            skuMapper.deleteBatchIds(removed);
            cartItemMapper.delete(Wrappers.<CartItem>lambdaQuery().in(CartItem::getSkuId, removed));
        }
        opLogService.record("PRODUCT", "UPDATE_APPLIED", id, product.getName(),
                Map.of("price", req.price(), "status", product.getStatus()));
    }

    @Transactional
    public void applyStatus(Long id, Integer status) {
        Product product = mustGet(id);
        product.setStatus(status != null && status == 1 ? 1 : 0);
        product.setUpdatedAt(LocalDateTime.now());
        productMapper.updateById(product);
        opLogService.record("PRODUCT", "STATUS_APPLIED", id, product.getName(),
                Map.of("status", product.getStatus()));
    }

    @Transactional
    public void applyDelete(Long id) {
        Product product = mustGet(id);
        skuMapper.delete(Wrappers.<ProductSku>lambdaQuery().eq(ProductSku::getProductId, id));
        cartItemMapper.delete(Wrappers.<CartItem>lambdaQuery().eq(CartItem::getProductId, id));
        productMapper.deleteById(id);
        opLogService.record("PRODUCT", "DELETE_APPLIED", id, product.getName(), null);
    }

    private void ensureNoPending(Long productId) {
        Long pending = auditMapper.selectCount(Wrappers.<ProductAudit>lambdaQuery()
                .eq(ProductAudit::getProductId, productId)
                .eq(ProductAudit::getStatus, 0));
        if (pending != null && pending > 0) {
            throw new BusinessException("该商品有待审核变更，请先完成审核");
        }
    }

    private ProductAudit createAudit(Product product, String action, String payload) {
        Admin admin = opLogService.currentAdmin();
        ProductAudit audit = new ProductAudit();
        audit.setProductId(product.getId());
        audit.setProductName(product.getName());
        audit.setAction(action);
        audit.setPayload(payload);
        audit.setStatus(0);
        audit.setSubmitterId(admin == null ? 0L : admin.getId());
        audit.setSubmitterName(admin == null ? "" : admin.getNickname());
        audit.setCreatedAt(LocalDateTime.now());
        auditMapper.insert(audit);
        return audit;
    }

    private String writeJson(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (Exception e) {
            throw new BusinessException("变更内容序列化失败");
        }
    }

    private Product mustGet(Long id) {
        Product product = productMapper.selectById(id);
        if (product == null) {
            throw new BusinessException("商品不存在");
        }
        return product;
    }

    private void validateSkus(List<ProductSaveReq.SkuItem> skus) {
        for (ProductSaveReq.SkuItem item : skus) {
            if (!StringUtils.hasText(item.name())) {
                throw new BusinessException("规格名称不能为空");
            }
            if (item.price() == null || item.price().signum() <= 0) {
                throw new BusinessException("规格价格必须大于0");
            }
            if (item.stock() == null || item.stock() < 0) {
                throw new BusinessException("规格库存不能为负数");
            }
        }
    }

    private Product fromReq(Product product, ProductSaveReq req) {
        product.setCategoryId(req.categoryId());
        product.setName(req.name().trim());
        product.setSubtitle(req.subtitle());
        product.setCover(req.cover());
        product.setImages(StringUtils.hasText(req.images()) ? req.images() : req.cover());
        product.setDetail(req.detail());
        product.setPrice(req.price());
        product.setOriginalPrice(req.originalPrice());
        product.setStatus(req.status() == null ? 1 : req.status() == 1 ? 1 : 0);
        product.setSort(req.sort() == null ? 0 : req.sort());
        product.setStock(req.skus().stream().mapToInt(ProductSaveReq.SkuItem::stock).sum());
        return product;
    }

    private ProductSku toSku(Long productId, ProductSaveReq.SkuItem item, int index) {
        ProductSku sku = new ProductSku();
        sku.setProductId(productId);
        sku.setName(item.name().trim());
        sku.setPrice(item.price());
        sku.setStock(Objects.requireNonNullElse(item.stock(), 0));
        sku.setSales(0);
        sku.setSort(index);
        return sku;
    }
}