package com.mall.controller.admin;

import com.mall.common.Result;
import com.mall.service.ConfigService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/admin/config")
@RequiredArgsConstructor
public class AdminConfigController {

    private final ConfigService configService;

    @GetMapping
    public Result<Map<String, String>> get() {
        return Result.ok(configService.all());
    }

    @PutMapping
    public Result<Void> update(@RequestBody Map<String, String> values) {
        configService.update(values);
        return Result.ok();
    }
}