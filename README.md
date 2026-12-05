# 公司人事管理系统（hr-system）

一套面向中小型公司的**全流程人事管理系统**，覆盖「员工自助 → HR 事务 → 管理者决策」三类角色：

- **员工**：首次登录强制改密，维护个人信息（首次提交后锁定）、追加任职履历与业绩、导出简历 PDF，查看我的总包、股票归属、司龄勋章与成长时间轴；
- **HR**：新建账号与重置密码、业绩确认、维护补贴与 N 薪、办理离职（补偿计算、离职证明、账号失效）；
- **管理者**：只读员工档案、调薪决策台（预算 / 职级带宽 / 矩阵建议 / 折叠区）、绩效定档与强制分布校准、特别奖励与股票授予、分析图表、离职库。

后端是 JSP + Servlet + JDBC 的传统 Java Web 分层结构（不引入 Spring 等框架），前端用 Dart Sass 组织样式、原生 ES Module 编写交互（不依赖前端框架），数据库为 MySQL 8。系统内置一套演示数据（3 个部门、33 名员工、5 个绩效周期），导入后即可完整走通全部业务闭环。

```mermaid
flowchart LR
  B["浏览器<br/>HTML · CSS · ES Module"] --> F["AuthFilter → CsrfFilter"]
  F --> S["Servlet 控制器<br/>auth / me / hr / mgr"]
  S --> J["JSP + JSTL 视图"]
  S --> V["Service 业务层<br/>事务边界 · 权限守卫"]
  V --> R["规则计算<br/>调薪矩阵 · 分布 · 补偿 · 归属 · 司龄"]
  V --> D["DAO + JDBC"]
  D --> DB[("MySQL 8<br/>17 张表 + 1 个视图")]
```

## 技术栈

| 层 | 选型 |
| --- | --- |
| 语言 / 运行时 | Java 17 |
| Web 容器 | Tomcat 10.1（Jakarta EE 10） |
| 后端框架 | Jakarta Servlet 6.0、JSP 3.1 + JSTL 3.0（无 Spring） |
| 数据访问 | JDBC + JNDI 数据源（Tomcat 自带 tomcat-jdbc 连接池） |
| 数据库 | MySQL 8.0（utf8mb4） |
| 安全 | BCrypt 口令哈希、CSRF Token 过滤器、基于规范化路径的角色校验 |
| 其他后端库 | Gson 2.15、OpenPDF 2.0.5（简历与离职证明 PDF）、JUnit 5 |
| 前端 | Dart Sass（`@use` / `@forward` 模块化）、原生 ES Module、ECharts 6 |
| 构建 | Maven 3.9（war 打包）、npm（仅前端样式与第三方资源） |

## 目录结构

```text
hr-system/
├─ pom.xml                        Maven war 工程，产物 target/hr.war
├─ sql/                           建库、建表、配置数据、演示数据
│  ├─ 00_create_db_and_user.sql   建库建账号（root 执行一次）
│  ├─ 01_schema.sql               17 张表 + 1 个视图 + 约束
│  ├─ 02_config_data.sql          职级带宽、绩效等级、调薪矩阵、系统配置
│  ├─ 03_seed_demo.sql            演示数据（由 sql/gen/gen-seed.mjs 生成）
│  └─ 99_optional_triggers.sql    可选触发器（root 执行）
├─ src/main/java/com/hr/           后端：bootstrap / web / service / rule / dao / model
├─ src/main/webapp/               JSP 视图、标签文件、静态资源、web.xml
│  ├─ WEB-INF/jsp/                页面模板（按 auth / me / hr / mgr / error 分目录）
│  ├─ static/css/main.css         Sass 编译产物（已入库，开箱即用）
│  └─ static/js/                  core / components / pages 三层 ES Module
├─ src/test/java/com/hr/          JUnit 5 单元测试
├─ frontend/                      Node 工程：Sass 源码与第三方资源拷贝
├─ scripts/                      构建、部署、重置数据库、回归自测脚本（Windows Git Bash）
└─ docs/                         设计文档（架构、数据库、UML、视图契约、实现记录）
```

## 快速开始

### 1. 环境要求

| 组件 | 版本 |
| --- | --- |
| JDK | 17+ |
| Maven | 3.9+ |
| MySQL | 8.0+ |
| Tomcat | 10.1（Jakarta，不能使用 Tomcat 9） |
| Node.js | 18+（仅在修改前端样式/脚本时需要） |

### 2. 初始化数据库

用 root 执行一键脚本（会建库、建账号、建表并导入配置与演示数据）：

```bash
git clone https://github.com/Light-xing/hr-system.git && cd hr-system/sql
mysql -uroot -p --default-character-set=utf8mb4 < install.sql
```

数据库名 `hr_system`，应用账号 `hr_app / HrApp_2026`（连接配置见 `src/main/webapp/META-INF/context.xml`，演示口令仅用于本地环境）。
`99_optional_triggers.sql` 为可选的数据库级校验触发器，需要 root 权限，按需执行。

### 3. 构建与部署

```bash
# 后端：打包 war（JDK 17）
mvn clean package                     # 产物 target/hr.war

# 驱动：MySQL 驱动必须放在 Tomcat/lib（JNDI 数据源由容器加载）
# 下载地址：https://repo1.maven.org/maven2/com/mysql/mysql-connector-j/
cp mysql-connector-j-*.jar "$CATALINA_HOME/lib/"

# 部署并启动
cp target/hr.war "$CATALINA_HOME/webapps/"
"$CATALINA_HOME/bin/startup.sh"       # Windows：%CATALINA_HOME%\bin\startup.bat
```

浏览器打开 <http://localhost:8080/hr/login> 即可登录。

> 修改过 `frontend/scss/` 或前端脚本时，先重新构建前端：`cd frontend && npm ci && npm run build`。
> 简历与离职证明的 PDF 导出依赖中文字体 `src/main/resources/fonts/simhei.ttf`（SimHei 为 Windows 自带字体，因授权原因未入库）；在 Windows 上 `scripts/deploy.sh` 会自动从 `C:\Windows\Fonts` 拷贝，其他系统请自备可嵌入的中文字体放到该路径。

### 4. 演示账号

口令均为 `Demo@2026`。

| 用户名 | 角色 | 说明 |
| --- | --- | --- |
| mgr_zhou | 管理者 | 调薪、校准、奖励、分析、离职库 |
| mgr_wu | 管理者 | 第二位管理者（两人互相定档、调薪） |
| hr_zheng | HR | 业绩确认、新建用户、重置密码、薪酬构成、离职办理 |
| hr_wang | HR | 第二位 HR（确认 hr_zheng 本人的业绩） |
| emp_zhang | 员工 | 资料已锁定，有股票与丰富的时间轴 |
| emp_li | 员工 | 新员工：首次登录强制改密，资料尚未锁定 |
| emp_gone | 员工（已离职） | 登录提示“账号已失效” |

演示路径建议：`emp_li` 首次登录改密与档案锁定 → `hr_zheng` 确认业绩、新建用户、调整补贴 → `mgr_zhou` 校准定档、关闭周期、生成奖金、调薪（折叠区）→ `emp_zhang` 查看总包与时间轴 → `hr_zheng` 办理离职并下载证明 → `mgr_zhou` 在离职库筛选。

## 演示数据

仓库 `sql/` 内已包含完整的演示数据；同一套数据也打包为 Release 附件 **`hr-system-demo-data-1.0.0.zip`**，便于单独下载、分发或离线导入。

| 项 | 规模 |
| --- | --- |
| 部门 / 员工 | 3 个部门、33 名员工（含 1 名已离职） |
| 绩效周期 | 5 个（4 个已关闭 + 1 个进行中） |
| 调薪记录 | 123 条 |
| 业绩 / 绩效评级 | 327 条 / 122 条 |
| 奖励 / 股票授予 | 44 条 / 5 条 |

- 重新生成：`node sql/gen/gen-seed.mjs > sql/03_seed_demo.sql`
- 重置数据：重新执行 `sql/install.sql`，或在本机环境使用 `MYSQL_ROOT_PWD=... scripts/db-reset.sh`

## 开发脚本（可选）

以下脚本面向作者本机的 Windows + Git Bash 环境，换机器使用时先修改 `scripts/env.sh` 顶部的工具路径。

| 命令 | 作用 |
| --- | --- |
| `scripts/deploy.sh` | 拷贝字体 → 构建前端 → `mvn package` → 重启 Tomcat 并部署 `hr.war` |
| `scripts/sync-web.sh` | 只改 JSP / 标签 / 静态资源时直接同步到已部署目录，无需重启 |
| `scripts/db-reset.sh` | 重建表并重新导入配置与演示数据（会清空业务数据） |
| `scripts/smoke-test.sh` | 权限与回归自测（含路径绕过、搜索通配符等用例） |
| `scripts/page-check.sh` | 三种角色逐页巡检，检查状态码、内容类型与异常堆栈 |
| `scripts/e2e-demo.sh` | 端到端业务闭环演示脚本 |
| `source scripts/env.sh && mvn -q test` | 运行规则类单元测试 |

## 设计文档

完整的设计与实现记录在 [`docs/`](docs/README.md)：

| 编号 | 文档 | 内容 |
| --- | --- | --- |
| 01 | [总体架构与前后端逻辑](docs/01-总体架构与前后端逻辑.md) | 分层架构、请求生命周期、认证与权限、路由表、各模块业务规则、前端页面骨架 |
| 02 | [数据库设计与 E-R 图](docs/02-数据库设计与E-R图.md) | 概念 / 逻辑 E-R 图、数据字典、视图与约束、关键 SQL |
| 03 | [类设计与 UML](docs/03-类设计与UML.md) | 包依赖、实体与 DTO、各层类图、设计模式 |
| 04 | [代码文件划分](docs/04-代码文件划分.md) | 目录与文件职责、页面/表/需求到文件的映射、命名规范 |
| 05 | [视图契约](docs/05-视图契约.md) | JSP 输出的 DOM 结构、`data-*` 挂载点、JSON 接口（前端实现依据） |
| 06 | [实现文档](docs/06-实现文档.md) | 实际实现、事务与并发、测试与验收、与设计的差异 |
| 07 | [前端实现说明](docs/07-前端实现说明.md) | 设计系统、Sass 分层、关键交互、无障碍与验证结果 |

## 说明

- 这是一个用于学习与演示的完整项目，演示账号口令、数据库口令均为本地演示用途；部署到公网前请先修改。
- 仓库不包含构建产物（`target/`）、`node_modules/` 与中文字体文件。
