# 陈弘辉 — 个人贡献说明

> 水果交易智能管理系统（软件工程课程大作业）
> 负责数据流：**DF-4 平台治理与报表数据流**
> 成员目录：`members/chh/`

## 1. 我负责的内容

按课程「每人负责一条完整端到端数据流」的分工，我负责 **DF-4 平台治理与报表数据流**，覆盖从
「商家入驻资料 → 资质审核 → 用户账号管理 → 投诉受理与处理 → 售后申诉/超时平台介入 → 多源数据聚合 → 销售报表与平台总览展示」的完整链路。

对应需求：FR-ADM-01~FR-ADM-04（分工文档 FR-10.1~10.3、FR-9.1~9.2、FR-5.2~5.3），涉及 FR-ADM-07 售后时效配置、FR-ADM-08 操作留痕。

本目录集中存放我个人的建模与文档产物，目录结构如下：

```
members/chh/
├── README.md                               ← 本说明
├── README-个人交付包-陈弘辉.md             ← 个人交付清单（详细）
├── UML图/                                  ← 五类 UML 图（draw.io）
│   ├── 用例图-平台端.drawio
│   ├── 活动图-售后处理.drawio
│   ├── 时序图-商家审核.drawio
│   ├── 状态图-售后.drawio
│   ├── DFD-0-顶层图.drawio                ← 数据流图 0 层（顶层）
│   ├── DFD-1-一层图.drawio                ← 数据流图 1 层（业务域分解）
│   ├── DFD-4-平台治理.drawio              ← 数据流图 2 层（DF-4 展开）
│   ├── 包图-平台治理.drawio              ← 实验2 结构模型
│   ├── 构件图-平台治理.drawio            ← 实验2 结构模型
│   ├── 部署图-平台治理.drawio            ← 实验2 结构模型
│   └── 类图-平台治理.drawio              ← 实验2 结构模型
├── 需求分析/
│   └── 平台端用户故事.md
├── 系统设计/
│   └── 平台治理设计说明.md
├── 测试/
│   └── 平台治理测试用例与执行记录.md
└── 文档/
    ├── SRS-第3.9~3.10章.md
    └── 平台管理端操作说明.md
```

## 2. 五类 UML 图说明

| 图 | 文件 | 主要内容 |
|---|---|---|
| 用例图 | `用例图-平台端.drawio` | 平台管理员为主参与者，商家、用户为次要参与者；审核商家资质（FR-ADM-01）、管理用户账号（FR-ADM-02）、处理投诉与平台介入（FR-ADM-03）、查看数据总览（FR-ADM-04） |
| 活动图 | `活动图-售后处理.drawio` | 用户提交售后 → 签收 7 天时效判断 → 商家 48h 处理；同意/驳回、超时自动转平台介入、用户申诉后平台裁决 |
| 顺序图 | `时序图-商家审核.drawio` | 两阶段：查询待审列表、执行审核；管理员 → 前端 Vue3 → JWT 鉴权 → 审核服务 → 商家服务 → MySQL，标注接口路径 |
| 状态图 | `状态图-售后.drawio` | 待审核(0) → 审核通过(1) → 处理中(2) → 已完成(3)；已驳回(4)、平台介入(5)；状态值与 `after_sale.status` 对齐 |
| 数据流图（0 层） | `DFD-0-顶层图.drawio` | 顶层图：整个系统视为加工“0 水果交易智能管理系统”，只画系统边界及用户、商家、平台管理员 3 个外部实体的输入/输出数据流 |
| 数据流图（1 层） | `DFD-1-一层图.drawio` | 按业务域分解为 P1 认证与用户、P2 商品与库存、P3 订单交易与售后、P4 平台治理与报表（本人 DF-4），配 D1 `sys_user`、D2 `product / inventory`、D3 `orders / after_sale`、D4 `merchant / complaint / audit_record` 四个数据存储 |
| 数据流图（2 层） | `DFD-4-平台治理.drawio` | 展开 P4：3 个外部实体、5 个处理过程（资质审核、账号管理、投诉处理、数据聚合、报表生成）、`merchant`、`audit_record`、`complaint`、`orders`、`sys_user` 等数据存储，与 1 层父子图平衡 |

- 五类图均为 **draw.io 原生 `.drawio` 格式**，可直接打开编辑。

### 实验2 结构模型图（4 张，同为 `.drawio` 原生格式）

| 图 | 文件 | 主要内容 |
|---|---|---|
| 包图 | `包图-平台治理.drawio` | `frontend/src`（router、views/admin、components、api）与 `com.fruittrade`（controller、service/impl、domain 的 vo/dto/entity/mapper、job、security、config）包划分及依赖；`api → controller` 标注 `«HTTP» /api/admin` |
| 构件图 | `构件图-平台治理.drawio` | AdminWeb、Auth、AdminAPI、Governance、AuditLog、Report、Scheduler、DataAccess 八个构件，以及 IAdminAPI、IJwtAuth、IGovernance、IAuditLog、IReport、IDataAccess 六个接口的提供/需求关系，DataAccess 经 JDBC 连 MySQL |
| 部署图 | `部署图-平台治理.drawio` | 用户终端（三端 SPA）→ Web/应用服务器（Nginx + fruit-trade-backend.jar，内含 AdminAPI/Governance·Report·AuditLog/Scheduler）→ 数据库服务器（MySQL 8 `fruit_trade_db`），缓存服务器 Redis 为可选项 |
| 类图 | `类图-平台治理.drawio` | 控制层 AdminController / AdminAfterSaleController / AdminReportController，`«interface»` MerchantService / UserService / ComplaintService / AdminAfterSaleService / ReportService，以及 Merchant、SysUser、Complaint、AuditRecord、AfterSale、Orders 六个实体及其 1:N 关联 |

> 每张图另附同名 `.png` 预览图（嵌入实验报告用）。

### 如何打开 `.drawio` 图

1. draw.io Desktop：菜单「文件 → 打开 → 设备」，选择 `.drawio` 文件；
2. VS Code：安装 Draw.io Integration 插件后直接双击打开；
3. 在线：访问 <https://app.diagrams.net>，选择「打开已有的图」。

## 3. 图 ↔ 代码对应关系

DF-4 的建模产物与仓库中的实际代码一一对应（代码位于仓库标准目录，非本目录副本）：

| 图 | 对应代码（仓库路径） |
|---|---|
| 用例图 | `controller/AdminController`、`AdminAfterSaleController`、`AdminReportController`；前端 `views/admin/MerchantAuditView`、`AdminUserView`、`ComplaintView`、`AdminAfterSaleView`、`AdminReportView`、`AdminOverviewView` |
| 活动图 | `service/impl/AdminAfterSaleServiceImpl`（`intervene`/`arbitrate`/`markTimeoutCases`）、`job/AfterSaleTimeoutJob`；商家侧 `service/impl/AfterSaleServiceImpl` |
| 顺序图 | `AdminController` → `MerchantServiceImpl.list/audit` → `AuditRecordMapper` → MySQL；前端 `api/admin.js` → 路由/侧边栏 |
| 状态图 | `after_sale.status`（0~5）；`AdminAfterSaleServiceImpl.STATUS_PLATFORM=5`；前端 `utils/enums.js` |
| 数据流图 | `ReportServiceImpl.overview/platformSales`；`MerchantServiceImpl`、`UserServiceImpl`、`ComplaintServiceImpl`；`sql/init.sql`（`merchant`、`audit_record`、`complaint`、`sys_user`、`orders`、`after_sale`） |

## 4. 运行方式（完整工程见仓库根目录 README.md）

```bash
# 数据库：先执行建库与种子数据
mysql -u root -p < sql/init.sql

# 后端（Java 17 + Maven）
cd backend && mvn spring-boot:run        # 默认 http://localhost:8080

# 前端（Node 18+）
cd frontend && npm install && npm run dev  # 默认 http://localhost:5173
```

演示账号：管理员 `admin`、商家 `merchant01`、用户 `user01`；密码统一 `123456`。

平台治理链路自测：`admin` 登录 → 商家审核（通过待审商家 id=3）→ 用户管理（禁用/启用 user03）→ 投诉处理（`CP202611200001` 处理中→关闭）→ 售后介入（`AS202611160001` 介入→裁决）→ 平台报表（近 30 天，切换按周/按月）→ 数据总览（切换 7/30/90 天）。

## 5. 说明

- 前后端代码已整理进仓库根目录的 `backend/`、`frontend/`、`sql/`（团队共用工程），本目录不再保留代码副本，避免版本分叉。
- 本目录保留我个人负责的 DF-4 建模与文档产物，便于按成员查阅与评分。
- 售后超时扫描、时限等配置集中在 `backend/src/main/resources/application.yml` 的 `after-sale` 段。
- 单元测试：`cd backend && mvn -B -o test`（DF-4 新增 `AdminAfterSaleServiceTest` 13 条、`ReportServiceImplTest` 8 条，全量 44/44 通过）。
- 团队级《部署设计》《软件部署说明书》位于 `docs/02-系统设计/部署设计.md`、`docs/04-交付文档/软件部署说明书.md`；平台治理相关部署配置见 `系统设计/平台治理设计说明.md` 第 9 节。
