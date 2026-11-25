package com.yuntu.controller;

import com.yuntu.common.Params;
import com.yuntu.common.Result;
import com.yuntu.service.RvService;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/**
 * 车辆接口：租客选车（/api/rv）、门店建档（/api/store/rvs）、平台审核与保险（/api/platform/**）
 *
 * 路径前缀同时承担角色隔离：/api/store/** 与 /api/platform/** 由 AuthInterceptor 按角色拦截，
 * 共享的 /api/rv/** 在 Service 内部用 Guard 做归属校验。
 */
@RestController
public class RvController {

    @Resource
    private RvService rvService;

    // ==================== 租客端 ====================

    @GetMapping("/api/rv/list")
    public Result<?> list(@RequestParam Map<String, Object> q) {
        return Result.ok(rvService.renterList(q));
    }

    @GetMapping("/api/rv/{id}")
    public Result<Map<String, Object>> detail(@PathVariable Long id,
                                              @RequestParam(required = false) String startDate,
                                              @RequestParam(required = false) String endDate) {
        LocalDate s = Params.date(startDate);
        LocalDate e = Params.date(endDate);
        return Result.ok(rvService.detail(id, s, e));
    }

    /** 车型分类（筛选下拉） */
    @GetMapping("/api/rv/categories")
    public Result<List<String>> categories() {
        return Result.ok(List.of("自行式", "拖挂式", "越野房车", "轻卡"));
    }

    // ==================== 门店端 ====================

    @GetMapping("/api/store/rvs")
    public Result<?> storeList(@RequestParam Map<String, Object> q) {
        return Result.ok(rvService.storeList(q));
    }

    @PostMapping("/api/store/rvs")
    public Result<Long> save(@RequestBody Map<String, Object> b) {
        return Result.ok(rvService.save(b));
    }

    @PutMapping("/api/store/rvs/{id}/status")
    public Result<Void> status(@PathVariable Long id, @RequestBody Map<String, Object> b) {
        rvService.setStatus(id, Params.intVal(b.get("status"), null));
        return Result.ok();
    }

    @PutMapping("/api/store/rvs/{id}/submit-audit")
    public Result<Void> submitAudit(@PathVariable Long id) {
        rvService.submitAudit(id);
        return Result.ok();
    }

    // ==================== 平台端 ====================

    @GetMapping("/api/platform/rv-audit")
    public Result<?> auditList(@RequestParam Map<String, Object> q) {
        return Result.ok(rvService.auditList(q));
    }

    @PutMapping("/api/platform/rv-audit/{id}")
    public Result<Void> audit(@PathVariable Long id, @RequestBody Map<String, Object> b) {
        rvService.audit(id, Params.intVal(b.get("auditStatus"), null), Params.str(b.get("remark")));
        return Result.ok();
    }

    @GetMapping("/api/platform/insurance")
    public Result<Map<String, Object>> insurance(@RequestParam Map<String, Object> q) {
        return Result.ok(rvService.insurance(q));
    }
}
