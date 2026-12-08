package com.mall.dto;

import jakarta.validation.constraints.Min;

public record CartUpdateReq(@Min(value = 1, message = "数量至少为1") Integer quantity, Integer selected) {
}