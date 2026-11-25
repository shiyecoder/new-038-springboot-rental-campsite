package com.yuntu.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.yuntu.common.BizException;
import com.yuntu.common.Guard;
import com.yuntu.common.LoginUser;
import com.yuntu.common.PageResult;
import com.yuntu.common.Params;
import com.yuntu.entity.Rv;
import com.yuntu.entity.RvOrder;
import com.yuntu.entity.SysMenu;
import com.yuntu.entity.SysNotice;
import com.yuntu.entity.SysOperationLog;
import com.yuntu.entity.SysRole;
import com.yuntu.entity.SysRoleMenu;
import com.yuntu.entity.SysUser;
import com.yuntu.entity.Violation;
import com.yuntu.mapper.RvMapper;
import com.yuntu.mapper.RvOrderMapper;
import com.yuntu.mapper.SysMenuMapper;
import com.yuntu.mapper.SysNoticeMapper;
import com.yuntu.mapper.SysOperationLogMapper;
import com.yuntu.mapper.SysRoleMapper;
import com.yuntu.mapper.SysRoleMenuMapper;
import com.yuntu.mapper.SysUserMapper;
import com.yuntu.mapper.ViolationMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 平台后台服务：账号、角色、菜单授权、公告、操作日志、违章处理。
 *
 * 需求文档 3 节与第 8 条硬性要求：
 *   - 菜单 / 角色 / 为角色分配菜单必须存在，且菜单按角色动态下发（sys_role_menu）；
 *   - 违章从押金扣除并出具明细（3.4 规则 3）：扣款额写入 violation.deduct_amount 并累计到订单。
 */
@Service
public class AdminService {

    private static final String DEFAULT_PASSWORD = "123456";

    private final SysUserMapper userMapper;
    private final SysRoleMapper roleMapper;
    private final SysMenuMapper menuMapper;
    private final SysRoleMenuMapper roleMenuMapper;
    private final SysNoticeMapper noticeMapper;
    private final SysOperationLogMapper logMapper;
    private final ViolationMapper violationMapper;
    private final RvMapper rvMapper;
    private final RvOrderMapper orderMapper;
    private final AuthService authService;

    public AdminService(SysUserMapper userMapper, SysRoleMapper roleMapper, SysMenuMapper menuMapper,
                        SysRoleMenuMapper roleMenuMapper, SysNoticeMapper noticeMapper,
                        SysOperationLogMapper logMapper, ViolationMapper violationMapper,
                        RvMapper rvMapper, RvOrderMapper orderMapper, AuthService authService) {
        this.userMapper = userMapper;
        this.roleMapper = roleMapper;
        this.menuMapper = menuMapper;
        this.roleMenuMapper = roleMenuMapper;
        this.noticeMapper = noticeMapper;
        this.logMapper = logMapper;
        this.violationMapper = violationMapper;
        this.rvMapper = rvMapper;
        this.orderMapper = orderMapper;
        this.authService = authService;
    }

    // ==================== 账号 ====================

    public PageResult<Map<String, Object>> users(Map<String, Object> q) {
        Guard.require("PLATFORM");
        String roleCode = Params.str(q.get("roleCode"));
        String keyword = Params.str(q.get("keyword"));
        Integer status = Params.intVal(q.get("status"), null);
        long page = Params.intVal(q.get("page"), 1);
        long size = Params.intVal(q.get("size"), 10);
        LambdaQueryWrapper<SysUser> w = new LambdaQueryWrapper<SysUser>()
                .eq(roleCode != null, SysUser::getRoleCode, roleCode)
                .eq(status != null, SysUser::getStatus, status)
                .and(keyword != null, x -> x.like(SysUser::getUsername, keyword)
                        .or().like(SysUser::getRealName, keyword)
                        .or().like(SysUser::getPhone, keyword))
                .orderByAsc(SysUser::getId);
        Page<SysUser> p = userMapper.selectPage(new Page<>(page, size), w);
        List<Map<String, Object>> rows = new ArrayList<>();
        for (SysUser u : p.getRecords()) {
            Map<String, Object> m = authService.publicUser(u);
            SysRole r = roleMapper.selectOne(new LambdaQueryWrapper<SysRole>()
                    .eq(SysRole::getCode, u.getRoleCode()).last("limit 1"));
            m.put("roleName", r == null ? u.getRoleCode() : r.getName());
            if (u.getStoreId() != null) {
                SysUser store = userMapper.selectOne(new LambdaQueryWrapper<SysUser>()
                        .eq(SysUser::getRoleCode, "STORE")
                        .eq(SysUser::getStoreId, u.getStoreId())
                        .last("limit 1"));
                m.put("storeName", store == null ? null : store.getRealName());
            }
            rows.add(m);
        }
        return PageResult.of(rows, p.getTotal(), p.getCurrent(), p.getSize());
    }

    /** 新增 / 修改账号：新增默认密码 123456，账号名唯一 */
    @Transactional(rollbackFor = Exception.class)
    public Long saveUser(Map<String, Object> b) {
        Guard.require("PLATFORM");
        Long id = Params.num(b.get("id"));
        String username = Params.str(b.get("username"));
        String roleCode = Params.str(b.get("roleCode"));
        if (username == null || roleCode == null) {
            throw new BizException(400, "账号与角色必填");
        }
        SysUser exists = userMapper.selectOne(new LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getUsername, username).last("limit 1"));
        if (exists != null && (id == null || !exists.getId().equals(id))) {
            throw new BizException(400, "账号 " + username + " 已被占用");
        }
        SysUser u = new SysUser();
        u.setId(id);
        u.setUsername(username);
        u.setRealName(Params.str(b.get("realName")));
        u.setPhone(Params.str(b.get("phone")));
        u.setAvatar(Params.str(b.get("avatar")));
        u.setRoleCode(roleCode);
        u.setStoreId(Params.num(b.get("storeId")));
        u.setCampId(Params.num(b.get("campId")));
        u.setPosition(Params.str(b.get("position")));
        u.setStatus(Params.intVal(b.get("status"), 1));
        u.setUpdateTime(LocalDateTime.now());
        if (id == null) {
            u.setPassword(authService.encode(DEFAULT_PASSWORD));
            u.setCreateTime(LocalDateTime.now());
            u.setDeleted(0);
            userMapper.insert(u);
        } else {
            userMapper.updateById(u);
        }
        return u.getId();
    }

    /** 启用 / 禁用账号（不能禁用自己） */
    public void setUserStatus(Long id, Integer status) {
        Guard.require("PLATFORM");
        if (id.equals(LoginUser.id())) {
            throw new BizException(400, "不能禁用当前登录账号");
        }
        SysUser u = new SysUser();
        u.setId(id);
        u.setStatus(status);
        u.setUpdateTime(LocalDateTime.now());
        userMapper.updateById(u);
    }

    /** 重置密码为 123456 */
    public void resetPassword(Long id) {
        Guard.require("PLATFORM");
        SysUser u = new SysUser();
        u.setId(id);
        u.setPassword(authService.encode(DEFAULT_PASSWORD));
        u.setUpdateTime(LocalDateTime.now());
        userMapper.updateById(u);
    }

    // ==================== 角色与菜单 ====================

    public List<Map<String, Object>> roles() {
        Guard.require("PLATFORM");
        List<Map<String, Object>> rows = new ArrayList<>();
        for (SysRole r : roleMapper.selectList(new LambdaQueryWrapper<SysRole>().orderByAsc(SysRole::getId))) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", r.getId());
            m.put("code", r.getCode());
            m.put("name", r.getName());
            m.put("permissions", r.getPermissions());
            m.put("remark", r.getRemark());
            m.put("createTime", r.getCreateTime());
            Long cnt = userMapper.selectCount(new LambdaQueryWrapper<SysUser>()
                    .eq(SysUser::getRoleCode, r.getCode()));
            m.put("userCount", cnt);
            m.put("menuIds", menuIds(r.getId()));
            rows.add(m);
        }
        return rows;
    }

    private List<Long> menuIds(Long roleId) {
        List<Long> ids = new ArrayList<>();
        for (SysRoleMenu rm : roleMenuMapper.selectList(new LambdaQueryWrapper<SysRoleMenu>()
                .eq(SysRoleMenu::getRoleId, roleId))) {
            ids.add(rm.getMenuId());
        }
        return ids;
    }

    /** 修改角色备注与权限点（编码不可改，业务代码依赖它） */
    public void saveRole(Map<String, Object> b) {
        Guard.require("PLATFORM");
        Long id = Params.num(b.get("id"));
        SysRole r = new SysRole();
        r.setId(id);
        r.setName(Params.str(b.get("name")));
        r.setPermissions(Params.str(b.get("permissions")));
        r.setRemark(Params.str(b.get("remark")));
        roleMapper.updateById(r);
    }

    public void saveRoleMenus(Long roleId, List<Long> menuIds) {
        Guard.require("PLATFORM");
        SysRole role = roleMapper.selectById(roleId);
        if (role == null) {
            throw new BizException(404, "角色不存在");
        }
        roleMenuMapper.delete(new LambdaQueryWrapper<SysRoleMenu>().eq(SysRoleMenu::getRoleId, roleId));
        for (Long menuId : menuIds) {
            SysRoleMenu rm = new SysRoleMenu();
            rm.setRoleId(roleId);
            rm.setMenuId(menuId);
            roleMenuMapper.insert(rm);
        }
    }

    /** 全部菜单（平铺 + 树），菜单管理页用它渲染两级结构 */
    public Map<String, Object> menus() {
        Guard.require("PLATFORM");
        List<SysMenu> all = menuMapper.selectList(new LambdaQueryWrapper<SysMenu>()
                .orderByAsc(SysMenu::getParentId).orderByAsc(SysMenu::getSort).orderByAsc(SysMenu::getId));
        List<Map<String, Object>> flat = new ArrayList<>();
        Map<Long, Map<String, Object>> nodes = new LinkedHashMap<>();
        for (SysMenu m : all) {
            Map<String, Object> n = node(m);
            nodes.put(m.getId(), n);
            flat.add(n);
        }
        List<Map<String, Object>> roots = new ArrayList<>();
        for (SysMenu m : all) {
            Map<String, Object> n = nodes.get(m.getId());
            if (m.getParentId() != null && nodes.containsKey(m.getParentId())) {
                @SuppressWarnings("unchecked")
                List<Map<String, Object>> children = (List<Map<String, Object>>) nodes.get(m.getParentId()).get("children");
                children.add(n);
            } else {
                roots.add(n);
            }
        }
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("flat", flat);
        out.put("tree", roots);
        return out;
    }

    private Map<String, Object> node(SysMenu m) {
        Map<String, Object> n = new LinkedHashMap<>();
        n.put("id", m.getId());
        n.put("parentId", m.getParentId());
        n.put("name", m.getName());
        n.put("path", m.getPath());
        n.put("icon", m.getIcon());
        n.put("sort", m.getSort());
        n.put("visible", m.getVisible());
        n.put("createTime", m.getCreateTime());
        n.put("children", new ArrayList<Map<String, Object>>());
        return n;
    }

    /** 菜单改名 / 改排序 / 显隐（需求 12：菜单管理里不再暴露「菜单管理」入口，仅通过权限点控制） */
    public void saveMenu(Map<String, Object> b) {
        Guard.require("PLATFORM");
        Long id = Params.num(b.get("id"));
        SysMenu m = new SysMenu();
        m.setId(id);
        m.setName(Params.str(b.get("name")));
        m.setPath(Params.str(b.get("path")));
        m.setIcon(Params.str(b.get("icon")));
        m.setSort(Params.intVal(b.get("sort"), 0));
        m.setVisible(Params.intVal(b.get("visible"), 1));
        menuMapper.updateById(m);
    }

    // ==================== 公告 ====================

    public PageResult<Map<String, Object>> notices(Map<String, Object> q) {
        Guard.require("PLATFORM");
        Integer status = Params.intVal(q.get("publishStatus"), null);
        String keyword = Params.str(q.get("keyword"));
        long page = Params.intVal(q.get("page"), 1);
        long size = Params.intVal(q.get("size"), 10);
        Page<SysNotice> p = noticeMapper.selectPage(new Page<>(page, size),
                new LambdaQueryWrapper<SysNotice>()
                        .eq(status != null, SysNotice::getPublishStatus, status)
                        .like(keyword != null, SysNotice::getTitle, keyword)
                        .orderByDesc(SysNotice::getId));
        List<Map<String, Object>> rows = new ArrayList<>();
        for (SysNotice n : p.getRecords()) {
            rows.add(noticeView(n));
        }
        return PageResult.of(rows, p.getTotal(), p.getCurrent(), p.getSize());
    }

    private Map<String, Object> noticeView(SysNotice n) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", n.getId());
        m.put("title", n.getTitle());
        m.put("content", n.getContent());
        m.put("targetRole", n.getTargetRole());
        m.put("publishStatus", n.getPublishStatus());
        m.put("publishAt", n.getPublishAt());
        m.put("createBy", n.getCreateBy());
        m.put("createTime", n.getCreateTime());
        SysUser u = n.getCreateBy() == null ? null : userMapper.selectById(n.getCreateBy());
        m.put("createByName", u == null ? null : u.getRealName());
        return m;
    }

    /** 新增 / 编辑公告；状态 1 时补发布时间（草稿 0、已发布 1、已下线 2） */
    public Long saveNotice(Map<String, Object> b) {
        Guard.require("PLATFORM");
        Long id = Params.num(b.get("id"));
        String title = Params.str(b.get("title"));
        String content = Params.str(b.get("content"));
        if (title == null || content == null) {
            throw new BizException(400, "标题与正文必填");
        }
        Integer status = Params.intVal(b.get("publishStatus"), 0);
        SysNotice n = new SysNotice();
        n.setId(id);
        n.setTitle(title);
        n.setContent(content);
        n.setTargetRole(Params.str(b.get("targetRole")));
        n.setPublishStatus(status);
        n.setPublishAt(status != null && status == 1 ? LocalDateTime.now() : null);
        if (id == null) {
            n.setCreateBy(LoginUser.id());
            n.setCreateTime(LocalDateTime.now());
            noticeMapper.insert(n);
        } else {
            noticeMapper.updateById(n);
        }
        return n.getId();
    }

    public void deleteNotice(Long id) {
        Guard.require("PLATFORM");
        SysNotice n = new SysNotice();
        n.setId(id);
        n.setPublishStatus(2);
        noticeMapper.updateById(n);
    }

    // ==================== 操作日志 ====================

    public PageResult<Map<String, Object>> logs(Map<String, Object> q) {
        Guard.require("PLATFORM");
        String module = Params.str(q.get("module"));
        long page = Params.intVal(q.get("page"), 1);
        long size = Params.intVal(q.get("size"), 10);
        Page<SysOperationLog> p = logMapper.selectPage(new Page<>(page, size),
                new LambdaQueryWrapper<SysOperationLog>()
                        .like(module != null, SysOperationLog::getModule, module)
                        .orderByDesc(SysOperationLog::getId));
        List<Map<String, Object>> rows = new ArrayList<>();
        for (SysOperationLog l : p.getRecords()) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", l.getId());
            m.put("operatorId", l.getOperatorId());
            m.put("module", l.getModule());
            m.put("action", l.getAction());
            m.put("requestUri", l.getRequestUri());
            m.put("requestMethod", l.getRequestMethod());
            m.put("params", l.getParams());
            m.put("ip", l.getIp());
            m.put("costMs", l.getCostMs());
            m.put("createTime", l.getCreateTime());
            SysUser u = l.getOperatorId() == null ? null : userMapper.selectById(l.getOperatorId());
            m.put("operatorName", u == null ? null : u.getRealName());
            rows.add(m);
        }
        return PageResult.of(rows, p.getTotal(), p.getCurrent(), p.getSize());
    }

    // ==================== 违章 ====================

    public PageResult<Map<String, Object>> violations(Map<String, Object> q) {
        Guard.require("PLATFORM");
        Integer status = Params.intVal(q.get("status"), null);
        long page = Params.intVal(q.get("page"), 1);
        long size = Params.intVal(q.get("size"), 10);
        Page<Violation> p = violationMapper.selectPage(new Page<>(page, size),
                new LambdaQueryWrapper<Violation>()
                        .eq(status != null, Violation::getStatus, status)
                        .orderByDesc(Violation::getId));
        List<Map<String, Object>> rows = new ArrayList<>();
        for (Violation v : p.getRecords()) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", v.getId());
            m.put("violationNo", v.getViolationNo());
            m.put("rvId", v.getRvId());
            m.put("orderId", v.getOrderId());
            m.put("plateNo", v.getPlateNo());
            m.put("happenTime", v.getHappenTime());
            m.put("place", v.getPlace());
            m.put("reason", v.getReason());
            m.put("fine", v.getFine());
            m.put("points", v.getPoints());
            m.put("status", v.getStatus());
            m.put("deductAmount", v.getDeductAmount());
            m.put("handleTime", v.getHandleTime());
            m.put("createTime", v.getCreateTime());
            Rv rv = v.getRvId() == null ? null : rvMapper.selectById(v.getRvId());
            m.put("model", rv == null ? null : rv.getModel());
            if (v.getOrderId() != null) {
                RvOrder o = orderMapper.selectById(v.getOrderId());
                m.put("orderNo", o == null ? null : o.getOrderNo());
                m.put("customerName", o == null ? null
                        : (userMapper.selectById(o.getCustomerId()) == null ? null
                        : userMapper.selectById(o.getCustomerId()).getRealName()));
                m.put("deposit", o == null ? null : o.getDeposit());
            }
            rows.add(m);
        }
        return PageResult.of(rows, p.getTotal(), p.getCurrent(), p.getSize());
    }

    /**
     * 处理违章：从押金扣除罚款（需求 3.4 规则 3）
     * 扣款额不得超过订单剩余可退押金，避免把押金扣成负数。
     */
    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> handleViolation(Long id, Map<String, Object> b) {
        Guard.require("PLATFORM");
        Violation v = violationMapper.selectById(id);
        if (v == null) {
            throw new BizException(404, "违章记录不存在");
        }
        if (v.getStatus() != null && v.getStatus() == 1) {
            throw new BizException(400, "该违章已扣款，请勿重复处理");
        }
        Integer status = Params.intVal(b.get("status"), 1);
        if (status == 2) {
            Violation patch = new Violation();
            patch.setId(id);
            patch.setStatus(2);
            violationMapper.updateById(patch);
            Map<String, Object> out = new LinkedHashMap<>();
            out.put("status", 2);
            out.put("deductAmount", BigDecimal.ZERO);
            return out;
        }
        BigDecimal deduct = Params.decimal(b.get("deductAmount"), String.valueOf(v.getFine()));
        RvOrder o = v.getOrderId() == null ? null : orderMapper.selectById(v.getOrderId());
        if (o != null) {
            BigDecimal limit = o.getDeposit() == null ? BigDecimal.ZERO : o.getDeposit();
            if (deduct.compareTo(limit) > 0) {
                deduct = limit;
            }
        }
        Violation patch = new Violation();
        patch.setId(id);
        patch.setStatus(1);
        patch.setDeductAmount(deduct);
        patch.setHandleTime(LocalDateTime.now());
        violationMapper.updateById(patch);

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("status", 1);
        out.put("deductAmount", deduct);
        out.put("orderNo", o == null ? null : o.getOrderNo());
        return out;
    }
}
