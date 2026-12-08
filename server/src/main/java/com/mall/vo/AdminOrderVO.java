package com.mall.vo;

import com.mall.entity.OrderItem;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Data
public class AdminOrderVO {
    private Long id;
    private String orderNo;
    private Long userId;
    private String nickname;
    private String avatar;
    private BigDecimal payAmount;
    private BigDecimal freight;
    private Integer status;
    private String receiver;
    private String phone;
    private String address;
    private String remark;
    private LocalDateTime payTime;
    private LocalDateTime shipTime;
    private LocalDateTime finishTime;
    private LocalDateTime createdAt;
    private String trackingCompany;
    private String trackingNo;
    private Integer itemCount;
    private String cover;
    private List<OrderItem> items;
}