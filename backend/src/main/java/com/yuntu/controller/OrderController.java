package com.yuntu.controller;

import com.yuntu.common.OpLog;
import com.yuntu.common.Result;
import com.yuntu.service.OrderService;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;
import java.util.Map;

/**
 * 订单接口：下单、支付、取消、取还车、验车、押金台账
 *
 * 状态机由 OrderService 统一控制，Controller 只做协议转换（需求文档 5.1 分层约定）。
 */
@RestController
public class OrderController {

    @Resource
    private OrderService orderService;

    // ==================== 租客 ====================

    @PostMapping("/api/order")
    @OpLog(module = "订单", action = "创建租车订单")
    public Result<Map<String, Object>> create(@RequestBody Map<String, Object> b) {
        return Result.ok(orderService.create(b));
    }

    @GetMapping("/api/order/my")
    public Result<?> my(@RequestParam Map<String, Object> q) {
        return Result.ok(orderService.myList(q));
    }

    @GetMapping("/api/order/{orderNo}")
    public Result<Map<String, Object>> detail(@PathVariable String orderNo) {
        return Result.ok(orderService.detail(orderNo));
    }

    @PostMapping("/api/order/{orderNo}/pay")
    @OpLog(module = "订单", action = "支付订单")
    public Result<Void> pay(@PathVariable String orderNo) {
        orderService.pay(orderNo);
        return Result.ok();
    }

    @PostMapping("/api/order/{orderNo}/cancel")
    @OpLog(module = "订单", action = "取消订单")
    public Result<Void> cancel(@PathVariable String orderNo, @RequestBody(required = false) Map<String, Object> b) {
        String reason = b == null ? null : (b.get("reason") == null ? null : String.valueOf(b.get("reason")));
        orderService.cancel(orderNo, reason);
        return Result.ok();
    }

    // ==================== 共享（门店执行，Service 校验归属） ====================

    @PostMapping("/api/pickup")
    @OpLog(module = "取还车", action = "办理取车")
    public Result<Void> pickup(@RequestBody Map<String, Object> b) {
        orderService.pickup(str(b.get("orderNo")));
        return Result.ok();
    }

    @PostMapping("/api/return")
    @OpLog(module = "取还车", action = "办理还车")
    public Result<Map<String, Object>> returnBack(@RequestBody Map<String, Object> b) {
        return Result.ok(orderService.returnBack(str(b.get("orderNo")), b));
    }

    @PostMapping("/api/inspection")
    @OpLog(module = "取还车", action = "提交验车记录")
    public Result<Long> inspection(@RequestBody Map<String, Object> b) {
        return Result.ok(orderService.inspection(b));
    }

    // ==================== 门店 ====================

    @GetMapping("/api/store/orders")
    public Result<?> storeOrders(@RequestParam Map<String, Object> q) {
        return Result.ok(orderService.storeOrders(q));
    }

    @GetMapping("/api/store/orders/{orderNo}")
    public Result<Map<String, Object>> storeOrderDetail(@PathVariable String orderNo) {
        return Result.ok(orderService.detail(orderNo));
    }

    @GetMapping("/api/store/inspections")
    public Result<?> inspections(@RequestParam Map<String, Object> q) {
        return Result.ok(orderService.inspectionList(q));
    }

    @GetMapping("/api/store/deposits")
    public Result<?> storeDeposits(@RequestParam Map<String, Object> q) {
        return Result.ok(orderService.deposits(q));
    }

    @PostMapping("/api/store/deposits/{id}/settle")
    @OpLog(module = "押金", action = "结算押金")
    public Result<Map<String, Object>> settle(@PathVariable Long id) {
        return Result.ok(orderService.settle(id));
    }

    // ==================== 平台 ====================

    @GetMapping("/api/platform/orders")
    public Result<?> platformOrders(@RequestParam Map<String, Object> q) {
        return Result.ok(orderService.platformOrders(q));
    }

    @GetMapping("/api/platform/orders/{orderNo}")
    public Result<Map<String, Object>> platformOrderDetail(@PathVariable String orderNo) {
        return Result.ok(orderService.detail(orderNo));
    }

    @GetMapping("/api/platform/deposits")
    public Result<?> platformDeposits(@RequestParam Map<String, Object> q) {
        return Result.ok(orderService.deposits(q));
    }

    /** 平台释放违章押金：与门店结算同一套规则，平台可跨店操作 */
    @PostMapping("/api/platform/deposits/{id}/release")
    @OpLog(module = "押金", action = "释放违章押金")
    public Result<Map<String, Object>> release(@PathVariable Long id) {
        return Result.ok(orderService.settle(id));
    }

    @GetMapping("/api/platform/store-stat")
    public Result<?> storeStat() {
        return Result.ok(orderService.storeOrderStat());
    }

    private static String str(Object v) {
        return v == null ? null : String.valueOf(v).trim();
    }
}
