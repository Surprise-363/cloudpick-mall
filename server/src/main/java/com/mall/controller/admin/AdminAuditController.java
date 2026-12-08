package com.mall.controller.admin;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.mall.common.Result;
import com.mall.dto.ReviewReq;
import com.mall.entity.ProductAudit;
import com.mall.service.AuditService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/admin/audits")
@RequiredArgsConstructor
public class AdminAuditController {

    private final AuditService auditService;

    @GetMapping
    public Result<Page<ProductAudit>> list(@RequestParam(defaultValue = "1") int page,
                                           @RequestParam(defaultValue = "10") int size,
                                           @RequestParam(required = false) Integer status) {
        return Result.ok(auditService.page(page, size, status));
    }

    @GetMapping("/pending-ids")
    public Result<List<Long>> pendingIds() {
        return Result.ok(auditService.pendingProductIds());
    }

    @GetMapping("/pending-count")
    public Result<Long> pendingCount() {
        return Result.ok(auditService.pendingCount());
    }

    @GetMapping("/{id}")
    public Result<ProductAudit> detail(@PathVariable Long id) {
        return Result.ok(auditService.detail(id));
    }

    @PostMapping("/{id}/approve")
    public Result<Void> approve(@PathVariable Long id, @RequestBody(required = false) ReviewReq req) {
        auditService.approve(id, req == null ? "" : req.comment());
        return Result.ok();
    }

    @PostMapping("/{id}/reject")
    public Result<Void> reject(@PathVariable Long id, @RequestBody ReviewReq req) {
        auditService.reject(id, req == null ? "" : req.comment());
        return Result.ok();
    }
}