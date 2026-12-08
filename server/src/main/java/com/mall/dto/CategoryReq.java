package com.mall.dto;

import jakarta.validation.constraints.NotBlank;

public record CategoryReq(
        @NotBlank(message = "请填写分类名称") String name,
        String icon,
        Integer sort,
        Integer status) {
}