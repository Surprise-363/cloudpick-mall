package com.mall.controller.app;

import com.mall.common.Result;
import com.mall.service.ConfigService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/app/config")
@RequiredArgsConstructor
public class AppConfigController {

    private final ConfigService configService;

    @GetMapping
    public Result<Map<String, Object>> config() {
        return Result.ok(configService.appConfig());
    }
}