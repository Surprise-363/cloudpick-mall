package com.mall.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.mall.entity.AppUser;
import com.mall.entity.Product;
import com.mall.mapper.AppUserMapper;
import com.mall.mapper.OrderItemMapper;
import com.mall.mapper.OrderMapper;
import com.mall.mapper.ProductMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class DashboardService {

    private final OrderMapper orderMapper;
    private final OrderItemMapper orderItemMapper;
    private final ProductMapper productMapper;
    private final AppUserMapper appUserMapper;

    public Map<String, Object> summary() {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("todaySales", nvl(orderMapper.todaySales()));
        result.put("yesterdaySales", nvl(orderMapper.yesterdaySales()));
        result.put("todayOrders", orderMapper.todayOrders());
        result.put("pendingShip", orderMapper.pendingShip());
        result.put("totalProducts", productMapper.selectCount(
                Wrappers.<Product>lambdaQuery().eq(Product::getStatus, 1)));
        result.put("totalUsers", appUserMapper.selectCount(Wrappers.<AppUser>lambdaQuery()));
        return result;
    }

    public Map<String, Object> trend(int days) {
        int span = Math.min(Math.max(days, 1), 30);
        LocalDate start = LocalDate.now().minusDays(span - 1L);
        List<Map<String, Object>> rows = orderMapper.salesTrend(start.atStartOfDay());
        Map<String, Map<String, Object>> byDay = rows.stream()
                .collect(Collectors.toMap(r -> String.valueOf(r.get("d")), Function.identity(), (a, b) -> a));
        List<String> dates = new ArrayList<>();
        List<BigDecimal> sales = new ArrayList<>();
        List<Long> orders = new ArrayList<>();
        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("MM-dd");
        for (int i = 0; i < span; i++) {
            LocalDate day = start.plusDays(i);
            String key = day.format(fmt);
            dates.add(key);
            Map<String, Object> row = byDay.get(key);
            sales.add(row == null ? BigDecimal.ZERO : new BigDecimal(row.get("amount").toString()));
            orders.add(row == null ? 0L : Long.parseLong(row.get("cnt").toString()));
        }
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("dates", dates);
        result.put("sales", sales);
        result.put("orders", orders);
        return result;
    }

    public List<Map<String, Object>> categorySales() {
        return orderItemMapper.categorySales();
    }

    public List<Map<String, Object>> hotProducts() {
        return productMapper.hotProducts();
    }

    public List<Map<String, Object>> latestOrders() {
        return orderMapper.latestOrders();
    }

    private BigDecimal nvl(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }
}