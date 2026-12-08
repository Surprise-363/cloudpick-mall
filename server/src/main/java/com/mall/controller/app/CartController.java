package com.mall.controller.app;

import com.mall.common.AuthContext;
import com.mall.common.Result;
import com.mall.dto.CartAddReq;
import com.mall.dto.CartUpdateReq;
import com.mall.dto.SelectedReq;
import com.mall.service.CartService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/app/cart")
@RequiredArgsConstructor
public class CartController {

    private final CartService cartService;

    @GetMapping
    public Result<List<Map<String, Object>>> list() {
        return Result.ok(cartService.list(AuthContext.id()));
    }

    @GetMapping("/count")
    public Result<Integer> count() {
        return Result.ok(cartService.count(AuthContext.id()));
    }

    @PostMapping
    public Result<Void> add(@Valid @RequestBody CartAddReq req) {
        cartService.add(AuthContext.id(), req);
        return Result.ok();
    }

    @PutMapping("/{id}")
    public Result<Void> update(@PathVariable Long id, @RequestBody CartUpdateReq req) {
        cartService.update(AuthContext.id(), id, req);
        return Result.ok();
    }

    @PutMapping("/select-all")
    public Result<Void> selectAll(@RequestBody SelectedReq req) {
        cartService.selectAll(AuthContext.id(), req.selected());
        return Result.ok();
    }

    @DeleteMapping("/{id}")
    public Result<Void> remove(@PathVariable Long id) {
        cartService.remove(AuthContext.id(), id);
        return Result.ok();
    }
}