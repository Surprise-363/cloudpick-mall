package com.mall.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.mall.entity.ProductSku;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

public interface ProductSkuMapper extends BaseMapper<ProductSku> {

    @Update("update product_sku set stock = stock - #{qty} where id = #{id} and stock >= #{qty}")
    int deductStock(@Param("id") Long id, @Param("qty") int qty);

    @Update("update product_sku set stock = stock + #{qty} where id = #{id}")
    int restoreStock(@Param("id") Long id, @Param("qty") int qty);

    @Update("update product_sku set sales = sales + #{qty} where id = #{id}")
    int increaseSales(@Param("id") Long id, @Param("qty") int qty);
}