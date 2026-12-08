package com.mall.controller.admin;

import com.mall.common.Result;
import com.mall.service.OrderService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/admin/jobs")
@RequiredArgsConstructor
public class AdminJobController {

    private final OrderService orderService;

    @PostMapping("/run")
    public Result<Map<String, Object>> run() {
        int closed = orderService.closeTimeoutOrders();
        int confirmed = orderService.autoConfirmOrders();
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("closed", closed);
        result.put("confirmed", confirmed);
        return Result.ok(result);
    }
}