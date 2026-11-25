# -*- coding: utf-8 -*-
"""生成 design/pages/*.html 设计稿（29 个页面 + index 索引页）。

用法：python design/gen_mocks.py
设计稿与前端共用 design/assets/app.css，保证 1:1 复刻。
图片引用 ../assets/*.jpg（由 uploads/seed 生成的种子图复制而来）。
"""
import os
import pathlib

ROOT = pathlib.Path(__file__).resolve().parent
PAGES = ROOT / "pages"
PAGES.mkdir(exist_ok=True)

# ---------------------------------------------------------------- 角色主题
ROLES = {
    "PLATFORM": {"bg": "#1c3355", "mark": "平", "title": "云途 · 平台运营", "tag": "pri"},
    "STORE": {"bg": "#20463f", "mark": "店", "title": "云途 · 门店经营", "tag": "ok"},
    "CAMP": {"bg": "#3a3222", "mark": "营", "title": "云途 · 营地运营", "tag": "gold"},
}

# 每个角色的侧栏菜单（与后端 sys_menu 一致；菜单管理按需求隐藏）
MENUS = {
    "PLATFORM": [
        ("运营总览", [("平台总览", "/platform/dashboard", "dashboard")]),
        ("车辆与保险", [
            ("车辆审核", "/platform/rv-audit", "audit"),
            ("保险管理", "/platform/insurance", "insurance"),
        ]),
        ("订单与风控", [
            ("订单监管", "/platform/orders", "order"),
            ("押金释放", "/platform/deposits", "deposit"),
            ("违章处理", "/platform/violations", "violation"),
        ]),
        ("运营", [("公告管理", "/platform/notices", "notice")]),
        ("系统设置", [
            ("用户管理", "/platform/users", "user"),
            ("角色权限", "/platform/roles", "role"),
            ("操作日志", "/platform/logs", "log"),
        ]),
    ],
    "STORE": [
        ("本店经营", [
            ("门店看板", "/store/dashboard", "dashboard"),
            ("车辆管理", "/store/rvs", "rv"),
        ]),
        ("租前", [
            ("驾照核验", "/store/licenses", "license"),
            ("订单与取还车", "/store/orders", "order"),
        ]),
        ("租后", [
            ("验车记录", "/store/inspections", "inspect"),
            ("押金处理", "/store/deposits", "deposit"),
        ]),
    ],
    "CAMP": [
        ("营地现场", [
            ("营地看板", "/camp/dashboard", "dashboard"),
            ("桩位管理", "/camp/piles", "pile"),
        ]),
        ("计费", [("计费记录", "/camp/usages", "wallet")]),
        ("设置", [("营地资料", "/camp/info", "settings")]),
    ],
    "RENTER": [],
}

RENTER_LINKS = [
    ("首页", "/renter/home"),
    ("找房车", "/renter/rvs"),
    ("我的订单", "/renter/orders"),
    ("营地桩位", "/renter/piles"),
    ("公告", "/renter/notices"),
]

ICON = lambda n: f'<svg><use href="../icons.svg#i-{n}"/></svg>'


def shell(role, active, crumb, body, title, wide=False, fit=False):
    if role == "RENTER":
        return renter_shell(active, body, title)
    t = ROLES[role]
    menu_html = []
    for group, items in MENUS[role]:
        menu_html.append(f'<div class="grp">{group}</div>')
        for name, path, icon in items:
            on = " on" if path == active else ""
            menu_html.append(f'<a class="item{on}" href="{path.split("/")[-1]}.html">{ICON(icon)}{name}</a>')
    side = f'''<aside class="side" style="background:{t['bg']}">
      <div class="brand"><span class="dot">{t['mark']}</span>{t['title']}</div>
      {''.join(menu_html)}
      <div class="foot"><a class="item" href="account.html">{ICON('user')}个人信息</a></div>
    </aside>'''
    return f'''<!DOCTYPE html>
<html lang="zh-CN"><head><meta charset="utf-8"><title>{title} · 云途房车</title>
<link rel="stylesheet" href="../assets/app.css"></head>
<body><div class="app">{side}
  <div class="main">
    <div class="topbar">
      <div class="crumb">{crumb}</div>
      <div class="row">
        <span class="tag {t['tag']}">{ROLE_CN[role]}</span>
        <span class="tiny muted">{ACCOUNT[role]}</span>
        <img class="avatar-sm" src="../assets/avatar-1.jpg" alt="">
        <span class="small">演示账号</span>
        <span class="btn link">退出</span>
      </div>
    </div>
    <div class="content{' fit' if fit else ''}">{body}</div>
  </div>
</div></body></html>'''


ROLE_CN = {"PLATFORM": "平台", "STORE": "门店", "CAMP": "营地", "RENTER": "租客"}
ACCOUNT = {"PLATFORM": "admin", "STORE": "门店 01", "CAMP": "营地 01", "RENTER": "租客 01"}


def renter_shell(active, body, title):
    links = "".join(
        f'<a class="{"on" if p == active else ""}" href="{p.split("/")[-1]}.html">{n}</a>'
        for n, p in RENTER_LINKS
    )
    return f'''<!DOCTYPE html>
<html lang="zh-CN"><head><meta charset="utf-8"><title>{title} · 云途房车</title>
<link rel="stylesheet" href="../assets/app.css"></head>
<body>
<div class="pnav">
  <div class="row" style="gap:12px">
    <span style="width:30px;height:30px;border-radius:9px;background:rgba(217,162,74,.24);color:#f0c485;display:grid;place-items:center;font-size:14px">途</span>
    <div><b style="font-size:15px;letter-spacing:.08em">云途房车 · 旅行租赁</b>
      <span class="tiny" style="color:rgba(238,242,249,.55);margin-left:10px">选车 · 取还车 · 营地补能</span></div>
  </div>
  <div class="links">{links}</div>
  <div class="row">
    <span class="tiny" style="color:rgba(238,242,249,.66)">租客 01</span>
    <img class="avatar-sm" src="../assets/avatar-2.jpg" alt="" style="border:1px solid rgba(217,162,74,.5)">
    <span class="btn link" style="color:rgba(238,242,249,.8)">退出</span>
  </div>
</div>
{body}
</body></html>'''


# ---------------------------------------------------------------- 组件
def kpis(items):
    cards = []
    for t, v, unit, foot, kind, icon in items:
        cards.append(f'''<div class="kpi {kind}"><div class="t">{t}</div>
      <div class="v">{v}<span>{unit}</span></div><div class="f">{foot}</div>
      <div class="ic">{icon}</div></div>''')
    return f'<div class="grid g4">{"".join(cards)}</div>'


def card(title, body, extra="", flush=False, cls=""):
    ex = f'<div class="row">{extra}</div>' if extra else ""
    body_cls = "card-body flush" if flush else "card-body"
    return f'''<div class="card {cls}"><div class="card-head"><h3>{title}</h3>{ex}</div>
    <div class="{body_cls}">{body}</div></div>'''


def table(cols, rows, align=None):
    align = align or {}
    th = "".join(f'<th>{c}</th>' for c in cols)
    trs = []
    for r in rows:
        tds = "".join(
            f'<td style="text-align:{align.get(i, "left")}">{c}</td>' for i, c in enumerate(r)
        )
        trs.append(f"<tr>{tds}</tr>")
    return f'<table class="tb"><thead><tr>{th}</tr></thead><tbody>{"".join(trs)}</tbody></table>'


def pager(total, pages=6, cur=1):
    nums = "".join(f'<span class="pg{" on" if i == cur else ""}">{i}</span>' for i in range(1, pages + 1))
    return f'<div class="pager"><span>共 {total} 条</span><span class="pg">‹</span>{nums}<span class="pg">›</span></div>'


def toolbar(fields, buttons=""):
    fs = []
    for label, kind, options in fields:
        if kind == "select":
            opts = "".join(f"<option>{o}</option>" for o in options)
            fs.append(f'<label class="tiny muted">{label}</label><select class="input" style="width:220px">{opts}</select>')
        elif kind == "date":
            fs.append(f'<label class="tiny muted">{label}</label><input class="input" style="width:160px" value="{options}">')
        else:
            fs.append(f'<label class="tiny muted">{label}</label><input class="input" style="width:220px" placeholder="{options}">')
    return f'<div class="toolbar">{"".join(fs)}<span class="spacer"></span>{buttons}</div>'


def chart(kind, data, labels=None, height=190, stacked=False):
    """用纯 SVG 画柱/线/饼，保证设计稿里图表是"真的形状"而不是灰块"""
    w, h = 520, height
    pad_l, pad_b, pad_t = 34, 26, 12
    n = len(data)
    maxv = max(data) * 1.18 or 1
    if kind == "bar":
        bw = (w - pad_l - 8) / n * 0.52
        step = (w - pad_l - 8) / n
        bars = []
        for i, v in enumerate(data):
            bh = (h - pad_b - pad_t) * v / maxv
            x = pad_l + step * i + (step - bw) / 2
            y = h - pad_b - bh
            bars.append(f'<rect x="{x:.1f}" y="{y:.1f}" width="{bw:.1f}" height="{bh:.1f}" rx="3" fill="#2B4C7E" opacity="{0.95 - i * 0.04:.2f}"/>')
        gl = "".join(
            f'<line x1="{pad_l}" y1="{h - pad_b - (h - pad_b - pad_t) * k / 4:.0f}" x2="{w - 4}" y2="{h - pad_b - (h - pad_b - pad_t) * k / 4:.0f}" stroke="#EEF1F6"/>'
            for k in range(5)
        )
        return f'<svg class="chart" viewBox="0 0 {w} {h}" preserveAspectRatio="none">{gl}{"".join(bars)}</svg>'
    if kind == "line":
        pts = []
        step = (w - pad_l - 10) / max(n - 1, 1)
        for i, v in enumerate(data):
            x = pad_l + step * i
            y = h - pad_b - (h - pad_b - pad_t) * v / maxv
            pts.append((x, y))
        path = " ".join(f'{"M" if i == 0 else "L"}{x:.1f},{y:.1f}' for i, (x, y) in enumerate(pts))
        area = path + f" L{pts[-1][0]:.1f},{h - pad_b} L{pts[0][0]:.1f},{h - pad_b} Z"
        dots = "".join(f'<circle cx="{x:.1f}" cy="{y:.1f}" r="3" fill="#fff" stroke="#D9A24A" stroke-width="2"/>' for x, y in pts)
        return (f'<svg class="chart" viewBox="0 0 {w} {h}" preserveAspectRatio="none">'
                f'<path d="{area}" fill="#D9A24A" opacity=".14"/>'
                f'<path d="{path}" fill="none" stroke="#D9A24A" stroke-width="2.2" stroke-linejoin="round"/>{dots}</svg>')
    if kind == "pie":
        import math
        cx, cy, r = 110, h / 2, 62
        total = sum(data) or 1
        acc = 0
        colors = ["#2B4C7E", "#D9A24A", "#3E8A6B", "#B8801F", "#6B7C9B", "#C0563F"]
        segs = []
        for i, v in enumerate(data):
            a0 = acc / total * 2 * math.pi - math.pi / 2
            acc += v
            a1 = acc / total * 2 * math.pi - math.pi / 2
            x0, y0 = cx + r * math.cos(a0), cy + r * math.sin(a0)
            x1, y1 = cx + r * math.cos(a1), cy + r * math.sin(a1)
            large = 1 if (a1 - a0) > math.pi else 0
            segs.append(f'<path d="M{cx},{cy} L{x0:.1f},{y0:.1f} A{r},{r} 0 {large} 1 {x1:.1f},{y1:.1f} Z" fill="{colors[i % 6]}" opacity=".92"/>')
        legend = "".join(
            f'<rect x="215" y="{32 + i * 26}" width="9" height="9" rx="2" fill="{colors[i % 6]}"/>'
            f'<text x="231" y="{40 + i * 26}" font-size="12" fill="#54637A">{labels[i] if labels else "项" + str(i + 1)}</text>'
            for i, _ in enumerate(data)
        )
        return f'<svg class="chart" viewBox="0 0 {w} {h}">{"".join(segs)}{legend}</svg>'
    # hbar
    rows = []
    for i, v in enumerate(data):
        ww = (w - 150) * v / maxv
        rows.append(
            f'<text x="0" y="{28 + i * 30}" font-size="12" fill="#54637A">{(labels[i] if labels else "项" + str(i + 1))}</text>'
            f'<rect x="86" y="{18 + i * 30}" width="{ww:.1f}" height="13" rx="6" fill="#2B4C7E" opacity="{0.95 - i * 0.08:.2f}"/>'
            f'<text x="{86 + ww + 8:.1f}" y="{28 + i * 30}" font-size="11.5" fill="#77839A">{v}</text>'
        )
    return f'<svg class="chart" viewBox="0 0 520 {height}">{"".join(rows)}</svg>'


def steps(names, cur=2):
    out = []
    for i, n in enumerate(names, 1):
        cls = "s"
        if i == cur:
            cls += " on"
        elif i < cur:
            cls += " done"
        out.append(f'<div class="{cls}"><i>{i}</i>{n}</div>')
        if i < len(names):
            out.append('<div class="bar"></div>')
    return f'<div class="steps">{"".join(out)}</div>'


def info_rows(pairs, width=96):
    return "".join(
        f'<div class="info-row"><div class="k" style="width:{width}px">{k}</div><div class="v">{v}</div></div>'
        for k, v in pairs
    )


def pile_grid():
    items = []
    states = [("free", "空闲"), ("busy", "使用中"), ("free", "空闲"), ("broken", "故障"), ("free", "空闲"), ("busy", "使用中")]
    for i in range(1, 19):
        st, txt = states[(i * 3) % 6]
        items.append(f'<div class="pile {st}"><div class="no">A-{i:02d}</div><div class="st">{txt}</div></div>')
    return f'<div class="pile-grid">{"".join(items)}</div>'


def rv_cards(n=6):
    out = []
    models = [
        ("云途 C6 自行式", "6 座 / 4 床", 880, "可租", "ok"),
        ("云途 T5 拖挂", "4 座 / 3 床", 620, "可租", "ok"),
        ("远行者 B8 越野", "5 座 / 4 床", 1280, "已租出", "gold"),
        ("牧野 A4 轻卡", "6 座 / 5 床", 960, "可租", "ok"),
        ("湖畔 C2 露营车", "4 座 / 2 床", 480, "可租", "ok"),
        ("征途 X9 越野", "5 座 / 4 床", 1420, "维修中", "danger"),
    ]
    for i in range(n):
        m = models[i % 6]
        out.append(f'''<div class="rv-card"><img src="../assets/rv-{i % 4 + 1}.jpg" alt="">
      <div class="bd"><div class="between"><span class="mono tiny muted">YT-2026-{i + 1:03d}</span>
        <span class="tag {m[4]}">{m[3]}</span></div>
        <div class="tt">{m[0]}</div>
        <div class="meta"><span>{m[1]}</span><span>自动挡</span><span>C1 可驾</span></div>
        <div class="between" style="margin-top:10px"><b class="mono" style="color:#b8801f">¥{m[2]}</b><span class="tiny muted">/ 天起</span></div></div></div>''')
    return f'<div class="grid g3">{"".join(out)}</div>'


def two_col(left, right, ratio="2fr 1fr"):
    return f'<div class="grid" style="grid-template-columns:{ratio};align-items:start">{left}{right}</div>'


def hero(title, sub, stats, entries):
    s = "".join(f'<div><div class="tiny" style="color:rgba(255,255,255,.6)">{a}</div><div style="font-size:22px;font-weight:600;font-family:ui-monospace">{b}</div></div>' for a, b in stats)
    e = "".join(
        f'<a class="e" href="{p}"><span class="ic">{ICON(i)}</span><div><b>{n}</b><span class="sub">{d}</span></div></a>'
        for n, d, i, p in entries
    )
    return f'''<div class="hero"><div style="flex:1">
    <h1>{title}</h1><p>{sub}</p>
    <div class="row" style="gap:36px;margin-top:22px">{s}</div></div></div>
  <div class="wrap"><div class="entry">{e}</div></div>'''


def dash(kpi_html, charts):
    cells = "".join(card(t, c, extra='<span class="tiny muted">近 6 个月</span>') for t, c in charts)
    return f'<div class="dash">{kpi_html}<div class="charts">{cells}</div></div>'


# ---------------------------------------------------------------- 页面内容
BODY = {}

# ============ 登录 ============
BODY["login"] = (
    None,
    """<div class="login">
  <div class="left" style="background-image:url('../assets/login-bg.jpg')">
    <div class="row" style="gap:12px">
      <span style="width:38px;height:38px;border-radius:10px;background:rgba(217,162,74,.22);color:#f0c485;display:grid;place-items:center;font-size:17px">途</span>
      <b style="font-size:17px;letter-spacing:.08em">云途房车</b>
    </div>
    <div>
      <h1>把营地<br>开到你想去的地方</h1>
      <p>车辆档期与订单联动，取还车验车留证，营地水电桩实时可查、按时计费。<br>租客、门店、营地、平台四端协同，全程合同与保险线上化。</p>
    </div>
    <div class="row" style="gap:28px;font-size:12.5px;color:rgba(255,255,255,.62)">
      <span>25 台在营车辆</span><span>6 处合作营地</span><span>18 个水电桩位</span><span>押金 30 天自动释放</span>
    </div>
  </div>
  <div class="right"><div class="form">
    <h2>登录云途</h2>
    <div class="sub">请使用平台、门店、营地或租客账号登录</div>
    <div class="field"><label>账号</label><input class="input" value="admin"></div>
    <div class="field"><label>密码</label><input class="input" type="password" value="admin123"></div>
    <div class="between" style="margin:4px 0 14px"><label class="tiny muted" style="margin:0"><input type="checkbox" checked> 记住账号</label>
      <span class="tiny" style="color:#2b4c7e">忘记密码？联系平台运营</span></div>
    <button class="btn pri submit">登 录</button>
    <div class="demo">
      <div><b>平台运营</b>admin / admin123</div>
      <div><b>门店</b>store01 / 123456</div>
      <div><b>营地</b>camp01 / 123456</div>
      <div><b>租客</b>renter01 / 123456</div>
    </div>
    <div class="tiny muted" style="margin-top:18px;line-height:20px">租客可自助注册；门店与营地账号由平台开通。登录即表示同意《租赁服务条款》与《隐私政策》。</div>
  </div></div>
</div>""",
)

# ============ 租客端 ============
BODY["renter-home"] = (
    "RENTER",
    hero(
        "房车旅行，一站式搞定",
        "选车下单、驾照核验、取还车验车、营地补能，全流程线上留痕。押金在还车 30 天后自动释放，有违章才会扣除。",
        [("在营车辆", "25 台"), ("合作营地", "6 处"), ("空闲桩位", "12 个"), ("我的订单", "3 单")],
        [
            ("找房车", "按日期与车型筛选", "rv", "renter-rvs.html"),
            ("我的订单", "查看取还车进度", "order", "renter-orders.html"),
            ("营地桩位", "实时空闲状态", "pile", "renter-piles.html"),
            ("租赁公告", "营地与保险通知", "notice", "renter-notices.html"),
        ],
    )
    + f'''<div class="wrap" style="padding-top:26px">
  <div class="between" style="margin-bottom:14px"><h3 style="margin:0;font-size:16px">热门车型</h3>
    <a class="small" href="renter-rvs.html">查看全部 25 台 ›</a></div>
  {rv_cards(6)}
  <div class="grid g2" style="margin-top:22px">
    {card("为什么选云途", info_rows([
        ("档期联动", "下单即锁车辆档期，取消自动释放，不会出现「一车两卖」"),
        ("验车留证", "取还车各拍四角与仪表盘，损伤定责有据可依"),
        ("营地补能", "合作营地桩位实时状态，插枪扫码即计费"),
        ("押金透明", "租金与押金分开，违章押金 30 天后释放"),
    ], 84))}
    {card("营地实景", '<img src="../assets/camp-1.jpg" alt="" style="width:100%;border-radius:10px;display:block">'
          '<div class="tiny muted" style="margin-top:10px">湖畔营地 · 6 个水电一体桩位，支持 220V/16A 与 32A 两种接口</div>')}
  </div>
</div>''',
)

BODY["renter-rvs"] = (
    "RENTER",
    f'''<div class="wrap">
  {card("筛选车辆", toolbar(
      [("取车日期", "date", "2026-11-08"), ("还车日期", "date", "2026-11-12"),
       ("车型", "select", ["全部车型", "自行式", "拖挂式", "越野房车"]),
       ("核载人数", "select", ["不限", "4 人及以下", "5-6 人"])],
      '<button class="btn">重置</button><button class="btn pri">查询</button>'))}
  <div class="between" style="margin:18px 0 12px">
    <span class="small muted">共 25 台可租车辆 · 2026-11-08 至 2026-11-12 档期可用 18 台</span>
    <select class="input" style="width:200px"><option>按日租金从低到高</option><option>按日租金从高到低</option></select>
  </div>
  {rv_cards(6)}
  {pager(25)}
</div>''',
)

BODY["renter-rv-detail"] = (
    "RENTER",
    f'''<div class="wrap">
  <div class="tiny muted" style="margin-bottom:12px">首页 / 找房车 / 云途 C6 自行式</div>
  {two_col(f"""<div>{card("车辆实拍", '<img src="../assets/rv-1.jpg" alt="" style="width:100%;border-radius:10px;display:block">'
      + '<div class="grid g4" style="margin-top:10px">'
      + "".join(f'<img src="../assets/rv-{(i % 4) + 1}.jpg" style="width:100%;aspect-ratio:4/3;object-fit:cover;border-radius:8px" alt="">' for i in range(4))
      + "</div>")}
    {card("车辆参数", table(["项目", "参数", "项目", "参数"], [
        ["车型", "云途 C6 自行式", "核载 / 床位", "6 人 / 4 床"],
        ["变速箱", "自动挡", "驾照要求", "C1 及以上"],
        ["日租金", "¥880.00", "押金", "¥5,000.00"],
        ["车龄", "2024 年上牌", "里程", "32,400 km"],
    ], {1: "left", 3: "left"}))}
    {card("取还车规则", info_rows([
        ("取车时间", "09:00 - 18:00，门店现场验车拍照"),
        ("还车时间", "当日 18:00 前，超时按 50 元/小时计"),
        ("油量规则", "取还车油量对比，差额按 7.8 元/升结算"),
        ("违章押金", "还车后 30 天释放，期间有违章从押金扣除"),
        ("取消规则", "取车前 48 小时免费取消，之后扣首日租金"),
    ], 84))}</div>""",
    f"""<div>{card("下单", f'''
      <div class="field"><label>取车日期</label><input class="input" value="2026-11-08"></div>
      <div class="field"><label>还车日期</label><input class="input" value="2026-11-12"></div>
      <div class="field"><label>取车门店</label><select class="input"><option>云途 · 杭州西溪门店</option><option>云途 · 莫干山门店</option></select></div>
      <div class="field"><label>驾驶人驾照</label>
        <div class="row" style="gap:8px"><span class="tag ok">已通过核验</span><span class="tiny muted">有效期至 2031-06-30</span></div></div>
      ''' + info_rows([("租金 4 天", "¥3,520.00"), ("押金", "¥5,000.00"), ("基础保险", "¥120.00"), ("合计", '<b class="mono" style="color:#b8801f">¥8,640.00</b>')]) + '''
      <button class="btn pri" style="width:100%;margin-top:14px">立即下单</button>
      <div class="tiny muted" style="margin-top:10px;line-height:19px">下单即锁定该车 11-08 至 11-12 档期，未支付 30 分钟后自动释放。</div>''')}
      {card("门店信息", info_rows([("门店", "云途 · 杭州西溪门店"), ("地址", "杭州市西湖区文二西路 998 号"), ("电话", "0571-8888 6688"), ("营业", "09:00 - 18:00")], 60))}</div>""",
    "1.5fr 1fr")}
</div>''',
)

BODY["renter-orders"] = (
    "RENTER",
    f'''<div class="wrap">
  {card("我的订单", toolbar(
      [("状态", "select", ["全部", "待支付", "待取车", "租用中", "已还车", "已结算", "已取消"]),
       ("订单号", "text", "输入订单号")],
      '<button class="btn pri">查询</button>'))}
  <div style="display:flex;flex-direction:column;gap:12px;margin-top:14px">
    <div class="ocard"><div class="between"><span class="no">YT202611080001</span><span class="tag gold">租用中</span></div>
      <div class="between" style="margin-top:8px"><div><div class="tt">云途 C6 自行式 · 浙A·8F27X</div>
        <div class="tiny muted">2026-11-08 至 2026-11-12 · 4 天 · 杭州西溪门店</div></div>
        <div style="text-align:right"><div class="mono b">¥8,640.00</div><div class="tiny muted">租金 3,520 + 押金 5,000</div></div></div>
      <div class="row" style="margin-top:10px;justify-content:flex-end"><button class="btn sm">查看详情</button><button class="btn sm">营地桩位</button><button class="btn sm gold">申请还车</button></div></div>
    <div class="ocard"><div class="between"><span class="no">YT202610250002</span><span class="tag ok">已结算</span></div>
      <div class="between" style="margin-top:8px"><div><div class="tt">云途 T5 拖挂 · 浙A·3K91L</div>
        <div class="tiny muted">2026-10-25 至 2026-10-28 · 3 天 · 莫干山门店</div></div>
        <div style="text-align:right"><div class="mono b">¥4,860.00</div><div class="tiny muted">押金 3,000 已退</div></div></div>
      <div class="row" style="margin-top:10px;justify-content:flex-end"><button class="btn sm">查看详情</button><button class="btn sm">再租一次</button></div></div>
    <div class="ocard"><div class="between"><span class="no">YT202611200003</span><span class="tag warn">待支付</span></div>
      <div class="between" style="margin-top:8px"><div><div class="tt">牧野 A4 轻卡 · 浙A·6T02M</div>
        <div class="tiny muted">2026-11-20 至 2026-11-23 · 3 天 · 杭州西溪门店</div></div>
        <div style="text-align:right"><div class="mono b">¥7,880.00</div><div class="tiny muted">30 分钟后自动释放档期</div></div></div>
      <div class="row" style="margin-top:10px;justify-content:flex-end"><button class="btn sm">取消</button><button class="btn sm pri">去支付</button></div></div>
  </div>
  {pager(3, 1)}
</div>''',
)

BODY["renter-order-detail"] = (
    "RENTER",
    f'''<div class="wrap">
  <div class="between" style="margin-bottom:12px"><div class="crumb">我的订单 / YT202611080001</div>
    <span class="tag gold">租用中</span></div>
  {steps(["下单", "支付", "取车", "行程", "还车", "结算"], 4)}
  {two_col(f"""<div>
    {card("车辆与订单", info_rows([
        ("订单号", '<span class="mono">YT202611080001</span>'),
        ("车辆", "云途 C6 自行式 · 浙A·8F27X"),
        ("租期", "2026-11-08 09:30 至 2026-11-12 17:40（4 天）"),
        ("门店", "云途 · 杭州西溪门店"),
        ("租金", "¥3,520.00"),
        ("押金", "¥5,000.00（含违章押金 ¥2,000，2026-12-12 释放）"),
    ]))}
    {card("取车验车记录", '<div class="grid g4">' + "".join(
        f'<img src="../assets/rv-{(i % 4) + 1}.jpg" style="width:100%;aspect-ratio:4/3;object-fit:cover;border-radius:8px" alt="">' for i in range(4))
        + '</div>' + info_rows([("验车时间", "2026-11-08 09:32"), ("里程", "32,400 km"), ("油量", "92%"), ("损伤", "无新增损伤")]))}
    {card("行程中的营地计费", table(["桩号", "开始", "结束", "用电", "费用", "状态"], [
        ["A-07", "11-09 20:12", "11-10 07:40", "18.60 kWh", "¥33.48", '<span class="tag ok">已结算</span>'],
        ["B-02", "11-10 19:05", "11-11 08:10", "21.30 kWh", "¥38.34", '<span class="tag ok">已结算</span>'],
    ]))}</div>""",
    f"""<div>{card("费用明细", info_rows([
        ("租金 4 天", "3,520.00"), ("基础保险", "120.00"), ("营地电费", "71.82"),
        ("油量差额", "0.00"), ("损伤扣款", "0.00"),
    ]) + '<div style="border-top:1px solid #e0e4ec;margin-top:8px;padding-top:10px" class="between">'
        '<span class="small muted">已支付</span><b class="mono" style="font-size:18px;color:#b8801f">¥8,711.82</b></div>')}
    {card("操作", '<button class="btn pri" style="width:100%">申请还车</button>'
        '<button class="btn" style="width:100%;margin-top:10px">联系门店</button>'
        '<div class="tiny muted" style="margin-top:12px;line-height:19px">还车需门店现场验车拍照，确认无新增损伤后 1 个工作日内结算押金。</div>')}</div>""",
    "1.6fr 1fr")}
</div>''',
)

BODY["renter-piles"] = (
    "RENTER",
    f'''<div class="wrap">
  {card("营地桩位实时状态", toolbar(
      [("营地", "select", ["湖畔营地", "山谷营地", "森林营地", "沙丘营地"]),
       ("类型", "select", ["全部", "电桩", "水桩", "水电一体"])],
      '<button class="btn pri">刷新状态</button>'))}
  <div class="grid g2" style="margin-top:16px;align-items:start">
    <div>{card("A 区桩位（水电一体）", pile_grid())}</div>
    <div>{card("扫码启动", '<div class="field"><label>桩号</label><input class="input" value="A-07"></div>'
      '<div class="field"><label>关联订单</label><select class="input"><option>YT202611080001 · 云途 C6</option></select></div>'
      + info_rows([("当前电价", "¥1.80 / kWh"), ("水费", "¥5.00 / 吨"), ("接口", "220V 16A / 32A"), ("状态", '<span class="tag ok">空闲</span>')])
      + '<button class="btn gold" style="width:100%;margin-top:14px">启动充电</button>'
      '<div class="tiny muted" style="margin-top:10px">插枪后扫码启动，结束后按实际电量结算并计入订单。</div>')}
      {card("进行中的使用", table(["桩号", "开始", "已用", "预估"], [
          ["B-02", "11-11 19:05", "6.2 kWh", "¥11.16"],
      ], {2: "right", 3: "right"}))}</div>
  </div>
</div>''',
)

BODY["renter-notices"] = (
    "RENTER",
    f'''<div class="wrap">
  {card("租赁公告", table(["标题", "范围", "发布时间", "状态"], [
      ["冬季营地水电桩维护公告（11-15 至 11-17）", "全体", "2026-11-01 09:00", '<span class="tag ok">已发布</span>'],
      ["新增山谷营地 6 个水电一体桩位", "全体", "2026-10-28 14:20", '<span class="tag ok">已发布</span>'],
      ["关于违章押金 30 天释放规则的说明", "租客", "2026-10-20 10:05", '<span class="tag ok">已发布</span>'],
      ["国庆期间取还车时间调整", "租客", "2026-09-28 16:30", '<span class="tag info">已下线</span>'],
  ]))}
  {pager(4, 1)}
</div>''',
)

# ============ 门店端 ============
BODY["store-dashboard"] = (
    "STORE",
    dash(
        kpis([
            ("本店在营车辆", "12", "台", "可租 8 · 租出 3 · 维修 1", "accent", ICON("rv")),
            ("今日待取车", "4", "单", "最早 09:30 · 云途 C6", "warn", ICON("order")),
            ("本月租金收入", "86,420", "元", "环比 +12.4%", "ok", ICON("wallet")),
            ("待处理押金", "3", "笔", "合计 ¥11,000", "danger", ICON("deposit")),
        ]),
        [
            ("近 6 个月租金收入", chart("bar", [42, 58, 51, 74, 69, 86])),
            ("订单状态分布", chart("pie", [8, 12, 5, 18, 14, 3], labels=["待支付", "待取车", "租用中", "已还车", "已结算", "已取消"])),
            ("取还车量趋势", chart("line", [6, 9, 7, 12, 10, 14, 11, 16])),
            ("车型出租率", chart("hbar", [82, 66, 48, 71], labels=["C6 自行式", "T5 拖挂", "B8 越野", "A4 轻卡"])),
            ("验车发现损伤", chart("bar", [1, 3, 2, 4, 2, 3])),
            ("押金处理时效", chart("line", [1.2, 0.9, 1.4, 0.7, 1.1, 0.8, 0.6, 0.9])),
        ],
    ),
)

BODY["store-rvs"] = (
    "STORE",
    f'''{card("车辆列表", toolbar(
        [("车型", "select", ["全部车型", "自行式", "拖挂式", "越野房车"]),
         ("状态", "select", ["全部", "可租", "已租出", "维修中", "待审核"]),
         ("车牌", "text", "输入车牌")],
        '<button class="btn">导出</button><button class="btn pri">新增车辆</button>'))}
    {card("", table(
        ["车辆", "车牌", "车型", "核载/床位", "日租金", "押金", "保险到期", "状态", "操作"],
        [
            ['<div class="row"><img class="tb-img" src="../assets/rv-1.jpg" alt=""><span>云途 C6</span></div>', '<span class="mono">浙A·8F27X</span>', "自行式", "6 人 / 4 床", "¥880.00", "¥5,000.00", "2027-03-12", '<span class="tag ok">可租</span>', '<span class="btn link">编辑</span><span class="btn link">档期</span>'],
            ['<div class="row"><img class="tb-img" src="../assets/rv-2.jpg" alt=""><span>云途 T5</span></div>', '<span class="mono">浙A·3K91L</span>', "拖挂式", "4 人 / 3 床", "¥620.00", "¥3,000.00", "2026-12-01", '<span class="tag ok">可租</span>', '<span class="btn link">编辑</span><span class="btn link">档期</span>'],
            ['<div class="row"><img class="tb-img" src="../assets/rv-3.jpg" alt=""><span>远行者 B8</span></div>', '<span class="mono">浙A·1D55N</span>', "越野房车", "5 人 / 4 床", "¥1,280.00", "¥8,000.00", "2027-06-30", '<span class="tag gold">已租出</span>', '<span class="btn link">编辑</span>'],
            ['<div class="row"><img class="tb-img" src="../assets/rv-4.jpg" alt=""><span>牧野 A4</span></div>', '<span class="mono">浙A·6T02M</span>', "轻卡", "6 人 / 5 床", "¥960.00", "¥6,000.00", "2026-11-30", '<span class="tag ok">可租</span>', '<span class="btn link">编辑</span><span class="btn link">档期</span>'],
            ['<div class="row"><img class="tb-img" src="../assets/rv-1.jpg" alt=""><span>征途 X9</span></div>', '<span class="mono">浙A·9P30Q</span>', "越野房车", "5 人 / 4 床", "¥1,420.00", "¥9,000.00", "2027-01-08", '<span class="tag danger">维修中</span>', '<span class="btn link">编辑</span>'],
            ['<div class="row"><img class="tb-img" src="../assets/rv-2.jpg" alt=""><span>湖畔 C2</span></div>', '<span class="mono">浙A·2W88R</span>', "自行式", "4 人 / 2 床", "¥480.00", "¥2,000.00", "2026-11-20", '<span class="tag warn">待审核</span>', '<span class="btn link">提交审核</span>'],
        ],
        {4: "right", 5: "right"},
    ), flush=True)}
    {pager(12)}''',
)

BODY["store-licenses"] = (
    "STORE",
    f'''{card("驾照核验", toolbar(
        [("审核状态", "select", ["待审核", "已通过", "已驳回", "全部"]),
         ("姓名", "text", "输入姓名或手机号")],
        '<button class="btn pri">批量通过</button>'))}
    {card("", table(["租客", "手机号", "驾照号", "准驾车型", "有效期", "提交时间", "状态", "操作"], [
        ['<div class="row"><img class="avatar-sm" src="../assets/avatar-2.jpg" alt=""><span>陈晓</span></div>', "138****6621", "3301**********2318", "C1", "2031-06-30", "2026-11-01 08:40", '<span class="tag warn">待审核</span>', '<span class="btn link">查看证件</span><span class="btn link">通过</span><span class="btn link">驳回</span>'],
        ['<div class="row"><img class="avatar-sm" src="../assets/avatar-3.jpg" alt=""><span>林墨</span></div>', "139****2207", "3302**********1042", "C1", "2029-11-15", "2026-10-31 16:12", '<span class="tag ok">已通过</span>', '<span class="btn link">查看证件</span>'],
        ['<div class="row"><img class="avatar-sm" src="../assets/avatar-4.jpg" alt=""><span>周宜</span></div>', "137****8890", "3305**********0071", "C1", "2027-04-02", "2026-10-30 11:05", '<span class="tag ok">已通过</span>', '<span class="btn link">查看证件</span>'],
        ['<div class="row"><img class="avatar-sm" src="../assets/avatar-5.jpg" alt=""><span>赵启</span></div>', "135****3345", "3310**********9920", "B2", "2025-12-31", "2026-10-29 09:20", '<span class="tag danger">已驳回</span>', '<span class="btn link">查看原因</span>'],
    ]), flush=True)}
    {pager(6)}
    {card("核验规则", info_rows([
        ("准驾车型", "C1 及以上，B2/A2 可租越野与拖挂车型"),
        ("有效期", "距到期不足 90 天不予通过"),
        ("禁租条件", "驾照处于暂扣/吊销状态，或与下单人不一致"),
        ("审核时效", "工作日 2 小时内完成，超时自动提醒门店"),
    ], 84))}''',
)

BODY["store-orders"] = (
    "STORE",
    f'''{card("订单与取还车", toolbar(
        [("状态", "select", ["全部", "待支付", "待取车", "租用中", "已还车", "已结算", "已取消"]),
         ("取车日期", "date", "2026-11-08"), ("订单号", "text", "输入订单号")],
        '<button class="btn">导出</button>'))}
    {card("", table(["订单号", "车辆", "租客", "租期", "租金", "押金", "状态", "操作"], [
        ['<span class="mono">YT202611080001</span>', "云途 C6 · 浙A·8F27X", "陈晓", "11-08 → 11-12", "¥3,520.00", "¥5,000.00", '<span class="tag gold">租用中</span>', '<span class="btn link">还车验车</span><span class="btn link">详情</span>'],
        ['<span class="mono">YT202611080002</span>', "云途 T5 · 浙A·3K91L", "林墨", "11-08 → 11-10", "¥1,240.00", "¥3,000.00", '<span class="tag pri">待取车</span>', '<span class="btn link">取车验车</span><span class="btn link">详情</span>'],
        ['<span class="mono">YT202611070003</span>', "牧野 A4 · 浙A·6T02M", "周宜", "11-07 → 11-11", "¥3,840.00", "¥6,000.00", '<span class="tag gold">租用中</span>', '<span class="btn link">还车验车</span>'],
        ['<span class="mono">YT202611050004</span>', "云途 C6 · 浙A·8F27X", "赵启", "11-05 → 11-07", "¥1,760.00", "¥5,000.00", '<span class="tag ok">已结算</span>', '<span class="btn link">详情</span>'],
        ['<span class="mono">YT202611030005</span>', "远行者 B8 · 浙A·1D55N", "孙岚", "11-03 → 11-06", "¥3,840.00", "¥8,000.00", '<span class="tag info">已取消</span>', '<span class="btn link">详情</span>'],
        ['<span class="mono">YT202611200006</span>', "湖畔 C2 · 浙A·2W88R", "何夕", "11-20 → 11-23", "¥1,440.00", "¥2,000.00", '<span class="tag warn">待支付</span>', '<span class="btn link">催付</span><span class="btn link">取消</span>'],
    ], {4: "right", 5: "right"}), flush=True)}
    {pager(38)}''',
)

BODY["store-inspections"] = (
    "STORE",
    f'''{card("验车记录", toolbar(
        [("验车类型", "select", ["全部", "取车", "还车"]),
         ("日期范围", "date", "2026-11-01")],
        '<button class="btn pri">新建验车</button>'))}
    {card("", table(["订单号", "类型", "验车时间", "里程", "油量", "照片", "损伤", "操作"], [
        ['<span class="mono">YT202611080001</span>', '<span class="tag pri">取车</span>', "2026-11-08 09:32", "32,400 km", "92%", "4 张", "无新增", '<span class="btn link">查看</span>'],
        ['<span class="mono">YT202611070003</span>', '<span class="tag gold">还车</span>', "2026-11-11 17:20", "33,180 km", "63%", "6 张", "右后侧划痕 12cm", '<span class="btn link">定责</span>'],
        ['<span class="mono">YT202611050004</span>', '<span class="tag gold">还车</span>', "2026-11-07 16:05", "31,950 km", "88%", "4 张", "无新增", '<span class="btn link">查看</span>'],
        ['<span class="mono">YT202611080002</span>', '<span class="tag pri">取车</span>', "2026-11-08 10:10", "18,720 km", "95%", "4 张", "左前轮胎压偏低", '<span class="btn link">查看</span>'],
    ]), flush=True)}
    {pager(24)}
    {card("损伤定责对比（YT202611070003）", '<div class="grid g2">'
        '<div><div class="tiny muted" style="margin-bottom:6px">取车照片 2026-11-07 09:15</div>'
        '<img src="../assets/rv-3.jpg" style="width:100%;border-radius:8px;display:block"></div>'
        '<div><div class="tiny muted" style="margin-bottom:6px">还车照片 2026-11-11 17:20</div>'
        '<img src="../assets/rv-1.jpg" style="width:100%;border-radius:8px;display:block"></div></div>'
        + info_rows([("新增损伤", "右后侧车身划痕，长约 12cm"), ("责任判定", "租客责任，按定损标准扣款"), ("扣款金额", "¥380.00"), ("处理", '<span class="tag warn">待租客确认</span>')]))}''',
)

BODY["store-deposits"] = (
    "STORE",
    f'''{card("押金处理", toolbar(
        [("状态", "select", ["全部", "冻结中", "待扣款", "已退还", "违章冻结"]),
         ("订单号", "text", "输入订单号")],
        ''))}
    {kpis([
        ("冻结中押金", "11,000", "元", "3 笔在途", "warn", ICON("deposit")),
        ("本月已退还", "42,600", "元", "9 笔", "ok", ICON("wallet")),
        ("扣款合计", "1,180", "元", "损伤 800 · 油量 380", "danger", ICON("violation")),
        ("待释放违章押金", "6,000", "元", "2 笔到期", "accent", ICON("order")),
    ])}
    <div class="mt16">{card("押金台账", table(["订单号", "租客", "押金", "扣款", "应退", "还车时间", "违章释放日", "状态", "操作"], [
        ['<span class="mono">YT202611070003</span>', "周宜", "¥6,000.00", "¥380.00", "¥5,620.00", "2026-11-11 17:20", "2026-12-11", '<span class="tag warn">待扣款</span>', '<span class="btn link">确认扣款</span>'],
        ['<span class="mono">YT202611050004</span>', "赵启", "¥5,000.00", "¥0.00", "¥5,000.00", "2026-11-07 16:05", "2026-12-07", '<span class="tag ok">已退还</span>', '<span class="btn link">凭证</span>'],
        ['<span class="mono">YT202610250002</span>', "林墨", "¥3,000.00", "¥120.00", "¥2,880.00", "2026-10-28 15:40", "2026-11-27", '<span class="tag ok">已退还</span>', '<span class="btn link">凭证</span>'],
        ['<span class="mono">YT202611080001</span>', "陈晓", "¥5,000.00", "¥0.00", "¥5,000.00", "—", "2026-12-12", '<span class="tag gold">冻结中</span>', '<span class="btn link">详情</span>'],
    ], {2: "right", 3: "right", 4: "right"}), flush=True)}
    {pager(12)}</div>''',
)

# ============ 营地端 ============
BODY["camp-dashboard"] = (
    "CAMP",
    dash(
        kpis([
            ("桩位总数", "18", "个", "空闲 12 · 使用 4 · 故障 2", "accent", ICON("pile")),
            ("今日充电量", "186.4", "kWh", "较昨日 +8.2%", "ok", ICON("chart")),
            ("今日营收", "335.52", "元", "电费 312.72 + 水费 22.80", "ok", ICON("wallet")),
            ("待处理故障", "2", "个", "A-04 通讯中断 · B-05 漏电保护", "danger", ICON("violation")),
        ]),
        [
            ("近 7 天充电量 (kWh)", chart("bar", [142, 168, 151, 190, 176, 205, 186])),
            ("桩位状态分布", chart("pie", [12, 4, 2], labels=["空闲", "使用中", "故障"])),
            ("分时用电曲线", chart("line", [8, 4, 3, 6, 22, 41, 58, 46, 30, 18])),
            ("各桩累计电量", chart("hbar", [420, 388, 356, 302], labels=["A-01", "A-02", "B-01", "B-02"])),
            ("水费与电费占比", chart("pie", [312, 23], labels=["电费", "水费"])),
            ("故障处理时效 (h)", chart("bar", [2.5, 1.8, 3.2, 1.1, 2.0, 1.4])),
        ],
    ),
)

BODY["camp-piles"] = (
    "CAMP",
    f'''{card("桩位管理", toolbar(
        [("类型", "select", ["全部", "电桩", "水桩", "水电一体"]),
         ("状态", "select", ["全部", "空闲", "使用中", "故障"])],
        '<button class="btn">批量维护</button><button class="btn pri">新增桩位</button>'))}
    <div class="mt16">{card("A 区 · 水电一体（12 个）", pile_grid())}</div>
    <div class="mt16">{card("", table(["桩号", "类型", "电价", "水费", "接口", "累计电量", "状态", "操作"], [
        ['<span class="mono">A-01</span>', "水电一体", "¥1.80/kWh", "¥5.00/吨", "220V 16A / 32A", "420.6 kWh", '<span class="tag ok">空闲</span>', '<span class="btn link">编辑</span><span class="btn link">停用</span>'],
        ['<span class="mono">A-04</span>', "电桩", "¥1.80/kWh", "—", "220V 16A", "388.2 kWh", '<span class="tag danger">故障</span>', '<span class="btn link">报修</span>'],
        ['<span class="mono">A-07</span>', "水电一体", "¥1.80/kWh", "¥5.00/吨", "220V 16A / 32A", "356.0 kWh", '<span class="tag gold">使用中</span>', '<span class="btn link">查看</span>'],
        ['<span class="mono">B-02</span>', "水桩", "—", "¥5.00/吨", "DN20 快接", "—", '<span class="tag gold">使用中</span>', '<span class="btn link">查看</span>'],
        ['<span class="mono">B-05</span>', "电桩", "¥1.65/kWh", "—", "220V 32A", "302.4 kWh", '<span class="tag danger">故障</span>', '<span class="btn link">报修</span>'],
    ]), flush=True)}
    {pager(18)}</div>''',
)

BODY["camp-usages"] = (
    "CAMP",
    f'''{card("计费记录", toolbar(
        [("状态", "select", ["全部", "进行中", "已结算"]),
         ("日期范围", "date", "2026-11-01"), ("桩号", "text", "输入桩号")],
        '<button class="btn">导出</button>'))}
    {card("", table(["使用号", "桩号", "关联订单", "开始时间", "结束时间", "用电量", "费用", "状态"], [
        ['<span class="mono">PU202611110001</span>', '<span class="mono">A-07</span>', '<span class="mono">YT202611080001</span>', "11-11 19:05", "—", "6.20 kWh", "¥11.16", '<span class="tag gold">进行中</span>'],
        ['<span class="mono">PU202611100002</span>', '<span class="mono">B-02</span>', '<span class="mono">YT202611080001</span>', "11-10 20:12", "11-11 07:40", "21.30 kWh", "¥38.34", '<span class="tag ok">已结算</span>'],
        ['<span class="mono">PU202611090003</span>', '<span class="mono">A-01</span>', '<span class="mono">YT202611070003</span>', "11-09 19:30", "11-10 06:50", "18.60 kWh", "¥33.48", '<span class="tag ok">已结算</span>'],
        ['<span class="mono">PU202611080004</span>', '<span class="mono">B-01</span>', '<span class="mono">YT202611050004</span>', "11-08 21:10", "11-09 08:05", "16.80 kWh", "¥30.24", '<span class="tag ok">已结算</span>'],
        ['<span class="mono">PU202611060005</span>', '<span class="mono">A-02</span>', '<span class="mono">YT202611030005</span>', "11-06 18:40", "11-06 23:15", "9.40 kWh", "¥16.92", '<span class="tag ok">已结算</span>'],
    ], {5: "right", 6: "right"}), flush=True)}
    {pager(126)}''',
)

BODY["camp-info"] = (
    "CAMP",
    f'''{two_col(
        card("营地资料", f"""
        <div class="field"><label>营地名称</label><input class="input" value="湖畔营地"></div>
        <div class="field"><label>地址</label><input class="input" value="湖州市德清县莫干山镇湖畔路 18 号"></div>
        <div class="field"><label>联系人 / 电话</label><input class="input" value="沈岚 / 0572-8877 1122"></div>
        <div class="field"><label>开放时间</label><input class="input" value="全年 08:00 - 22:00"></div>
        <div class="field"><label>营地介绍</label><textarea class="input">临湖草坪营位 24 个，支持房车停靠与帐篷露营；水电一体桩 12 个，另设 6 个电桩与 4 个水桩。</textarea></div>
        <button class="btn pri">保存资料</button>"""),
        card("营地照片", '<img src="../assets/camp-1.jpg" style="width:100%;border-radius:10px;display:block">'
             '<div class="grid g3" style="margin-top:10px">'
             + "".join(f'<img src="../assets/camp-{(i % 4) + 1}.jpg" style="width:100%;aspect-ratio:4/3;object-fit:cover;border-radius:8px" alt="">' for i in range(3))
             + "</div>"
             + info_rows([("桩位", "18 个"), ("营位", "24 个"), ("状态", '<span class="tag ok">营业中</span>')])),
        "1.4fr 1fr")}''',
)

# ============ 平台端 ============
BODY["platform-dashboard"] = (
    "PLATFORM",
    dash(
        kpis([
            ("在营车辆", "25", "台", "待审核 1 · 维修 1", "accent", ICON("rv")),
            ("本月租赁额", "286,400", "元", "环比 +9.8%", "ok", ICON("wallet")),
            ("进行中订单", "9", "单", "待取车 4 · 租用中 5", "warn", ICON("order")),
            ("风险事项", "3", "项", "违章 2 · 保险临期 1", "danger", ICON("violation")),
        ]),
        [
            ("近 6 个月租赁额", chart("bar", [168, 192, 178, 235, 261, 286])),
            ("订单状态分布", chart("pie", [12, 4, 5, 26, 31, 6], labels=["待支付", "待取车", "租用中", "已还车", "已结算", "已取消"])),
            ("各营地充电量", chart("hbar", [1480, 1120, 860, 640], labels=["湖畔", "山谷", "森林", "沙丘"])),
            ("车型租赁占比", chart("pie", [38, 26, 21, 15], labels=["自行式", "拖挂式", "越野", "轻卡"])),
            ("押金释放趋势", chart("line", [8, 11, 9, 14, 12, 16, 13, 18])),
            ("违章与损伤", chart("bar", [2, 3, 1, 4, 2, 3])),
        ],
    ),
)

BODY["platform-rv-audit"] = (
    "PLATFORM",
    f'''{card("车辆审核", toolbar(
        [("审核状态", "select", ["待审核", "已通过", "已驳回", "全部"]),
         ("门店", "select", ["全部门店", "杭州西溪门店", "莫干山门店", "安吉山谷门店"])],
        '<button class="btn pri">刷新</button>'))}
    {card("", table(["车辆", "车牌", "所属门店", "车型", "日租金", "保险到期", "提交时间", "状态", "操作"], [
        ['<div class="row"><img class="tb-img" src="../assets/rv-2.jpg" alt=""><span>湖畔 C2</span></div>', '<span class="mono">浙A·2W88R</span>', "杭州西溪门店", "自行式", "¥480.00", "2026-11-20", "2026-11-01 08:20", '<span class="tag warn">待审核</span>', '<span class="btn link">通过</span><span class="btn link">驳回</span>'],
        ['<div class="row"><img class="tb-img" src="../assets/rv-4.jpg" alt=""><span>牧野 A4</span></div>', '<span class="mono">浙A·6T02M</span>', "安吉山谷门店", "轻卡", "¥960.00", "2026-11-30", "2026-10-30 15:40", '<span class="tag warn">待审核</span>', '<span class="btn link">通过</span><span class="btn link">驳回</span>'],
        ['<div class="row"><img class="tb-img" src="../assets/rv-1.jpg" alt=""><span>云途 C6</span></div>', '<span class="mono">浙A·8F27X</span>', "杭州西溪门店", "自行式", "¥880.00", "2027-03-12", "2026-10-12 10:00", '<span class="tag ok">已通过</span>', '<span class="btn link">查看</span>'],
        ['<div class="row"><img class="tb-img" src="../assets/rv-3.jpg" alt=""><span>远行者 B8</span></div>', '<span class="mono">浙A·1D55N</span>', "莫干山门店", "越野房车", "¥1,280.00", "2027-06-30", "2026-09-20 14:30", '<span class="tag ok">已通过</span>', '<span class="btn link">查看</span>'],
    ]), flush=True)}
    {pager(25)}
    {card("审核要点", info_rows([
        ("证照", "行驶证、车辆登记证与保险单三者车牌一致"),
        ("车况", "车龄 ≤ 6 年，里程 ≤ 20 万公里，需提供 6 张实拍"),
        ("保险", "交强险 + 商业三者险 ≥ 100 万，到期前 30 天预警"),
        ("定价", "日租金需在平台指导价区间内，偏离超过 20% 需说明"),
    ], 84))}''',
)

BODY["platform-insurance"] = (
    "PLATFORM",
    f'''{kpis([
        ("在保车辆", "23", "台", "覆盖 92%", "ok", ICON("insurance")),
        ("30 天内到期", "2", "台", "浙A·2W88R · 浙A·6T02M", "warn", ICON("order")),
        ("已过期", "0", "台", "无脱保车辆", "ok", ICON("audit")),
        ("本年保费", "68,400", "元", "均价 2,736 元/台", "accent", ICON("wallet")),
    ])}
    <div class="mt16">{card("保险台账", toolbar(
        [("到期区间", "select", ["全部", "30 天内到期", "90 天内到期", "已过期"]),
         ("门店", "select", ["全部门店", "杭州西溪门店", "莫干山门店"])],
        '<button class="btn pri">导出预警名单</button>'))}
    {card("", table(["车辆", "车牌", "交强险到期", "商业险到期", "三者险额度", "保险公司", "状态", "操作"], [
        ['<span>湖畔 C2</span>', '<span class="mono">浙A·2W88R</span>', "2026-11-20", "2026-11-20", "100 万", "人保财险", '<span class="tag danger">14 天后到期</span>', '<span class="btn link">通知门店</span>'],
        ['<span>牧野 A4</span>', '<span class="mono">浙A·6T02M</span>', "2026-11-30", "2026-11-30", "150 万", "平安财险", '<span class="tag warn">29 天后到期</span>', '<span class="btn link">通知门店</span>'],
        ['<span>云途 C6</span>', '<span class="mono">浙A·8F27X</span>', "2027-03-12", "2027-03-12", "200 万", "人保财险", '<span class="tag ok">正常</span>', '<span class="btn link">查看</span>'],
        ['<span>云途 T5</span>', '<span class="mono">浙A·3K91L</span>', "2026-12-01", "2026-12-01", "100 万", "太保财险", '<span class="tag warn">30 天后到期</span>', '<span class="btn link">查看</span>'],
        ['<span>远行者 B8</span>', '<span class="mono">浙A·1D55N</span>', "2027-06-30", "2027-06-30", "200 万", "平安财险", '<span class="tag ok">正常</span>', '<span class="btn link">查看</span>'],
    ]), flush=True)}
    {pager(25)}</div>''',
)

BODY["platform-violations"] = (
    "PLATFORM",
    f'''{kpis([
        ("待处理违章", "2", "笔", "合计罚款 ¥400 · 6 分", "danger", ICON("violation")),
        ("本月已扣款", "3", "笔", "¥900.00", "warn", ICON("wallet")),
        ("申诉中", "1", "笔", "租客提交证据", "accent", ICON("order")),
        ("可释放押金", "6,000", "元", "2 笔已满 30 天", "ok", ICON("deposit")),
    ])}
    <div class="mt16">{card("违章处理", toolbar(
        [("状态", "select", ["全部", "待处理", "已扣款", "申诉中"]),
         ("车牌", "text", "输入车牌")],
        '<button class="btn pri">同步交管数据</button>'))}
    {card("", table(["违章编号", "车牌", "关联订单", "违章时间", "地点", "事由", "罚款", "扣分", "状态", "操作"], [
        ['<span class="mono">VW20261110001</span>', '<span class="mono">浙A·6T02M</span>', '<span class="mono">YT202611070003</span>', "2026-11-09 08:12", "杭州绕城高速", "超速 20% 以下", "¥200.00", "3", '<span class="tag warn">待处理</span>', '<span class="btn link">从押金扣除</span>'],
        ['<span class="mono">VW20261108002</span>', '<span class="mono">浙A·1D55N</span>', '<span class="mono">YT202611030005</span>', "2026-11-05 14:40", "德清县武康街道", "违停", "¥200.00", "0", '<span class="tag warn">待处理</span>', '<span class="btn link">从押金扣除</span>'],
        ['<span class="mono">VW20261102003</span>', '<span class="mono">浙A·8F27X</span>', '<span class="mono">YT202610250002</span>', "2026-10-26 19:05", "安吉县天荒坪", "未按规定使用灯光", "¥100.00", "1", '<span class="tag danger">已扣款</span>', '<span class="btn link">凭证</span>'],
        ['<span class="mono">VW20261028004</span>', '<span class="mono">浙A·3K91L</span>', '<span class="mono">YT202610200011</span>', "2026-10-21 07:30", "湖州市区", "闯红灯", "¥200.00", "6", '<span class="tag info">申诉中</span>', '<span class="btn link">查看申诉</span>'],
    ], {6: "right", 7: "right"}), flush=True)}
    {pager(9)}</div>''',
)

BODY["platform-orders"] = (
    "PLATFORM",
    f'''{card("订单监管", toolbar(
        [("状态", "select", ["全部", "待支付", "待取车", "租用中", "已还车", "已结算", "已取消"]),
         ("门店", "select", ["全部门店", "杭州西溪门店", "莫干山门店", "安吉山谷门店"]),
         ("日期范围", "date", "2026-11-01")],
        '<button class="btn">导出对账表</button>'))}
    {card("", table(["订单号", "车辆", "门店", "租客", "租期", "租金", "押金", "状态"], [
        ['<span class="mono">YT202611080001</span>', "云途 C6", "杭州西溪", "陈晓", "11-08 → 11-12", "¥3,520.00", "¥5,000.00", '<span class="tag gold">租用中</span>'],
        ['<span class="mono">YT202611080002</span>', "云途 T5", "杭州西溪", "林墨", "11-08 → 11-10", "¥1,240.00", "¥3,000.00", '<span class="tag pri">待取车</span>'],
        ['<span class="mono">YT202611070003</span>', "牧野 A4", "安吉山谷", "周宜", "11-07 → 11-11", "¥3,840.00", "¥6,000.00", '<span class="tag gold">租用中</span>'],
        ['<span class="mono">YT202611050004</span>', "云途 C6", "杭州西溪", "赵启", "11-05 → 11-07", "¥1,760.00", "¥5,000.00", '<span class="tag ok">已结算</span>'],
        ['<span class="mono">YT202611030005</span>', "远行者 B8", "莫干山", "孙岚", "11-03 → 11-06", "¥3,840.00", "¥8,000.00", '<span class="tag info">已取消</span>'],
    ], {5: "right", 6: "right"}), flush=True)}
    {pager(87)}''',
)

BODY["platform-deposits"] = (
    "PLATFORM",
    f'''{kpis([
        ("冻结押金总额", "34,000", "元", "9 笔在途", "warn", ICON("deposit")),
        ("今日可释放", "6,000", "元", "2 笔满 30 天", "ok", ICON("audit")),
        ("本月已释放", "68,400", "元", "21 笔", "ok", ICON("wallet")),
        ("争议押金", "1", "笔", "租客对损伤定责有异议", "danger", ICON("violation")),
    ])}
    <div class="mt16">{card("押金释放", toolbar(
        [("状态", "select", ["全部", "冻结中", "待释放", "已释放", "有争议"]),
         ("订单号", "text", "输入订单号")],
        '<button class="btn pri">批量释放到期押金</button>'))}
    {card("", table(["订单号", "租客", "门店", "押金", "还车时间", "违章释放日", "剩余天数", "状态", "操作"], [
        ['<span class="mono">YT202611070003</span>', "周宜", "安吉山谷", "¥6,000.00", "2026-11-11", "2026-12-11", "30 天", '<span class="tag warn">待释放</span>', '<span class="btn link">查看</span>'],
        ['<span class="mono">YT202611080001</span>', "陈晓", "杭州西溪", "¥5,000.00", "—", "2026-12-12", "—", '<span class="tag gold">冻结中</span>', '<span class="btn link">查看</span>'],
        ['<span class="mono">YT202610250002</span>', "林墨", "莫干山", "¥3,000.00", "2026-10-28", "2026-11-27", "已到期", '<span class="tag ok">已释放</span>', '<span class="btn link">凭证</span>'],
        ['<span class="mono">YT202610180008</span>', "何夕", "杭州西溪", "¥5,000.00", "2026-10-20", "2026-11-19", "已到期", '<span class="tag danger">有争议</span>', '<span class="btn link">介入</span>'],
    ], {3: "right"}), flush=True)}
    {pager(34)}</div>''',
)

BODY["platform-notices"] = (
    "PLATFORM",
    f'''{card("公告管理", toolbar(
        [("状态", "select", ["全部", "草稿", "已发布", "已下线"]),
         ("目标角色", "select", ["全部", "租客", "门店", "营地"])],
        '<button class="btn pri">发布公告</button>'))}
    {card("", table(["标题", "目标角色", "状态", "发布时间", "创建人", "操作"], [
        ["冬季营地水电桩维护公告（11-15 至 11-17）", "全体", '<span class="tag ok">已发布</span>', "2026-11-01 09:00", "admin", '<span class="btn link">编辑</span><span class="btn link">下线</span>'],
        ["新增山谷营地 6 个水电一体桩位", "全体", '<span class="tag ok">已发布</span>', "2026-10-28 14:20", "admin", '<span class="btn link">编辑</span><span class="btn link">下线</span>'],
        ["关于违章押金 30 天释放规则的说明", "租客", '<span class="tag ok">已发布</span>', "2026-10-20 10:05", "admin", '<span class="btn link">编辑</span><span class="btn link">下线</span>'],
        ["门店验车照片上传规范（v2）", "门店", '<span class="tag info">草稿</span>', "—", "admin", '<span class="btn link">编辑</span><span class="btn link">发布</span>'],
    ]), flush=True)}
    {pager(4, 1)}''',
)

BODY["platform-users"] = (
    "PLATFORM",
    f'''{card("用户管理", toolbar(
        [("角色", "select", ["全部", "平台", "门店", "营地", "租客"]),
         ("状态", "select", ["全部", "正常", "禁用"]),
         ("关键字", "text", "账号 / 姓名 / 手机号")],
        '<button class="btn">导出</button><button class="btn pri">新增用户</button>'))}
    {card("", table(["用户", "账号", "角色", "所属", "手机号", "最后登录", "状态", "操作"], [
        ['<div class="row"><img class="avatar-sm" src="../assets/avatar-1.jpg" alt=""><span>平台管理员</span></div>', "admin", '<span class="tag pri">平台</span>', "—", "138****0001", "2026-11-01 09:20", '<span class="tag ok">正常</span>', '<span class="btn link">编辑</span><span class="btn link">重置密码</span>'],
        ['<div class="row"><img class="avatar-sm" src="../assets/avatar-6.jpg" alt=""><span>吴迪</span></div>', "store01", '<span class="tag ok">门店</span>', "杭州西溪门店", "137****4412", "2026-11-01 08:55", '<span class="tag ok">正常</span>', '<span class="btn link">编辑</span>'],
        ['<div class="row"><img class="avatar-sm" src="../assets/avatar-7.jpg" alt=""><span>沈岚</span></div>', "camp01", '<span class="tag gold">营地</span>', "湖畔营地", "136****7781", "2026-10-31 20:10", '<span class="tag ok">正常</span>', '<span class="btn link">编辑</span>'],
        ['<div class="row"><img class="avatar-sm" src="../assets/avatar-2.jpg" alt=""><span>陈晓</span></div>', "renter01", '<span class="tag info">租客</span>', "—", "138****6621", "2026-11-01 07:40", '<span class="tag ok">正常</span>', '<span class="btn link">编辑</span>'],
        ['<div class="row"><img class="avatar-sm" src="../assets/avatar-5.jpg" alt=""><span>赵启</span></div>', "renter04", '<span class="tag info">租客</span>', "—", "135****3345", "2026-10-29 09:20", '<span class="tag danger">已禁用</span>', '<span class="btn link">启用</span>'],
    ]), flush=True)}
    {pager(46)}''',
)

BODY["platform-roles"] = (
    "PLATFORM",
    f'''{card("角色权限", '<div class="between"><span class="small muted">角色共 4 个，权限点与菜单绑定；调整后需重新登录生效</span>'
        '<button class="btn pri">新增角色</button></div>')}
    {card("", table(["角色名称", "编码", "权限点数量", "用户数", "备注", "操作"], [
        ['<span class="b">平台运营</span>', '<span class="mono">PLATFORM</span>', "42", "1", "全平台车辆审核、订单监管、系统设置", '<span class="btn link">编辑</span><span class="btn link">分配菜单</span>'],
        ['<span class="b">门店</span>', '<span class="mono">STORE</span>', "28", "6", "本店车辆、驾照核验、取还车、押金", '<span class="btn link">编辑</span><span class="btn link">分配菜单</span>'],
        ['<span class="b">营地</span>', '<span class="mono">CAMP</span>', "16", "4", "桩位管理、水电计费、营地资料", '<span class="btn link">编辑</span><span class="btn link">分配菜单</span>'],
        ['<span class="b">租客</span>', '<span class="mono">RENTER</span>', "12", "32", "选车下单、取还车、营地补能", '<span class="btn link">编辑</span><span class="btn link">分配菜单</span>'],
    ]), flush=True)}
    {two_col(card("分配菜单 · 门店（STORE）", """
      <div style="max-height:300px;overflow:auto">
      <div class="tiny muted" style="padding:6px 0">本店经营</div>
      <label class="small" style="display:block;padding:4px 0"><input type="checkbox" checked> 门店看板</label>
      <label class="small" style="display:block;padding:4px 0"><input type="checkbox" checked> 车辆管理</label>
      <div class="tiny muted" style="padding:6px 0">租前</div>
      <label class="small" style="display:block;padding:4px 0"><input type="checkbox" checked> 驾照核验</label>
      <label class="small" style="display:block;padding:4px 0"><input type="checkbox" checked> 订单与取还车</label>
      <div class="tiny muted" style="padding:6px 0">租后</div>
      <label class="small" style="display:block;padding:4px 0"><input type="checkbox" checked> 验车记录</label>
      <label class="small" style="display:block;padding:4px 0"><input type="checkbox" checked> 押金处理</label>
      </div>
      <div class="tiny muted" style="margin-top:8px">菜单管理不在此树中，按需求仅平台超级管理员可见。</div>
      <button class="btn pri" style="margin-top:12px">保存</button>"""),
      card("权限点", info_rows([
          ("车辆", "rv:read / rv:write / rv:audit"),
          ("订单", "order:read / order:pickup / order:return"),
          ("验车", "inspection:read / inspection:write"),
          ("押金", "deposit:read / deposit:refund"),
          ("桩位", "pile:read / pile:start / pile:stop"),
      ], 60)), "1.3fr 1fr")}''',
)

BODY["platform-logs"] = (
    "PLATFORM",
    f'''{card("操作日志", toolbar(
        [("模块", "select", ["全部", "车辆审核", "订单", "押金", "桩位", "系统"]),
         ("日期范围", "date", "2026-11-01"), ("操作人", "text", "账号")],
        '<button class="btn">导出</button>'))}
    {card("", table(["时间", "操作人", "模块", "操作", "请求", "IP", "耗时"], [
        ["2026-11-01 09:21:14", "admin", "车辆审核", "通过 湖畔 C2 审核", '<span class="mono tiny">PUT /api/platform/rv-audit/26</span>', "10.0.0.12", "38 ms"],
        ["2026-11-01 09:18:02", "store01", "取还车", "提交还车验车 YT202611070003", '<span class="mono tiny">POST /api/inspection</span>', "10.0.0.31", "126 ms"],
        ["2026-11-01 09:05:47", "camp01", "桩位", "启动充电 A-07", '<span class="mono tiny">POST /api/pile/start</span>', "10.0.0.44", "22 ms"],
        ["2026-11-01 08:58:31", "renter01", "订单", "创建订单 YT202611080001", '<span class="mono tiny">POST /api/order</span>', "10.0.0.88", "94 ms"],
        ["2026-10-31 20:12:09", "admin", "押金", "释放押金 YT202610250002", '<span class="mono tiny">PUT /api/platform/deposits/12/release</span>', "10.0.0.12", "57 ms"],
        ["2026-10-31 19:40:55", "store01", "驾照核验", "驳回 赵启 驾照", '<span class="mono tiny">PUT /api/store/licenses/4/audit</span>', "10.0.0.31", "31 ms"],
    ]), flush=True)}
    {pager(1284)}''',
)

# ============ 个人中心 ============
BODY["account"] = (
    "STORE",
    f'''{two_col(card("个人资料", f"""
      <div class="row" style="gap:18px;margin-bottom:18px">
        <img src="../assets/avatar-1.jpg" style="width:76px;height:76px;border-radius:50%;object-fit:cover" alt="">
        <div><div class="b" style="font-size:15px">演示账号</div>
          <div class="tiny muted" style="margin-top:4px">门店 · 杭州西溪门店</div>
          <button class="btn sm" style="margin-top:8px">更换头像</button></div>
      </div>
      <div class="field"><label>真实姓名</label><input class="input" value="吴迪"></div>
      <div class="field"><label>手机号</label><input class="input" value="137****4412"></div>
      <div class="field"><label>登录账号</label><input class="input" value="store01" disabled></div>
      <button class="btn pri">保存资料</button>"""),
      card("修改密码", f"""
      <div class="field"><label>原密码</label><input class="input" type="password" placeholder="请输入原密码"></div>
      <div class="field"><label>新密码</label><input class="input" type="password" placeholder="至少 6 位"></div>
      <div class="field"><label>确认新密码</label><input class="input" type="password" placeholder="再次输入"></div>
      <button class="btn pri">保存新密码</button>
      <div class="tiny muted" style="margin-top:12px">修改成功后需要重新登录。</div>"""),
      "1.2fr 1fr")}''',
)


# ---------------------------------------------------------------- 索引页
def index_page():
    rows = []
    for f in sorted(PAGES.glob("*.html")):
        name = f.stem
        rows.append(f'<a class="rv-card" href="pages/{f.name}" style="padding:14px 16px;display:block">'
                    f'<div class="tiny muted">{name}</div><div class="tt" style="margin-top:4px">{name}</div></a>')
    return f'''<!DOCTYPE html>
<html lang="zh-CN"><head><meta charset="utf-8"><title>云途房车 · 设计稿索引</title>
<link rel="stylesheet" href="assets/app.css"></head>
<body><div class="wrap logo">
<div class="row" style="gap:12px;margin-bottom:6px">
  <span style="width:38px;height:38px;border-radius:11px;background:#2b4c7e;color:#f0c485;display:grid;place-items:center;font-size:17px">途</span>
  <div><h1 style="margin:0;font-size:20px">云途房车 · 房车租赁与营地水电桩管理系统</h1>
    <div class="tiny muted" style="margin-top:4px">设计稿索引 · NEW-038 · 共 {len(list(PAGES.glob("*.html")))} 页 · 主色 #2B4C7E / 辅色 #D9A24A</div></div>
</div>
<div class="grid g4" style="margin-top:20px">{"".join(rows)}</div>
</div></body></html>'''


# ---------------------------------------------------------------- 输出
def main():
    for name, (role, body) in BODY.items():
        if name == "login":
            html = f'''<!DOCTYPE html>
<html lang="zh-CN"><head><meta charset="utf-8"><title>登录 · 云途房车</title>
<link rel="stylesheet" href="../assets/app.css"></head><body>{body}</body></html>'''
        else:
            html = shell(role, "/" + name.replace("-", "/", 1), f"云途 / {name}", body, name)
        (PAGES / (name + ".html")).write_text(html, encoding="utf-8")
    (ROOT / "index.html").write_text(index_page(), encoding="utf-8")
    print("pages:", len(list(PAGES.glob("*.html"))))


if __name__ == "__main__":
    main()
