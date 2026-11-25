# 云途房车 · 设计系统（design-system.md）

> 项目：NEW-038 基于 SpringBoot + Vue 的房车租赁与营地水电桩管理系统
> 版本：v1.0（2026-11-01）｜设计稿目录：`design/pages/`
> 本文是后续 `build` 阶段的唯一视觉依据，前端 `src/styles/index.css` 的变量与本文件逐项对齐。

---

## 1. 视觉方向

**一句话**：夜宿营地的暮蓝天色（主色）+ 车灯与落日的沙金（辅色），配水泥灰白底。

- 房车旅行的情绪是"移动的家"——白天在路上、夜里在营地。选暮蓝做底，是因为它同时能承载"系统后台"的冷静和"夜晚营地"的氛围。
- 沙金只出现在**强调与可点击的落点**：当前菜单、主按钮的次要态、金额、桩位"使用中"。全屏金色会廉价，所以面积控制在 10% 以内。
- 营地侧（CAMP）换成偏暖的苔绿侧栏，让"插枪计费"这类现场操作有归属感；平台侧（PLATFORM）最冷静；租客端（RENTER）最亮、图最多。
- 圆角 10px 起，卡片阴影很轻（`0 6px 20px rgba(23,32,46,.07)`），不用厚描边。

## 2. 色彩

### 2.1 品牌色

| Token | 值 | 用途 |
|---|---|---|
| `--primary` | `#2B4C7E` | 主色：主按钮、链接、当前菜单、图表主序列 |
| `--primary-dark` | `#1C3355` | 侧栏底色、按下态 |
| `--primary-soft` | `#E8EDF6` | 主色浅底：标签、图标底 |
| `--accent` | `#D9A24A` | 辅色：金额、桩位使用中、当前菜单左侧竖条 |
| `--accent-soft` | `#FBF1DE` | 辅色浅底 |

### 2.2 语义色

| Token | 值 | 含义 |
|---|---|---|
| `--success` | `#3E8A6B` | 已完成、可租、空闲、审核通过 |
| `--warn` | `#B8801F` | 待处理、待支付、使用中、待审核 |
| `--danger` | `#C0563F` | 已取消、故障、违章、押金扣除 |
| `--steel` | `#54637A` | 次级文字、编号 |
| `--muted` | `#77839A` | 说明文字、表头 |

### 2.3 中性色

`--bg #F5F6F8`（页面底）、`--surface #FFFFFF`（卡片）、`--border #E0E4EC`（分割线）、`--text #17202E`（正文）。

### 2.4 角色主题（侧栏底色，一眼区分）

| 角色 | 侧栏底色 | 角标字 | 标签色 |
|---|---|---|---|
| 平台 PLATFORM | `#1C3355` 暮蓝 | 平 | primary |
| 门店 STORE | `#20463F` 苔绿 | 店 | success |
| 营地 CAMP | `#3A3222` 深褐 | 营 | gold |
| 租客 RENTER | 门户顶部渐变 `#16283F → #2B4C7E → #3C6597` | — | — |

### 2.5 图表色序

`#2B4C7E → #D9A24A → #3E8A6B → #B8801F → #6B7C9B → #C0563F`
同序取色，禁止在单个图表里跳序，保证多图并排时视觉连贯。

## 3. 字体阶梯

| 层级 | 字号 / 行高 | 字重 | 用途 |
|---|---|---|---|
| H1 | 28 / 38 | 600 | 门户 Hero 标题 |
| H2 | 22 / 30 | 600 | 登录页标题 |
| H3 | 15 / 22 | 600 | 卡片标题 |
| Body | 14 / 22 | 400 | 正文、表格 |
| Small | 13 / 20 | 400 | 表单标签、说明 |
| Tiny | 12 / 18 | 400 | 辅助信息、时间戳 |
| Num | 24 / 30 | 600 | KPI 数值（等宽 `ui-monospace`） |

字体族：`'PingFang SC', 'Microsoft YaHei', 'Helvetica Neue', Arial, sans-serif`；
编号、金额、桩号用等宽：`ui-monospace, Consolas, monospace`。

## 4. 间距与栅格

- 基础步长 4px，常用 8 / 10 / 12 / 16 / 18 / 24。
- 页面内边距：内容区 `18px 24px 24px`；卡片内边距 `16px 18px`。
- 栅格：`g2 / g3 / g4` 三等分与四等分，间距 14–16px。
- 后台侧栏固定 228px；顶栏 58px；卡片间距 16px。
- 表单：标签在上，间距 6px，字段之间 14px。

## 5. 圆角 / 阴影 / 层级

| Token | 值 | 用途 |
|---|---|---|
| `--radius` | 10px | 卡片、输入框分组 |
| 小圆角 | 6px | 按钮、输入框、标签 |
| 大圆角 | 12px | 业务卡片、车辆卡片 |
| `--shadow` | `0 6px 20px rgba(23,32,46,.07)` | 卡片 |
| 悬浮阴影 | `0 10px 26px rgba(23,32,46,.10)` | 门户入口卡、弹窗 |

层级：内容 1 → 顶栏/侧栏 10 → 弹窗遮罩 1000 → 消息提示 2000。

## 6. 页面清单（角色 → 页面 → 设计稿）

| 角色 | 路由 | 设计稿 | 说明 |
|---|---|---|---|
| 公共 | `/login` | `pages/login.html` | 左图右表单，四角色演示账号 |
| 租客 | `/renter/home` | `pages/renter-home.html` | Hero + 快捷入口 + 推荐车辆 |
| 租客 | `/renter/rvs` | `pages/renter-rvs.html` | 车辆列表（筛选 + 卡片 + 分页） |
| 租客 | `/renter/rv/1` | `pages/renter-rv-detail.html` | 车辆详情 + 选日期下单 |
| 租客 | `/renter/orders` | `pages/renter-orders.html` | 我的订单（状态标签 + 操作） |
| 租客 | `/renter/order/1` | `pages/renter-order-detail.html` | 订单详情：验车照片对比、押金、桩位费用 |
| 租客 | `/renter/piles` | `pages/renter-piles.html` | 营地桩位地图 + 扫码启动 |
| 租客 | `/renter/notices` | `pages/renter-notices.html` | 公告 |
| 门店 | `/store/dashboard` | `pages/store-dashboard.html` | 门店看板（6 图一屏） |
| 门店 | `/store/rvs` | `pages/store-rvs.html` | 车辆建档与档期 |
| 门店 | `/store/licenses` | `pages/store-licenses.html` | 驾照核验 |
| 门店 | `/store/orders` | `pages/store-orders.html` | 订单与取还车 |
| 门店 | `/store/inspections` | `pages/store-inspections.html` | 验车记录与损伤定责 |
| 门店 | `/store/deposits` | `pages/store-deposits.html` | 押金处理 |
| 营地 | `/camp/dashboard` | `pages/camp-dashboard.html` | 营地看板 |
| 营地 | `/camp/piles` | `pages/camp-piles.html` | 桩位管理（格子视图） |
| 营地 | `/camp/usages` | `pages/camp-usages.html` | 计费记录 |
| 营地 | `/camp/info` | `pages/camp-info.html` | 营地资料 |
| 平台 | `/platform/dashboard` | `pages/platform-dashboard.html` | 平台总览（7 图一屏） |
| 平台 | `/platform/rv-audit` | `pages/platform-rv-audit.html` | 车辆审核 |
| 平台 | `/platform/insurance` | `pages/platform-insurance.html` | 保险到期管理 |
| 平台 | `/platform/violations` | `pages/platform-violations.html` | 违章处理 |
| 平台 | `/platform/orders` | `pages/platform-orders.html` | 订单监管 |
| 平台 | `/platform/deposits` | `pages/platform-deposits.html` | 押金释放 |
| 平台 | `/platform/notices` | `pages/platform-notices.html` | 公告 |
| 平台 | `/platform/users` | `pages/platform-users.html` | 用户管理 |
| 平台 | `/platform/roles` | `pages/platform-roles.html` | 角色权限 / 分配菜单 |
| 平台 | `/platform/logs` | `pages/platform-logs.html` | 操作日志 |
| 公共 | `/account` | `pages/account.html` | 个人信息（头像 / 资料 / 改密） |

## 7. 状态色映射（前后端统一）

| 业务状态 | 取值 | 文案 | 颜色 |
|---|---|---|---|
| 订单 `rv_order.status` | 0 待支付 | 待支付 | warn |
| | 1 待取车 | 待取车 | pri |
| | 2 租用中 | 租用中 | gold |
| | 3 已还车 | 已还车 | ok |
| | 4 已结算 | 已结算 | ok |
| | 5 已取消 | 已取消 | info |
| 车辆 `rv.status` | 1 可租 / 2 租出 / 3 维修 / 4 待审核 | 可租 / 已租出 / 维修中 / 待审核 | ok / gold / danger / warn |
| 桩位 `camp_pile.status` | 0 空闲 / 1 使用中 / 2 故障 | 空闲 / 使用中 / 故障 | ok / gold / danger |
| 驾照 `driver_license.audit_status` | 0 待审 / 1 通过 / 2 驳回 | 待审核 / 已通过 / 已驳回 | warn / ok / danger |
| 违章 `violation.status` | 0 待处理 / 1 已扣款 / 2 已申诉 | 待处理 / 已扣款 / 申诉中 | warn / danger / info |

## 8. 可访问性与细节

- 正文对比度 ≥ 4.5:1（`#17202E` on `#FFFFFF` 约 14:1）。
- 可点击元素最小 28×28，表格行操作按钮统一 `btn sm`。
- 金额右对齐、等宽；日期统一 `YYYY-MM-DD`；时间统一 `YYYY-MM-DD HH:mm:ss`。
- 空列表不做"暂无数据"大字，统一 `.empty` 灰色 13px 居中。
- 所有图片走本地 `/uploads/`，列表图统一 4:3 裁切，禁止拉伸变形。
