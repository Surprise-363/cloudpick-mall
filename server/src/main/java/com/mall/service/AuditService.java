package com.mall.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.mall.common.AuthContext;
import com.mall.common.BusinessException;
import com.mall.dto.ProductSaveReq;
import com.mall.entity.Admin;
import com.mall.entity.ProductAudit;
import com.mall.mapper.ProductAuditMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class AuditService {

    private final ProductAuditMapper auditMapper;
    private final ProductService productService;
    private final OpLogService opLogService;
    private final ObjectMapper objectMapper;

    public Page<ProductAudit> page(int page, int size, Integer status) {
        var wrapper = Wrappers.<ProductAudit>lambdaQuery();
        if (status != null) {
            wrapper.eq(ProductAudit::getStatus, status);
        }
        wrapper.orderByDesc(ProductAudit::getId);
        return auditMapper.selectPage(new Page<>(page, size), wrapper);
    }

    public long pendingCount() {
        Long count = auditMapper.selectCount(Wrappers.<ProductAudit>lambdaQuery()
                .eq(ProductAudit::getStatus, 0));
        return count == null ? 0 : count;
    }

    public List<Long> pendingProductIds() {
        return auditMapper.selectList(Wrappers.<ProductAudit>lambdaQuery()
                        .eq(ProductAudit::getStatus, 0))
                .stream().map(ProductAudit::getProductId).distinct().toList();
    }

    public ProductAudit detail(Long id) {
        return mustGet(id);
    }

    @Transactional
    public void approve(Long id, String comment) {
        ProductAudit audit = mustGet(id);
        if (audit.getStatus() != 0) {
            throw new BusinessException("该申请已处理，请刷新后查看");
        }
        if (audit.getSubmitterId().equals(AuthContext.id())) {
            throw new BusinessException("不能审核自己提交的变更，请切换审核员账号");
        }
        applyChange(audit);
        finish(audit, 1, comment);
        opLogService.record("AUDIT", "APPROVE", audit.getProductId(), audit.getProductName(),
                Map.of("auditId", id, "action", audit.getAction()));
    }

    @Transactional
    public void reject(Long id, String comment) {
        ProductAudit audit = mustGet(id);
        if (audit.getStatus() != 0) {
            throw new BusinessException("该申请已处理，请刷新后查看");
        }
        if (!StringUtils.hasText(comment)) {
            throw new BusinessException("请填写驳回原因");
        }
        finish(audit, 2, comment);
        opLogService.record("AUDIT", "REJECT", audit.getProductId(), audit.getProductName(),
                Map.of("auditId", id, "action", audit.getAction(), "comment", comment.trim()));
    }

    private void applyChange(ProductAudit audit) {
        switch (audit.getAction()) {
            case "UPDATE" -> productService.applyUpdate(audit.getProductId(), parseSaveReq(audit));
            case "STATUS" -> productService.applyStatus(audit.getProductId(), parseStatus(audit));
            case "DELETE" -> productService.applyDelete(audit.getProductId());
            default -> throw new BusinessException("未知的变更类型：" + audit.getAction());
        }
    }

    private ProductSaveReq parseSaveReq(ProductAudit audit) {
        try {
            return objectMapper.readValue(audit.getPayload(), ProductSaveReq.class);
        } catch (Exception e) {
            throw new BusinessException("变更内容解析失败");
        }
    }

    private int parseStatus(ProductAudit audit) {
        try {
            Map<?, ?> payload = objectMapper.readValue(audit.getPayload(), Map.class);
            Object value = payload.get("status");
            return value instanceof Number number ? number.intValue() : 0;
        } catch (Exception e) {
            throw new BusinessException("变更内容解析失败");
        }
    }

    private void finish(ProductAudit audit, int status, String comment) {
        Admin reviewer = opLogService.currentAdmin();
        audit.setStatus(status);
        audit.setReviewerId(reviewer == null ? null : reviewer.getId());
        audit.setReviewerName(reviewer == null ? "" : reviewer.getNickname());
        audit.setReviewComment(comment == null ? "" : comment.trim());
        audit.setReviewedAt(LocalDateTime.now());
        auditMapper.updateById(audit);
    }

    private ProductAudit mustGet(Long id) {
        ProductAudit audit = auditMapper.selectById(id);
        if (audit == null) {
            throw new BusinessException("审核记录不存在");
        }
        return audit;
    }
}