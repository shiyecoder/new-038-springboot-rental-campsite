package com.yuntu.controller;

import com.yuntu.common.LoginUser;
import com.yuntu.common.OpLog;
import com.yuntu.common.Result;
import com.yuntu.service.AuthService;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 认证接口（需求文档 5.2 公共接口）
 */
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    @Resource
    private AuthService authService;

    @PostMapping("/login")
    public Result<Map<String, Object>> login(@RequestBody Map<String, Object> b) {
        return Result.ok(authService.login(str(b.get("username")), str(b.get("password"))));
    }

    @PostMapping("/register")
    public Result<Map<String, Object>> register(@RequestBody Map<String, Object> b) {
        return Result.ok(authService.register(str(b.get("username")), str(b.get("password")),
                str(b.get("realName")), str(b.get("phone"))));
    }

    /** 无状态 JWT，退出登录由前端清理令牌；服务端记录一条审计日志便于追踪 */
    @PostMapping("/logout")
    @OpLog(module = "认证", action = "退出登录")
    public Result<Void> logout() {
        return Result.ok();
    }

    @GetMapping("/profile")
    public Result<Map<String, Object>> profile() {
        return Result.ok(authService.profile());
    }

    @PutMapping("/profile")
    @OpLog(module = "个人中心", action = "修改个人资料")
    public Result<Void> updateProfile(@RequestBody Map<String, Object> b) {
        authService.updateProfile(str(b.get("realName")), str(b.get("phone")), str(b.get("avatar")));
        return Result.ok();
    }

    @PutMapping("/password")
    @OpLog(module = "个人中心", action = "修改密码")
    public Result<Void> password(@RequestBody Map<String, Object> b) {
        authService.changePassword(str(b.get("oldPassword")), str(b.get("newPassword")));
        return Result.ok();
    }

    /** 当前角色菜单树（菜单按角色动态获取，需求 8） */
    @GetMapping("/menus")
    public Result<java.util.List<Map<String, Object>>> menus() {
        return Result.ok(authService.menuTree(LoginUser.role()));
    }

    @GetMapping("/health")
    public Result<Map<String, Object>> health() {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("status", "up");
        return Result.ok(m);
    }

    private static String str(Object v) {
        return v == null ? null : String.valueOf(v).trim();
    }
}
