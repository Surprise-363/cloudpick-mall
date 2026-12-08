package com.mall.controller.app;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.mall.common.AuthContext;
import com.mall.common.BusinessException;
import com.mall.common.Result;
import com.mall.entity.AppUser;
import com.mall.entity.MallOrder;
import com.mall.mapper.AppUserMapper;
import com.mall.mapper.OrderMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/app/user")
@RequiredArgsConstructor
public class AppUserController {

    private final AppUserMapper appUserMapper;
    private final OrderMapper orderMapper;

    @GetMapping("/profile")
    public Result<Map<String, Object>> profile() {
        Long userId = AuthContext.id();
        AppUser user = appUserMapper.selectById(userId);
        if (user == null) {
            throw new BusinessException(401, "用户不存在");
        }
        Map<String, Object> stats = new LinkedHashMap<>();
        stats.put("pendingPay", countByStatus(userId, 0));
        stats.put("pendingShip", countByStatus(userId, 1));
        stats.put("pendingReceive", countByStatus(userId, 2));
        stats.put("finished", countByStatus(userId, 3));
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("user", user);
        result.put("stats", stats);
        return Result.ok(result);
    }

    private long countByStatus(Long userId, int status) {
        return orderMapper.selectCount(Wrappers.<MallOrder>lambdaQuery()
                .eq(MallOrder::getUserId, userId)
                .eq(MallOrder::getStatus, status));
    }
}