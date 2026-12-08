package com.mall.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record CartAddReq(
        @NotNull(message = "商品不能为空") Long productId,
        @NotNull(message = "规格不能为空") Long skuId,
        @NotNull(message = "数量不能为空") @Min(value = 1, message = "数量至少为1") Integer quantity) {
}