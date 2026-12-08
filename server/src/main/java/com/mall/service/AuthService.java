package com.mall.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.mall.common.BusinessException;
import com.mall.common.JwtUtil;
import com.mall.dto.AdminLoginReq;
import com.mall.dto.AppLoginReq;
import com.mall.entity.Admin;
import com.mall.entity.AppUser;
import com.mall.mapper.AdminMapper;
import com.mall.mapper.AppUserMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestClient;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final AdminMapper adminMapper;
    private final AppUserMapper appUserMapper;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;

    @Value("${mall.wechat.appid:}")
    private String wechatAppid;

    @Value("${mall.wechat.secret:}")
    private String wechatSecret;

    public Map<String, Object> adminLogin(AdminLoginReq req) {
        Admin admin = adminMapper.selectOne(
                Wrappers.<Admin>lambdaQuery().eq(Admin::getUsername, req.username()));
        if (admin == null || !passwordEncoder.matches(req.password(), admin.getPassword())) {
            throw new BusinessException("用户名或密码错误");
        }
        if (admin.getStatus() == null || admin.getStatus() != 1) {
            throw new BusinessException("账号已被禁用");
        }
        String token = jwtUtil.generate(admin.getId(), "ADMIN");
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("token", token);
        result.put("admin", Map.of(
                "id", admin.getId(),
                "username", admin.getUsername(),
                "nickname", admin.getNickname(),
                "avatar", admin.getAvatar() == null ? "" : admin.getAvatar()));
        return result;
    }

    public Map<String, Object> appLogin(AppLoginReq req) {
        String openid = resolveOpenid(req.code());
        AppUser user = appUserMapper.selectOne(
                Wrappers.<AppUser>lambdaQuery().eq(AppUser::getOpenid, openid));
        LocalDateTime now = LocalDateTime.now();
        if (user == null) {
            user = new AppUser();
            user.setOpenid(openid);
            user.setNickname(StringUtils.hasText(req.nickname()) ? req.nickname() : "云选用户");
            user.setAvatar(req.avatar() == null ? "" : req.avatar());
            user.setGender(0);
            user.setStatus(1);
            user.setCreatedAt(now);
            user.setLastLoginAt(now);
            appUserMapper.insert(user);
        } else {
            if (user.getStatus() != null && user.getStatus() == 0) {
                throw new BusinessException("账号已被禁用，请联系客服");
            }
            if (StringUtils.hasText(req.nickname())) {
                user.setNickname(req.nickname());
            }
            if (StringUtils.hasText(req.avatar())) {
                user.setAvatar(req.avatar());
            }
            user.setLastLoginAt(now);
            appUserMapper.updateById(user);
        }
        String token = jwtUtil.generate(user.getId(), "USER");
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("token", token);
        result.put("user", user);
        return result;
    }

    private String resolveOpenid(String code) {
        if (!StringUtils.hasText(wechatAppid) || !StringUtils.hasText(wechatSecret)) {
            String seed = StringUtils.hasText(code) ? code : UUID.randomUUID().toString();
            return "dev_" + seed.replaceAll("[^a-zA-Z0-9_-]", "_");
        }
        try {
            @SuppressWarnings("unchecked")
            Map<String, Object> resp = RestClient.create().get()
                    .uri("https://api.weixin.qq.com/sns/jscode2session?appid={appid}&secret={secret}&js_code={code}&grant_type=authorization_code",
                            wechatAppid, wechatSecret, code)
                    .retrieve()
                    .body(Map.class);
            if (resp == null || resp.get("openid") == null) {
                Object errmsg = resp == null ? "未知错误" : resp.get("errmsg");
                throw new BusinessException("微信登录失败：" + errmsg);
            }
            return String.valueOf(resp.get("openid"));
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            throw new BusinessException("微信服务连接失败，请稍后重试");
        }
    }
}