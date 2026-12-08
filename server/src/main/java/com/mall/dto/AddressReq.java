package com.mall.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record AddressReq(
        @NotBlank(message = "请填写收货人") String receiver,
        @NotBlank(message = "请填写手机号") @Pattern(regexp = "^1\\d{10}$", message = "手机号格式不正确") String phone,
        @NotBlank(message = "请选择省份") String province,
        @NotBlank(message = "请选择城市") String city,
        @NotBlank(message = "请选择区县") String district,
        @NotBlank(message = "请填写详细地址") String detail,
        Integer isDefault) {
}