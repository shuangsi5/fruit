# 成烨炫 — 个人贡献说明

> 水果交易智能管理系统（软件工程课程大作业）
> 负责数据流：**DF-2 商品与库存数据流**
> 成员目录：`members/cheng/`

## 1. 我负责的内容

按课程「每人负责一条完整端到端数据流」的分工，我负责 **DF-2 商品与库存数据流**，覆盖从
「商品录入/上架 → 图片与分类归档 → 库存初始化 → 库存变动流水 → 缺货与临期损耗预警 → 商家端展示与发货履约」的完整链路。

本目录集中存放我个人的建模与文档产物，目录结构如下：

```
members/cheng/
├── README.md                            ← 本说明
├── README-个人交付包-成烨炫.md          ← 个人交付清单（详细）
├── UML图/
│   ├── DFD-0-商品与库存.drawio          ← 0 层上下文图
│   ├── DFD-1-商品与库存.drawio          ← 1 层（商品管理、库存与预警）
│   ├── DFD-2-商品管理.drawio            ← 2 层，展开商品管理
│   ├── DFD-2-库存预警.drawio            ← 2 层，展开库存与预警
│   ├── 用例图-商品与库存.drawio         ← 两个模块的用例图
│   ├── 用例图-商家端.drawio
│   ├── 活动图-库存预警.drawio
│   ├── 时序图-库存预警.drawio
│   ├── 状态图-商品.drawio
│   └── DFD-2-商品库存.drawio            ← 早期单张总览
├── 需求分析/
│   ├── 商品与库存需求陈述.md
│   └── 商家端用户故事.md
├── 系统设计/
│   └── 商品与库存设计说明.md
├── 测试/
│   └── 库存预警测试用例与执行记录.md
└── 文档/
    ├── 数据流图与用例图模型说明.md
    ├── SRS-第3.7~3.8章.md
    └── 商家端操作说明.md
```

课程作业要求的 0–2 层数据流图和用例图，说明见 `文档/数据流图与用例图模型说明.md`。图都在 `members/cheng/UML图/`。

## 2. 五类 UML 图说明

| 图 | 文件 | 主要内容 |
|---|---|---|
| 用例图 | `用例图-商家端.drawio` | 商家 / 定时任务 / 预警引擎；商品上下架、库存、预警、发货、售后、报表等用例及 include |
| 活动图 | `活动图-库存预警.drawio` | 定时扫描 → 计算三维度等级 → 四级分流 → 商家处理闭环 |
| 顺序图 | `时序图-库存预警.drawio` | 定时扫描与商家实时查询两阶段；前端/鉴权/库存服务/引擎/Job/MySQL |
| 状态图 | `状态图-商品.drawio` | 草稿→在售↔下架；并行预警等级 0~3 与临期/损耗/库存不足属性态 |
| 数据流图 | `DFD-2-商品库存.drawio` | 商家与定时任务外部实体，P2.1~P2.7，五张核心数据存储 |

- 五类图均为 **draw.io 原生 `.drawio` 格式**，可直接打开编辑。

### 如何打开 `.drawio` 图

1. draw.io Desktop：菜单「文件 → 打开 → 设备」，选择 `.drawio` 文件；
2. VS Code：安装 Draw.io Integration 插件后直接双击打开；
3. 在线：访问 <https://app.diagrams.net>，选择「打开已有的图」。

## 3. 图 ↔ 代码对应关系

DF-2 的建模产物与仓库中的实际代码一一对应（代码位于仓库标准目录，非本目录副本）：

| 图 | 对应代码（仓库路径） |
|---|---|
| 用例图 | `MerchantProductController`、`MerchantOrderController`；前端 `MerchantProductsView` / `MerchantStockView` / `MerchantOrdersView` |
| 活动图 | `RuleBasedWarningEngine.evaluate`；`InventoryWarningJob.scan`；`InventoryServiceImpl.warnings` |
| 顺序图 | Job → Engine → DB；商家 → 前端 → JWT → InventoryService → Engine |
| 状态图 | `product.status`（0/1）；`inventory.warning_level`（0~3） |
| 数据流图 | `ProductServiceImpl` / `InventoryServiceImpl` + `sql/init.sql`（product、category、product_image、inventory、inventory_log） |

前端对应：`frontend/src/views/merchant/` 下商品、库存、订单页面；接口封装见商家相关 API 模块。

## 4. 运行方式（完整工程见仓库根目录 README.md）

```bash
# 数据库：先执行建库与种子数据
mysql -u root -p < sql/init.sql

# 后端（Java 17 + Maven），预警引擎单测随构建执行
cd backend && mvn test -Dtest=RuleBasedWarningEngineTest && mvn spring-boot:run

# 前端（Node 18+）
cd frontend && npm install && npm run dev
```

演示账号：管理员 `admin`、商家 `merchant01`、用户 `user01`；密码统一 `123456`。

## 5. 说明

- 前后端代码已整理进仓库根目录的 `backend/`、`frontend/`、`sql/`（团队共用工程），本目录不再保留代码副本，避免版本分叉。
- 本目录保留我个人负责的 DF-2 建模与文档产物，便于按成员查阅与评分。
- 预警阈值、扫描开关与 cron 集中在 `backend/src/main/resources/application.yml` 的 `warning` 段配置。
