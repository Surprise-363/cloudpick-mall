package com.mall.controller.admin;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.mall.common.BusinessException;
import com.mall.common.Result;
import com.mall.entity.Banner;
import com.mall.mapper.BannerMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/admin/banners")
@RequiredArgsConstructor
public class AdminBannerController {

    private final BannerMapper bannerMapper;

    @GetMapping
    public Result<List<Banner>> list() {
        return Result.ok(bannerMapper.selectList(Wrappers.<Banner>lambdaQuery()
                .orderByAsc(Banner::getSort)
                .orderByAsc(Banner::getId)));
    }

    @PostMapping
    public Result<Void> create(@RequestBody Banner banner) {
        validate(banner);
        banner.setId(null);
        bannerMapper.insert(banner);
        return Result.ok();
    }

    @PutMapping("/{id}")
    public Result<Void> update(@PathVariable Long id, @RequestBody Banner banner) {
        Banner existing = bannerMapper.selectById(id);
        if (existing == null) {
            throw new BusinessException("轮播图不存在");
        }
        validate(banner);
        banner.setId(id);
        bannerMapper.updateById(banner);
        return Result.ok();
    }

    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        bannerMapper.deleteById(id);
        return Result.ok();
    }

    private void validate(Banner banner) {
        if (!StringUtils.hasText(banner.getImage())) {
            throw new BusinessException("请上传轮播图片");
        }
        if (banner.getLinkType() == null) {
            banner.setLinkType(0);
        }
        if (banner.getLinkType() != 0 && !StringUtils.hasText(banner.getLinkValue())) {
            throw new BusinessException("请选择跳转目标");
        }
        if (banner.getSort() == null) {
            banner.setSort(0);
        }
        if (banner.getStatus() == null) {
            banner.setStatus(1);
        }
        if (banner.getTitle() == null) {
            banner.setTitle("");
        }
        if (banner.getSubtitle() == null) {
            banner.setSubtitle("");
        }
        if (banner.getLinkValue() == null) {
            banner.setLinkValue("");
        }
    }
}