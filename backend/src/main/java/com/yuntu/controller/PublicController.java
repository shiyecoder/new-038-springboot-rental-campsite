package com.yuntu.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.yuntu.common.BizException;
import com.yuntu.common.PageResult;
import com.yuntu.common.Params;
import com.yuntu.common.Result;
import com.yuntu.entity.SysNotice;
import com.yuntu.mapper.SysNoticeMapper;
import com.yuntu.service.StatService;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 公共接口（需求文档 5.2）：公告列表、字典、租客首页。
 * 公告列表与字典不要求登录，其余需要令牌。
 */
@RestController
public class PublicController {

    @Resource
    private SysNoticeMapper noticeMapper;
    @Resource
    private StatService statService;

    /** 公告分页（只返回已发布；target_role 为空表示全体） */
    @GetMapping("/api/notice/list")
    public Result<PageResult<Map<String, Object>>> notices(@RequestParam Map<String, Object> q) {
        long page = Params.intVal(q.get("page"), 1);
        long size = Params.intVal(q.get("size"), 10);
        String role = Params.str(q.get("targetRole"));
        LambdaQueryWrapper<SysNotice> w = new LambdaQueryWrapper<SysNotice>()
                .eq(SysNotice::getPublishStatus, 1);
        if (role != null) {
            w.and(x -> x.isNull(SysNotice::getTargetRole).or().eq(SysNotice::getTargetRole, role));
        }
        w.orderByDesc(SysNotice::getPublishAt);
        Page<SysNotice> p = noticeMapper.selectPage(new Page<>(page, size), w);
        List<Map<String, Object>> rows = new ArrayList<>();
        for (SysNotice n : p.getRecords()) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", n.getId());
            m.put("title", n.getTitle());
            m.put("content", n.getContent());
            m.put("targetRole", n.getTargetRole());
            m.put("publishAt", n.getPublishAt());
            rows.add(m);
        }
        return Result.ok(PageResult.of(rows, p.getTotal(), p.getCurrent(), p.getSize()));
    }

    @GetMapping("/api/notice/{id}")
    public Result<Map<String, Object>> notice(@PathVariable Long id) {
        SysNotice n = noticeMapper.selectById(id);
        if (n == null) {
            throw new BizException(404, "公告不存在");
        }
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", n.getId());
        m.put("title", n.getTitle());
        m.put("content", n.getContent());
        m.put("publishAt", n.getPublishAt());
        return Result.ok(m);
    }

    /**
     * 字典（需求文档 5.2 /api/dict/{type}）
     * 状态文案集中在前端展示，这里给出 code → label 的权威映射，避免各页面口径不一致。
     */
    @GetMapping("/api/dict/{type}")
    public Result<List<Map<String, Object>>> dict(@PathVariable String type) {
        List<Map<String, Object>> rows = new ArrayList<>();
        switch (type) {
            case "orderStatus":
                rows = dictOf(new String[]{"待支付", "待取车", "租用中", "已还车", "已结算", "已取消"});
                break;
            case "rvStatus":
                rows = dictOf(new String[]{"可租", "租出", "维修"}, 1);
                break;
            case "auditStatus":
                rows = dictOf(new String[]{"待审核", "已通过", "已驳回"});
                break;
            case "pileStatus":
                rows = dictOf(new String[]{"空闲", "使用中", "故障"});
                break;
            case "pileType":
                rows = dictOf(new String[]{"电桩", "水桩", "水电一体"}, 1);
                break;
            case "violationStatus":
                rows = dictOf(new String[]{"待处理", "已扣款", "申诉中"});
                break;
            case "noticeStatus":
                rows = dictOf(new String[]{"草稿", "已发布", "已下线"});
                break;
            case "rvCategory":
                for (String s : new String[]{"自行式", "拖挂式", "越野房车", "轻卡"}) {
                    Map<String, Object> m = new LinkedHashMap<>();
                    m.put("value", s);
                    m.put("label", s);
                    rows.add(m);
                }
                break;
            case "licenseClass":
                for (String s : new String[]{"C1", "C2", "B1", "B2", "A2"}) {
                    Map<String, Object> m = new LinkedHashMap<>();
                    m.put("value", s);
                    m.put("label", s);
                    rows.add(m);
                }
                break;
            case "role":
                rows = dictOf(new String[]{"平台运营", "门店", "营地", "租客"});
                break;
            default:
                return Result.ok(new ArrayList<>());
        }
        return Result.ok(rows);
    }

    /** code 从 start 起递增；label 依次取 names */
    private List<Map<String, Object>> dictOf(String[] names) {
        return dictOf(names, 0);
    }

    private List<Map<String, Object>> dictOf(String[] names, int start) {
        List<Map<String, Object>> rows = new ArrayList<>();
        for (int i = 0; i < names.length; i++) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("value", start + i);
            m.put("label", names[i]);
            rows.add(m);
        }
        return rows;
    }

    /** 租客首页聚合数据 */
    @GetMapping("/api/renter/home")
    public Result<Map<String, Object>> home() {
        return Result.ok(statService.renter());
    }
}
