package com.mall.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.mall.entity.OrderItem;
import org.apache.ibatis.annotations.Select;

import java.util.List;
import java.util.Map;

public interface OrderItemMapper extends BaseMapper<OrderItem> {

    @Select("select c.name, coalesce(sum(oi.total),0) as amount from order_item oi " +
            "join mall_order o on o.id = oi.order_id and o.status in (1,2,3) " +
            "join product p on p.id = oi.product_id join category c on c.id = p.category_id " +
            "group by c.id, c.name order by amount desc")
    List<Map<String, Object>> categorySales();
}