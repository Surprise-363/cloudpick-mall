package com.mall.controller.app;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.mall.common.BusinessException;
import com.mall.common.Result;
import com.mall.entity.Product;
import com.mall.entity.ProductSku;
import com.mall.mapper.ProductMapper;
import com.mall.mapper.ProductSkuMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/app/products")
@RequiredArgsConstructor
public class AppProductController {

    private final ProductMapper productMapper;
    private final ProductSkuMapper skuMapper;

    @GetMapping
    public Result<Page<Product>> list(@RequestParam(defaultValue = "1") int page,
                                      @RequestParam(defaultValue = "10") int size,
                                      @RequestParam(required = false) String keyword,
                                      @RequestParam(required = false) Long categoryId) {
        var wrapper = Wrappers.<Product>lambdaQuery().eq(Product::getStatus, 1);
        if (StringUtils.hasText(keyword)) {
            wrapper.and(q -> q.like(Product::getName, keyword.trim())
                    .or().like(Product::getSubtitle, keyword.trim()));
        }
        if (categoryId != null) {
            wrapper.eq(Product::getCategoryId, categoryId);
        }
        wrapper.orderByDesc(Product::getSales).orderByDesc(Product::getId);
        return Result.ok(productMapper.selectPage(new Page<>(page, size), wrapper));
    }

    @GetMapping("/{id}")
    public Result<Map<String, Object>> detail(@PathVariable Long id) {
        Product product = productMapper.selectById(id);
        if (product == null || product.getStatus() != 1) {
            throw new BusinessException("商品不存在或已下架");
        }
        List<ProductSku> skus = skuMapper.selectList(Wrappers.<ProductSku>lambdaQuery()
                .eq(ProductSku::getProductId, id)
                .orderByAsc(ProductSku::getSort));
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("product", product);
        result.put("skus", skus);
        return Result.ok(result);
    }
}