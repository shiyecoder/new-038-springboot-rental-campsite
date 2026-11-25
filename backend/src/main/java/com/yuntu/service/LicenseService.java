package com.yuntu.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.yuntu.common.BizException;
import com.yuntu.common.Guard;
import com.yuntu.common.LoginUser;
import com.yuntu.common.PageResult;
import com.yuntu.common.Params;
import com.yuntu.entity.DriverLicense;
import com.yuntu.entity.SysUser;
import com.yuntu.mapper.DriverLicenseMapper;
import com.yuntu.mapper.SysUserMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 驾照核验服务（需求文档 3.1「驾照核验：上传驾照，人工审核」与 3.4 规则 1）。
 *
 * 业务约束：
 *   1. 一个租客同时只有最新一条有效记录，重新提交会覆盖上一条的状态为「待审核」；
 *   2. 驾照过期（expire_date < 今天）直接不受理，避免门店白审；
 *   3. 未审核通过不可取车 —— 该约束在 OrderService.pickup 中二次校验。
 */
@Service
public class LicenseService {

    private final DriverLicenseMapper licenseMapper;
    private final SysUserMapper userMapper;

    public LicenseService(DriverLicenseMapper licenseMapper, SysUserMapper userMapper) {
        this.licenseMapper = licenseMapper;
        this.userMapper = userMapper;
    }

    /** 租客提交 / 更新驾照 */
    @Transactional(rollbackFor = Exception.class)
    public Long submit(Map<String, Object> b) {
        Guard.require("RENTER");
        String licenseNo = Params.str(b.get("licenseNo"));
        String licenseClass = Params.str(b.get("licenseClass"));
        String image = Params.str(b.get("image"));
        LocalDate expire = Params.date(b.get("expireDate"));
        if (licenseNo == null || licenseNo.length() < 6) {
            throw new BizException(400, "请填写正确的驾照号");
        }
        if (licenseClass == null) {
            throw new BizException(400, "请选择准驾车型");
        }
        if (image == null) {
            throw new BizException(400, "请上传驾照照片");
        }
        if (expire == null) {
            throw new BizException(400, "请填写驾照有效期");
        }
        if (expire.isBefore(LocalDate.now())) {
            throw new BizException(400, "驾照已过期，请更新后再提交");
        }
        DriverLicense old = licenseMapper.selectOne(new LambdaQueryWrapper<DriverLicense>()
                .eq(DriverLicense::getUserId, LoginUser.id())
                .orderByDesc(DriverLicense::getId).last("limit 1"));
        DriverLicense lic = new DriverLicense();
        lic.setUserId(LoginUser.id());
        lic.setLicenseNo(licenseNo);
        lic.setLicenseClass(licenseClass);
        lic.setImage(image);
        lic.setExpireDate(expire);
        lic.setAuditStatus(0);
        lic.setAuditRemark(null);
        lic.setCreateTime(LocalDateTime.now());
        if (old == null) {
            licenseMapper.insert(lic);
        } else {
            lic.setId(old.getId());
            licenseMapper.updateById(lic);
        }
        return lic.getId();
    }

    /** 我的驾照（含审核意见） */
    public Map<String, Object> my() {
        DriverLicense lic = licenseMapper.selectOne(new LambdaQueryWrapper<DriverLicense>()
                .eq(DriverLicense::getUserId, LoginUser.id())
                .orderByDesc(DriverLicense::getId).last("limit 1"));
        if (lic == null) {
            return null;
        }
        return view(lic);
    }

    /** 门店驾照核验列表：全平台租客驾照，任一门店都可核验（驾照全国通用） */
    public PageResult<Map<String, Object>> list(Map<String, Object> q) {
        Guard.require("STORE", "PLATFORM");
        Integer auditStatus = Params.intVal(q.get("auditStatus"), null);
        String keyword = Params.str(q.get("keyword"));
        long page = Params.intVal(q.get("page"), 1);
        long size = Params.intVal(q.get("size"), 10);

        List<Long> userIds = new ArrayList<>();
        for (SysUser u : userMapper.selectList(new LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getRoleCode, "RENTER"))) {
            userIds.add(u.getId());
        }
        if (userIds.isEmpty()) {
            return PageResult.of(new ArrayList<>(), 0, page, size);
        }
        LambdaQueryWrapper<DriverLicense> w = new LambdaQueryWrapper<DriverLicense>()
                .in(DriverLicense::getUserId, userIds)
                .eq(auditStatus != null, DriverLicense::getAuditStatus, auditStatus)
                .like(keyword != null, DriverLicense::getLicenseNo, keyword)
                .orderByAsc(DriverLicense::getAuditStatus)
                .orderByDesc(DriverLicense::getId);
        Page<DriverLicense> p = licenseMapper.selectPage(new Page<>(page, size), w);
        List<Map<String, Object>> rows = new ArrayList<>();
        for (DriverLicense lic : p.getRecords()) {
            rows.add(view(lic));
        }
        return PageResult.of(rows, p.getTotal(), p.getCurrent(), p.getSize());
    }

    /** 审核：1 通过 2 驳回（驳回必须给意见） */
    @Transactional(rollbackFor = Exception.class)
    public void audit(Long id, Integer auditStatus, String remark) {
        Guard.require("STORE", "PLATFORM");
        DriverLicense lic = licenseMapper.selectById(id);
        if (lic == null) {
            throw new BizException(404, "驾照记录不存在");
        }
        if (auditStatus == null || (auditStatus != 1 && auditStatus != 2)) {
            throw new BizException(400, "审核结论只能是通过或驳回");
        }
        if (auditStatus == 2 && (remark == null || remark.isBlank())) {
            throw new BizException(400, "驳回必须填写审核意见");
        }
        DriverLicense patch = new DriverLicense();
        patch.setId(id);
        patch.setAuditStatus(auditStatus);
        patch.setAuditRemark(remark);
        patch.setAuditBy(LoginUser.id());
        patch.setAuditTime(LocalDateTime.now());
        licenseMapper.updateById(patch);
    }

    public Map<String, Object> view(DriverLicense lic) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", lic.getId());
        m.put("userId", lic.getUserId());
        m.put("licenseNo", lic.getLicenseNo());
        m.put("licenseClass", lic.getLicenseClass());
        m.put("image", lic.getImage());
        m.put("expireDate", lic.getExpireDate());
        m.put("auditStatus", lic.getAuditStatus());
        m.put("auditRemark", lic.getAuditRemark());
        m.put("auditTime", lic.getAuditTime());
        m.put("createTime", lic.getCreateTime());
        SysUser u = userMapper.selectById(lic.getUserId());
        m.put("userName", u == null ? null : u.getRealName());
        m.put("phone", u == null ? null : u.getPhone());
        m.put("avatar", u == null ? null : u.getAvatar());
        SysUser auditor = lic.getAuditBy() == null ? null : userMapper.selectById(lic.getAuditBy());
        m.put("auditByName", auditor == null ? null : auditor.getRealName());
        return m;
    }
}
