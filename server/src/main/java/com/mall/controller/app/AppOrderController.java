package com.mall.controller.app;

import com.mall.common.AuthContext;
import com.mall.common.Result;
import com.mall.dto.OrderCreateReq;
import com.mall.service.OrderService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/app/orders")
@RequiredArgsConstructor
public class AppOrderController {

    private final OrderService orderService;

    @PostMapping
    public Result<Map<String, Object>> create(@RequestBody OrderCreateReq req) {
        return Result.ok(orderService.create(AuthContext.id(), req));
    }

    @GetMapping
    public Result<List<Map<String, Object>>> list(@RequestParam(required = false) Integer status) {
        return Result.ok(orderService.list(AuthContext.id(), status));
    }

    @GetMapping("/{id}")
    public Result<Map<String, Object>> detail(@PathVariable Long id) {
        return Result.ok(orderService.detail(AuthContext.id(), id));
    }

    @PostMapping("/{id}/pay")
    public Result<Void> pay(@PathVariable Long id) {
        orderService.pay(AuthContext.id(), id);
        return Result.ok();
    }

    @PostMapping("/{id}/cancel")
    public Result<Void> cancel(@PathVariable Long id) {
        orderService.cancel(AuthContext.id(), id);
        return Result.ok();
    }

    @PostMapping("/{id}/confirm")
    public Result<Void> confirm(@PathVariable Long id) {
        orderService.confirm(AuthContext.id(), id);
        return Result.ok();
    }
}