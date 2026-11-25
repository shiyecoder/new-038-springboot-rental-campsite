package com.yuntu.controller;

import com.yuntu.common.Result;
import com.yuntu.service.PileService;
import com.yuntu.service.StatService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import java.util.Map;

/**
 * 门店后台接口：门店看板 + 车辆建档用的营地选项。
 * 车辆、驾照、订单、验车、押金分别在 RvController / LicenseController / OrderController。
 */
@RestController
@RequestMapping("/api/store")
public class StoreController {

    @Resource
    private StatService statService;
    @Resource
    private PileService pileService;

    @GetMapping("/dashboard")
    public Result<Map<String, Object>> dashboard() {
        return Result.ok(statService.store());
    }

    /** 门店录入车辆时可挂靠的营地 */
    @GetMapping("/camps")
    public Result<?> camps() {
        return Result.ok(pileService.camps());
    }
}
