package com.mall.config;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.mall.entity.Admin;
import com.mall.mapper.AdminMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class DataInitializer implements CommandLineRunner {

    private final AdminMapper adminMapper;
    private final PasswordEncoder passwordEncoder;

    @Value("${mall.admin-default.username}")
    private String defaultUsername;

    @Value("${mall.admin-default.password}")
    private String defaultPassword;

    @Value("${mall.admin-default.reviewer-username:reviewer}")
    private String reviewerUsername;

    @Value("${mall.admin-default.reviewer-password:reviewer123}")
    private String reviewerPassword;

    @Override
    public void run(String... args) {
        ensureAdmin(defaultUsername, defaultPassword, "超级管理员");
        ensureAdmin(reviewerUsername, reviewerPassword, "审核员");
    }

    private void ensureAdmin(String username, String password, String nickname) {
        Long count = adminMapper.selectCount(
                Wrappers.<Admin>lambdaQuery().eq(Admin::getUsername, username));
        if (count == null || count == 0) {
            Admin admin = new Admin();
            admin.setUsername(username);
            admin.setPassword(passwordEncoder.encode(password));
            admin.setNickname(nickname);
            admin.setRole("ADMIN");
            admin.setStatus(1);
            adminMapper.insert(admin);
        }
    }
}