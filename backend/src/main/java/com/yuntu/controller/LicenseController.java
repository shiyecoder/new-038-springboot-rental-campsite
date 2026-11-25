package com.yuntu.controller;

import com.yuntu.common.OpLog;
import com.yuntu.common.Params;
import com.yuntu.common.Result;
import com.yuntu.service.LicenseService;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;
import java.util.Map;

/**
 * 驾照核验接口：租客提交、门店审核（需求文档 3.1）
 */
@RestController
public class LicenseController {

    @Resource
    private LicenseService licenseService;

    @PostMapping("/api/license")
    @OpLog(module = "驾照核验", action = "提交驾照")
    public Result<Long> submit(@RequestBody Map<String, Object> b) {
        return Result.ok(licenseService.submit(b));
    }

    @GetMapping("/api/license/my")
    public Result<Map<String, Object>> my() {
        return Result.ok(licenseService.my());
    }

    @GetMapping("/api/store/licenses")
    public Result<?> list(@RequestParam Map<String, Object> q) {
        return Result.ok(licenseService.list(q));
    }

    @PutMapping("/api/store/licenses/{id}/audit")
    @OpLog(module = "驾照核验", action = "审核驾照")
    public Result<Void> audit(@PathVariable Long id, @RequestBody Map<String, Object> b) {
        licenseService.audit(id, Params.intVal(b.get("auditStatus"), null), Params.str(b.get("remark")));
        return Result.ok();
    }
}
