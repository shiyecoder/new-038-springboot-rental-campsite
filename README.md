# 基于SpringBoot+Vue的房车租赁与营地水电桩管理系统

**项目编号** `NEW-038`  
**技术栈** Spring Boot / Vue / MySQL

需要源码、SQL 或配套资料，请通过[领取说明](https://github.com/shiyecoder/project-showcase/blob/main/GET-PROJECT.md)里的微信或抖音联系，发送「领取项目 NEW-038，基于SpringBoot+Vue的房车租赁与营地水电桩管理系统」。具体材料以回复为准。

## 项目简介

车辆档期与订单联动，取还车检查留证，营地桩位实时状态可查并按时计费，违章押金按周期释放，全程合同与保险线上化。

房车租赁涉及车辆档期、驾照核验、保险、违章押金，环节多。营地水电桩被占用、计费不清，车主到了没桩位很常见。

#### 适用角色

- **租客**　选车、下单、取还车、查看桩位。
- **门店**　车辆维护、取还车检查、押金处理。
- **平台**　车辆审核、保险、违章处理。

#### 核心功能

**车辆与订单**

- **车辆建档**　车型、床位、保险、档期。
- **驾照核验**　上传驾照，人工审核。
- **档期占用**　下单即锁，取消释放。

- **损伤定责**　对比照片判定新增损伤。

**营地桩位**

- **扫码启动**　插枪扫码开始计费。
- **费用结算**　按电量计费并计入订单。

#### 业务流程与规则

**核心业务流程**

门店录入车辆（车型、床位、保险、档期）。租客选日期下单，上传驾照，支付租金与押金。取车时双方验车拍照，记录油量与里程。行程中可查营地桩位，插枪即计费。还车验车，无异常退还押金（违章押金 30 天后释放）。如有违章或损坏，从押金扣除并出具明细。

**关键业务规则**

还车验车发现新增损伤从押金扣除，需附对比照片。违章押金在还车后 30 天释放，期间有违章则扣除。桩位使用中不可被其他订单占用。

#### 系统设计

- **分层约定**　Controller 只做参数校验与协议转换，业务规则全部落在 Service，Mapper 只负责数据访问。跨表事务在 Service 层用 @Transactional 声明，禁止在 Controller 中开启事务。

#### 业务数据

- **房车**　相关记录包括车牌、车型、核载人数、床位、日租金、押金、可租、租出、维修。
- **租车订单**　相关记录包括订单号、车辆、租客、取车、还车、租金、押金。
- **验车记录**　相关记录包括订单、取车、还车、车身照片、里程、油量百分比、发现的损伤、时间。
- **营地水电桩**　相关记录包括营地、桩号、1 电 2 水 3 水电一体、电价、空闲、使用中、故障。
- **桩位使用**　相关记录包括桩位、关联租车订单、开始、结束、用电量、费用。

#### 技术栈与数据关联

案例采用 Spring Boot、MyBatis-Plus、Vue 3、Element Plus 和 MySQL。前端按角色提供操作页面、详情和查询入口，后端集中处理数据校验和业务状态，数据库保存流程各阶段产生的记录。阅读项目时可以先用房车、租车订单、验车记录定位核心数据，再对照页面操作前后的记录变化。查看业务页面时，可以把当前状态、提交人和处理结果放在一起核对。同一条记录从办理页面进入汇总查询之后，可以继续按对应业务条件回查详情，便于解释统计结果来自哪些操作。

## 界面截图

[![项目界面 1](https://raw.githubusercontent.com/shiyecoder/project-showcase/5ad9983a76d435fe94f93edc072fbd6611e673f4/assets/project-details/new-038/01.jpg)](https://raw.githubusercontent.com/shiyecoder/project-showcase/5ad9983a76d435fe94f93edc072fbd6611e673f4/assets/project-details/new-038/01.jpg)
[![项目界面 2](https://raw.githubusercontent.com/shiyecoder/project-showcase/5ad9983a76d435fe94f93edc072fbd6611e673f4/assets/project-details/new-038/02.jpg)](https://raw.githubusercontent.com/shiyecoder/project-showcase/5ad9983a76d435fe94f93edc072fbd6611e673f4/assets/project-details/new-038/02.jpg)

[![项目界面 3](https://raw.githubusercontent.com/shiyecoder/project-showcase/5ad9983a76d435fe94f93edc072fbd6611e673f4/assets/project-details/new-038/03.jpg)](https://raw.githubusercontent.com/shiyecoder/project-showcase/5ad9983a76d435fe94f93edc072fbd6611e673f4/assets/project-details/new-038/03.jpg)
[![项目界面 4](https://raw.githubusercontent.com/shiyecoder/project-showcase/5ad9983a76d435fe94f93edc072fbd6611e673f4/assets/project-details/new-038/04.jpg)](https://raw.githubusercontent.com/shiyecoder/project-showcase/5ad9983a76d435fe94f93edc072fbd6611e673f4/assets/project-details/new-038/04.jpg)

[![项目界面 5](https://raw.githubusercontent.com/shiyecoder/project-showcase/5ad9983a76d435fe94f93edc072fbd6611e673f4/assets/project-details/new-038/05.jpg)](https://raw.githubusercontent.com/shiyecoder/project-showcase/5ad9983a76d435fe94f93edc072fbd6611e673f4/assets/project-details/new-038/05.jpg)
[![项目界面 6](https://raw.githubusercontent.com/shiyecoder/project-showcase/5ad9983a76d435fe94f93edc072fbd6611e673f4/assets/project-details/new-038/06.jpg)](https://raw.githubusercontent.com/shiyecoder/project-showcase/5ad9983a76d435fe94f93edc072fbd6611e673f4/assets/project-details/new-038/06.jpg)

[![项目界面 7](https://raw.githubusercontent.com/shiyecoder/project-showcase/5ad9983a76d435fe94f93edc072fbd6611e673f4/assets/project-details/new-038/07.jpg)](https://raw.githubusercontent.com/shiyecoder/project-showcase/5ad9983a76d435fe94f93edc072fbd6611e673f4/assets/project-details/new-038/07.jpg)
[![项目界面 8](https://raw.githubusercontent.com/shiyecoder/project-showcase/5ad9983a76d435fe94f93edc072fbd6611e673f4/assets/project-details/new-038/08.jpg)](https://raw.githubusercontent.com/shiyecoder/project-showcase/5ad9983a76d435fe94f93edc072fbd6611e673f4/assets/project-details/new-038/08.jpg)

[![项目界面 9](https://raw.githubusercontent.com/shiyecoder/project-showcase/5ad9983a76d435fe94f93edc072fbd6611e673f4/assets/project-details/new-038/09.jpg)](https://raw.githubusercontent.com/shiyecoder/project-showcase/5ad9983a76d435fe94f93edc072fbd6611e673f4/assets/project-details/new-038/09.jpg)
[![项目界面 10](https://raw.githubusercontent.com/shiyecoder/project-showcase/5ad9983a76d435fe94f93edc072fbd6611e673f4/assets/project-details/new-038/10.jpg)](https://raw.githubusercontent.com/shiyecoder/project-showcase/5ad9983a76d435fe94f93edc072fbd6611e673f4/assets/project-details/new-038/10.jpg)

### 功能要点

- 车辆与订单

- 取还车

- 营地桩位

### 演示视频

原项目包含演示视频。联系时发送「领取项目 NEW-038」，可一并询问对应视频。

[返回项目总目录](https://github.com/shiyecoder/project-showcase)
