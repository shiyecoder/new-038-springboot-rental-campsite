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
import com.yuntu.entity.PileUsage;
import com.yuntu.entity.RvOrder;
import com.yuntu.entity.SysUser;
import com.yuntu.mapper.CampMapper;
import com.yuntu.mapper.CampPileMapper;
import com.yuntu.mapper.PileUsageMapper;
import com.yuntu.mapper.RvOrderMapper;
import com.yuntu.mapper.SysUserMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 营地与水电桩服务：桩位状态、扫码启停、按时计费、营地资料维护。
 *
 * 计费口径（需求文档 3.3「费用结算：按电量计费并计入订单」）：
 *   充电功率按桩位类型取固定值（电/水电一体 3.2kW，水桩按 0.6 吨/小时折算），
 *   电量 = 时长(小时) × 功率，费用 = 电量 × 单价，四舍五入保留 2 位；
 *   结算后把费用累加到关联租车订单的 pile_fee，租客在订单详情可直接看到。
 *
 * 状态机（需求文档 4.4 camp_pile.status）：
 *   0 空闲 --start--> 1 使用中 --stop--> 0 空闲；2 故障由营地手工标记，故障桩不可启动。
 */
@Service
public class PileService {

    /** 电桩 / 水电一体 充电功率 kW */
    private static final BigDecimal POWER_KW = new BigDecimal("3.2");
    /** 水桩出水量 吨/小时 */
    private static final BigDecimal WATER_TPH = new BigDecimal("0.6");

    private final CampMapper campMapper;
    private final CampPileMapper pileMapper;
    private final PileUsageMapper usageMapper;
    private final RvOrderMapper orderMapper;
    private final SysUserMapper userMapper;

    public PileService(CampMapper campMapper, CampPileMapper pileMapper, PileUsageMapper usageMapper,
                       RvOrderMapper orderMapper, SysUserMapper userMapper) {
        this.campMapper = campMapper;
        this.pileMapper = pileMapper;
        this.usageMapper = usageMapper;
        this.orderMapper = orderMapper;
        this.userMapper = userMapper;
    }

    /** 营业中的营地（租客选营地、门店选常驻营地共用） */
    public List<Map<String, Object>> camps() {
        List<Map<String, Object>> rows = new ArrayList<>();
        for (Camp c : campMapper.selectList(new LambdaQueryWrapper<Camp>()
                .eq(Camp::getStatus, 1).orderByAsc(Camp::getId))) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", c.getId());
            m.put("name", c.getName());
            m.put("address", c.getAddress());
            m.put("contact", c.getContact());
            m.put("phone", c.getPhone());
            m.put("cover", c.getCover());
            m.put("intro", c.getIntro());
            m.put("openTime", c.getOpenTime());
            m.put("status", c.getStatus());
            Long idle = pileMapper.selectCount(new LambdaQueryWrapper<CampPile>()
                    .eq(CampPile::getCampId, c.getId()).eq(CampPile::getStatus, 0));
            Long total = pileMapper.selectCount(new LambdaQueryWrapper<CampPile>()
                    .eq(CampPile::getCampId, c.getId()));
            m.put("pileTotal", total);
            m.put("pileIdle", idle);
            rows.add(m);
        }
        return rows;
    }

    /**
     * 桩位实时状态（需求文档 3.3「桩位地图：实时空闲状态」）
     * 返回桩号、类型、单价、状态、当前使用人/开始时间，前端按状态着色成桩位地图。
     */
    public Map<String, Object> status(Long campId, Map<String, Object> q) {
        Integer status = Params.intVal(q.get("status"), null);
        Integer type = Params.intVal(q.get("type"), null);
        LambdaQueryWrapper<CampPile> w = new LambdaQueryWrapper<CampPile>()
                .eq(campId != null, CampPile::getCampId, campId)
                .eq(status != null, CampPile::getStatus, status)
                .eq(type != null, CampPile::getType, type)
                .orderByAsc(CampPile::getCampId).orderByAsc(CampPile::getPileNo);
        List<CampPile> piles = pileMapper.selectList(w);

        List<Map<String, Object>> rows = new ArrayList<>();
        for (CampPile p : piles) {
            rows.add(view(p));
        }
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("records", rows);
        out.put("total", rows.size());
        long idle = rows.stream().filter(r -> Integer.valueOf(0).equals(r.get("status"))).count();
        long busy = rows.stream().filter(r -> Integer.valueOf(1).equals(r.get("status"))).count();
        long fault = rows.stream().filter(r -> Integer.valueOf(2).equals(r.get("status"))).count();
        out.put("idle", idle);
        out.put("busy", busy);
        out.put("fault", fault);
        return out;
    }

    /** 桩位出参：带营地名与当前进行中的使用记录 */
    public Map<String, Object> view(CampPile p) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", p.getId());
        m.put("campId", p.getCampId());
        m.put("pileNo", p.getPileNo());
        m.put("type", p.getType());
        m.put("pricePerKwh", p.getPricePerKwh());
        m.put("pricePerTon", p.getPricePerTon());
        m.put("connector", p.getConnector());
        m.put("totalKwh", p.getTotalKwh());
        m.put("status", p.getStatus());
        m.put("remark", p.getRemark());
        m.put("updateTime", p.getUpdateTime());
        Camp c = campMapper.selectById(p.getCampId());
        m.put("campName", c == null ? null : c.getName());
        PileUsage using = usageMapper.selectOne(new LambdaQueryWrapper<PileUsage>()
                .eq(PileUsage::getPileId, p.getId()).eq(PileUsage::getStatus, 1)
                .orderByDesc(PileUsage::getId).last("limit 1"));
        if (using != null) {
            m.put("usageId", using.getId());
            m.put("startTime", using.getStartTime());
            m.put("usingOrderId", using.getOrderId());
            SysUser u = userMapper.selectById(using.getUserId());
            m.put("usingUser", u == null ? null : u.getRealName());
            m.put("runningHours", hoursBetween(using.getStartTime(), LocalDateTime.now()));
        }
        return m;
    }

    private static BigDecimal hoursBetween(LocalDateTime from, LocalDateTime to) {
        long minutes = Math.max(Duration.between(from, to).toMinutes(), 0);
        return BigDecimal.valueOf(minutes).divide(BigDecimal.valueOf(60), 2, RoundingMode.HALF_UP);
    }

    /**
     * 扫码启动（需求文档 3.3「扫码启动：插枪扫码开始计费」）
     * 规则 4：桩位使用中不可被其他订单占用 → 非空闲直接拒绝。
     */
    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> start(Map<String, Object> b) {
        Guard.require("RENTER", "CAMP");
        String pileNo = Params.str(b.get("pileNo"));
        String orderNo = Params.str(b.get("orderNo"));
        if (pileNo == null) {
            throw new BizException(400, "请扫描桩位二维码或输入桩号");
        }
        CampPile pile = pileMapper.selectOne(new LambdaQueryWrapper<CampPile>()
                .eq(CampPile::getPileNo, pileNo).last("limit 1"));
        if (pile == null) {
            throw new BizException(404, "桩位 " + pileNo + " 不存在");
        }
        if (pile.getStatus() != null && pile.getStatus() == 1) {
            throw new BizException(400, "该桩位正在使用中，请换一个空闲桩位");
        }
        if (pile.getStatus() != null && pile.getStatus() == 2) {
            throw new BizException(400, "该桩位故障维修中，暂不可用");
        }
        Long orderId = null;
        if (orderNo != null) {
            RvOrder o = orderMapper.selectOne(new LambdaQueryWrapper<RvOrder>()
                    .eq(RvOrder::getOrderNo, orderNo).last("limit 1"));
            if (o == null) {
                throw new BizException(404, "关联订单不存在");
            }
            if (o.getStatus() != 2) {
                throw new BizException(400, "只有租用中的订单才能使用营地桩位");
            }
            if ("RENTER".equals(LoginUser.role())) {
                Guard.self(o.getCustomerId());
            }
            orderId = o.getId();
        }

        PileUsage u = new PileUsage();
        u.setUsageNo(NoGen.usage());
        u.setPileId(pile.getId());
        u.setOrderId(orderId);
        u.setUserId(LoginUser.id());
        u.setStartTime(LocalDateTime.now());
        u.setStatus(1);
        u.setCreateTime(LocalDateTime.now());
        usageMapper.insert(u);

        CampPile patch = new CampPile();
        patch.setId(pile.getId());
        patch.setStatus(1);
        patch.setUpdateTime(LocalDateTime.now());
        pileMapper.updateById(patch);

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("usageId", u.getId());
        out.put("usageNo", u.getUsageNo());
        out.put("pileNo", pile.getPileNo());
        out.put("startTime", u.getStartTime());
        out.put("pricePerKwh", pile.getPricePerKwh());
        return out;
    }

    /**
     * 结束充电并结算：按 电量 × 单价 计费，费用计入关联订单 pile_fee。
     * 电量允许前端传入（真实电表读数），缺省按功率与时长折算。
     */
    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> stop(Map<String, Object> b) {
        Guard.require("RENTER", "CAMP");
        Long usageId = Params.num(b.get("usageId"));
        if (usageId == null) {
            throw new BizException(400, "缺少使用记录");
        }
        PileUsage u = usageMapper.selectById(usageId);
        if (u == null) {
            throw new BizException(404, "使用记录不存在");
        }
        if (u.getStatus() != null && u.getStatus() == 2) {
            throw new BizException(400, "该笔充电已结算，请勿重复提交");
        }
        if ("RENTER".equals(LoginUser.role())) {
            Guard.self(u.getUserId());
        }
        CampPile pile = pileMapper.selectById(u.getPileId());
        LocalDateTime end = LocalDateTime.now();
        BigDecimal hours = hoursBetween(u.getStartTime(), end);
        if (hours.compareTo(new BigDecimal("0.05")) < 0) {
            // 演示时秒级启停也要有可读电量，按 0.05 小时（3 分钟）保底
            hours = new BigDecimal("0.05");
        }
        BigDecimal kwh = Params.decimal(b.get("kwh"));
        if (kwh == null) {
            BigDecimal rate = pile.getType() != null && pile.getType() == 2 ? WATER_TPH : POWER_KW;
            kwh = hours.multiply(rate).setScale(2, RoundingMode.HALF_UP);
        }
        BigDecimal price = pile.getType() != null && pile.getType() == 2
                ? (pile.getPricePerTon() == null ? new BigDecimal("5.00") : pile.getPricePerTon())
                : (pile.getPricePerKwh() == null ? new BigDecimal("1.80") : pile.getPricePerKwh());
        BigDecimal amount = kwh.multiply(price).setScale(2, RoundingMode.HALF_UP);

        PileUsage patch = new PileUsage();
        patch.setId(u.getId());
        patch.setEndTime(end);
        patch.setKwh(kwh);
        patch.setAmount(amount);
        patch.setStatus(2);
        usageMapper.updateById(patch);

        CampPile pp = new CampPile();
        pp.setId(pile.getId());
        pp.setStatus(0);
        pp.setTotalKwh((pile.getTotalKwh() == null ? BigDecimal.ZERO : pile.getTotalKwh()).add(kwh));
        pp.setUpdateTime(end);
        pileMapper.updateById(pp);

        if (u.getOrderId() != null) {
            RvOrder o = orderMapper.selectById(u.getOrderId());
            if (o != null) {
                RvOrder op = new RvOrder();
                op.setId(o.getId());
                op.setPileFee((o.getPileFee() == null ? BigDecimal.ZERO : o.getPileFee()).add(amount));
                op.setUpdateTime(end);
                orderMapper.updateById(op);
            }
        }

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("usageId", u.getId());
        out.put("pileNo", pile.getPileNo());
        out.put("hours", hours);
        out.put("kwh", kwh);
        out.put("price", price);
        out.put("amount", amount);
        out.put("endTime", end);
        return out;
    }

    /** 租客本人的充电记录 */
    public PageResult<Map<String, Object>> myUsages(Map<String, Object> q) {
        long page = Params.intVal(q.get("page"), 1);
        long size = Params.intVal(q.get("size"), 10);
        Page<PileUsage> p = usageMapper.selectPage(new Page<>(page, size),
                new LambdaQueryWrapper<PileUsage>()
                        .eq(PileUsage::getUserId, LoginUser.id())
                        .orderByDesc(PileUsage::getId));
        return PageResult.of(rows(p.getRecords()), p.getTotal(), p.getCurrent(), p.getSize());
    }

    /** 营地计费记录（营地只看自己营地） */
    public PageResult<Map<String, Object>> campUsages(Map<String, Object> q) {
        Guard.require("CAMP");
        Long campId = Guard.campScope(null);
        Integer status = Params.intVal(q.get("status"), null);
        long page = Params.intVal(q.get("page"), 1);
        long size = Params.intVal(q.get("size"), 10);
        List<Long> pileIds = new ArrayList<>();
        for (CampPile p : pileMapper.selectList(new LambdaQueryWrapper<CampPile>()
                .eq(CampPile::getCampId, campId))) {
            pileIds.add(p.getId());
        }
        if (pileIds.isEmpty()) {
            return PageResult.of(new ArrayList<>(), 0, page, size);
        }
        Page<PileUsage> p = usageMapper.selectPage(new Page<>(page, size),
                new LambdaQueryWrapper<PileUsage>()
                        .in(PileUsage::getPileId, pileIds)
                        .eq(status != null, PileUsage::getStatus, status)
                        .orderByDesc(PileUsage::getId));
        return PageResult.of(rows(p.getRecords()), p.getTotal(), p.getCurrent(), p.getSize());
    }

    private List<Map<String, Object>> rows(List<PileUsage> list) {
        List<Map<String, Object>> rows = new ArrayList<>();
        for (PileUsage u : list) {
            CampPile pile = pileMapper.selectById(u.getPileId());
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", u.getId());
            m.put("usageNo", u.getUsageNo());
            m.put("pileId", u.getPileId());
            m.put("pileNo", pile == null ? null : pile.getPileNo());
            m.put("campId", pile == null ? null : pile.getCampId());
            Camp c = pile == null ? null : campMapper.selectById(pile.getCampId());
            m.put("campName", c == null ? null : c.getName());
            m.put("orderId", u.getOrderId());
            m.put("startTime", u.getStartTime());
            m.put("endTime", u.getEndTime());
            m.put("kwh", u.getKwh());
            m.put("amount", u.getAmount());
            m.put("status", u.getStatus());
            SysUser user = userMapper.selectById(u.getUserId());
            m.put("userName", user == null ? null : user.getRealName());
            m.put("runningHours", u.getStatus() != null && u.getStatus() == 1
                    ? hoursBetween(u.getStartTime(), LocalDateTime.now()) : null);
            rows.add(m);
        }
        return rows;
    }

    /** 营地桩位列表（营地端，含分页） */
    public PageResult<Map<String, Object>> campPiles(Map<String, Object> q) {
        Guard.require("CAMP");
        Long campId = Guard.campScope(null);
        Integer status = Params.intVal(q.get("status"), null);
        String keyword = Params.str(q.get("keyword"));
        long page = Params.intVal(q.get("page"), 1);
        long size = Params.intVal(q.get("size"), 10);
        Page<CampPile> p = pileMapper.selectPage(new Page<>(page, size),
                new LambdaQueryWrapper<CampPile>()
                        .eq(CampPile::getCampId, campId)
                        .eq(status != null, CampPile::getStatus, status)
                        .like(keyword != null, CampPile::getPileNo, keyword)
                        .orderByAsc(CampPile::getPileNo));
        List<Map<String, Object>> rows = new ArrayList<>();
        for (CampPile pile : p.getRecords()) {
            rows.add(view(pile));
        }
        return PageResult.of(rows, p.getTotal(), p.getCurrent(), p.getSize());
    }

    /** 新增 / 修改桩位（营地） */
    @Transactional(rollbackFor = Exception.class)
    public Long save(Map<String, Object> b) {
        Guard.require("CAMP");
        Long campId = Guard.campScope(null);
        String pileNo = Params.str(b.get("pileNo"));
        if (pileNo == null) {
            throw new BizException(400, "桩号必填");
        }
        Long id = Params.num(b.get("id"));
        CampPile exists = pileMapper.selectOne(new LambdaQueryWrapper<CampPile>()
                .eq(CampPile::getPileNo, pileNo).last("limit 1"));
        if (exists != null && (id == null || !exists.getId().equals(id))) {
            throw new BizException(400, "桩号 " + pileNo + " 已存在");
        }
        CampPile p = new CampPile();
        p.setId(id);
        p.setCampId(campId);
        p.setPileNo(pileNo);
        p.setType(Params.intVal(b.get("type"), 3));
        p.setPricePerKwh(Params.decimal(b.get("pricePerKwh"), "1.80"));
        p.setPricePerTon(Params.decimal(b.get("pricePerTon"), "5.00"));
        p.setConnector(Params.str(b.get("connector")));
        p.setRemark(Params.str(b.get("remark")));
        p.setUpdateTime(LocalDateTime.now());
        if (id == null) {
            p.setTotalKwh(BigDecimal.ZERO);
            p.setStatus(0);
            p.setCreateTime(LocalDateTime.now());
            pileMapper.insert(p);
        } else {
            pileMapper.updateById(p);
        }
        return p.getId();
    }

    /** 标记故障 / 恢复空闲（营地现场操作） */
    public void setPileStatus(Long id, Integer status) {
        Guard.require("CAMP");
        CampPile p = pileMapper.selectById(id);
        if (p == null) {
            throw new BizException(404, "桩位不存在");
        }
        Guard.campScope(p.getCampId());
        if (status == null || (status != 0 && status != 2)) {
            throw new BizException(400, "只能标记为空闲或故障；使用中状态由启停充电自动流转");
        }
        if (p.getStatus() != null && p.getStatus() == 1) {
            throw new BizException(400, "桩位使用中，请先结束充电再调整状态");
        }
        CampPile patch = new CampPile();
        patch.setId(id);
        patch.setStatus(status);
        patch.setUpdateTime(LocalDateTime.now());
        pileMapper.updateById(patch);
    }

    /** 营地资料（营地端） */
    public Map<String, Object> campInfo() {
        Guard.require("CAMP");
        Camp c = campMapper.selectById(Guard.campScope(null));
        if (c == null) {
            throw new BizException(404, "营地不存在");
        }
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", c.getId());
        m.put("name", c.getName());
        m.put("address", c.getAddress());
        m.put("contact", c.getContact());
        m.put("phone", c.getPhone());
        m.put("cover", c.getCover());
        m.put("intro", c.getIntro());
        m.put("openTime", c.getOpenTime());
        m.put("status", c.getStatus());
        m.put("createTime", c.getCreateTime());
        Long total = pileMapper.selectCount(new LambdaQueryWrapper<CampPile>()
                .eq(CampPile::getCampId, c.getId()));
        m.put("pileTotal", total);
        return m;
    }

    /** 修改营地资料（名称与地址必填，联系方式、开放时间、介绍可改） */
    public void updateCampInfo(Map<String, Object> b) {
        Guard.require("CAMP");
        Long campId = Guard.campScope(null);
        Camp c = new Camp();
        c.setId(campId);
        c.setName(Params.str(b.get("name")));
        c.setAddress(Params.str(b.get("address")));
        c.setContact(Params.str(b.get("contact")));
        c.setPhone(Params.str(b.get("phone")));
        c.setCover(Params.str(b.get("cover")));
        c.setIntro(Params.str(b.get("intro")));
        c.setOpenTime(Params.str(b.get("openTime")));
        if (c.getName() == null || c.getAddress() == null) {
            throw new BizException(400, "营地名称与地址必填");
        }
        campMapper.updateById(c);
    }

    /** 营地看板数据 */
    public Map<String, Object> campDashboard() {
        Guard.require("CAMP");
        Long campId = Guard.campScope(null);
        List<CampPile> piles = pileMapper.selectList(new LambdaQueryWrapper<CampPile>()
                .eq(CampPile::getCampId, campId));
        long idle = piles.stream().filter(p -> p.getStatus() != null && p.getStatus() == 0).count();
        long busy = piles.stream().filter(p -> p.getStatus() != null && p.getStatus() == 1).count();
        long fault = piles.stream().filter(p -> p.getStatus() != null && p.getStatus() == 2).count();
        BigDecimal totalKwh = BigDecimal.ZERO;
        for (CampPile p : piles) {
            totalKwh = totalKwh.add(p.getTotalKwh() == null ? BigDecimal.ZERO : p.getTotalKwh());
        }
        LocalDateTime monthStart = LocalDateTime.now().withDayOfMonth(1).withHour(0).withMinute(0).withSecond(0);
        BigDecimal monthKwh = BigDecimal.ZERO;
        BigDecimal monthAmount = BigDecimal.ZERO;
        List<Map<String, Object>> daily = new ArrayList<>();
        List<Map<String, Object>> typeDist = new ArrayList<>();

        List<Long> pileIds = new ArrayList<>();
        for (CampPile p : piles) {
            pileIds.add(p.getId());
        }
        List<PileUsage> usages = pileIds.isEmpty() ? new ArrayList<>()
                : usageMapper.selectList(new LambdaQueryWrapper<PileUsage>()
                .in(PileUsage::getPileId, pileIds).eq(PileUsage::getStatus, 2));
        for (PileUsage u : usages) {
            if (u.getStartTime() != null && !u.getStartTime().isBefore(monthStart)) {
                monthKwh = monthKwh.add(u.getKwh() == null ? BigDecimal.ZERO : u.getKwh());
                monthAmount = monthAmount.add(u.getAmount() == null ? BigDecimal.ZERO : u.getAmount());
            }
        }
        // 近 7 天用电趋势
        for (int i = 6; i >= 0; i--) {
            LocalDateTime day = LocalDateTime.now().minusDays(i).withHour(0).withMinute(0).withSecond(0);
            LocalDateTime next = day.plusDays(1);
            BigDecimal kwh = BigDecimal.ZERO;
            BigDecimal amt = BigDecimal.ZERO;
            for (PileUsage u : usages) {
                if (u.getStartTime() != null && !u.getStartTime().isBefore(day) && u.getStartTime().isBefore(next)) {
                    kwh = kwh.add(u.getKwh() == null ? BigDecimal.ZERO : u.getKwh());
                    amt = amt.add(u.getAmount() == null ? BigDecimal.ZERO : u.getAmount());
                }
            }
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("date", day.toLocalDate().toString().substring(5));
            row.put("kwh", kwh);
            row.put("amount", amt);
            daily.add(row);
        }
        // 桩位类型构成
        int[] typeCount = new int[4];
        for (CampPile p : piles) {
            int t = p.getType() == null ? 3 : p.getType();
            typeCount[Math.min(t, 3)]++;
        }
        String[] typeNames = {"", "电桩", "水桩", "水电一体"};
        for (int t = 1; t <= 3; t++) {
            if (typeCount[t] > 0) {
                Map<String, Object> row = new LinkedHashMap<>();
                row.put("name", typeNames[t]);
                row.put("value", typeCount[t]);
                typeDist.add(row);
            }
        }

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("pileTotal", piles.size());
        out.put("pileIdle", idle);
        out.put("pileBusy", busy);
        out.put("pileFault", fault);
        out.put("totalKwh", totalKwh);
        out.put("monthKwh", monthKwh);
        out.put("monthAmount", monthAmount);
        out.put("usageCount", usages.size());
        out.put("daily", daily);
        out.put("typeDist", typeDist);
        // 单桩累计电量 Top 6（累计读数，不受本月起始影响，看板任何一天都有内容）
        List<Map<String, Object>> pileTop = new ArrayList<>();
        List<CampPile> sorted = new ArrayList<>(piles);
        sorted.sort((a, b) -> (b.getTotalKwh() == null ? BigDecimal.ZERO : b.getTotalKwh())
                .compareTo(a.getTotalKwh() == null ? BigDecimal.ZERO : a.getTotalKwh()));
        for (CampPile p : sorted.subList(0, Math.min(6, sorted.size()))) {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("name", p.getPileNo());
            row.put("value", p.getTotalKwh() == null ? BigDecimal.ZERO : p.getTotalKwh());
            pileTop.add(row);
        }
        out.put("pileTop", pileTop);
        out.put("running", rows(usageMapper.selectList(new LambdaQueryWrapper<PileUsage>()
                .in(!pileIds.isEmpty(), PileUsage::getPileId, pileIds)
                .eq(PileUsage::getStatus, 1)
                .orderByDesc(PileUsage::getId))));
        out.put("recent", rows(usageMapper.selectList(new LambdaQueryWrapper<PileUsage>()
                .in(!pileIds.isEmpty(), PileUsage::getPileId, pileIds)
                .eq(PileUsage::getStatus, 2)
                .orderByDesc(PileUsage::getId).last("limit 6"))));
        return out;
    }
}
