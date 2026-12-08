package com.mall.controller.admin;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.mall.common.BusinessException;
import com.mall.common.Result;
import com.mall.dto.StatusReq;
import com.mall.entity.AppUser;
import com.mall.entity.MallOrder;
import com.mall.mapper.AppUserMapper;
import com.mall.mapper.OrderMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/admin/users")
@RequiredArgsConstructor
public class AdminUserController {

    private final AppUserMapper appUserMapper;
    private final OrderMapper orderMapper;

    @GetMapping
    public Result<Page<Map<String, Object>>> list(@RequestParam(defaultValue = "1") int page,
                                                  @RequestParam(defaultValue = "10") int size,
                                                  @RequestParam(required = false) String keyword) {
        var wrapper = Wrappers.<AppUser>lambdaQuery();
        if (StringUtils.hasText(keyword)) {
            wrapper.and(q -> q.like(AppUser::getNickname, keyword.trim())
                    .or().like(AppUser::getPhone, keyword.trim()));
        }
        wrapper.orderByDesc(AppUser::getId);
        Page<AppUser> pageData = appUserMapper.selectPage(new Page<>(page, size), wrapper);
        List<Map<String, Object>> rows = new ArrayList<>();
        for (AppUser user : pageData.getRecords()) {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("id", user.getId());
            row.put("nickname", user.getNickname());
            row.put("avatar", user.getAvatar());
            row.put("phone", user.getPhone());
            row.put("gender", user.getGender());
            row.put("status", user.getStatus());
            row.put("createdAt", user.getCreatedAt());
            row.put("lastLoginAt", user.getLastLoginAt());
            row.put("orderCount", orderMapper.selectCount(Wrappers.<MallOrder>lambdaQuery()
                    .eq(MallOrder::getUserId, user.getId())));
            rows.add(row);
        }
        Page<Map<String, Object>> result = new Page<>(pageData.getCurrent(), pageData.getSize(), pageData.getTotal());
        result.setRecords(rows);
        return Result.ok(result);
    }

    @PutMapping("/{id}/status")
    public Result<Void> updateStatus(@PathVariable Long id, @RequestBody StatusReq req) {
        AppUser user = appUserMapper.selectById(id);
        if (user == null) {
            throw new BusinessException("用户不存在");
        }
        user.setStatus(req.status() != null && req.status() == 1 ? 1 : 0);
        appUserMapper.updateById(user);
        return Result.ok();
    }
}