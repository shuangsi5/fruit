# 《软件工程与 UML》大作业 —— 个人交付包

**负责人：成烨炫**  
**负责数据流：DF-2 商品与库存数据流**  
**系统：水果交易智能管理系统（三端：用户端 / 商家端 / 平台管理端）**

---

## 一、本交付包包含什么

本目录是本人（成烨炫）在大作业中承担任务的完整产出，共五部分：

1. **`UML图/`**：DF-2 的五类 UML 图，均为 **draw.io 原生 `.drawio` 格式**（可直接用 diagrams.net / VS Code 插件打开编辑）。
2. **`需求分析/`**：商家端用户故事（8 条）。
3. **`系统设计/`**：商品与库存模块设计、核心表设计、库存预警接口与规则配置。
4. **`测试/`**：库存不足、临期分级、损耗预警、发货状态流转等测试用例与执行记录。
5. **`文档/`**：SRS 第 3.7~3.8 章节选、商家端操作说明。

本人负责的 **DF-2 商品与库存数据流** 覆盖的业务链路为：

> 商品录入/上架 → 图片与分类归档 → 库存初始化 → 库存变动流水 → 缺货与临期损耗预警 → 商家端展示与发货履约  
> 涉及需求：FR-MER-02~05、FR-MER-08、FR-4.2；智能特性：临期与损耗预警（INT-WARN）。

---

## 二、目录结构

```
members/cheng/
├── UML图/
│   ├── 用例图-商家端.drawio
│   ├── 活动图-库存预警.drawio
│   ├── 时序图-库存预警.drawio
│   ├── 状态图-商品.drawio
│   └── DFD-2-商品库存.drawio
├── 需求分析/
│   └── 商家端用户故事.md
├── 系统设计/
│   └── 商品与库存设计说明.md
├── 测试/
│   └── 库存预警测试用例与执行记录.md
├── 文档/
│   ├── SRS-第3.7~3.8章.md
│   └── 商家端操作说明.md
├── README.md                         ← 个人贡献说明
└── README-个人交付包-成烨炫.md       ← 本文件
```

> 说明：DF-2 对应的代码（商家商品/库存/发货页面、商品与库存接口、规则预警引擎与每日定时扫描）已整理进仓库根目录的 `backend/`、`frontend/`、`sql/` 团队共用工程，本目录不再保留代码副本。

---

## 三、五类 UML 图说明与打开方式

| 序号 | 图名 | 文件 | 建模内容 |
|---|---|---|---|
| 1 | 用例图 | `用例图-商家端.drawio` | 商家、定时任务、预警引擎；上下架/库存/预警/发货/售后/报表及 include |
| 2 | 活动图 | `活动图-库存预警.drawio` | 扫描→三维评估→四级分流→商家处理闭环 |
| 3 | 顺序图 | `时序图-库存预警.drawio` | 定时扫描与实时查询两阶段对象消息 |
| 4 | 状态图 | `状态图-商品.drawio` | 草稿→在售↔下架；并行预警等级与属性态 |
| 5 | 数据流图 | `DFD-2-商品库存.drawio` | 外部实体、P2.1~P2.7、五类数据存储 |

### 打开 `.drawio` 文件

- **方式一**：draw.io Desktop → 打开设备上的文件
- **方式二**：VS Code 安装 Draw.io Integration 后双击预览
- **方式三**：https://app.diagrams.net → 打开已有的图

---

## 四、五张图 ↔ 代码 对应关系（重点）

| 图 | 图中关键元素 | 对应代码文件（仓库根目录下相对路径） |
|---|---|---|
| **用例图** | 商品上下架、库存、预警、发货 | `backend/.../MerchantProductController.java`；`MerchantOrderController.java`；`frontend/src/views/merchant/*` |
| **活动图** | 临期/损耗/库存不足分级与处理 | `backend/.../engine/RuleBasedWarningEngine.java`；`job/InventoryWarningJob.java` |
| **顺序图** | Job 扫描 + 商家查询 warnings | `InventoryWarningJob` → `RuleBasedWarningEngine`；`InventoryServiceImpl.warnings` |
| **状态图** | status 0/1；warning_level 0~3 | `domain/entity/Product.java`；`domain/entity/Inventory.java` |
| **数据流图** | product/category/image/inventory/log | `ProductServiceImpl`、`InventoryServiceImpl`；`sql/init.sql` |

---

## 五、与分工文档的对照

| 分工产出 | 本交付包位置 |
|---|---|
| 商家端用户故事、用例图、库存预警活动图、商品与库存 DFD | `需求分析/` + `UML图/` |
| 类图/E-R（团队总图）+ 表设计 + 预警接口设计 | `系统设计/商品与库存设计说明.md`（并引用 `docs/uml`） |
| 商家商品/库存/发货页面与接口、预警引擎与定时扫描 | 仓库 `frontend/`、`backend/`（见 README 图↔代码表） |
| 库存不足、临期、损耗、发货测试 | `测试/库存预警测试用例与执行记录.md` |
| SRS 3.7~3.8、商家端操作说明 | `文档/` |

---

撰写成员：成烨炫  
对应版本：v1.0
