package com.mall.dto;

import jakarta.validation.constraints.NotBlank;

public record ShipReq(
        @NotBlank(message = "请填写物流公司") String company,
        @NotBlank(message = "请填写运单号") String trackingNo) {
}