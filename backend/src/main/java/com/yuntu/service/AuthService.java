package com.yuntu.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.yuntu.common.BizException;
import com.yuntu.common.JwtUtil;
import com.yuntu.common.LoginUser;
import com.yuntu.entity.Camp;
import com.yuntu.entity.SysMenu;
import com.yuntu.entity.SysRole;
import com.yuntu.entity.SysUser;
import com.yuntu.mapper.CampMapper;
import com.yuntu.mapper.SysMenuMapper;
import com.yuntu.mapper.SysRoleMapper;
import com.yuntu.mapper.SysUserMapper;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 认证与账号服务：登录、租客注册、资料、改密、按角色下发菜单
 *
 * 密码统一 BCrypt（需求文档 6 安全要求），库里只存密文；
 * 登录成功签发 JWT（HS256），令牌里带 userId / username / realName / roleCode / storeId / campId。
 */
@Service
public class AuthService {

    @Resource
    private SysUserMapper userMapper;
    @Resource
    private SysRoleMapper roleMapper;
    @Resource
    private SysMenuMapper menuMapper;
    @Resource
    private CampMapper campMapper;
    @Resource
    private JwtUtil jwtUtil;

    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();

    /**
     * 账号密码登录
     * 失败一律返回「账号或密码错误」，不区分账号不存在与密码错误，避免账号枚举
     */
    public Map<String, Object> login(String username, String password) {
        if (username == null || username.isBlank() || password == null) {
            throw new BizException(400, "请输入账号和密码");
        }
        SysUser user = userMapper.selectOne(new LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getUsername, username.trim()).last("limit 1"));
        if (user == null || !encoder.matches(password, user.getPassword())) {
            throw new BizException(400, "账号或密码错误");
        }
        if (user.getStatus() != null && user.getStatus() == 0) {
            throw new BizException(403, "该账号已被禁用，请联系平台");
        }
        return buildSession(user, true);
    }

    /**
     * 租客自主注册（门店/营地/平台属于内部岗位，由平台开通，不开放注册）
     */
    public Map<String, Object> register(String username, String password, String realName, String phone) {
        if (username == null || username.trim().length() < 3) {
            throw new BizException(400, "账号至少 3 位");
        }
        if (password == null || password.length() < 6) {
            throw new BizException(400, "密码至少 6 位");
        }
        Long exists = userMapper.selectCount(new LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getUsername, username.trim()));
        if (exists != null && exists > 0) {
            throw new BizException(400, "该账号已被注册");
        }
        SysUser user = new SysUser();
        user.setUsername(username.trim());
        user.setPassword(encoder.encode(password));
        user.setRealName(realName == null || realName.isBlank() ? username.trim() : realName.trim());
        user.setPhone(phone);
        user.setRoleCode("RENTER");
        user.setStatus(1);
        user.setCreateTime(LocalDateTime.now());
        user.setUpdateTime(LocalDateTime.now());
        user.setDeleted(0);
        userMapper.insert(user);
        return buildSession(user, false);
    }

    /** 组装登录返回：令牌 + 用户资料 + 权限点 + 菜单树 */
    private Map<String, Object> buildSession(SysUser user, boolean touchLoginTime) {
        if (touchLoginTime) {
            SysUser patch = new SysUser();
            patch.setId(user.getId());
            patch.setLastLoginAt(LocalDateTime.now());
            userMapper.updateById(patch);
        }
        SysRole role = roleMapper.selectOne(new LambdaQueryWrapper<SysRole>()
                .eq(SysRole::getCode, user.getRoleCode()).last("limit 1"));

        Map<String, Object> data = new HashMap<>();
        data.put("token", jwtUtil.create(user.getId(), user.getUsername(), user.getRealName(),
                user.getRoleCode(), user.getStoreId(), user.getCampId()));
        data.put("userInfo", publicUser(user));
        data.put("permissions", parsePermissions(role));
        data.put("menus", menuTree(user.getRoleCode()));
        return data;
    }

    /** 脱敏后的用户信息，绝不把密码带出接口 */
    public Map<String, Object> publicUser(SysUser u) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", u.getId());
        m.put("username", u.getUsername());
        m.put("realName", u.getRealName());
        m.put("phone", u.getPhone());
        m.put("avatar", u.getAvatar());
        m.put("roleCode", u.getRoleCode());
        m.put("storeId", u.getStoreId());
        m.put("campId", u.getCampId());
        m.put("position", u.getPosition());
        m.put("status", u.getStatus());
        m.put("lastLoginAt", u.getLastLoginAt());
        m.put("createTime", u.getCreateTime());
        if (u.getCampId() != null) {
            Camp c = campMapper.selectById(u.getCampId());
            m.put("campName", c == null ? null : c.getName());
        }
        return m;
    }

    private List<String> parsePermissions(SysRole role) {
        List<String> list = new ArrayList<>();
        if (role == null || role.getPermissions() == null) {
            return list;
        }
        // 权限点以 JSON 数组存库，如 ["rv:read","order:create"]
        String raw = role.getPermissions().trim();
        if (raw.startsWith("[")) {
            raw = raw.substring(1, raw.length() - 1);
        }
        for (String s : raw.split(",")) {
            String p = s.trim().replace("\"", "");
            if (!p.isEmpty()) {
                list.add(p);
            }
        }
        return list;
    }

    /** 当前登录人资料 */
    public Map<String, Object> profile() {
        SysUser u = userMapper.selectById(LoginUser.id());
        if (u == null) {
            throw new BizException(401, "登录状态已失效");
        }
        SysRole role = roleMapper.selectOne(new LambdaQueryWrapper<SysRole>()
                .eq(SysRole::getCode, u.getRoleCode()).last("limit 1"));
        Map<String, Object> data = publicUser(u);
        data.put("roleName", role == null ? u.getRoleCode() : role.getName());
        data.put("permissions", parsePermissions(role));
        return data;
    }

    /** 修改本人资料：姓名、手机号、头像（头像由 /api/file/upload 先传再回填） */
    public void updateProfile(String realName, String phone, String avatar) {
        SysUser patch = new SysUser();
        patch.setId(LoginUser.id());
        patch.setRealName(realName);
        patch.setPhone(phone);
        patch.setAvatar(avatar);
        patch.setUpdateTime(LocalDateTime.now());
        userMapper.updateById(patch);
    }

    /** 修改密码：校验旧密码，新密码 6 位以上 */
    public void changePassword(String oldPassword, String newPassword) {
        if (newPassword == null || newPassword.length() < 6) {
            throw new BizException(400, "新密码至少 6 位");
        }
        SysUser u = userMapper.selectById(LoginUser.id());
        if (u == null) {
            throw new BizException(401, "登录状态已失效");
        }
        if (!encoder.matches(oldPassword == null ? "" : oldPassword, u.getPassword())) {
            throw new BizException(400, "原密码不正确");
        }
        SysUser patch = new SysUser();
        patch.setId(u.getId());
        patch.setPassword(encoder.encode(newPassword));
        patch.setUpdateTime(LocalDateTime.now());
        userMapper.updateById(patch);
    }

    /** 按角色取菜单，拼成 parent → children 两级树（所有角色都只拿已分配的菜单） */
    public List<Map<String, Object>> menuTree(String roleCode) {
        List<SysMenu> all = menuMapper.selectByRoleCode(roleCode);

        Map<Long, Map<String, Object>> nodes = new LinkedHashMap<>();
        for (SysMenu m : all) {
            Map<String, Object> n = new LinkedHashMap<>();
            n.put("id", m.getId());
            n.put("name", m.getName());
            n.put("path", m.getPath());
            n.put("icon", m.getIcon());
            n.put("sort", m.getSort());
            n.put("children", new ArrayList<Map<String, Object>>());
            nodes.put(m.getId(), n);
        }
        List<Map<String, Object>> roots = new ArrayList<>();
        for (SysMenu m : all) {
            Map<String, Object> n = nodes.get(m.getId());
            Long pid = m.getParentId();
            if (pid != null && nodes.containsKey(pid)) {
                @SuppressWarnings("unchecked")
                List<Map<String, Object>> children = (List<Map<String, Object>>) nodes.get(pid).get("children");
                children.add(n);
            } else {
                roots.add(n);
            }
        }
        return roots;
    }

    /** 供其它 Service 复用的密码加密 */
    public String encode(String raw) {
        return encoder.encode(raw);
    }
}
