package com.mall.controller.admin;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.mall.common.Result;
import com.mall.entity.OpLog;
import com.mall.mapper.OpLogMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/logs")
@RequiredArgsConstructor
public class AdminLogController {

    private final OpLogMapper opLogMapper;

    @GetMapping
    public Result<Page<OpLog>> list(@RequestParam(defaultValue = "1") int page,
                                    @RequestParam(defaultValue = "10") int size,
                                    @RequestParam(required = false) String module) {
        var wrapper = Wrappers.<OpLog>lambdaQuery();
        if (StringUtils.hasText(module)) {
            wrapper.eq(OpLog::getModule, module.trim());
        }
        wrapper.orderByDesc(OpLog::getId);
        return Result.ok(opLogMapper.selectPage(new Page<>(page, size), wrapper));
    }
}