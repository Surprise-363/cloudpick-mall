package com.mall.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.util.List;

public record ProductSaveReq(
        @NotNull(message = "请选择分类") Long categoryId,
        @NotBlank(message = "请填写商品名称") String name,
        String subtitle,
        @NotBlank(message = "请上传商品主图") String cover,
        String images,
        String detail,
        @NotNull(message = "请填写价格") @DecimalMin(value = "0.01", message = "价格必须大于0") BigDecimal price,
        BigDecimal originalPrice,
        Integer status,
        Integer sort,
        @NotEmpty(message = "请至少添加一个规格") List<SkuItem> skus) {

    public record SkuItem(Long id, @NotBlank String name,
                          @NotNull @DecimalMin(value = "0.01") BigDecimal price,
                          @NotNull Integer stock) {
    }
}