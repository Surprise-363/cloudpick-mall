package com.mall.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.mall.entity.MallOrder;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

public interface OrderMapper extends BaseMapper<MallOrder> {

    @Select("select coalesce(sum(pay_amount),0) from mall_order where status in (1,2,3) and date(pay_time) = curdate()")
    BigDecimal todaySales();

    @Select("select coalesce(sum(pay_amount),0) from mall_order where status in (1,2,3) and date(pay_time) = curdate() - interval 1 day")
    BigDecimal yesterdaySales();

    @Select("select count(*) from mall_order where date(created_at) = curdate()")
    long todayOrders();

    @Select("select count(*) from mall_order where status = 1")
    long pendingShip();

    @Select("select date_format(pay_time, '%m-%d') as d, coalesce(sum(pay_amount),0) as amount, count(*) as cnt " +
            "from mall_order where status in (1,2,3) and pay_time >= #{start} " +
            "group by date_format(pay_time, '%m-%d') order by min(pay_time)")
    List<Map<String, Object>> salesTrend(@Param("start") LocalDateTime start);

    @Select("select o.id, o.order_no as orderNo, o.pay_amount as payAmount, o.status, o.created_at as createdAt, " +
            "u.nickname, u.avatar from mall_order o left join app_user u on u.id = o.user_id " +
            "order by o.id desc limit 6")
    List<Map<String, Object>> latestOrders();
}