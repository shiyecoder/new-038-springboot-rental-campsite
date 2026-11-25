package com.yuntu.controller;

import com.yuntu.common.OpLog;
import com.yuntu.common.Result;
import com.yuntu.service.PileService;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;
import java.util.Map;

/**
 * 营地桩位接口：租客查桩位与启停充电、营地管桩位与计费、资料维护
 */
@RestController
public class PileController {

    @Resource
    private PileService pileService;

    // ==================== 共享：桩位实时状态与启停 ====================

    @GetMapping("/api/pile/status")
    public Result<Map<String, Object>> status(@RequestParam(required = false) Long campId,
                                              @RequestParam Map<String, Object> q) {
        return Result.ok(pileService.status(campId, q));
    }

    @PostMapping("/api/pile/start")
    @OpLog(module = "桩位", action = "启动充电")
    public Result<Map<String, Object>> start(@RequestBody Map<String, Object> b) {
        return Result.ok(pileService.start(b));
    }

    @PostMapping("/api/pile/stop")
    @OpLog(module = "桩位", action = "结束充电并结算")
    public Result<Map<String, Object>> stop(@RequestBody Map<String, Object> b) {
        return Result.ok(pileService.stop(b));
    }

    @GetMapping("/api/pile/my-usages")
    public Result<?> myUsages(@RequestParam Map<String, Object> q) {
        return Result.ok(pileService.myUsages(q));
    }

    /** 营地列表（租客选营地 / 门店选常驻营地） */
    @GetMapping("/api/camps")
    public Result<?> camps() {
        return Result.ok(pileService.camps());
    }

    // ==================== 营地端 ====================

    @GetMapping("/api/camp/piles")
    public Result<?> campPiles(@RequestParam Map<String, Object> q) {
        return Result.ok(pileService.campPiles(q));
    }

    @PostMapping("/api/camp/piles")
    public Result<Long> savePile(@RequestBody Map<String, Object> b) {
        return Result.ok(pileService.save(b));
    }

    @PutMapping("/api/camp/piles/{id}/status")
    public Result<Void> pileStatus(@PathVariable Long id, @RequestBody Map<String, Object> b) {
        pileService.setPileStatus(id, b.get("status") == null ? null : Integer.valueOf(String.valueOf(b.get("status"))));
        return Result.ok();
    }

    @GetMapping("/api/camp/usages")
    public Result<?> usages(@RequestParam Map<String, Object> q) {
        return Result.ok(pileService.campUsages(q));
    }

    @GetMapping("/api/camp/info")
    public Result<Map<String, Object>> info() {
        return Result.ok(pileService.campInfo());
    }

    @PutMapping("/api/camp/info")
    @OpLog(module = "营地", action = "修改营地资料")
    public Result<Void> updateInfo(@RequestBody Map<String, Object> b) {
        pileService.updateCampInfo(b);
        return Result.ok();
    }
}
