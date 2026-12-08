package com.mall.controller.admin;

import com.mall.common.AuthContext;
import com.mall.common.BusinessException;
import com.mall.common.Result;
import com.mall.dto.AdminLoginReq;
import com.mall.entity.Admin;
import com.mall.mapper.AdminMapper;
import com.mall.service.AuthService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/admin/auth")
@RequiredArgsConstructor
public class AdminAuthController {

    private final AuthService authService;
    private final AdminMapper adminMapper;

    @PostMapping("/login")
    public Result<Map<String, Object>> login(@Valid @RequestBody AdminLoginReq req) {
        return Result.ok(authService.adminLogin(req));
    }

    @GetMapping("/profile")
    public Result<Admin> profile() {
        Admin admin = adminMapper.selectById(AuthContext.id());
        if (admin == null) {
            throw new BusinessException(401, "账号不存在");
        }
        admin.setPassword(null);
        return Result.ok(admin);
    }
}