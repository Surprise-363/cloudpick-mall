package com.mall.scheduler;

import com.mall.service.OrderService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class OrderScheduler {

    private final OrderService orderService;

    @Scheduled(fixedDelay = 60_000, initialDelay = 30_000)
    public void closeTimeoutOrders() {
        try {
            int closed = orderService.closeTimeoutOrders();
            if (closed > 0) {
                log.info("[定时任务] 自动关闭超时未支付订单 {} 笔", closed);
            }
        } catch (Exception e) {
            log.error("[定时任务] 关闭超时订单失败", e);
        }
    }

    @Scheduled(fixedDelay = 60_000, initialDelay = 45_000)
    public void autoConfirmOrders() {
        try {
            int confirmed = orderService.autoConfirmOrders();
            if (confirmed > 0) {
                log.info("[定时任务] 自动确认收货 {} 笔", confirmed);
            }
        } catch (Exception e) {
            log.error("[定时任务] 自动确认收货失败", e);
        }
    }
}