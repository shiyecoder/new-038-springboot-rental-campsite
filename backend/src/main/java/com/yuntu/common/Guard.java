package com.yuntu.common;

import java.util.Arrays;

/**
 * 角色守卫 / 归属守卫。
 * 共享接口（/api/order、/api/pile、/api/inspection）前缀无法区分角色，
 * 在 Service 层显式校验，避免「A 店店长改 B 店车辆」「租客操作别人的订单」这类越权。
 */
public final class Guard {

    private Guard() {
    }

    /** 任一角色命中即通过 */
    public static void require(String... roles) {
        String current = LoginUser.role();
        if (current == null) {
            throw new BizException(401, "未登录或登录已过期");
        }
        if (Arrays.asList(roles).contains(current)) {
            return;
        }
        throw new BizException(403, "当前角色无权执行该操作");
    }

    public static boolean is(String role) {
        return role.equals(LoginUser.role());
    }

    /** 门店归属：门店账号只能操作本店数据 */
    public static Long storeScope(Long requested) {
        Long mine = LoginUser.storeId();
        if (mine == null) {
            throw new BizException(403, "当前账号未绑定门店，请联系平台");
        }
        if (requested != null && !requested.equals(mine)) {
            throw new BizException(403, "只能操作本门店数据");
        }
        return mine;
    }

    /** 营地归属：营地账号只能操作本营地数据 */
    public static Long campScope(Long requested) {
        Long mine = LoginUser.campId();
        if (mine == null) {
            throw new BizException(403, "当前账号未绑定营地，请联系平台");
        }
        if (requested != null && !requested.equals(mine)) {
            throw new BizException(403, "只能操作本营地数据");
        }
        return mine;
    }

    /** 租客自己：只能看自己的订单与驾照 */
    public static void self(Long ownerId) {
        if (!"RENTER".equals(LoginUser.role())) {
            return;
        }
        if (ownerId == null || !ownerId.equals(LoginUser.id())) {
            throw new BizException(403, "只能操作本人的数据");
        }
    }
}
