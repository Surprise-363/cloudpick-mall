package com.mall.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.mall.common.AuthContext;
import com.mall.entity.Admin;
import com.mall.entity.OpLog;
import com.mall.mapper.AdminMapper;
import com.mall.mapper.OpLogMapper;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.time.LocalDateTime;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class OpLogService {

    private final OpLogMapper opLogMapper;
    private final AdminMapper adminMapper;
    private final ObjectMapper objectMapper;

    public Admin currentAdmin() {
        try {
            return adminMapper.selectById(AuthContext.id());
        } catch (Exception e) {
            return null;
        }
    }

    public void record(String module, String action, Long targetId, String targetName, Map<String, Object> detail) {
        try {
            Admin admin = currentAdmin();
            OpLog entry = new OpLog();
            entry.setAdminId(admin == null ? null : admin.getId());
            entry.setAdminName(admin == null ? "系统" : admin.getNickname());
            entry.setModule(module);
            entry.setAction(action);
            entry.setTargetId(targetId);
            entry.setTargetName(targetName == null ? "" : targetName);
            entry.setDetail(detail == null ? null : objectMapper.writeValueAsString(detail));
            entry.setIp(clientIp());
            entry.setCreatedAt(LocalDateTime.now());
            opLogMapper.insert(entry);
        } catch (Exception e) {
            log.warn("记录操作日志失败: {}", e.getMessage());
        }
    }

    private String clientIp() {
        ServletRequestAttributes attrs = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
        if (attrs == null) {
            return "";
        }
        HttpServletRequest request = attrs.getRequest();
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            return forwarded.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }
}