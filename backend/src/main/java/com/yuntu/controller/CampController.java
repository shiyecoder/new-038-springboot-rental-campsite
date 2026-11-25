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
 * 营地后台接口：营地看板（桩位、水电费、近 7 天用电）
 */
@RestController
@RequestMapping("/api/camp")
public class CampController {

    @Resource
    private StatService statService;
    @Resource
    private PileService pileService;

    @GetMapping("/dashboard")
    public Result<Map<String, Object>> dashboard() {
        return Result.ok(pileService.campDashboard());
    }
}
