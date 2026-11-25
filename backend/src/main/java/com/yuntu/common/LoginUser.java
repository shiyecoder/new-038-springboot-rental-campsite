package com.yuntu.common;

import lombok.Data;

/**
 * 登录态上下文，由 AuthInterceptor 写入，业务层通过 LoginUser.xxx() 取当前登录人。
 * 用 ThreadLocal 保存，请求结束在 afterCompletion 中清理，避免线程复用串号。
 */
@Data
public class LoginUser {

    private Long userId;
    private String username;
    private String realName;
    private String roleCode;
    private Long storeId;
    private Long campId;

    private static final ThreadLocal<LoginUser> HOLDER = new ThreadLocal<>();

    public static void set(LoginUser user) {
        HOLDER.set(user);
    }

    public static LoginUser get() {
        return HOLDER.get();
    }

    public static Long id() {
        LoginUser u = HOLDER.get();
        return u == null ? null : u.getUserId();
    }

    public static String role() {
        LoginUser u = HOLDER.get();
        return u == null ? null : u.getRoleCode();
    }

    public static Long storeId() {
        LoginUser u = HOLDER.get();
        return u == null ? null : u.getStoreId();
    }

    public static Long campId() {
        LoginUser u = HOLDER.get();
        return u == null ? null : u.getCampId();
    }

    public static void clear() {
        HOLDER.remove();
    }
}
