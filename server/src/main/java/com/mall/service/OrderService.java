package com.mall.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.mall.common.BusinessException;
import com.mall.dto.OrderCreateReq;
import com.mall.dto.ShipReq;
import com.mall.entity.Address;
import com.mall.entity.AppUser;
import com.mall.entity.MallOrder;
import com.mall.entity.OrderItem;
import com.mall.entity.Product;
import com.mall.entity.ProductSku;
import com.mall.mapper.AddressMapper;
import com.mall.mapper.AppUserMapper;
import com.mall.mapper.CartItemMapper;
import com.mall.mapper.OrderItemMapper;
import com.mall.mapper.OrderMapper;
import com.mall.mapper.ProductMapper;
import com.mall.mapper.ProductSkuMapper;
import com.mall.entity.CartItem;
import com.mall.vo.AdminOrderVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class OrderService {

    private final OrderMapper orderMapper;
    private final OrderItemMapper orderItemMapper;
    private final CartItemMapper cartItemMapper;
    private final ProductMapper productMapper;
    private final ProductSkuMapper skuMapper;
    private final AddressMapper addressMapper;
    private final AppUserMapper appUserMapper;
    private final ConfigService configService;

    private record Line(Product product, ProductSku sku, int quantity, CartItem cart) {
    }

    @Transactional
    public Map<String, Object> create(Long userId, OrderCreateReq req) {
        if (req.addressId() == null) {
            throw new BusinessException("请选择收货地址");
        }
        Address address = addressMapper.selectById(req.addressId());
        if (address == null || !address.getUserId().equals(userId)) {
            throw new BusinessException("收货地址不存在");
        }
        List<Line> lines = new ArrayList<>();
        if (req.cartItemIds() != null && !req.cartItemIds().isEmpty()) {
            List<CartItem> carts = cartItemMapper.selectList(Wrappers.<CartItem>lambdaQuery()
                    .eq(CartItem::getUserId, userId)
                    .in(CartItem::getId, req.cartItemIds()));
            for (CartItem cart : carts) {
                lines.add(buildLine(cart.getProductId(), cart.getSkuId(), cart.getQuantity(), cart));
            }
        } else {
            int qty = req.quantity() == null ? 1 : req.quantity();
            lines.add(buildLine(req.productId(), req.skuId(), qty, null));
        }
        if (lines.isEmpty()) {
            throw new BusinessException("请选择要购买的商品");
        }

        BigDecimal total = BigDecimal.ZERO;
        for (Line line : lines) {
            int rows = skuMapper.deductStock(line.sku().getId(), line.quantity());
            if (rows == 0) {
                throw new BusinessException("「" + line.product().getName() + "」库存不足");
            }
            productMapper.update(null, Wrappers.<Product>lambdaUpdate()
                    .eq(Product::getId, line.product().getId())
                    .ge(Product::getStock, line.quantity())
                    .setSql("stock = stock - " + line.quantity()));
            total = total.add(line.sku().getPrice().multiply(BigDecimal.valueOf(line.quantity())));
        }

        LocalDateTime now = LocalDateTime.now();
        BigDecimal freight = calcFreight(total);
        BigDecimal payAmount = total.add(freight);
        MallOrder order = new MallOrder();
        order.setOrderNo(generateOrderNo());
        order.setUserId(userId);
        order.setTotalAmount(total);
        order.setPayAmount(payAmount);
        order.setFreight(freight);
        order.setStatus(0);
        order.setReceiver(address.getReceiver());
        order.setPhone(address.getPhone());
        order.setAddress(address.getProvince() + address.getCity() + address.getDistrict() + address.getDetail());
        order.setRemark(req.remark());
        order.setCreatedAt(now);
        orderMapper.insert(order);

        for (Line line : lines) {
            OrderItem item = new OrderItem();
            item.setOrderId(order.getId());
            item.setProductId(line.product().getId());
            item.setSkuId(line.sku().getId());
            item.setProductName(line.product().getName());
            item.setSkuName(line.sku().getName());
            item.setCover(line.product().getCover());
            item.setPrice(line.sku().getPrice());
            item.setQuantity(line.quantity());
            item.setTotal(line.sku().getPrice().multiply(BigDecimal.valueOf(line.quantity())));
            orderItemMapper.insert(item);
            if (line.cart() != null) {
                cartItemMapper.deleteById(line.cart().getId());
            }
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("orderId", order.getId());
        result.put("orderNo", order.getOrderNo());
        result.put("payAmount", payAmount);
        return result;
    }

    private BigDecimal calcFreight(BigDecimal goodsTotal) {
        BigDecimal freight = configService.decimal("freightAmount", new BigDecimal("8"));
        BigDecimal threshold = configService.decimal("freeFreightThreshold", new BigDecimal("99"));
        if (threshold.signum() > 0 && goodsTotal.compareTo(threshold) >= 0) {
            return BigDecimal.ZERO;
        }
        return freight.max(BigDecimal.ZERO);
    }

    private Line buildLine(Long productId, Long skuId, int quantity, CartItem cart) {
        if (productId == null || skuId == null) {
            throw new BusinessException("商品信息不完整");
        }
        if (quantity < 1) {
            throw new BusinessException("购买数量不正确");
        }
        Product product = productMapper.selectById(productId);
        if (product == null || product.getStatus() != 1) {
            throw new BusinessException("部分商品已下架，请重新选择");
        }
        ProductSku sku = skuMapper.selectById(skuId);
        if (sku == null || !sku.getProductId().equals(productId)) {
            throw new BusinessException("商品规格不存在");
        }
        return new Line(product, sku, quantity, cart);
    }

    private String generateOrderNo() {
        String ts = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHHmmssSSS"));
        return "M" + ts + ThreadLocalRandom.current().nextInt(10, 100);
    }

    public List<Map<String, Object>> list(Long userId, Integer status) {
        var wrapper = Wrappers.<MallOrder>lambdaQuery().eq(MallOrder::getUserId, userId);
        if (status != null) {
            wrapper.eq(MallOrder::getStatus, status);
        }
        wrapper.orderByDesc(MallOrder::getId);
        List<MallOrder> orders = orderMapper.selectList(wrapper);
        if (orders.isEmpty()) {
            return List.of();
        }
        Map<Long, List<OrderItem>> itemMap = loadItems(orders.stream().map(MallOrder::getId).toList());
        List<Map<String, Object>> result = new ArrayList<>();
        for (MallOrder order : orders) {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("order", order);
            row.put("items", itemMap.getOrDefault(order.getId(), List.of()));
            result.add(row);
        }
        return result;
    }

    public Map<String, Object> detail(Long userId, Long id) {
        MallOrder order = getOwned(userId, id);
        return orderDetailMap(order);
    }

    private Map<String, Object> orderDetailMap(MallOrder order) {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("order", order);
        result.put("items", orderItemMapper.selectList(Wrappers.<OrderItem>lambdaQuery()
                .eq(OrderItem::getOrderId, order.getId())));
        return result;
    }

    @Transactional
    public void pay(Long userId, Long id) {
        MallOrder order = getOwned(userId, id);
        if (order.getStatus() != 0) {
            throw new BusinessException("订单状态已变化，请刷新后重试");
        }
        order.setStatus(1);
        order.setPayTime(LocalDateTime.now());
        orderMapper.updateById(order);
        for (OrderItem item : orderItemMapper.selectList(Wrappers.<OrderItem>lambdaQuery()
                .eq(OrderItem::getOrderId, order.getId()))) {
            skuMapper.increaseSales(item.getSkuId(), item.getQuantity());
            productMapper.update(null, Wrappers.<Product>lambdaUpdate()
                    .eq(Product::getId, item.getProductId())
                    .setSql("sales = sales + " + item.getQuantity()));
        }
    }

    @Transactional
    public void cancel(Long userId, Long id) {
        MallOrder order = getOwned(userId, id);
        if (order.getStatus() != 0) {
            throw new BusinessException("仅待付款订单可取消");
        }
        restoreStock(order.getId());
        order.setStatus(4);
        order.setCancelTime(LocalDateTime.now());
        orderMapper.updateById(order);
    }

    @Transactional
    public void confirm(Long userId, Long id) {
        MallOrder order = getOwned(userId, id);
        if (order.getStatus() != 2) {
            throw new BusinessException("订单当前不可确认收货");
        }
        order.setStatus(3);
        order.setFinishTime(LocalDateTime.now());
        orderMapper.updateById(order);
    }

    public Page<AdminOrderVO> adminList(int page, int size, Integer status, String orderNo) {
        var wrapper = Wrappers.<MallOrder>lambdaQuery();
        if (status != null) {
            wrapper.eq(MallOrder::getStatus, status);
        }
        if (orderNo != null && !orderNo.isBlank()) {
            wrapper.like(MallOrder::getOrderNo, orderNo.trim());
        }
        wrapper.orderByDesc(MallOrder::getId);
        Page<MallOrder> orderPage = orderMapper.selectPage(new Page<>(page, size), wrapper);
        List<MallOrder> orders = orderPage.getRecords();

        Map<Long, AppUser> userMap = orders.isEmpty() ? Map.of()
                : appUserMapper.selectBatchIds(orders.stream().map(MallOrder::getUserId).distinct().toList())
                .stream().collect(Collectors.toMap(AppUser::getId, Function.identity()));
        Map<Long, List<OrderItem>> itemMap = orders.isEmpty() ? Map.of()
                : loadItems(orders.stream().map(MallOrder::getId).toList());

        Page<AdminOrderVO> result = new Page<>(orderPage.getCurrent(), orderPage.getSize(), orderPage.getTotal());
        List<AdminOrderVO> vos = new ArrayList<>();
        for (MallOrder order : orders) {
            List<OrderItem> items = itemMap.getOrDefault(order.getId(), List.of());
            vos.add(toVO(order, userMap.get(order.getUserId()), items, false));
        }
        result.setRecords(vos);
        return result;
    }

    public AdminOrderVO adminDetail(Long id) {
        MallOrder order = orderMapper.selectById(id);
        if (order == null) {
            throw new BusinessException("订单不存在");
        }
        AppUser user = appUserMapper.selectById(order.getUserId());
        List<OrderItem> items = orderItemMapper.selectList(Wrappers.<OrderItem>lambdaQuery()
                .eq(OrderItem::getOrderId, order.getId()));
        return toVO(order, user, items, true);
    }

    private AdminOrderVO toVO(MallOrder order, AppUser user, List<OrderItem> items, boolean withItems) {
        AdminOrderVO vo = new AdminOrderVO();
        vo.setId(order.getId());
        vo.setOrderNo(order.getOrderNo());
        vo.setUserId(order.getUserId());
        vo.setNickname(user == null ? "已注销用户" : user.getNickname());
        vo.setAvatar(user == null ? "" : user.getAvatar());
        vo.setPayAmount(order.getPayAmount());
        vo.setFreight(order.getFreight());
        vo.setStatus(order.getStatus());
        vo.setReceiver(order.getReceiver());
        vo.setPhone(order.getPhone());
        vo.setAddress(order.getAddress());
        vo.setRemark(order.getRemark());
        vo.setPayTime(order.getPayTime());
        vo.setShipTime(order.getShipTime());
        vo.setFinishTime(order.getFinishTime());
        vo.setCreatedAt(order.getCreatedAt());
        vo.setTrackingCompany(order.getTrackingCompany());
        vo.setTrackingNo(order.getTrackingNo());
        vo.setItemCount(items.stream().mapToInt(OrderItem::getQuantity).sum());
        vo.setCover(items.isEmpty() ? "" : items.get(0).getCover());
        if (withItems) {
            vo.setItems(items);
        }
        return vo;
    }

    @Transactional
    public void ship(Long id, ShipReq req) {
        MallOrder order = orderMapper.selectById(id);
        if (order == null) {
            throw new BusinessException("订单不存在");
        }
        if (order.getStatus() != 1) {
            throw new BusinessException("仅待发货订单可发货");
        }
        order.setStatus(2);
        order.setShipTime(LocalDateTime.now());
        order.setTrackingCompany(req.company());
        order.setTrackingNo(req.trackingNo());
        orderMapper.updateById(order);
    }

    @Transactional
    public void adminClose(Long id) {
        MallOrder order = orderMapper.selectById(id);
        if (order == null) {
            throw new BusinessException("订单不存在");
        }
        if (order.getStatus() != 0 && order.getStatus() != 1) {
            throw new BusinessException("当前订单不可关闭");
        }
        restoreStock(order.getId());
        order.setStatus(4);
        order.setCancelTime(LocalDateTime.now());
        orderMapper.updateById(order);
    }

    @Transactional
    public int closeTimeoutOrders() {
        int minutes = configService.integer("orderTimeoutMinutes", 30);
        LocalDateTime deadline = LocalDateTime.now().minusMinutes(minutes);
        List<MallOrder> orders = orderMapper.selectList(Wrappers.<MallOrder>lambdaQuery()
                .eq(MallOrder::getStatus, 0)
                .lt(MallOrder::getCreatedAt, deadline)
                .last("limit 100"));
        LocalDateTime now = LocalDateTime.now();
        for (MallOrder order : orders) {
            restoreStock(order.getId());
            order.setStatus(4);
            order.setCancelTime(now);
            orderMapper.updateById(order);
        }
        return orders.size();
    }

    @Transactional
    public int autoConfirmOrders() {
        int days = configService.integer("autoConfirmDays", 7);
        LocalDateTime deadline = LocalDateTime.now().minusDays(days);
        List<MallOrder> orders = orderMapper.selectList(Wrappers.<MallOrder>lambdaQuery()
                .eq(MallOrder::getStatus, 2)
                .lt(MallOrder::getShipTime, deadline)
                .last("limit 100"));
        LocalDateTime now = LocalDateTime.now();
        for (MallOrder order : orders) {
            order.setStatus(3);
            order.setFinishTime(now);
            orderMapper.updateById(order);
        }
        return orders.size();
    }

    private void restoreStock(Long orderId) {
        for (OrderItem item : orderItemMapper.selectList(Wrappers.<OrderItem>lambdaQuery()
                .eq(OrderItem::getOrderId, orderId))) {
            skuMapper.restoreStock(item.getSkuId(), item.getQuantity());
            productMapper.update(null, Wrappers.<Product>lambdaUpdate()
                    .eq(Product::getId, item.getProductId())
                    .setSql("stock = stock + " + item.getQuantity()));
        }
    }

    private Map<Long, List<OrderItem>> loadItems(List<Long> orderIds) {
        return orderItemMapper.selectList(Wrappers.<OrderItem>lambdaQuery()
                        .in(OrderItem::getOrderId, orderIds))
                .stream()
                .collect(Collectors.groupingBy(OrderItem::getOrderId));
    }

    private MallOrder getOwned(Long userId, Long id) {
        MallOrder order = orderMapper.selectById(id);
        if (order == null || !order.getUserId().equals(userId)) {
            throw new BusinessException("订单不存在");
        }
        return order;
    }
}