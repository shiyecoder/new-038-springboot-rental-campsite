package com.yuntu.common;

import io.jsonwebtoken.Claims;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;

/**
 * 鉴权拦截器：
 * 1) 解析 Authorization: Bearer &lt;token&gt;，写入 LoginUser
 * 2) 按路径前缀校验角色：未登录 401，角色不符 403
 *
 * 角色前缀约定（对应需求文档 1.3 的四个角色）：
 *   /api/platform/**  平台（车辆审核、保险、订单监管、押金释放、违章、系统设置）
 *   /api/store/**     门店（车辆建档、驾照核验、取还车验车、押金处理）
 *   /api/camp/**      营地（桩位管理、水电计费、营地资料）
 *
 * 共享前缀（/api/rv、/api/order、/api/pile、/api/inspection、/api/pickup、/api/return、/api/license）
 * 多角色都要访问，不能用路径区分角色，改由 Service 层 Guard 做归属与角色校验。
 */
@Component
public class AuthInterceptor implements HandlerInterceptor {

    @Resource
    private JwtUtil jwtUtil;

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler)
            throws IOException {
        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) {
            return true;
        }
        String uri = request.getRequestURI();
        String token = request.getHeader("Authorization");
        if (token == null || !token.startsWith("Bearer ")) {
            write(response, 401, "未登录或登录已过期");
            return false;
        }
        LoginUser user;
        try {
            Claims c = jwtUtil.parse(token.substring(7));
            user = new LoginUser();
            user.setUserId(Long.valueOf(c.getSubject()));
            user.setUsername((String) c.get("username"));
            user.setRealName((String) c.get("realName"));
            user.setRoleCode((String) c.get("role"));
            Object sid = c.get("storeId");
            user.setStoreId(sid == null ? null : Long.valueOf(String.valueOf(sid)));
            Object cid = c.get("campId");
            user.setCampId(cid == null ? null : Long.valueOf(String.valueOf(cid)));
            LoginUser.set(user);
        } catch (Exception e) {
            write(response, 401, "登录令牌无效，请重新登录");
            return false;
        }

        String role = user.getRoleCode();
        if (uri.startsWith("/api/platform/") && !"PLATFORM".equals(role)) {
            return deny(response, "无权限访问平台管理接口");
        }
        if (uri.startsWith("/api/store/") && !"STORE".equals(role)) {
            return deny(response, "无权限访问门店管理接口");
        }
        if (uri.startsWith("/api/camp/") && !"CAMP".equals(role)) {
            return deny(response, "无权限访问营地管理接口");
        }
        return true;
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler, Exception ex) {
        LoginUser.clear();
    }

    private boolean deny(HttpServletResponse response, String msg) throws IOException {
        write(response, 403, msg);
        return false;
    }

    private void write(HttpServletResponse response, int code, String msg) throws IOException {
        response.setStatus(code);
        response.setContentType("application/json;charset=UTF-8");
        response.getWriter().write("{\"code\":" + code + ",\"message\":\"" + msg + "\",\"data\":null}");
    }
}
