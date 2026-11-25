package com.yuntu.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.yuntu.common.BizException;
import com.yuntu.common.Guard;
import com.yuntu.common.LoginUser;
import com.yuntu.common.NoGen;
import com.yuntu.common.PageResult;
import com.yuntu.common.Params;
import com.yuntu.entity.Camp;
import com.yuntu.entity.CampPile;
import com.yuntu.entity.DriverLicense;
import com.yuntu.entity.Inspection;
import com.yuntu.entity.PileUsage;
import com.yuntu.entity.Rv;
import com.yuntu.entity.RvOrder;
import com.yuntu.entity.SysUser;
import com.yuntu.entity.Violation;
import com.yuntu.mapper.CampMapper;
import com.yuntu.mapper.CampPileMapper;
import com.yuntu.mapper.DriverLicenseMapper;
import com.yuntu.mapper.InspectionMapper;
import com.yuntu.mapper.PileUsageMapper;
import com.yuntu.mapper.RvMapper;
import com.yuntu.mapper.RvOrderMapper;
import com.yuntu.mapper.SysUserMapper;
import com.yuntu.mapper.ViolationMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 租车订单服务：下单、支付、取车、还车、押金结算，以及验车记录。
 *
 * 状态机（需求文档 4.4 rv_order.status）：
 *   0 待支付 --pay--> 1 待取车 --pickup--> 2 租用中 --return--> 3 已还车 --settle--> 4 已结算
 *   0 / 1 --cancel--> 5 已取消（释放车辆档期）
 *
 * 关键规则（需求文档 3.4）：
 *   1. 驾照未审核通过不可取车 → pickup 校验 driver_license.audit_status = 1
 *   2. 还车验车发现新增损伤从押金扣除，需附对比照片 → return 必须带 type=2 验车记录
 *   3. 违章押金在还车后 30 天释放，期间有违章则扣除 → deposit_release_date + violation 表
 */
@Service
public class OrderService {

    private final RvOrderMapper orderMapper;
    private final RvMapper rvMapper;
    private final SysUserMapper userMapper;
    private final InspectionMapper inspectionMapper;
    private final DriverLicenseMapper licenseMapper;
    private final CampMapper campMapper;
    private final CampPileMapper pileMapper;
    private final PileUsageMapper usageMapper;
    private final ViolationMapper violationMapper;
    private final RvService rvService;

    @Value("${app.deposit.violation-days:30}")
    private int violationDays;

    @Value("${app.overtime.price-per-hour:50}")
    private BigDecimal overtimePrice;

    @Value("${app.fuel.price-per-liter:7.8}")
    private BigDecimal fuelPrice;

    public OrderService(RvOrderMapper orderMapper, RvMapper rvMapper, SysUserMapper userMapper,
                        InspectionMapper inspectionMapper, DriverLicenseMapper licenseMapper,
                        CampMapper campMapper, CampPileMapper pileMapper, PileUsageMapper usageMapper,
                        ViolationMapper violationMapper, RvService rvService) {
        this.orderMapper = orderMapper;
        this.rvMapper = rvMapper;
        this.userMapper = userMapper;
        this.inspectionMapper = inspectionMapper;
        this.licenseMapper = licenseMapper;
        this.campMapper = campMapper;
        this.pileMapper = pileMapper;
        this.usageMapper = usageMapper;
        this.violationMapper = violationMapper;
        this.rvService = rvService;
    }

    private static String jsonArray(Object raw) {
        List<String> items = new ArrayList<>();
        if (raw instanceof List) {
            for (Object o : (List<?>) raw) {
                if (o != null && !String.valueOf(o).isBlank()) {
                    items.add(String.valueOf(o));
                }
            }
        } else if (raw != null) {
            items.add(String.valueOf(raw));
        }
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < items.size(); i++) {
            if (i > 0) {
                sb.append(",");
            }
            sb.append("\"").append(items.get(i).replace("\"", "")).append("\"");
        }
        return sb.append("]").toString();
    }

    private static List<String> parseImages(String raw) {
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

    /**
     * 租客下单：校验车辆已审核、区间未被占用，计算租金并锁定档期（status=0 待支付即锁）
     */
    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> create(Map<String, Object> b) {
        Guard.require("RENTER");
        Long rvId = Params.num(b.get("rvId"));
        LocalDate start = Params.date(b.get("startDate"));
        LocalDate end = Params.date(b.get("endDate"));
        if (rvId == null || start == null || end == null) {
            throw new BizException(400, "请选择车辆与取还车日期");
        }
        if (end.isBefore(start)) {
            throw new BizException(400, "还车日期不能早于取车日期");
        }
        if (start.isBefore(LocalDate.now())) {
            throw new BizException(400, "取车日期不能早于今天");
        }
        DriverLicense lic = licenseMapper.selectOne(new LambdaQueryWrapper<DriverLicense>()
                .eq(DriverLicense::getUserId, LoginUser.id())
                .orderByDesc(DriverLicense::getId).last("limit 1"));
        if (lic == null) {
            throw new BizException(400, "请先上传驾照，门店核验通过后才能取车");
        }
        if (lic.getAuditStatus() != null && lic.getAuditStatus() == 2) {
            throw new BizException(400, "驾照未通过核验：" + (lic.getAuditRemark() == null ? "请重新上传" : lic.getAuditRemark()));
        }
        Rv rv = rvMapper.selectById(rvId);
        if (rv == null || rv.getAuditStatus() == null || rv.getAuditStatus() != 1) {
            throw new BizException(400, "该车辆尚未通过平台审核");
        }
        if (rv.getStatus() == null || rv.getStatus() != 1) {
            throw new BizException(400, "该车辆当前不可租（维修或已租出）");
        }
        if (rvService.busy(rvId, start, end)) {
            throw new BizException(400, "所选日期该车档期已被占用，请换个日期或换车");
        }

        long days = ChronoUnit.DAYS.between(start, end);
        if (days <= 0) {
            days = 1;
        }
        BigDecimal amount = rv.getDailyPrice().multiply(BigDecimal.valueOf(days));
        BigDecimal deposit = rv.getDeposit();
        BigDecimal depositViolation = deposit.multiply(new BigDecimal("0.4")).setScale(2, java.math.RoundingMode.HALF_UP);

        RvOrder o = new RvOrder();
        o.setOrderNo(NoGen.order());
        o.setRvId(rvId);
        o.setCustomerId(LoginUser.id());
        o.setStoreId(rv.getStoreId());
        o.setStartDate(start);
        o.setEndDate(end);
        o.setDays((int) days);
        o.setAmount(amount);
        o.setDeposit(deposit);
        o.setDepositViolation(depositViolation);
        o.setPileFee(BigDecimal.ZERO);
        o.setDamageFee(BigDecimal.ZERO);
        o.setFuelFee(BigDecimal.ZERO);
        o.setOvertimeFee(BigDecimal.ZERO);
        o.setStatus(0);
        o.setRemark(Params.str(b.get("remark")));
        o.setCreateTime(LocalDateTime.now());
        o.setUpdateTime(LocalDateTime.now());
        o.setDeleted(0);
        orderMapper.insert(o);

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("orderNo", o.getOrderNo());
        out.put("id", o.getId());
        out.put("amount", amount);
        out.put("deposit", deposit);
        out.put("days", days);
        return out;
    }

    /** 我的订单（租客） */
    public PageResult<Map<String, Object>> myList(Map<String, Object> q) {
        Guard.require("RENTER");
        String status = Params.str(q.get("status"));
        String keyword = Params.str(q.get("keyword"));
        long page = Params.intVal(q.get("page"), 1);
        long size = Params.intVal(q.get("size"), 5);
        LambdaQueryWrapper<RvOrder> w = new LambdaQueryWrapper<RvOrder>()
                .eq(RvOrder::getCustomerId, LoginUser.id())
                .eq(status != null, RvOrder::getStatus, status == null ? null : Integer.valueOf(status))
                .like(keyword != null, RvOrder::getOrderNo, keyword)
                .orderByDesc(RvOrder::getId);
        Page<RvOrder> p = orderMapper.selectPage(new Page<>(page, size), w);
        List<Map<String, Object>> rows = new ArrayList<>();
        for (RvOrder o : p.getRecords()) {
            rows.add(brief(o));
        }
        return PageResult.of(rows, p.getTotal(), p.getCurrent(), p.getSize());
    }

    /** 订单简要信息（列表用）：带车辆与门店名 */
    public Map<String, Object> brief(RvOrder o) {
        Map<String, Object> m = new LinkedHashMap<>();
        Rv rv = rvMapper.selectById(o.getRvId());
        m.put("id", o.getId());
        m.put("orderNo", o.getOrderNo());
        m.put("rvId", o.getRvId());
        m.put("rvModel", rv == null ? null : rv.getModel());
        m.put("plateNo", rv == null ? null : rv.getPlateNo());
        m.put("coverImage", rv == null ? null : rv.getCoverImage());
        m.put("startDate", o.getStartDate());
        m.put("endDate", o.getEndDate());
        m.put("days", o.getDays());
        m.put("amount", o.getAmount());
        m.put("deposit", o.getDeposit());
        m.put("pileFee", o.getPileFee());
        m.put("damageFee", o.getDamageFee());
        m.put("status", o.getStatus());
        m.put("pickupTime", o.getPickupTime());
        m.put("returnTime", o.getReturnTime());
        m.put("depositReleaseDate", o.getDepositReleaseDate());
        m.put("createTime", o.getCreateTime());
        SysUser customer = userMapper.selectById(o.getCustomerId());
        m.put("customerName", customer == null ? null : customer.getRealName());
        m.put("customerPhone", customer == null ? null : customer.getPhone());
        // store_id 指向门店账号的归属门店编号（sys_user.store_id），不是账号主键，按角色+归属查更稳妥
        SysUser store = userMapper.selectOne(new LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getRoleCode, "STORE")
                .eq(SysUser::getStoreId, o.getStoreId())
                .last("limit 1"));
        if (store == null) {
            store = userMapper.selectById(o.getStoreId());
        }
        m.put("storeName", store == null ? null : store.getRealName());
        return m;
    }

    /** 订单详情：车辆、门店、验车记录、桩位计费、违章 */
    public Map<String, Object> detail(String orderNo) {
        RvOrder o = byNo(orderNo);
        if ("RENTER".equals(LoginUser.role())) {
            Guard.self(o.getCustomerId());
        } else if ("STORE".equals(LoginUser.role())) {
            Guard.storeScope(o.getStoreId());
        } else {
            Guard.require("PLATFORM", "CAMP");
        }
        Map<String, Object> m = brief(o);
        m.put("fuelFee", o.getFuelFee());
        m.put("overtimeFee", o.getOvertimeFee());
        m.put("settlementAmount", o.getSettlementAmount());
        m.put("depositViolation", o.getDepositViolation());
        m.put("cancelReason", o.getCancelReason());
        m.put("remark", o.getRemark());
        Rv rv = rvMapper.selectById(o.getRvId());
        if (rv != null) {
            m.put("rv", rvService.view(rv, rv.getStatus() == 1));
        }

        List<Map<String, Object>> inspections = new ArrayList<>();
        for (Inspection i : inspectionMapper.selectList(new LambdaQueryWrapper<Inspection>()
                .eq(Inspection::getOrderId, o.getId()).orderByAsc(Inspection::getType))) {
            Map<String, Object> im = new LinkedHashMap<>();
            im.put("id", i.getId());
            im.put("type", i.getType());
            im.put("images", parseImages(i.getImages()));
            im.put("mileage", i.getMileage());
            im.put("fuel", i.getFuel());
            im.put("damages", i.getDamages());
            im.put("damageFee", i.getDamageFee());
            im.put("inspectTime", i.getInspectTime());
            im.put("remark", i.getRemark());
            inspections.add(im);
        }
        m.put("inspections", inspections);

        List<Map<String, Object>> usages = new ArrayList<>();
        for (PileUsage u : usageMapper.selectList(new LambdaQueryWrapper<PileUsage>()
                .eq(PileUsage::getOrderId, o.getId()).orderByAsc(PileUsage::getStartTime))) {
            Map<String, Object> um = new LinkedHashMap<>();
            CampPile p = pileMapper.selectById(u.getPileId());
            um.put("id", u.getId());
            um.put("usageNo", u.getUsageNo());
            um.put("pileNo", p == null ? null : p.getPileNo());
            um.put("startTime", u.getStartTime());
            um.put("endTime", u.getEndTime());
            um.put("kwh", u.getKwh());
            um.put("amount", u.getAmount());
            um.put("status", u.getStatus());
            usages.add(um);
        }
        m.put("usages", usages);

        List<Map<String, Object>> violations = new ArrayList<>();
        for (Violation v : violationMapper.selectList(new LambdaQueryWrapper<Violation>()
                .eq(Violation::getOrderId, o.getId()).orderByDesc(Violation::getHappenTime))) {
            Map<String, Object> vm = new LinkedHashMap<>();
            vm.put("id", v.getId());
            vm.put("violationNo", v.getViolationNo());
            vm.put("happenTime", v.getHappenTime());
            vm.put("place", v.getPlace());
            vm.put("reason", v.getReason());
            vm.put("fine", v.getFine());
            vm.put("points", v.getPoints());
            vm.put("status", v.getStatus());
            violations.add(vm);
        }
        m.put("violations", violations);

        // 应退押金预估：押金 - 损伤 - 油量 - 超时 - 已扣违章
        m.put("expectedRefund", expectedRefund(o));
        return m;
    }

    private BigDecimal expectedRefund(RvOrder o) {
        BigDecimal deduct = nz(o.getDamageFee()).add(nz(o.getFuelFee())).add(nz(o.getOvertimeFee()));
        BigDecimal vio = BigDecimal.ZERO;
        for (Violation v : violationMapper.selectList(new LambdaQueryWrapper<Violation>()
                .eq(Violation::getOrderId, o.getId()).eq(Violation::getStatus, 1))) {
            vio = vio.add(nz(v.getDeductAmount()));
        }
        return nz(o.getDeposit()).subtract(deduct).subtract(vio).max(BigDecimal.ZERO);
    }

    private static BigDecimal nz(BigDecimal v) {
        return v == null ? BigDecimal.ZERO : v;
    }

    public RvOrder byNo(String orderNo) {
        RvOrder o = orderMapper.selectOne(new LambdaQueryWrapper<RvOrder>()
                .eq(RvOrder::getOrderNo, orderNo).last("limit 1"));
        if (o == null) {
            throw new BizException(404, "订单不存在");
        }
        return o;
    }

    /** 支付：待支付 → 待取车，同时把车辆置为租出 */
    @Transactional(rollbackFor = Exception.class)
    public void pay(String orderNo) {
        RvOrder o = byNo(orderNo);
        Guard.self(o.getCustomerId());
        if (o.getStatus() != 0) {
            throw new BizException(400, "只有待支付订单可以支付");
        }
        RvOrder patch = new RvOrder();
        patch.setId(o.getId());
        patch.setStatus(1);
        patch.setUpdateTime(LocalDateTime.now());
        orderMapper.updateById(patch);
        rvService.markStatus(o.getRvId(), 2);
    }

    /** 取消：待支付 / 待取车 → 已取消，释放车辆档期 */
    @Transactional(rollbackFor = Exception.class)
    public void cancel(String orderNo, String reason) {
        RvOrder o = byNo(orderNo);
        Guard.self(o.getCustomerId());
        if (o.getStatus() != 0 && o.getStatus() != 1) {
            throw new BizException(400, "当前状态不可取消，请联系门店");
        }
        if (o.getStatus() == 1 && o.getStartDate().isBefore(LocalDate.now().plusDays(2))) {
            throw new BizException(400, "取车前 48 小时内取消将扣除首日租金，请联系门店处理");
        }
        RvOrder patch = new RvOrder();
        patch.setId(o.getId());
        patch.setStatus(5);
        patch.setCancelReason(reason == null ? "租客主动取消" : reason);
        patch.setUpdateTime(LocalDateTime.now());
        orderMapper.updateById(patch);
        releaseRv(o.getRvId());
    }

    /** 车辆若没有其他占用订单则回到可租 */
    private void releaseRv(Long rvId) {
        boolean stillBusy = orderMapper.selectCount(new LambdaQueryWrapper<RvOrder>()
                .eq(RvOrder::getRvId, rvId)
                .in(RvOrder::getStatus, 0, 1, 2)) > 0;
        if (!stillBusy) {
            rvService.markStatus(rvId, 1);
        }
    }

    /**
     * 取车：待取车 → 租用中
     * 规则 1：驾照必须已通过核验；规则：必须先提交取车验车记录
     */
    @Transactional(rollbackFor = Exception.class)
    public void pickup(String orderNo) {
        Guard.require("STORE");
        RvOrder o = byNo(orderNo);
        Guard.storeScope(o.getStoreId());
        if (o.getStatus() != 1) {
            throw new BizException(400, "只有待取车订单可以办理取车");
        }
        DriverLicense lic = licenseMapper.selectOne(new LambdaQueryWrapper<DriverLicense>()
                .eq(DriverLicense::getUserId, o.getCustomerId())
                .orderByDesc(DriverLicense::getId).last("limit 1"));
        if (lic == null || lic.getAuditStatus() == null || lic.getAuditStatus() != 1) {
            throw new BizException(400, "租客驾照未通过核验，不可取车");
        }
        Long inspect = inspectionMapper.selectCount(new LambdaQueryWrapper<Inspection>()
                .eq(Inspection::getOrderId, o.getId()).eq(Inspection::getType, 1));
        if (inspect == null || inspect == 0) {
            throw new BizException(400, "请先提交取车验车记录（车身四角 + 仪表盘）");
        }
        RvOrder patch = new RvOrder();
        patch.setId(o.getId());
        patch.setStatus(2);
        patch.setPickupTime(LocalDateTime.now());
        patch.setUpdateTime(LocalDateTime.now());
        orderMapper.updateById(patch);
        rvService.markStatus(o.getRvId(), 2);
    }

    /**
     * 还车：租用中 → 已还车
     * 规则 2：必须有还车验车记录；损伤从押金扣除
     * 规则 3：设置违章押金释放日（还车后 30 天）
     */
    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> returnBack(String orderNo, Map<String, Object> b) {
        Guard.require("STORE");
        RvOrder o = byNo(orderNo);
        Guard.storeScope(o.getStoreId());
        if (o.getStatus() != 2) {
            throw new BizException(400, "只有租用中订单可以办理还车");
        }
        Inspection back = inspectionMapper.selectOne(new LambdaQueryWrapper<Inspection>()
                .eq(Inspection::getOrderId, o.getId()).eq(Inspection::getType, 2)
                .orderByDesc(Inspection::getId).last("limit 1"));
        if (back == null) {
            throw new BizException(400, "请先提交还车验车记录（与取车同角度照片）");
        }
        BigDecimal damageFee = nz(back.getDamageFee());
        BigDecimal fuelFee = Params.decimal(b.get("fuelFee"), "0");
        BigDecimal overtimeFee = Params.decimal(b.get("overtimeFee"), "0");
        LocalDateTime now = LocalDateTime.now();
        LocalDate release = now.toLocalDate().plusDays(violationDays);

        RvOrder patch = new RvOrder();
        patch.setId(o.getId());
        patch.setStatus(3);
        patch.setReturnTime(now);
        patch.setDamageFee(damageFee);
        patch.setFuelFee(fuelFee);
        patch.setOvertimeFee(overtimeFee);
        patch.setDepositReleaseDate(release);
        patch.setUpdateTime(now);
        orderMapper.updateById(patch);

        rvService.markStatus(o.getRvId(), 1);
        rvService.updateMeter(o.getRvId(), back.getMileage(), back.getFuel());

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("damageFee", damageFee);
        out.put("fuelFee", fuelFee);
        out.put("overtimeFee", overtimeFee);
        out.put("depositReleaseDate", release);
        out.put("expectedRefund", nz(o.getDeposit()).subtract(damageFee).subtract(fuelFee).subtract(overtimeFee)
                .max(BigDecimal.ZERO));
        return out;
    }

    /**
     * 提交验车记录（取车 1 / 还车 2）
     * 取车与还车各一次，是定责依据；还车时若填损伤必须同时上传照片
     */
    @Transactional(rollbackFor = Exception.class)
    public Long inspection(Map<String, Object> b) {
        Guard.require("STORE");
        Long orderId = Params.num(b.get("orderId"));
        Integer type = Params.intVal(b.get("type"), 1);
        if (orderId == null) {
            throw new BizException(400, "请选择订单");
        }
        RvOrder o = orderMapper.selectById(orderId);
        if (o == null) {
            throw new BizException(404, "订单不存在");
        }
        Guard.storeScope(o.getStoreId());
        String images = jsonArray(b.get("images"));
        if ("[]".equals(images)) {
            throw new BizException(400, "请上传验车照片（车身四角 + 仪表盘）");
        }
        String damages = Params.str(b.get("damages"));
        BigDecimal damageFee = Params.decimal(b.get("damageFee"), "0");
        if (damageFee.compareTo(BigDecimal.ZERO) > 0 && (damages == null || damages.isBlank())) {
            throw new BizException(400, "有定损金额时必须填写损伤说明");
        }
        if (type == 2 && damageFee.compareTo(BigDecimal.ZERO) > 0 && parseImages(images).size() < 2) {
            throw new BizException(400, "出现新增损伤时需上传取车与还车对比照片");
        }
        Integer mileage = Params.intVal(b.get("mileage"), null);
        if (mileage == null) {
            throw new BizException(400, "请填写当前里程");
        }
        Inspection i = new Inspection();
        i.setOrderId(orderId);
        i.setType(type);
        i.setImages(images);
        i.setMileage(mileage);
        i.setFuel(Params.decimal(b.get("fuel"), "0"));
        i.setDamages(damages);
        i.setDamageFee(damageFee);
        i.setInspectorId(LoginUser.id());
        i.setInspectTime(LocalDateTime.now());
        i.setRemark(Params.str(b.get("remark")));
        inspectionMapper.insert(i);
        if (type == 1) {
            rvService.updateMeter(o.getRvId(), mileage, i.getFuel());
        }
        return i.getId();
    }

    /** 门店验车记录列表 */
    public PageResult<Map<String, Object>> inspectionList(Map<String, Object> q) {
        Guard.require("STORE");
        Long storeId = Guard.storeScope(null);
        String type = Params.str(q.get("type"));
        long page = Params.intVal(q.get("page"), 1);
        long size = Params.intVal(q.get("size"), 10);

        List<Long> orderIds = new ArrayList<>();
        for (RvOrder o : orderMapper.selectList(new LambdaQueryWrapper<RvOrder>()
                .eq(RvOrder::getStoreId, storeId))) {
            orderIds.add(o.getId());
        }
        if (orderIds.isEmpty()) {
            return PageResult.of(new ArrayList<>(), 0, page, size);
        }
        LambdaQueryWrapper<Inspection> w = new LambdaQueryWrapper<Inspection>()
                .in(Inspection::getOrderId, orderIds)
                .eq(type != null, Inspection::getType, type == null ? null : Integer.valueOf(type))
                .orderByDesc(Inspection::getInspectTime);
        Page<Inspection> p = inspectionMapper.selectPage(new Page<>(page, size), w);
        List<Map<String, Object>> rows = new ArrayList<>();
        for (Inspection i : p.getRecords()) {
            RvOrder o = orderMapper.selectById(i.getOrderId());
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", i.getId());
            m.put("orderId", i.getOrderId());
            m.put("orderNo", o == null ? null : o.getOrderNo());
            m.put("type", i.getType());
            m.put("images", parseImages(i.getImages()));
            m.put("mileage", i.getMileage());
            m.put("fuel", i.getFuel());
            m.put("damages", i.getDamages());
            m.put("damageFee", i.getDamageFee());
            m.put("inspectTime", i.getInspectTime());
            m.put("remark", i.getRemark());
            rows.add(m);
        }
        return PageResult.of(rows, p.getTotal(), p.getCurrent(), p.getSize());
    }

    /** 门店订单列表 */
    public PageResult<Map<String, Object>> storeOrders(Map<String, Object> q) {
        Guard.require("STORE");
        Long storeId = Guard.storeScope(null);
        return listByScope(storeId, q);
    }

    /** 平台订单监管（全部门店） */
    public PageResult<Map<String, Object>> platformOrders(Map<String, Object> q) {
        Guard.require("PLATFORM");
        return listByScope(Params.num(q.get("storeId")), q);
    }

    private PageResult<Map<String, Object>> listByScope(Long storeId, Map<String, Object> q) {
        String status = Params.str(q.get("status"));
        String keyword = Params.str(q.get("keyword"));
        LocalDate from = Params.date(q.get("startDate"));
        long page = Params.intVal(q.get("page"), 1);
        long size = Params.intVal(q.get("size"), 10);
        LambdaQueryWrapper<RvOrder> w = new LambdaQueryWrapper<RvOrder>()
                .eq(storeId != null, RvOrder::getStoreId, storeId)
                .eq(status != null, RvOrder::getStatus, status == null ? null : Integer.valueOf(status))
                .like(keyword != null, RvOrder::getOrderNo, keyword)
                .ge(from != null, RvOrder::getStartDate, from)
                .orderByDesc(RvOrder::getId);
        Page<RvOrder> p = orderMapper.selectPage(new Page<>(page, size), w);
        List<Map<String, Object>> rows = new ArrayList<>();
        for (RvOrder o : p.getRecords()) {
            rows.add(brief(o));
        }
        return PageResult.of(rows, p.getTotal(), p.getCurrent(), p.getSize());
    }

    /** 押金台账：门店看本店，平台看全部；status=3 待结算 / 4 已结算 */
    public PageResult<Map<String, Object>> deposits(Map<String, Object> q) {
        Guard.require("STORE", "PLATFORM");
        String state = Params.str(q.get("state"));
        long page = Params.intVal(q.get("page"), 1);
        long size = Params.intVal(q.get("size"), 10);
        Long storeId = "STORE".equals(LoginUser.role()) ? Guard.storeScope(null) : Params.num(q.get("storeId"));

        LambdaQueryWrapper<RvOrder> w = new LambdaQueryWrapper<RvOrder>()
                .in(RvOrder::getStatus, 3, 4)
                .eq(storeId != null, RvOrder::getStoreId, storeId);
        if ("pending".equals(state)) {
            w.eq(RvOrder::getStatus, 3);
        } else if ("done".equals(state)) {
            w.eq(RvOrder::getStatus, 4);
        }
        w.orderByDesc(RvOrder::getReturnTime);
        Page<RvOrder> p = orderMapper.selectPage(new Page<>(page, size), w);

        List<Map<String, Object>> rows = new ArrayList<>();
        LocalDate today = LocalDate.now();
        for (RvOrder o : p.getRecords()) {
            Map<String, Object> m = brief(o);
            m.put("fuelFee", o.getFuelFee());
            m.put("overtimeFee", o.getOvertimeFee());
            m.put("depositViolation", o.getDepositViolation());
            m.put("settlementAmount", o.getSettlementAmount());
            m.put("expectedRefund", expectedRefund(o));
            m.put("releaseReady", o.getDepositReleaseDate() != null && !o.getDepositReleaseDate().isAfter(today));
            m.put("daysLeft", o.getDepositReleaseDate() == null ? null
                    : ChronoUnit.DAYS.between(today, o.getDepositReleaseDate()));
            rows.add(m);
        }
        return PageResult.of(rows, p.getTotal(), p.getCurrent(), p.getSize());
    }

    /**
     * 押金结算：已还车 → 已结算
     * 应退 = 押金 - 损伤 - 油量 - 超时 - 已扣违章；未到释放日也可结算，但违章押金部分需扣除
     */
    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> settle(Long orderId) {
        Guard.require("STORE", "PLATFORM");
        RvOrder o = orderMapper.selectById(orderId);
        if (o == null) {
            throw new BizException(404, "订单不存在");
        }
        if ("STORE".equals(LoginUser.role())) {
            Guard.storeScope(o.getStoreId());
        }
        if (o.getStatus() != 3) {
            throw new BizException(400, "只有已还车订单可以结算押金");
        }
        BigDecimal refund = expectedRefund(o);
        RvOrder patch = new RvOrder();
        patch.setId(o.getId());
        patch.setStatus(4);
        patch.setSettlementAmount(refund);
        patch.setUpdateTime(LocalDateTime.now());
        orderMapper.updateById(patch);
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("orderNo", o.getOrderNo());
        out.put("settlementAmount", refund);
        return out;
    }

    /** 平台按门店统计订单额（订单监管页顶部用） */
    public List<Map<String, Object>> storeOrderStat() {
        Guard.require("PLATFORM");
        List<Map<String, Object>> rows = new ArrayList<>();
        for (SysUser s : userMapper.selectList(new LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getRoleCode, "STORE").eq(SysUser::getStatus, 1))) {
            Long cnt = orderMapper.selectCount(new LambdaQueryWrapper<RvOrder>()
                    .eq(RvOrder::getStoreId, s.getId()));
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("storeId", s.getId());
            m.put("storeName", s.getRealName());
            m.put("orders", cnt);
            rows.add(m);
        }
        return rows;
    }

    /** 营地名（租客桩位页用） */
    public List<Camp> camps() {
        return campMapper.selectList(new LambdaQueryWrapper<Camp>().eq(Camp::getStatus, 1).orderByAsc(Camp::getId));
    }

    /** 油费差额参考价（元/升） */
    public BigDecimal fuelPrice() {
        return fuelPrice;
    }

    /** 超时费参考价（元/小时） */
    public BigDecimal overtimePrice() {
        return overtimePrice;
    }
}
