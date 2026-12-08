package com.mall.dto;

import java.util.List;

public record OrderCreateReq(
        Long addressId,
        String remark,
        List<Long> cartItemIds,
        Long productId,
        Long skuId,
        Integer quantity) {
}