package com.mall.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.mall.entity.Product;
import org.apache.ibatis.annotations.Select;

import java.util.List;
import java.util.Map;

public interface ProductMapper extends BaseMapper<Product> {

    @Select("select id, name, cover, price, sales, stock, status from product order by sales desc limit 5")
    List<Map<String, Object>> hotProducts();
}