package com.mall.controller.app;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.mall.common.Result;
import com.mall.entity.Banner;
import com.mall.entity.Category;
import com.mall.entity.Product;
import com.mall.mapper.BannerMapper;
import com.mall.mapper.CategoryMapper;
import com.mall.mapper.ProductMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/app")
@RequiredArgsConstructor
public class HomeController {

    private final BannerMapper bannerMapper;
    private final CategoryMapper categoryMapper;
    private final ProductMapper productMapper;

    @GetMapping("/home")
    public Result<Map<String, Object>> home() {
        List<Banner> banners = bannerMapper.selectList(Wrappers.<Banner>lambdaQuery()
                .eq(Banner::getStatus, 1)
                .orderByAsc(Banner::getSort));
        List<Category> categories = categoryMapper.selectList(Wrappers.<Category>lambdaQuery()
                .eq(Category::getStatus, 1)
                .orderByAsc(Category::getSort));
        List<Product> recommend = productMapper.selectList(Wrappers.<Product>lambdaQuery()
                .eq(Product::getStatus, 1)
                .orderByDesc(Product::getSales));
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("banners", banners);
        result.put("categories", categories);
        result.put("recommend", recommend);
        return Result.ok(result);
    }
}