package com.yuntu.controller;

import com.yuntu.common.OpLog;
import com.yuntu.common.Params;
import com.yuntu.common.Result;
import com.yuntu.service.AdminService;
import com.yuntu.service.StatService;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;
import java.util.List;
import java.util.Map;

/**
 * 平台运营后台接口：看板、车辆审核在 RvController，订单押金在 OrderController，
 * 本类负责账号、角色、菜单、公告、日志、违章。
 */
@RestController
@RequestMapping("/api/platform")
public class PlatformController {

    @Resource
    private AdminService adminService;
    @Resource
    private StatService statService;

    @GetMapping("/dashboard")
    public Result<Map<String, Object>> dashboard() {
        return Result.ok(statService.platform());
    }

    // ---------- 账号 ----------

    @GetMapping("/users")
    public Result<?> users(@RequestParam Map<String, Object> q) {
        return Result.ok(adminService.users(q));
    }

    @PostMapping("/users")
    @OpLog(module = "系统设置", action = "保存账号")
    public Result<Long> saveUser(@RequestBody Map<String, Object> b) {
        return Result.ok(adminService.saveUser(b));
    }

    @PutMapping("/users/{id}/status")
    @OpLog(module = "系统设置", action = "启用/禁用账号")
    public Result<Void> userStatus(@PathVariable Long id, @RequestBody Map<String, Object> b) {
        adminService.setUserStatus(id, Params.intVal(b.get("status"), 1));
        return Result.ok();
    }

    @PutMapping("/users/{id}/reset-password")
    @OpLog(module = "系统设置", action = "重置密码")
    public Result<Void> resetPassword(@PathVariable Long id) {
        adminService.resetPassword(id);
        return Result.ok();
    }

    // ---------- 角色 / 菜单 ----------

    @GetMapping("/roles")
    public Result<List<Map<String, Object>>> roles() {
        return Result.ok(adminService.roles());
    }

    @PutMapping("/roles")
    @OpLog(module = "角色权限", action = "修改角色")
    public Result<Void> saveRole(@RequestBody Map<String, Object> b) {
        adminService.saveRole(b);
        return Result.ok();
    }

    @GetMapping("/roles/{id}/menus")
    public Result<List<Long>> roleMenus(@PathVariable Long id) {
        for (Map<String, Object> r : adminService.roles()) {
            if (id.equals(r.get("id"))) {
                @SuppressWarnings("unchecked")
                List<Long> ids = (List<Long>) r.get("menuIds");
                return Result.ok(ids);
            }
        }
        return Result.ok(List.of());
    }

    @PutMapping("/roles/{id}/menus")
    @OpLog(module = "角色权限", action = "分配菜单")
    public Result<Void> saveRoleMenus(@PathVariable Long id, @RequestBody Map<String, Object> b) {
        @SuppressWarnings("unchecked")
        List<Object> raw = (List<Object>) b.get("menuIds");
        List<Long> ids = new java.util.ArrayList<>();
        if (raw != null) {
            for (Object o : raw) {
                if (o != null && !String.valueOf(o).isBlank()) {
                    ids.add(Long.valueOf(String.valueOf(o)));
                }
            }
        }
        adminService.saveRoleMenus(id, ids);
        return Result.ok();
    }

    @GetMapping("/menus")
    public Result<Map<String, Object>> menus() {
        return Result.ok(adminService.menus());
    }

    @PutMapping("/menus")
    @OpLog(module = "菜单管理", action = "修改菜单")
    public Result<Void> saveMenu(@RequestBody Map<String, Object> b) {
        adminService.saveMenu(b);
        return Result.ok();
    }

    // ---------- 公告 ----------

    @GetMapping("/notices")
    public Result<?> notices(@RequestParam Map<String, Object> q) {
        return Result.ok(adminService.notices(q));
    }

    @PostMapping("/notices")
    @OpLog(module = "公告", action = "保存公告")
    public Result<Long> saveNotice(@RequestBody Map<String, Object> b) {
        return Result.ok(adminService.saveNotice(b));
    }

    @DeleteMapping("/notices/{id}")
    @OpLog(module = "公告", action = "下线公告")
    public Result<Void> deleteNotice(@PathVariable Long id) {
        adminService.deleteNotice(id);
        return Result.ok();
    }

    // ---------- 日志 ----------

    @GetMapping("/logs")
    public Result<?> logs(@RequestParam Map<String, Object> q) {
        return Result.ok(adminService.logs(q));
    }

    // ---------- 违章 ----------

    @GetMapping("/violations")
    public Result<?> violations(@RequestParam Map<String, Object> q) {
        return Result.ok(adminService.violations(q));
    }

    @PutMapping("/violations/{id}/handle")
    @OpLog(module = "违章处理", action = "处理违章并扣款")
    public Result<Map<String, Object>> handle(@PathVariable Long id, @RequestBody(required = false) Map<String, Object> b) {
        return Result.ok(adminService.handleViolation(id, b == null ? java.util.Map.of() : b));
    }
}
