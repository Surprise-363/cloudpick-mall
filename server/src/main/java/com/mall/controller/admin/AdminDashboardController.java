package com.mall.controller.admin;

import com.mall.common.Result;
import com.mall.service.DashboardService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/admin/dashboard")
@RequiredArgsConstructor
public class AdminDashboardController {

    private final DashboardService dashboardService;

    @GetMapping("/all")
    public Result<Map<String, Object>> all(@RequestParam(defaultValue = "7") int days) {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("summary", dashboardService.summary());
        result.put("trend", dashboardService.trend(days));
        result.put("categories", dashboardService.categorySales());
        result.put("hotProducts", dashboardService.hotProducts());
        result.put("latestOrders", dashboardService.latestOrders());
        return Result.ok(result);
    }
}