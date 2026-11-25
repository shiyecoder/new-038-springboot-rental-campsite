package com.yuntu.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.yuntu.common.BizException;
import com.yuntu.common.Guard;
import com.yuntu.common.LoginUser;
import com.yuntu.common.PageResult;
import com.yuntu.common.Params;
import com.yuntu.entity.Camp;
import com.yuntu.entity.Rv;
import com.yuntu.entity.RvOrder;
import com.yuntu.entity.SysUser;
import com.yuntu.mapper.CampMapper;
import com.yuntu.mapper.RvMapper;
import com.yuntu.mapper.RvOrderMapper;
import com.yuntu.mapper.SysUserMapper;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 房车服务：租客选车、门店建档、平台审核、保险到期预警。
 *
 * 档期联动（需求文档 1.4 流程 1、3.1 功能点「档期占用」）：
 * 车辆在 [startDate, endDate] 区间内若存在 待支付/待取车/租用中 的订单，则视为档期占用，
 * 租客列表不返回、下单接口直接拒绝，避免一台车被两个订单同时占用。
 */
@Service
public class RvService {

    /** 占用档期的订单状态：0 待支付 1 待取车 2 租用中 */
    private static final Integer[] BUSY_STATUS = {0, 1, 2};

    private final RvMapper rvMapper;
    private final RvOrderMapper orderMapper;
    private final CampMapper campMapper;
    private final SysUserMapper userMapper;

    public RvService(RvMapper rvMapper, RvOrderMapper orderMapper,
                     CampMapper campMapper, SysUserMapper userMapper) {
        this.rvMapper = rvMapper;
        this.orderMapper = orderMapper;
        this.campMapper = campMapper;
        this.userMapper = userMapper;
    }

    /** 车辆在指定区间是否被占用 */
    public boolean busy(Long rvId, LocalDate start, LocalDate end) {
        if (start == null || end == null) {
            return false;
        }
        Long c = orderMapper.selectCount(new LambdaQueryWrapper<RvOrder>()
                .eq(RvOrder::getRvId, rvId)
                .in(RvOrder::getStatus, (Object[]) BUSY_STATUS)
                .le(RvOrder::getStartDate, end)
                .ge(RvOrder::getEndDate, start));
        return c != null && c > 0;
    }

    /** 租客选车：只返回已审核、非维修的车辆，并标出所选区间是否可租 */
    public PageResult<Map<String, Object>> renterList(Map<String, Object> q) {
        LocalDate start = Params.date(q.get("startDate"));
        LocalDate end = Params.date(q.get("endDate"));
        if (start != null && end != null && end.isBefore(start)) {
            throw new BizException(400, "还车日期不能早于取车日期");
        }
        String category = Params.str(q.get("category"));
        String keyword = Params.str(q.get("keyword"));
        Integer seats = Params.intVal(q.get("seats"), null);
        long page = Params.intVal(q.get("page"), 1);
        long size = Params.intVal(q.get("size"), 9);

        LambdaQueryWrapper<Rv> w = new LambdaQueryWrapper<Rv>()
                .eq(Rv::getAuditStatus, 1)
                .ne(Rv::getStatus, 3)
                .eq(category != null, Rv::getCategory, category)
                .ge(seats != null, Rv::getSeats, seats)
                .and(keyword != null, x -> x.like(Rv::getModel, keyword).or().like(Rv::getPlateNo, keyword))
                .orderByAsc(Rv::getDailyPrice);
        Page<Rv> p = rvMapper.selectPage(new Page<>(page, size), w);

        List<Map<String, Object>> rows = new ArrayList<>();
        for (Rv rv : p.getRecords()) {
            boolean ok = !busy(rv.getId(), start, end) && rv.getStatus() == 1;
            rows.add(view(rv, ok));
        }
        return PageResult.of(rows, p.getTotal(), p.getCurrent(), p.getSize());
    }

    /** 车辆详情：图集、门店、常驻营地、区间可租状态 */
    public Map<String, Object> detail(Long id, LocalDate start, LocalDate end) {
        Rv rv = rvMapper.selectById(id);
        if (rv == null) {
            throw new BizException(404, "车辆不存在或已下架");
        }
        Map<String, Object> m = view(rv, !busy(id, start, end) && rv.getStatus() == 1);
        m.put("images", splitImages(rv.getImages()));
        return m;
    }

    private List<String> splitImages(String raw) {
        List<String> list = new ArrayList<>();
        if (raw == null || raw.isBlank()) {
            return list;
        }
        for (String s : raw.replace("[", "").replace("]", "").split(",")) {
            String u = s.trim().replace("\"", "");
            if (!u.isEmpty()) {
                list.add(u);
            }
        }
        return list;
    }

    /** 统一出参：车辆字段 + 门店/营地名 + 可租标记 */
    public Map<String, Object> view(Rv rv, boolean available) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", rv.getId());
        m.put("plateNo", rv.getPlateNo());
        m.put("model", rv.getModel());
        m.put("category", rv.getCategory());
        m.put("seats", rv.getSeats());
        m.put("beds", rv.getBeds());
        m.put("dailyPrice", rv.getDailyPrice());
        m.put("deposit", rv.getDeposit());
        m.put("coverImage", rv.getCoverImage());
        m.put("insuranceExpire", rv.getInsuranceExpire());
        m.put("mileage", rv.getMileage());
        m.put("fuel", rv.getFuel());
        m.put("storeId", rv.getStoreId());
        m.put("campId", rv.getCampId());
        m.put("auditStatus", rv.getAuditStatus());
        m.put("status", rv.getStatus());
        m.put("remark", rv.getRemark());
        m.put("createTime", rv.getCreateTime());
        m.put("available", available);
        if (rv.getCampId() != null) {
            Camp c = campMapper.selectById(rv.getCampId());
            m.put("campName", c == null ? null : c.getName());
        }
        if (rv.getStoreId() != null) {
            // store_id 是门店归属编号，不是账号主键；按角色 + store_id 反查门店名称
            SysUser store = userMapper.selectOne(new LambdaQueryWrapper<SysUser>()
                    .eq(SysUser::getRoleCode, "STORE")
                    .eq(SysUser::getStoreId, rv.getStoreId())
                    .last("limit 1"));
            if (store == null) {
                store = userMapper.selectById(rv.getStoreId());
            }
            m.put("storeName", store == null ? null : store.getRealName());
        }
        return m;
    }

    /** 门店车辆列表（只看本店） */
    public PageResult<Map<String, Object>> storeList(Map<String, Object> q) {
        Guard.require("STORE");
        Long storeId = Guard.storeScope(null);
        String status = Params.str(q.get("status"));
        String category = Params.str(q.get("category"));
        String keyword = Params.str(q.get("keyword"));
        long page = Params.intVal(q.get("page"), 1);
        long size = Params.intVal(q.get("size"), 10);

        LambdaQueryWrapper<Rv> w = new LambdaQueryWrapper<Rv>()
                .eq(Rv::getStoreId, storeId)
                .eq(status != null, Rv::getStatus, status == null ? null : Integer.valueOf(status))
                .eq(category != null, Rv::getCategory, category)
                .and(keyword != null, x -> x.like(Rv::getPlateNo, keyword).or().like(Rv::getModel, keyword))
                .orderByDesc(Rv::getId);
        Page<Rv> p = rvMapper.selectPage(new Page<>(page, size), w);
        List<Map<String, Object>> rows = new ArrayList<>();
        for (Rv rv : p.getRecords()) {
            rows.add(view(rv, rv.getStatus() == 1));
        }
        return PageResult.of(rows, p.getTotal(), p.getCurrent(), p.getSize());
    }

    /** 门店新增 / 修改车辆（车牌唯一；新车上线需平台审核） */
    public Long save(Map<String, Object> b) {
        Guard.require("STORE");
        Long storeId = Guard.storeScope(Params.num(b.get("storeId")));
        String plateNo = Params.str(b.get("plateNo"));
        String model = Params.str(b.get("model"));
        if (plateNo == null || model == null) {
            throw new BizException(400, "车牌与车型必填");
        }
        Long id = Params.num(b.get("id"));
        Rv exists = rvMapper.selectOne(new LambdaQueryWrapper<Rv>()
                .eq(Rv::getPlateNo, plateNo).last("limit 1"));
        if (exists != null && (id == null || !exists.getId().equals(id))) {
            throw new BizException(400, "车牌 " + plateNo + " 已存在");
        }
        Rv rv = new Rv();
        rv.setId(id);
        rv.setPlateNo(plateNo);
        rv.setModel(model);
        rv.setCategory(Params.str(b.get("category")));
        rv.setSeats(Params.intVal(b.get("seats"), 4));
        rv.setBeds(Params.intVal(b.get("beds"), 2));
        rv.setDailyPrice(Params.decimal(b.get("dailyPrice"), "0"));
        rv.setDeposit(Params.decimal(b.get("deposit"), "0"));
        rv.setCoverImage(Params.str(b.get("coverImage")));
        rv.setImages(Params.str(b.get("images")));
        rv.setInsuranceExpire(Params.date(b.get("insuranceExpire")));
        rv.setMileage(Params.intVal(b.get("mileage"), 0));
        rv.setFuel(Params.decimal(b.get("fuel"), "100"));
        rv.setStoreId(storeId);
        rv.setCampId(Params.num(b.get("campId")));
        rv.setRemark(Params.str(b.get("remark")));
        rv.setUpdateTime(LocalDateTime.now());
        if (id == null) {
            rv.setAuditStatus(0);
            rv.setStatus(1);
            rv.setCreateTime(LocalDateTime.now());
            rv.setDeleted(0);
            rvMapper.insert(rv);
        } else {
            rvMapper.updateById(rv);
        }
        return rv.getId();
    }

    /** 门店调整车辆状态：1 可租 3 维修（2 租出由订单自动流转，不允许手改） */
    public void setStatus(Long id, Integer status) {
        Guard.require("STORE");
        Rv rv = rvMapper.selectById(id);
        if (rv == null) {
            throw new BizException(404, "车辆不存在");
        }
        Guard.storeScope(rv.getStoreId());
        if (status == null || (status != 1 && status != 3)) {
            throw new BizException(400, "只能设置为可租或维修");
        }
        if (rv.getStatus() == 2) {
            throw new BizException(400, "车辆正在租用中，不能直接改状态");
        }
        Rv patch = new Rv();
        patch.setId(id);
        patch.setStatus(status);
        patch.setUpdateTime(LocalDateTime.now());
        rvMapper.updateById(patch);
    }

    /** 门店重新提交审核 */
    public void submitAudit(Long id) {
        Guard.require("STORE");
        Rv rv = rvMapper.selectById(id);
        if (rv == null) {
            throw new BizException(404, "车辆不存在");
        }
        Guard.storeScope(rv.getStoreId());
        Rv patch = new Rv();
        patch.setId(id);
        patch.setAuditStatus(0);
        patch.setUpdateTime(LocalDateTime.now());
        rvMapper.updateById(patch);
    }

    /** 平台车辆审核列表 */
    public PageResult<Map<String, Object>> auditList(Map<String, Object> q) {
        Guard.require("PLATFORM");
        String audit = Params.str(q.get("auditStatus"));
        Long storeId = Params.num(q.get("storeId"));
        long page = Params.intVal(q.get("page"), 1);
        long size = Params.intVal(q.get("size"), 10);
        LambdaQueryWrapper<Rv> w = new LambdaQueryWrapper<Rv>()
                .eq(audit != null, Rv::getAuditStatus, audit == null ? null : Integer.valueOf(audit))
                .eq(storeId != null, Rv::getStoreId, storeId)
                .orderByAsc(Rv::getAuditStatus)
                .orderByDesc(Rv::getId);
        Page<Rv> p = rvMapper.selectPage(new Page<>(page, size), w);
        List<Map<String, Object>> rows = new ArrayList<>();
        for (Rv rv : p.getRecords()) {
            rows.add(view(rv, rv.getStatus() == 1));
        }
        return PageResult.of(rows, p.getTotal(), p.getCurrent(), p.getSize());
    }

    /** 平台审核：1 通过 2 驳回（驳回需填原因） */
    public void audit(Long id, Integer auditStatus, String remark) {
        Guard.require("PLATFORM");
        Rv rv = rvMapper.selectById(id);
        if (rv == null) {
            throw new BizException(404, "车辆不存在");
        }
        if (auditStatus == null || (auditStatus != 1 && auditStatus != 2)) {
            throw new BizException(400, "审核结论只能是通过或驳回");
        }
        if (auditStatus == 2 && (remark == null || remark.isBlank())) {
            throw new BizException(400, "驳回必须填写原因");
        }
        Rv patch = new Rv();
        patch.setId(id);
        patch.setAuditStatus(auditStatus);
        patch.setRemark(remark);
        patch.setUpdateTime(LocalDateTime.now());
        rvMapper.updateById(patch);
    }

    /** 保险台账：按到期日升序，默认只看 90 天内到期与已过期 */
    public Map<String, Object> insurance(Map<String, Object> q) {
        Guard.require("PLATFORM");
        Integer within = Params.intVal(q.get("withinDays"), 90);
        long page = Params.intVal(q.get("page"), 1);
        long size = Params.intVal(q.get("size"), 10);
        LocalDate limit = LocalDate.now().plusDays(within);
        LambdaQueryWrapper<Rv> w = new LambdaQueryWrapper<Rv>()
                .isNotNull(Rv::getInsuranceExpire)
                .le(Rv::getInsuranceExpire, limit)
                .orderByAsc(Rv::getInsuranceExpire);
        Page<Rv> p = rvMapper.selectPage(new Page<>(page, size), w);

        List<Map<String, Object>> rows = new ArrayList<>();
        LocalDate today = LocalDate.now();
        for (Rv rv : p.getRecords()) {
            Map<String, Object> m = view(rv, rv.getStatus() == 1);
            long days = java.time.temporal.ChronoUnit.DAYS.between(today, rv.getInsuranceExpire());
            m.put("daysLeft", days);
            m.put("expired", days < 0);
            rows.add(m);
        }
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("records", rows);
        out.put("total", p.getTotal());
        out.put("page", p.getCurrent());
        out.put("size", p.getSize());
        out.put("pages", p.getPages());
        // 统计卡：在保、30 天内到期、已过期
        Long total = rvMapper.selectCount(new LambdaQueryWrapper<Rv>().isNotNull(Rv::getInsuranceExpire));
        Long d30 = rvMapper.selectCount(new LambdaQueryWrapper<Rv>()
                .isNotNull(Rv::getInsuranceExpire)
                .between(Rv::getInsuranceExpire, today, today.plusDays(30)));
        Long expired = rvMapper.selectCount(new LambdaQueryWrapper<Rv>()
                .isNotNull(Rv::getInsuranceExpire).lt(Rv::getInsuranceExpire, today));
        out.put("insuredTotal", total);
        out.put("expiring30", d30);
        out.put("expiredTotal", expired);
        return out;
    }

    /** 车辆按 ID 取（供订单服务校验） */
    public Rv get(Long id) {
        return rvMapper.selectById(id);
    }

    /** 车辆状态联动：租出 / 可租 */
    public void markStatus(Long rvId, int status) {
        Rv patch = new Rv();
        patch.setId(rvId);
        patch.setStatus(status);
        patch.setUpdateTime(LocalDateTime.now());
        rvMapper.updateById(patch);
    }

    /** 里程 / 油量回写（取还车验车后调用） */
    public void updateMeter(Long rvId, Integer mileage, BigDecimal fuel) {
        if (mileage == null && fuel == null) {
            return;
        }
        Rv patch = new Rv();
        patch.setId(rvId);
        patch.setMileage(mileage);
        patch.setFuel(fuel);
        patch.setUpdateTime(LocalDateTime.now());
        rvMapper.updateById(patch);
    }

    /** 当前登录人角色是否可看全部（平台、门店、营地均为内部角色） */
    public boolean internal() {
        return !"RENTER".equals(LoginUser.role());
    }
}
