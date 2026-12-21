# 《软件工程与 UML》大作业 —— 个人交付包

**负责人：陈弘辉**
**负责数据流：DF-4 平台治理与报表数据流**
**系统：水果交易智能管理系统（三端：用户端 / 商家端 / 平台管理端）**

---

## 一、本交付包包含什么

本目录是本人（陈弘辉）在大作业中承担任务的完整产出，共五部分：

1. **`UML图/`**：DF-4 的五类 UML 图（用例图、活动图、顺序图、状态图、数据流图；数据流图按 0 层、1 层、2 层分别成图），均为 **draw.io 原生 `.drawio` 格式**（可直接用 diagrams.net / VS Code 插件打开编辑）。
2. **`需求分析/`**：平台端用户故事（10 条，US-ADM-01~10）。
3. **`系统设计/`**：平台治理与报表模块设计说明——核心类、数据表、接口设计、报表聚合口径、售后介入状态机与部署配置。
4. **`测试/`**：商家审核、投诉处理、售后平台介入、越权访问、报表数据准确性等测试用例与执行记录（`UT-GOV-01~21` 单元测试 + `TC-GOV-01~22` 接口/手工用例；单元测试代码见 `backend/src/test/java/com/fruittrade/` 的 `AdminAfterSaleServiceTest`、`ReportServiceImplTest`）。
5. **`文档/`**：SRS 第 3.9~3.10 章节选、平台管理端操作说明。

本人负责的 **DF-4 平台治理与报表数据流** 覆盖的业务链路为：

> 商家入驻资料 → 资质审核 → 用户账号管理 → 投诉受理与处理 → 售后申诉/超时平台介入 → 多源数据聚合 → 平台销售报表与数据总览展示
> 涉及需求：FR-ADM-01~FR-ADM-04、FR-ADM-07、FR-ADM-08（分工文档 FR-10.1~10.3、FR-9.1~9.2、FR-5.2~5.3）。

---

## 二、目录结构

```
members/chh/
├── UML图/
│   ├── 用例图-平台端.drawio            ← 功能模型
│   ├── 活动图-售后处理.drawio          ← 功能模型（流程分支）
│   ├── 时序图-商家审核.drawio          ← 行为模型（对象交互）
│   ├── 状态图-售后.drawio              ← 行为模型（状态流转）
│   ├── DFD-0-顶层图.drawio                ← 数据模型（0 层/顶层，系统边界）
│   ├── DFD-1-一层图.drawio                ← 数据模型（1 层，业务域分解）
│   ├── DFD-4-平台治理.drawio              ← 数据模型（2 层，P4 展开：源→处理→存储→输出）
│   ├── 包图-平台治理.drawio            ← 结构模型（实验2）
│   ├── 构件图-平台治理.drawio          ← 结构模型（实验2）
│   ├── 部署图-平台治理.drawio          ← 结构模型（实验2）
│   └── 类图-平台治理.drawio            ← 结构模型（实验2）
├── 需求分析/
│   └── 平台端用户故事.md
├── 系统设计/
│   └── 平台治理设计说明.md
├── 测试/
│   └── 平台治理测试用例与执行记录.md
├── 文档/
│   ├── SRS-第3.9~3.10章.md
│   └── 平台管理端操作说明.md
├── README.md                           ← 个人贡献说明
└── README-个人交付包-陈弘辉.md         ← 本文件
```

> 说明：DF-4 对应的代码（平台审核/用户/投诉/售后介入/报表/总览页面，平台管理接口，售后超时任务，聚合报表服务）已整理进仓库根目录的 `backend/`、`frontend/`、`sql/` 团队共用工程，本目录不再保留代码副本。

---

## 三、五张 UML 图说明与打开方式

| 序号 | 图名 | 文件 | 建模内容 |
|---|---|---|---|
| 1 | 用例图 | `用例图-平台端.drawio` | 平台管理员为主参与者，商家、用户为次要参与者；审核商家资质、管理用户账号、处理投诉与平台介入、查看数据总览 4 个核心用例，对应 FR-ADM-01~04 |
| 2 | 活动图 | `活动图-售后处理.drawio` | 用户提交售后 → 7 天时效判断 → 商家 48h 处理；商家同意/驳回、超时自动转平台介入、用户申诉后平台裁决三条分支 |
| 3 | 顺序图 | `时序图-商家审核.drawio` | 管理员 → 前端 Vue3 → JWT 鉴权 → 审核服务 → 商家服务 → MySQL；分「查询待审列表」「执行审核」两阶段，标注 `GET /api/admin/merchants`、`POST /api/admin/merchants/{id}/audit` |
| 4 | 状态图 | `状态图-售后.drawio` | 待审核(0) → 审核通过(1) → 处理中(2) → 已完成(3)；已驳回(4)、平台介入(5)；含 48h 超时/申诉转入平台介入、裁决同意/拒绝的迁移 |
| 5 | 数据流图（0 层/顶层） | `DFD-0-顶层图.drawio` | 系统视为加工“0 水果交易智能管理系统”，只描述系统边界与用户、商家、平台管理员 3 个外部实体之间的输入/输出数据流 |
| 5.1 | 数据流图（1 层） | `DFD-1-一层图.drawio` | 按业务域分解为 P1 认证与用户、P2 商品与库存、P3 订单交易与售后、P4 平台治理与报表（本人 DF-4）4 个加工，及 D1 `sys_user`、D2 `product / inventory`、D3 `orders / after_sale`、D4 `merchant / complaint / audit_record` 4 个数据存储 |
| 5.2 | 数据流图（2 层） | `DFD-4-平台治理.drawio` | 展开 P4：管理员/商家/用户 3 个外部实体；5 个处理过程（资质审核、账号管理、投诉处理、数据聚合、报表生成）；`merchant`、`audit_record`、`complaint`、`orders`、`sys_user` 数据存储；最终输出审核列表、用户列表、投诉处理台与 ECharts 图表 |

### 补充：实验2 结构模型图（4 张，均为 draw.io 原生 `.drawio` 格式）

| 序号 | 图名 | 文件 | 建模内容 |
|---|---|---|---|
| 6 | 包图 | `包图-平台治理.drawio` | 前端 `frontend/src`（router、views/admin、components、api）与后端 `com.fruittrade`（controller、service 及 impl、domain 下 vo/dto/entity/mapper、job、security、config）的分层包结构，`api → controller` 经 `«HTTP» /api/admin` 调用 |
| 7 | 构件图 | `构件图-平台治理.drawio` | AdminWeb、Auth、AdminAPI、Governance、AuditLog、Report、Scheduler、DataAccess 八个构件；IAdminAPI、IJwtAuth、IGovernance、IAuditLog、IReport、IDataAccess 六个接口的提供（实线）与需求（虚线箭头）关系；DataAccess 经 JDBC 访问 MySQL 8 |
| 8 | 部署图 | `部署图-平台治理.drawio` | 用户终端（浏览器 + 三端 SPA）—HTTP/HTTPS→ Web/应用服务器（Nginx 静态资源与反向代理 + fruit-trade-backend.jar :8080，内含 AdminAPI、Governance·Report·AuditLog、Scheduler）—JDBC 3306→ 数据库服务器（MySQL 8，`fruit_trade_db`）；Redis 6+ 缓存服务器为可选节点（虚线） |
| 9 | 类图 | `类图-平台治理.drawio` | 控制层 AdminController、AdminAfterSaleController、AdminReportController；服务接口 `«interface»` MerchantService、UserService、ComplaintService、AdminAfterSaleService、ReportService（均以 `«use»` 虚线依赖）；实体 Merchant、SysUser、Complaint、AuditRecord、AfterSale、Orders 及 1:1 / 1:N 关联，附服务实现与跨表聚合说明 |

> 上述 4 张图同时保留同名 `.png` 预览（已嵌入 `实验2.docx`）。

### 打开 `.drawio` 文件

- **方式一**：draw.io Desktop → 打开设备上的文件
- **方式二**：VS Code 安装 Draw.io Integration 后双击预览
- **方式三**：https://app.diagrams.net → 打开已有的图

> 图内所有连线均使用 draw.io 正交折线（`orthogonalEdgeStyle`），文字标签独立于连线摆放，可拖动重排。

---

## 四、五张图 ↔ 代码 对应关系（重点）

| 图 | 图中关键元素 | 对应代码文件（仓库根目录下相对路径） |
|---|---|---|
| **用例图** | 商家审核、用户管理、投诉处理、数据总览、平台报表/售后介入 | 后端 `backend/src/main/java/com/fruittrade/controller/AdminController.java`、`AdminAfterSaleController.java`、`AdminReportController.java`；前端 `frontend/src/views/admin/MerchantAuditView.vue`、`AdminUserView.vue`、`ComplaintView.vue`、`AdminAfterSaleView.vue`、`AdminReportView.vue`、`AdminOverviewView.vue` |
| **活动图** | 商家同意/驳回、超时转介入、申诉裁决 | `service/impl/AdminAfterSaleServiceImpl.java`（`intervene`/`arbitrate`/`markTimeoutCases`）；`job/AfterSaleTimeoutJob.java`；`service/impl/AfterSaleServiceImpl.java`（商家侧状态约束） |
| **顺序图** | 列表查询 + 审核事务、写 `audit_record` | `AdminController.merchants/auditMerchant` → `MerchantServiceImpl.list/audit` → `MerchantMapper`、`AuditRecordMapper`、`SysUserMapper`；前端 `frontend/src/api/admin.js` |
| **状态图** | `after_sale.status` 0~5；`STATUS_PLATFORM=5` | `domain/entity/AfterSale.java`；`AdminAfterSaleServiceImpl.STATUS_PLATFORM`；`frontend/src/utils/enums.js`（售后状态 5=平台介入中）；`sql/init.sql`（`after_sale.status`） |
| **数据流图** | 审核/账号/投诉/聚合/报表 5 个处理与 5 类数据存储 | `MerchantServiceImpl`、`UserServiceImpl`、`ComplaintServiceImpl`、`ReportServiceImpl`；`sql/init.sql`（`merchant`、`audit_record`、`complaint`、`sys_user`、`orders`、`after_sale`） |

### 关键实现要点（与图一致）

- **审核状态**：`merchant.audit_status`：0 待审 / 1 通过 / 2 驳回；仅待审可审；通过后启用商家账号；写 `audit_record(biz_type=MERCHANT)`；提供审核轨迹查询。
- **投诉处理**：`complaint.status`：0 待处理 / 1 处理中 / 2 已处理 / 3 已关闭；处理说明必填；已处理/已关闭不可重复处理；写 `audit_record(biz_type=COMPLAINT)`。
- **售后平台介入**：在 DF-1 的 `after_sale.status` 上扩展 `5=平台介入中`（复用 `TINYINT`，无需改表）；48h 超时由定时任务自动转入（默认每小时扫描）；管理员可对 0/4 主动介入、对 0/4/5 裁决（同意→1、驳回→4），意见必填；写 `audit_record(biz_type=AFTER_SALE)`。
- **报表聚合**：总览与平台报表只聚合有效已支付订单（`status IN (1,2,3,5)`、未删除），口径与商家报表一致；趋势桶按日/周/月预置补 0，保证 ECharts 横轴连续。

---

## 五、DF-4 本人负责的核心代码文件清单

### 5.1 后端（`backend/src/main/java/com/fruittrade/`）

| 层次 | 文件 | 作用 |
|---|---|---|
| Controller | `controller/AdminController.java` | `/api/admin`：商家审核、审核轨迹、用户管理、投诉处理、数据总览 |
| Controller | `controller/AdminAfterSaleController.java` | `/api/admin/after-sales`：售后工作台、时限配置、介入、裁决 |
| Controller | `controller/AdminReportController.java` | `/api/admin/reports/sales`：平台销售报表 |
| Service | `service/MerchantService.java` + `impl/MerchantServiceImpl.java` | 商家审核（状态校验、启用账号、留痕）、审核列表与轨迹 |
| Service | `service/UserService.java` + `impl/UserServiceImpl.java` | 账号组合筛选、启用/禁用（禁止禁用自身） |
| Service | `service/ComplaintService.java` + `impl/ComplaintServiceImpl.java` | 投诉列表（回填投诉人/商家）、处理与留痕 |
| Service | `service/AdminAfterSaleService.java` + `impl/AdminAfterSaleServiceImpl.java` | 售后工作台、超时判定、介入、裁决、批量超时转入 |
| Service | `service/ReportService.java` + `impl/ReportServiceImpl.java` | `overview()` 数据总览、`platformSales()` 平台销售报表聚合 |
| Job | `job/AfterSaleTimeoutJob.java` | 每小时扫描超时售后单并转平台介入 |
| VO | `domain/vo/OverviewVO`、`UserStatVO`、`MerchantStatVO`、`OrderStatVO`、`AfterSaleStatVO`、`ComplaintStatVO`、`TrendPointVO`、`PlatformReportSummaryVO`、`MerchantRankVO`、`PlatformReportVO`、`AuditRecordVO`、`AdminAfterSaleVO`、`MerchantVO`、`UserVO`、`ComplaintVO` | 接口响应对象（分组统计、趋势、排行、审核轨迹、售后工作台） |
| DTO | `domain/dto/AuditDTO.java`、`UserStatusDTO.java` | 审核/处理通用请求体（`action`+`remark` 或 `status`） |
| 实体/Mapper | `Merchant`、`SysUser`、`Complaint`、`AuditRecord`、`AfterSale`、`Orders` 及对应 Mapper | 治理与聚合涉及的数据表访问 |
| 配置 | `resources/application.yml`（`after-sale` 段） | 商家处理时限、超时扫描 cron、扫描开关 |

### 5.2 前端（`frontend/src/`）

| 文件 | 作用 |
|---|---|
| `views/admin/MerchantAuditView.vue` | 商家审核列表、审核弹窗、详情 |
| `views/admin/AdminUserView.vue` | 用户账号查询与启停 |
| `views/admin/ComplaintView.vue` | 投诉处理台（标记处理中/关闭投诉） |
| `views/admin/AdminAfterSaleView.vue` | 售后介入工作台（超时提示、介入、裁决弹窗） |
| `views/admin/AdminReportView.vue` | 平台销售报表（ECharts 双轴趋势 + 商家排行 + 热销商品） |
| `views/admin/AdminOverviewView.vue` | 数据总览（6 指标卡 + 趋势图） |
| `views/admin/AdminDashboard.vue` | 平台工作台入口 |
| `api/admin.js` | 管理端接口封装（含售后介入、平台报表、审核轨迹 6 个新增接口） |
| `router/index.js` | `/admin/after-sales`、`/admin/reports` 路由 |
| `components/AppSidebar.vue` | 管理端侧边栏菜单入口 |
| `utils/enums.js` | 售后状态枚举补 `5=平台介入中` |

### 5.3 数据库（`sql/init.sql`）

DF-4 直接读写/聚合的表：

- 治理写入：`merchant`（审核状态/意见/时间）、`sys_user`（账号状态）、`complaint`（处理状态/说明/处理人/时间）、`after_sale`（扩展 `status=5` 与处理字段）、`audit_record`（三类业务留痕）。
- 报表聚合（只读）：`orders`、`order_item`、`product`（商家报表）、`inventory` 等。
- 种子数据：`admin/123456`；待审商家 id=3「待审果铺」；投诉 `CP202611200001`（待处理）、`CP202611190001`（已处理）；售后 `AS202611160001`（待审核）。

### 5.4 接口清单（DF-4）

| 方法 | 路径 | 说明 |
|---|---|---|
| GET | `/api/admin/merchants` | 商家列表（auditStatus/keyword/分页） |
| POST | `/api/admin/merchants/{id}/audit` | 商家审核（APPROVE/REJECT + 意见） |
| GET | `/api/admin/merchants/{id}/audit-records` | 商家审核轨迹 ★ |
| GET | `/api/admin/users` | 用户列表（role/status/keyword） |
| PUT | `/api/admin/users/{id}/status` | 启用/禁用账号 |
| GET | `/api/admin/complaints` | 投诉列表（status/type） |
| POST | `/api/admin/complaints/{id}/handle` | 处理投诉（PROCESS/CLOSE + 说明） |
| GET | `/api/admin/overview` | 数据总览（days，默认 30） |
| GET | `/api/admin/after-sales` | 售后工作台（status/overdueOnly/keyword） ★ |
| GET | `/api/admin/after-sales/timeout-config` | 商家处理时限配置 ★ |
| POST | `/api/admin/after-sales/{id}/intervene` | 平台主动介入 ★ |
| POST | `/api/admin/after-sales/{id}/arbitrate` | 平台裁决（APPROVE/REJECT） ★ |
| GET | `/api/admin/reports/sales` | 平台销售报表（startDate/endDate/granularity） ★ |

> 权限均为 `ADMIN`；带 ★ 的为本流新增接口，建议在《API 接口契约》第 6 章补充为 6.8~6.11。

### 5.5 单元测试（`backend/src/test/java/com/fruittrade/`）

| 文件 | 被测类 | 用例数 | 覆盖内容 |
|---|---|---|---|
| `AdminAfterSaleServiceTest.java` | `AdminAfterSaleServiceImpl` | 13 | 平台介入（0/4→5、默认/自定义备注）、裁决（APPROVE/REJECT、意见必填、结果与前置状态约束）、超时批量转入与 `audit_record` 留痕、时限配置回落 48h |
| `ReportServiceImplTest.java` | `ReportServiceImpl` | 8 | 平台销售报表汇总/趋势/商家排行/热销 TOP、DAY/WEEK/MONTH 桶与补零、缺省近 30 天、非法区间；总览六组指标与补零；商家销售报表回归 |

> 均为 JUnit 5 + Mockito 纯单测（模拟 Mapper，不依赖 MySQL），执行 `cd backend && mvn -B -o test`：**44/44 通过**（含其他成员原有 23 条），详见 `测试/平台治理测试用例与执行记录.md` 第 2 节。

---

## 六、如何运行代码

### 6.1 环境要求

- JDK 17+、Maven 3.6+、MySQL 8.0+、Node.js 18+

### 6.2 初始化数据库

```bash
mysql -u root -p < sql/init.sql
```

数据库连接配置在 `backend/src/main/resources/application.yml`，默认 `root/root`、`localhost:3306`。

### 6.3 启动后端

```bash
cd backend
mvn spring-boot:run        # 后端端口 8080，接口前缀 /api
```

### 6.4 启动前端

```bash
cd frontend
npm install
npm run dev                # 默认 http://localhost:5173
```

### 6.5 演示账号

| 角色 | 账号 | 密码 |
|---|---|---|
| 平台管理员 ADMIN | `admin` | `123456` |
| 入驻商家 MERCHANT | `merchant01`（另有 merchant02） | `123456` |
| 普通用户 USER | `user01`（另有 user02、user03） | `123456` |

### 6.6 平台治理链路自测路径

1. `admin` 登录 → 进入「商家审核」，搜索「待审果铺」（id=3）→ 审核通过，核对商家状态与账号启用。
2. 「用户管理」→ 搜索 `user03` → 禁用后尝试用 `user03` 登录（提示账号被禁用）→ 重新启用。
3. 「投诉处理」→ 对 `CP202611200001` 标记处理中 → 关闭投诉并填写处理说明。
4. 「售后介入」→ 查看 `AS202611160001`（待审核）→ 介入 → 裁决同意/驳回并填写依据；观察超时提示与「已超时 Xh」标签。
5. 「平台报表」→ 查询近 30 天，切换按日/按周/按月，核对汇总卡、趋势图、商家排行与热销商品。
6. 「数据总览」→ 切换近 7/30/90 天并刷新，核对 6 组指标与趋势图。

---

## 七、可直接写入个人报告的内容说明

> 本人（陈弘辉）负责 **DF-4 平台治理与报表数据流** 的分析、建模与实现。在需求分析阶段，绘制了**用例图**梳理平台管理员、商家与用户在商家审核、账号管理、投诉处理、数据总览等用例中的职责边界，绘制**活动图**描述售后处理流程及商家同意/驳回、48 小时超时转平台介入、用户申诉后平台裁决等异常分支，绘制 **0 层（顶层）数据流图**界定系统边界与外部实体，绘制 **1 层数据流图**按业务域分解出认证与用户、商品与库存、订单交易与售后、平台治理与报表四个加工，并把本人负责的 P4 展开为 **2 层 DFD-4**，描述外部实体、5 个处理过程（资质审核、账号管理、投诉处理、数据聚合、报表生成）与 `merchant`、`audit_record`、`complaint`、`orders`、`sys_user` 等数据存储之间的数据流向；在系统设计阶段，绘制**顺序图**刻画管理员经前端、JWT 鉴权、审核服务到商家服务与 MySQL 的查询与审核交互，绘制**状态图**定义售后单在待审核、审核通过、处理中、已完成、已驳回与平台介入之间的流转规则。在编码实现阶段，本人完成了平台管理端 Controller 与 Service（商家审核、账号启停、投诉处理、售后工作台、平台报表、数据总览）、售后超时扫描任务 `AfterSaleTimeoutJob` 与聚合报表服务 `ReportServiceImpl`，并在前端补充了售后介入、平台报表两个页面及侧边栏/路由入口；其中在 `after_sale.status` 上扩展了 `5=平台介入中` 以支撑超时自动转入与平台裁决，全过程写入 `audit_record` 留痕。上述五张图均使用 draw.io 原生格式保存，可直接打开编辑；图与代码文件的对应关系已在第四章列表中说明。

---

*本 README 同时作为个人交付清单与汇报索引使用。*

撰写成员：陈弘辉  
对应版本：v1.0
