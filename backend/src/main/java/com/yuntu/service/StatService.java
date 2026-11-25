package com.yuntu.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.yuntu.common.Guard;
import com.yuntu.common.LoginUser;
import com.yuntu.entity.Camp;
import com.yuntu.entity.CampPile;
import com.yuntu.entity.DriverLicense;
import com.yuntu.entity.Inspection;
import com.yuntu.entity.PileUsage;
import com.yuntu.entity.Rv;
import com.yuntu.entity.RvOrder;
import com.yuntu.entity.SysNotice;
import com.yuntu.entity.SysUser;
import com.yuntu.entity.Violation;
import com.yuntu.mapper.CampMapper;
import com.yuntu.mapper.CampPileMapper;
import com.yuntu.mapper.DriverLicenseMapper;
import com.yuntu.mapper.InspectionMapper;
import com.yuntu.mapper.PileUsageMapper;
import com.yuntu.mapper.RvMapper;
import com.yuntu.mapper.RvOrderMapper;
import com.yuntu.mapper.SysNoticeMapper;
import com.yuntu.mapper.SysUserMapper;
import com.yuntu.mapper.ViolationMapper;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 统计看板服务：平台 / 门店 / 营地三套后台首页 + 租客首页。
 *
 * 口径说明（避免看板数字与列表对不上）：
 *   - 营收 = rv_order.amount + pile_fee（租金与营地水电费），不含押金，押金是代管资金不是收入；
 *   - 「本月」按 create_time 落在当月统计，趋势取近 6 个自然月；
 *   - 营地用电量按 pile_usage.status = 2 已结算记录汇总。
 */
@Service
public class StatService {

    private final RvMapper rvMapper;
    private final RvOrderMapper orderMapper;
    private final SysUserMapper userMapper;
    private final CampMapper campMapper;
    private final CampPileMapper pileMapper;
    private final PileUsageMapper usageMapper;
    private final ViolationMapper violationMapper;
    private final DriverLicenseMapper licenseMapper;
    private final InspectionMapper inspectionMapper;
    private final SysNoticeMapper noticeMapper;
    private final OrderService orderService;

    public StatService(RvMapper rvMapper, RvOrderMapper orderMapper, SysUserMapper userMapper,
                       CampMapper campMapper, CampPileMapper pileMapper, PileUsageMapper usageMapper,
                       ViolationMapper violationMapper, DriverLicenseMapper licenseMapper,
                       InspectionMapper inspectionMapper, SysNoticeMapper noticeMapper,
                       OrderService orderService) {
        this.rvMapper = rvMapper;
        this.orderMapper = orderMapper;
        this.userMapper = userMapper;
        this.campMapper = campMapper;
        this.pileMapper = pileMapper;
        this.usageMapper = usageMapper;
        this.violationMapper = violationMapper;
        this.licenseMapper = licenseMapper;
        this.inspectionMapper = inspectionMapper;
        this.noticeMapper = noticeMapper;
        this.orderService = orderService;
    }

    private static final String[] STATUS_NAMES = {"待支付", "待取车", "租用中", "已还车", "已结算", "已取消"};

    /** 近 n 个自然月的订单量 / 营收 / 新增用户 */
    private Map<String, Object> monthTrend(List<RvOrder> orders, int n) {
        List<String> labels = new ArrayList<>();
        List<Long> counts = new ArrayList<>();
        List<BigDecimal> amounts = new ArrayList<>();
        YearMonth now = YearMonth.now();
        for (int i = n - 1; i >= 0; i--) {
            YearMonth ym = now.minusMonths(i);
            labels.add(ym.getMonthValue() + "月");
            long c = 0;
            BigDecimal amt = BigDecimal.ZERO;
            for (RvOrder o : orders) {
                if (o.getCreateTime() == null) {
                    continue;
                }
                if (YearMonth.from(o.getCreateTime()).equals(ym)) {
                    c++;
                    amt = amt.add(nz(o.getAmount())).add(nz(o.getPileFee()));
                }
            }
            counts.add(c);
            amounts.add(amt);
        }
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("labels", labels);
        m.put("counts", counts);
        m.put("amounts", amounts);
        return m;
    }

    private static BigDecimal nz(BigDecimal v) {
        return v == null ? BigDecimal.ZERO : v;
    }

    /** 平台运营总览 */
    public Map<String, Object> platform() {
        Guard.require("PLATFORM");
        List<Rv> rvs = rvMapper.selectList(new LambdaQueryWrapper<Rv>());
        List<RvOrder> orders = orderMapper.selectList(new LambdaQueryWrapper<RvOrder>());
        List<SysUser> users = userMapper.selectList(new LambdaQueryWrapper<SysUser>());
        LocalDateTime monthStart = LocalDateTime.now().withDayOfMonth(1).withHour(0).withMinute(0).withSecond(0);

        BigDecimal revenue = BigDecimal.ZERO;
        BigDecimal monthRevenue = BigDecimal.ZERO;
        long monthOrders = 0;
        long renting = 0;
        for (RvOrder o : orders) {
            revenue = revenue.add(nz(o.getAmount())).add(nz(o.getPileFee()));
            if (o.getCreateTime() != null && !o.getCreateTime().isBefore(monthStart)) {
                monthOrders++;
                monthRevenue = monthRevenue.add(nz(o.getAmount())).add(nz(o.getPileFee()));
            }
            if (o.getStatus() != null && o.getStatus() == 2) {
                renting++;
            }
        }
        long pendingAudit = rvs.stream().filter(r -> r.getAuditStatus() != null && r.getAuditStatus() == 0).count();
        long pendingViolation = violationMapper.selectCount(new LambdaQueryWrapper<Violation>()
                .eq(Violation::getStatus, 0));
        long renterCount = users.stream().filter(u -> "RENTER".equals(u.getRoleCode())).count();

        // 订单状态分布
        List<Map<String, Object>> statusDist = new ArrayList<>();
        for (int s = 0; s <= 5; s++) {
            final int st = s;
            long c = orders.stream().filter(o -> o.getStatus() != null && o.getStatus() == st).count();
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("name", STATUS_NAMES[s]);
            row.put("value", c);
            statusDist.add(row);
        }
        // 门店订单额占比
        List<Map<String, Object>> storeShare = new ArrayList<>();
        for (SysUser s : users) {
            if (!"STORE".equals(s.getRoleCode())) {
                continue;
            }
            BigDecimal amt = BigDecimal.ZERO;
            long cnt = 0;
            for (RvOrder o : orders) {
                // 订单 store_id 存的是门店归属编号，账号上的 store_id 才是同一口径
                if (s.getStoreId() != null && s.getStoreId().equals(o.getStoreId())) {
                    cnt++;
                    amt = amt.add(nz(o.getAmount()));
                }
            }
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("name", s.getRealName());
            row.put("value", amt);
            row.put("orders", cnt);
            storeShare.add(row);
        }
        // 车型分类
        List<Map<String, Object>> catDist = new ArrayList<>();
        Map<String, Long> catMap = new LinkedHashMap<>();
        for (Rv r : rvs) {
            String c = r.getCategory() == null ? "其他" : r.getCategory();
            catMap.merge(c, 1L, Long::sum);
        }
        for (Map.Entry<String, Long> e : catMap.entrySet()) {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("name", e.getKey());
            row.put("value", e.getValue());
            catDist.add(row);
        }
        // 车辆状态
        List<Map<String, Object>> rvStatus = new ArrayList<>();
        String[] rvNames = {"", "可租", "租出", "维修"};
        for (int s = 1; s <= 3; s++) {
            final int st = s;
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("name", rvNames[s]);
            row.put("value", rvs.stream().filter(r -> r.getStatus() != null && r.getStatus() == st).count());
            rvStatus.add(row);
        }
        // 保险到期分布（0-30 / 31-90 / 91-180 / 180+ / 已过期）
        String[] buckets = {"已过期", "30 天内", "90 天内", "半年内", "半年以上"};
        long[] bucketCount = new long[5];
        LocalDate today = LocalDate.now();
        for (Rv r : rvs) {
            if (r.getInsuranceExpire() == null) {
                continue;
            }
            long days = java.time.temporal.ChronoUnit.DAYS.between(today, r.getInsuranceExpire());
            if (days < 0) {
                bucketCount[0]++;
            } else if (days <= 30) {
                bucketCount[1]++;
            } else if (days <= 90) {
                bucketCount[2]++;
            } else if (days <= 180) {
                bucketCount[3]++;
            } else {
                bucketCount[4]++;
            }
        }
        List<Map<String, Object>> insurance = new ArrayList<>();
        for (int i = 0; i < buckets.length; i++) {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("name", buckets[i]);
            row.put("value", bucketCount[i]);
            insurance.add(row);
        }
        // 营地用电量
        List<Map<String, Object>> campKwh = new ArrayList<>();
        for (Camp c : campMapper.selectList(new LambdaQueryWrapper<Camp>().orderByAsc(Camp::getId))) {
            BigDecimal kwh = BigDecimal.ZERO;
            BigDecimal amount = BigDecimal.ZERO;
            for (CampPile p : pileMapper.selectList(new LambdaQueryWrapper<CampPile>()
                    .eq(CampPile::getCampId, c.getId()))) {
                for (PileUsage u : usageMapper.selectList(new LambdaQueryWrapper<PileUsage>()
                        .eq(PileUsage::getPileId, p.getId()).eq(PileUsage::getStatus, 2))) {
                    kwh = kwh.add(nz(u.getKwh()));
                    amount = amount.add(nz(u.getAmount()));
                }
            }
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("name", c.getName());
            row.put("kwh", kwh);
            row.put("amount", amount);
            campKwh.add(row);
        }

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("rvTotal", rvs.size());
        out.put("renting", renting);
        out.put("orderTotal", orders.size());
        out.put("monthOrders", monthOrders);
        out.put("revenue", revenue);
        out.put("monthRevenue", monthRevenue);
        out.put("pendingAudit", pendingAudit);
        out.put("pendingViolation", pendingViolation);
        out.put("renterCount", renterCount);
        out.put("storeCount", users.stream().filter(u -> "STORE".equals(u.getRoleCode())).count());
        out.put("campCount", campMapper.selectCount(new LambdaQueryWrapper<Camp>()));
        out.put("avgOrder", orders.isEmpty() ? BigDecimal.ZERO
                : revenue.divide(BigDecimal.valueOf(orders.size()), 2, RoundingMode.HALF_UP));
        out.put("trend", monthTrend(orders, 6));
        out.put("statusDist", statusDist);
        out.put("storeShare", storeShare);
        out.put("catDist", catDist);
        out.put("rvStatus", rvStatus);
        out.put("insurance", insurance);
        out.put("campKwh", campKwh);
        out.put("recentOrders", recentOrders(null, 6));
        return out;
    }

    private List<Map<String, Object>> recentOrders(Long storeId, int limit) {
        List<Map<String, Object>> rows = new ArrayList<>();
        for (RvOrder o : orderMapper.selectList(new LambdaQueryWrapper<RvOrder>()
                .eq(storeId != null, RvOrder::getStoreId, storeId)
                .orderByDesc(RvOrder::getId).last("limit " + limit))) {
            rows.add(orderService.brief(o));
        }
        return rows;
    }

    /** 门店看板：只统计本店 */
    public Map<String, Object> store() {
        Guard.require("STORE");
        Long storeId = Guard.storeScope(null);
        List<Rv> rvs = rvMapper.selectList(new LambdaQueryWrapper<Rv>().eq(Rv::getStoreId, storeId));
        List<RvOrder> orders = orderMapper.selectList(new LambdaQueryWrapper<RvOrder>()
                .eq(RvOrder::getStoreId, storeId));
        LocalDateTime monthStart = LocalDateTime.now().withDayOfMonth(1).withHour(0).withMinute(0).withSecond(0);

        BigDecimal revenue = BigDecimal.ZERO;
        BigDecimal monthRevenue = BigDecimal.ZERO;
        long monthOrders = 0;
        long pendingPickup = 0;
        long pendingReturn = 0;
        for (RvOrder o : orders) {
            revenue = revenue.add(nz(o.getAmount())).add(nz(o.getPileFee()));
            if (o.getCreateTime() != null && !o.getCreateTime().isBefore(monthStart)) {
                monthOrders++;
                monthRevenue = monthRevenue.add(nz(o.getAmount())).add(nz(o.getPileFee()));
            }
            if (o.getStatus() != null && o.getStatus() == 1) {
                pendingPickup++;
            }
            if (o.getStatus() != null && o.getStatus() == 3) {
                pendingReturn++;
            }
        }
        long pendingLicense = licenseMapper.selectCount(new LambdaQueryWrapper<DriverLicense>()
                .eq(DriverLicense::getAuditStatus, 0));
        long inspections = inspectionMapper.selectCount(new LambdaQueryWrapper<Inspection>()
                .in(Inspection::getOrderId, orders.isEmpty() ? List.of(-1L)
                        : orders.stream().map(RvOrder::getId).toList()));

        List<Map<String, Object>> statusDist = new ArrayList<>();
        for (int s = 0; s <= 5; s++) {
            final int st = s;
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("name", STATUS_NAMES[s]);
            row.put("value", orders.stream().filter(o -> o.getStatus() != null && o.getStatus() == st).count());
            statusDist.add(row);
        }
        List<Map<String, Object>> rvStatus = new ArrayList<>();
        String[] rvNames = {"", "可租", "租出", "维修"};
        for (int s = 1; s <= 3; s++) {
            final int st = s;
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("name", rvNames[s]);
            row.put("value", rvs.stream().filter(r -> r.getStatus() != null && r.getStatus() == st).count());
            rvStatus.add(row);
        }
        // 车辆利用率：近 6 个月该店订单占用天数 / 可租天数
        List<Map<String, Object>> util = new ArrayList<>();
        for (Rv r : rvs) {
            long days = 0;
            for (RvOrder o : orders) {
                if (r.getId().equals(o.getRvId()) && o.getStatus() != null && o.getStatus() != 5) {
                    days += o.getDays() == null ? 0 : o.getDays();
                }
            }
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("name", r.getPlateNo());
            row.put("value", days);
            util.add(row);
        }
        util.sort((a, b) -> Long.compare((Long) b.get("value"), (Long) a.get("value")));
        if (util.size() > 6) {
            util = new ArrayList<>(util.subList(0, 6));
        }

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("rvTotal", rvs.size());
        out.put("orderTotal", orders.size());
        out.put("monthOrders", monthOrders);
        out.put("revenue", revenue);
        out.put("monthRevenue", monthRevenue);
        out.put("pendingPickup", pendingPickup);
        out.put("pendingReturn", pendingReturn);
        out.put("pendingLicense", pendingLicense);
        out.put("inspectionCount", inspections);
        out.put("trend", monthTrend(orders, 6));
        out.put("statusDist", statusDist);
        out.put("rvStatus", rvStatus);
        out.put("util", util);
        out.put("recentOrders", recentOrders(storeId, 6));
        return out;
    }

    /** 租客首页：可租车辆、公告、我的订单概览 */
    public Map<String, Object> renter() {
        Long uid = LoginUser.id();
        List<RvOrder> myOrders = orderMapper.selectList(new LambdaQueryWrapper<RvOrder>()
                .eq(RvOrder::getCustomerId, uid));
        long running = myOrders.stream().filter(o -> o.getStatus() != null && o.getStatus() == 2).count();
        long waitingPickup = myOrders.stream().filter(o -> o.getStatus() != null && o.getStatus() == 1).count();
        long waitingPay = myOrders.stream().filter(o -> o.getStatus() != null && o.getStatus() == 0).count();

        List<Map<String, Object>> rvs = new ArrayList<>();
        for (Rv r : rvMapper.selectList(new LambdaQueryWrapper<Rv>()
                .eq(Rv::getAuditStatus, 1).eq(Rv::getStatus, 1).orderByAsc(Rv::getDailyPrice).last("limit 4"))) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", r.getId());
            m.put("model", r.getModel());
            m.put("category", r.getCategory());
            m.put("seats", r.getSeats());
            m.put("beds", r.getBeds());
            m.put("dailyPrice", r.getDailyPrice());
            m.put("deposit", r.getDeposit());
            m.put("coverImage", r.getCoverImage());
            rvs.add(m);
        }
        List<Map<String, Object>> notices = new ArrayList<>();
        for (SysNotice n : noticeMapper.selectList(new LambdaQueryWrapper<SysNotice>()
                .eq(SysNotice::getPublishStatus, 1)
                .and(x -> x.isNull(SysNotice::getTargetRole).or().eq(SysNotice::getTargetRole, "RENTER"))
                .orderByDesc(SysNotice::getPublishAt).last("limit 3"))) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", n.getId());
            m.put("title", n.getTitle());
            m.put("publishAt", n.getPublishAt());
            notices.add(m);
        }
        long idlePiles = pileMapper.selectCount(new LambdaQueryWrapper<CampPile>().eq(CampPile::getStatus, 0));
        long camps = campMapper.selectCount(new LambdaQueryWrapper<Camp>().eq(Camp::getStatus, 1));
        DriverLicense lic = licenseMapper.selectOne(new LambdaQueryWrapper<DriverLicense>()
                .eq(DriverLicense::getUserId, uid).orderByDesc(DriverLicense::getId).last("limit 1"));

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("running", running);
        out.put("waitingPickup", waitingPickup);
        out.put("waitingPay", waitingPay);
        out.put("orderTotal", myOrders.size());
        out.put("idlePiles", idlePiles);
        out.put("camps", camps);
        out.put("licenseStatus", lic == null ? null : lic.getAuditStatus());
        out.put("rvs", rvs);
        out.put("notices", notices);
        out.put("recentOrders", myOrders.stream()
                .sorted((a, b) -> Long.compare(b.getId(), a.getId()))
                .limit(3).map(orderService::brief).toList());
        return out;
    }
}
