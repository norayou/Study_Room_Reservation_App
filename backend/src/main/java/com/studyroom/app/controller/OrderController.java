package com.studyroom.app.controller;

import com.studyroom.app.dto.CreateOrderRequest;
import com.studyroom.app.dto.ExtendResponse;
import com.studyroom.app.dto.OrderDto;
import com.studyroom.app.service.OrderService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/** 预约订单 REST 接口（需 JWT 登录）。 */
@RestController
@RequestMapping("/api/orders")
public class OrderController {

    private final OrderService orderService;

    public OrderController(OrderService orderService) {
        this.orderService = orderService;
    }

    @GetMapping
    /** 订单列表，可选 status=pending|ongoing|completed|cancelled。 */
    public Map<String, List<OrderDto>> listOrders(@RequestParam(required = false) String status) {
        return Map.of("items", orderService.listOrders(status));
    }

    @PostMapping
    /** 创建预约（pending），校验座位与时段。 */
    public OrderDto createOrder(@Valid @RequestBody CreateOrderRequest request) {
        return orderService.createOrder(request);
    }

    @PostMapping("/{id}/check-in")
    /** 签到：pending → ongoing。 */
    public OrderDto checkIn(@PathVariable Long id) {
        return orderService.checkIn(id);
    }

    @PostMapping("/{id}/cancel")
    /** 用户取消 pending 预约。 */
    public OrderDto cancel(@PathVariable Long id) {
        return orderService.cancel(id);
    }

    @GetMapping("/{id}/can-extend")
    /** 是否可延长当前 ongoing 订单时段。 */
    public Map<String, Boolean> canExtend(@PathVariable Long id) {
        return Map.of("canExtend", orderService.canExtend(id));
    }

    @PostMapping("/{id}/extend")
    /** 延长时段，language 用于 extendNote 文案。 */
    public ExtendResponse extend(
            @PathVariable Long id,
            @RequestParam(required = false, defaultValue = "zh-CN") String language
    ) {
        return orderService.extend(id, language);
    }

    @PostMapping("/{id}/release")
    /** 提前结束学习，ongoing → completed。 */
    public OrderDto release(
            @PathVariable Long id,
            @RequestParam(required = false, defaultValue = "zh-CN") String language
    ) {
        return orderService.release(id, language);
    }
}
