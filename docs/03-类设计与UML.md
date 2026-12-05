# 03 · 类设计与 UML

> 本文给出系统的静态结构，内容依次为：包、实体与枚举、DTO、DAO、规则类、Service、Web 层、启动装配和设计模式。业务流程的时序图见 [01 文档](01-总体架构与前后端逻辑.md)第 3、5 节，这里不再重复。
> 类图里省略了所有 getter / setter。字段与数据库列的对应关系，见 [02 文档](02-数据库设计与E-R图.md)第 5 节的数据字典。

---

## 1 包结构与依赖规则

```mermaid
flowchart TB
  subgraph web["com.hr.web"]
    filter["filter<br/>AuthFilter · CsrfFilter"]
    ctrl["auth · me · hr · mgr<br/>BaseServlet + 20 个 Servlet"]
  end
  boot["com.hr.bootstrap<br/>AppBootstrap · AppContext"]
  svc["com.hr.service<br/>13 个 Service"]
  rule["com.hr.service.rule<br/>6 个纯计算类"]
  dao["com.hr.dao<br/>18 个 DAO"]
  sup["com.hr.dao.support<br/>Db · Jdbc · RowMapper · SqlWork"]
  model["com.hr.model<br/>entity · enums · dto"]
  ex["com.hr.exception"]
  util["com.hr.util"]
  boot --> svc
  boot --> dao
  ctrl --> svc
  filter --> svc
  svc --> rule
  svc --> dao
  dao --> sup
  ctrl --> model
  svc --> model
  rule --> model
  dao --> model
  ctrl --> util
  svc --> util
  svc --> ex
```

| 规则 | 说明 |
| --- | --- |
| Web 层只依赖 Service | Servlet 和 Filter 不能直接调用 DAO（AuthFilter 复核账号时也走 `AuthService.isActive`） |
| Service 不依赖 Servlet API | 不出现 `jakarta.servlet.*`，身份通过 `LoginUser` 参数传进来 |
| rule 包只依赖 model | 不访问数据库、不依赖其他 Service，所以可以直接写 JUnit 测试 |
| DAO 不开事务 | 所有 DAO 方法的第一个参数都是 `Connection`，事务边界由 Service 通过 `Db.tx` 控制 |
| 不允许循环依赖 | Service 之间只能单向调用（例如 `SalaryService → PackageService`，反向不行） |

---

## 2 领域模型（entity + enums）

### 2.1 组织、档案与绩效

```mermaid
classDiagram
  direction LR
  class Department {
    -int id
    -String name
  }
  class Employee {
    -int empNo
    -String name
    -Gender gender
    -LocalDate birthDate
    -String nativePlace
    -Education education
    -String school
    -String major
    -String phone
    -String email
    -String address
    -String emergencyContact
    -String emergencyPhone
    -String selfIntro
    -int deptId
    -String position
    -String levelCode
    -LocalDate hireDate
    -EmpStatus status
    -boolean infoLocked
    +isActive() boolean
  }
  class UserAccount {
    -int id
    -int empNo
    -String username
    -String passwordHash
    -Role role
    -boolean enabled
    -boolean mustChangePwd
    -LocalDateTime lastLoginAt
  }
  class WorkHistory {
    -int id
    -int empNo
    -String company
    -String position
    -LocalDate startDate
    -LocalDate endDate
    -String description
  }
  class JobLevel {
    -String code
    -Track track
    -int rankOrder
    -String title
    -BigDecimal salaryMin
    -BigDecimal salaryMid
    -BigDecimal salaryMax
    +contains(BigDecimal base) boolean
    +cr(BigDecimal base) BigDecimal
  }
  class PerfCycle {
    -int id
    -String name
    -LocalDate startDate
    -LocalDate endDate
    -CycleStatus status
  }
  class Achievement {
    -int id
    -int empNo
    -int cycleId
    -String title
    -String detail
    -AchievementStatus status
    -Integer reviewedBy
    -LocalDateTime reviewedAt
    -String reviewComment
  }
  class PerfRating {
    -int id
    -int cycleId
    -int empNo
    -String grade
    -String calibNote
    -int ratedBy
  }
  class GradeConfig {
    -String grade
    -Bucket bucket
    -int score
    -BigDecimal bonusCoef
    -String label
  }
  Department "1" <-- "0..*" Employee : deptId
  JobLevel "1" <-- "0..*" Employee : levelCode
  Employee "1" -- "1" UserAccount : empNo
  Employee "1" *-- "0..*" WorkHistory : 弱实体
  Employee "1" -- "0..*" Achievement : 提交
  PerfCycle "1" -- "0..*" Achievement : 所属周期
  Employee "1" -- "0..*" PerfRating : 被定档
  PerfCycle "1" -- "0..*" PerfRating : 定档周期
  GradeConfig "1" <-- "0..*" PerfRating : grade
```

### 2.2 薪酬、奖励与离职

```mermaid
classDiagram
  direction LR
  class Employee
  class Salary {
    -int empNo
    -BigDecimal baseMonthly
    -BigDecimal monthsPerYear
    -BigDecimal allowance
    -int version
    +annualCash() BigDecimal
  }
  class SalaryChange {
    -int id
    -int empNo
    -ChangeType changeType
    -Integer cycleId
    -BigDecimal oldBase
    -BigDecimal newBase
    -String oldLevel
    -String newLevel
    -BigDecimal oldAllowance
    -BigDecimal newAllowance
    -BigDecimal oldMonths
    -BigDecimal newMonths
    -BigDecimal raisePct
    -String reason
    -int operatorEmpNo
    -LocalDate effectiveDate
  }
  class SalaryBudget {
    -int id
    -int deptId
    -int cycleId
    -BigDecimal totalAmount
    -BigDecimal usedAmount
    +remaining() BigDecimal
    +usedRatio() BigDecimal
  }
  class MeritCell {
    -Bucket bucket
    -CrZone crZone
    -BigDecimal minPct
    -BigDecimal maxPct
    +contains(BigDecimal pct) boolean
  }
  class SpecialReward {
    -int id
    -int empNo
    -RewardType type
    -BigDecimal amount
    -BigDecimal suggestedAmount
    -RewardStatus status
    -Integer sourceCycleId
    -String reason
    -int createdBy
    -Integer grantedBy
    -LocalDateTime grantedAt
  }
  class StockGrant {
    -int id
    -int rewardId
    -LocalDate grantDate
    -int shares
    -BigDecimal pricePerShare
    -int vestYears
  }
  class Resignation {
    -int id
    -int empNo
    -ResignType type
    -LocalDate lastDay
    -String reason
    -Rehire rehire
    -BigDecimal serviceN
    -BigDecimal avgMonthly
    -BigDecimal baseUsed
    -boolean capped
    -int multiplier
    -BigDecimal noticePay
    -BigDecimal compensation
    -int handledBy
    +getCertNo() String
  }
  Employee "1" -- "1" Salary : 当前薪酬
  Employee "1" -- "0..*" SalaryChange : 快照日志
  Employee "1" -- "0..*" SpecialReward : 获奖
  SpecialReward "1" *-- "0..1" StockGrant : 兑现为
  Employee "1" -- "0..1" Resignation : 离职
```

`sys_config` 没有对应的实体类，由 `ConfigService` 读成 `Map<String,String>` 后提供带类型的 getter。

### 2.3 枚举

```mermaid
classDiagram
  direction LR
  class Role {
    <<enumeration>>
    MANAGER
    HR
    EMPLOYEE
  }
  class EmpStatus {
    <<enumeration>>
    ACTIVE
    RESIGNED
  }
  class CycleStatus {
    <<enumeration>>
    OPEN
    CALIBRATING
    CLOSED
    +canMoveTo(CycleStatus next) boolean
  }
  class AchievementStatus {
    <<enumeration>>
    PENDING
    CONFIRMED
    REJECTED
  }
  class ChangeType {
    <<enumeration>>
    ONBOARD
    ADJUST
    PROMOTION
    PAY_ITEMS
  }
  class Bucket {
    <<enumeration>>
    HIGH
    MID
    LOW
  }
  class CrZone {
    <<enumeration>>
    LOW
    MID
    HIGH
    +of(BigDecimal cr)$ CrZone
  }
  class RewardType {
    <<enumeration>>
    CASH
    BONUS
    STOCK
  }
  class RewardStatus {
    <<enumeration>>
    DRAFT
    GRANTED
    CANCELLED
  }
  class ResignType {
    <<enumeration>>
    RESIGN
    MUTUAL
    CONTRACT_END
    LAYOFF_NOTICED
    LAYOFF_NO_NOTICE
    ILLEGAL
    -String label
    -int multiplier
    -boolean noticePay
    +getLabel() String
    +getMultiplier() int
    +isNoticePay() boolean
  }
  class Rehire {
    <<enumeration>>
    YES
    NO
    TBD
  }
```

另有 4 个简单枚举：`Gender {M, F}`、`Education {COLLEGE, BACHELOR, MASTER, DOCTOR, OTHER}`、`Track {P, M}`、`TimelineKind {WORK, HIRE, RAISE, PROMOTION, RATING, REWARD, ANNIV}`。每个需要在页面上显示中文的枚举都提供 `getLabel()`，JSP 里写 `${x.type.label}` 即可取到。

---

## 3 DTO / 视图对象（`model.dto`）

| 类 | 用途 | 关键字段 | 对应 |
| --- | --- | --- | --- |
| `LoginUser`（Serializable） | session 中的身份 | accountId、empNo、name、role、deptId、mustChangePwd；`isManager()`、`isHr()` | 全局 |
| `ProfileForm` | 个人信息表单 | 7 个锁定字段 + 6 个可维护字段 | R1 R3 |
| `CreateUserCmd` | 新建用户 | name、deptId、position、levelCode、hireDate、role、username、baseMonthly、allowance、monthsPerYear | R2 |
| `AdjustCmd` | 调薪 | empNo、newBase、newLevel、reason、expectedVersion | F1 |
| `PayItemsCmd` | 薪酬构成 | empNo、allowance、monthsPerYear、reason、expectedVersion | HR 维护薪酬构成 |
| `RateCmd` + `RatingItem` | 定档 | cycleId、scopeDeptId、items（empNo、grade）、note | F2 |
| `CashRewardCmd` / `StockGrantCmd` | 发奖 | empNo、amount 或 shares + price + grantDate、reason | R6 F3 |
| `OffboardCmd` | 离职 | empNo、type、lastDay、rehire、reason | F5 |
| `DeskView` / `CandidateRow` | 调薪台 / 调薪候选 | 见下方类图 | D F1 |
| `CalibrationView` / `CalibrationRow` / `Distribution` | 校准页 | rows（工号、姓名、已确认数、业绩摘要、等级、可否定档、原因）；分布 | F2 |
| `PackageView` / `PayItem` / `VestingEvent` / `YearTotal` | 我的总包 | 构成、归属计划（日期、股数、状态）、历年总包 | F3 |
| `TimelineEvent` / `Badge` | 时间轴 / 勋章 | date、kind、title、detail；name、years、lit、daysLeft | F4 |
| `AnalyticsData` / `Series` | 分析 | 结构与 01 文档 5.9 节的 JSON 一致 | R8 |
| `SeveranceInput`（record） / `SeveranceResult` | 补偿 | 见下方类图 | F5 |
| `MonthlyPay` / `CurvePoint` | PayHistory 的输出 | yearMonth、base、allowance、months；date、value | 公共 |
| `PdfFile` | PDF 输出 | fileName、content（byte 数组） | R5 F5 |
| 各类 `XxxRow` | 列表行（联表结果） | `PendingAchievementRow`、`ResignedRow`、`UserRow`、`PayItemRow`、`RewardRow`、`EmployeeRow` | 列表页 |

```mermaid
classDiagram
  direction LR
  class DeskView {
    -Employee employee
    -Salary salary
    -JobLevel level
    -List~JobLevel~ levels
    -PerfCycle reviewCycle
    -PerfRating rating
    -Bucket bucket
    -BigDecimal cr
    -CrZone crZone
    -MeritCell suggestion
    -SalaryBudget budget
    -List~SalaryChange~ history
    -List~PerfRating~ recentRatings
    -PackageView packageSummary
    -String pageJson
  }
  class SeveranceResult {
    -BigDecimal rawN
    -BigDecimal serviceN
    -BigDecimal avgMonthly
    -BigDecimal capLine
    -boolean capped
    -BigDecimal baseUsed
    -int multiplier
    -BigDecimal noticePay
    -BigDecimal compensation
    -List~String~ steps
  }
  class Distribution {
    -int total
    -Map counts
    -Map actual
    -Map target
    -Map deviation
    +isFlagged(Bucket b) boolean
    +isAnyFlagged() boolean
  }
  class PackageView {
    -int year
    -List~PayItem~ composition
    -BigDecimal total
    -List~VestingEvent~ vesting
    -List~YearTotal~ yearly
  }
  DeskView o-- PackageView : 折叠区
  DeskView o-- MeritCell : 建议区间
  DeskView o-- SalaryBudget : 预算
```

**JavaBean 与 record 怎么选**：Tomcat 10.1 自带的是 EL 5.0，它只认 `getXxx()` 形式的属性，不认 record 的 `xxx()` 访问器。所以凡是要在 JSP 里用 `${}` 访问的类，一律写成带 getter 的 JavaBean。只在 Java 内部传递的计算入参（如 `SeveranceInput`、`AdjustCheck`）可以用 record。

---

## 4 数据访问层

### 4.1 基础设施

```mermaid
classDiagram
  direction LR
  class Db {
    <<utility>>
    -DataSource ds$
    +init(DataSource ds)$ void
    +read(SqlWork~T~ work)$ T
    +tx(SqlWork~T~ work)$ T
  }
  class SqlWork~T~ {
    <<interface>>
    +run(Connection c) T
  }
  class RowMapper~T~ {
    <<interface>>
    +map(ResultSet rs) T
  }
  class Jdbc {
    <<utility>>
    +list(Connection c, String sql, RowMapper~T~ m, Object... args)$ List~T~
    +one(Connection c, String sql, RowMapper~T~ m, Object... args)$ Optional~T~
    +update(Connection c, String sql, Object... args)$ int
    +insert(Connection c, String sql, Object... args)$ long
    -bind(PreparedStatement ps, Object... args)$ void
  }
  class DataAccessException
  class RuntimeException
  class EmployeeDao {
    +findByEmpNo(Connection c, int empNo) Optional~Employee~
    +findActive(Connection c, int empNo) Optional~Employee~
    +lockActive(Connection c, int empNo) Optional~Employee~
    +listActive(Connection c, Integer deptId, String keyword) List~Employee~
    +insert(Connection c, Employee e) int
    +updateAllAndLock(Connection c, int empNo, ProfileForm f) int
    +updateMutable(Connection c, int empNo, ProfileForm f) int
    +updateLevel(Connection c, int empNo, String level) int
    +markResigned(Connection c, int empNo) int
  }
  Db ..> SqlWork
  Db ..> DataAccessException
  Jdbc ..> RowMapper
  EmployeeDao ..> Jdbc
  RuntimeException <|-- DataAccessException
```

`Db` 的核心实现：

```java
public final class Db {
    private static DataSource ds;
    public static void init(DataSource dataSource) { ds = dataSource; }

    /** 只读查询：自动提交模式，用完归还连接 */
    public static <T> T read(SqlWork<T> work) {
        try (Connection c = ds.getConnection()) {
            return work.run(c);
        } catch (SQLException e) { throw new DataAccessException(e); }
    }

    /** 事务：全部成功才提交；出现任何异常先回滚，再原样抛出 */
    public static <T> T tx(SqlWork<T> work) {
        try (Connection c = ds.getConnection()) {
            c.setAutoCommit(false);
            try {
                T result = work.run(c);
                c.commit();
                return result;
            } catch (SQLException | RuntimeException e) {
                c.rollback();
                if (e instanceof RuntimeException re) throw re;   // BizException 等原样抛出
                throw new DataAccessException((SQLException) e);
            } finally {
                c.setAutoCommit(true);                              // 连接归还连接池前恢复默认
            }
        } catch (SQLException e) { throw new DataAccessException(e); }
    }
}
```

`Jdbc.bind` 负责把参数转换后再绑定到 SQL：枚举转成 `name()`，`LocalDate` / `BigDecimal` / `null` 直接用 `setObject`。Service 中的用法如下：

```java
Db.tx(c -> {
    Employee emp = employeeDao.lockActive(c, cmd.getEmpNo())
            .orElseThrow(() -> new NotFoundException("员工不存在或已离职"));
    Salary sal = salaryDao.lock(c, emp.getEmpNo()).orElseThrow();
    // …校验、扣预算、写快照…
    return null;
});
```

### 4.2 DAO 方法清单

每个方法的第一个参数都是 `Connection`，下表省略不写。“只增”表示该 DAO 不提供 update / delete 方法。

| DAO | 方法 | SQL 要点 |
| --- | --- | --- |
| DepartmentDao | `findAll()`、`findById(id)` | |
| EmployeeDao | 见 4.1 节的类图 | 列表一律查 `v_employee_active`；`lockActive` 加 `FOR UPDATE`；`updateAllAndLock` 带 `WHERE info_locked = 0` |
| UserAccountDao | `findByUsername`、`findByEmpNo`、`isActive(accountId)`、`existsUsername`、`insert`、`updatePassword(id, hash, mustChange)`、`touchLogin`、`disableByEmpNo` | `isActive` 联表 employee 判断两种状态 |
| WorkHistoryDao | `listByEmp`、`insert` | 只增 |
| SalaryDao | `find`、`lock`、`insert`、`updateBase(empNo, base, expectedVersion)`、`updatePayItems(empNo, allowance, months, expectedVersion)`、`listPayItems(deptId)` | 更新语句写成 `SET version = version + 1 … WHERE version = ?`；`listPayItems` 不查询 base 列 |
| SalaryChangeDao | `insert`、`listByEmp`、`listByEmps(empNos)` | 只增；按 `effective_date, id` 排序 |
| AchievementDao | `insert`、`listByEmp`、`listPending(reviewer, deptId, cycleId)`、`review(id, status, reviewer, comment)`、`countPendingOfEmp`、`countPendingForReviewer`、`confirmedByCycle(cycleId)`、`confirmedCounts(empNos)` | `review` 用 01 文档 5.3 节的带条件 UPDATE |
| PerfCycleDao | `findAll`、`findById`、`lock`、`findOpen`、`findLatestClosed`、`insert`、`moveStatus(id, from, to)` | `moveStatus` 带 `WHERE status = from` |
| PerfRatingDao | `find(cycleId, empNo)`、`listByCycle(cycleId, deptId)`、`upsert`、`recentClosed(empNo, n)`、`listClosedByEmps(empNos)` | 见 02 文档 7.2 节 |
| GradeConfigDao / JobLevelDao / MeritMatrixDao | `findAll()`；JobLevelDao 另有 `find(code)` | 配置表，查询结果可以缓存 |
| SalaryBudgetDao | `ensure(deptId, cycleId, ratio)`、`lock(deptId, cycleId)`、`addUsed(id, delta)`、`find(deptId, cycleId)` | 见 02 文档 7.1 节 |
| SpecialRewardDao | `insert`、`insertDraftIgnore`、`listDrafts(cycleId)`、`listByEmp`、`grantedInYear(empNo, year)`、`sumCashBetween(empNo, from, to)`、`confirmDraft(id, amount, grantedBy)`、`cancel(id)`、`cancelDraftsOf(empNo)`、`countDrafts()` | `confirmDraft` / `cancel` 带 `WHERE status = 'DRAFT'` |
| StockGrantDao | `insert`、`listByEmp(empNo)` | 通过 JOIN special_reward 取工号 |
| ResignationDao | `insert`、`findById`、`findByEmpNo`、`list(type, rehire)` | **全系统唯一可以列出离职员工的 DAO** |
| SysConfigDao | `findAll()` | |
| TimelineDao | `events(empNo)` | 只读的 UNION ALL 查询，见 02 文档 7.4 节 |

---

## 5 业务规则类（`service.rule`，纯函数）

```mermaid
classDiagram
  direction LR
  class PayHistory {
    -List~SalaryChange~ snapshots
    +of(List~SalaryChange~ changes)$ PayHistory
    +stateAt(LocalDate day) SalaryChange
    +monthly(YearMonth from, YearMonth to) List~MonthlyPay~
    +averageMonthly(LocalDate lastDay, int months) BigDecimal
    +curve() List~CurvePoint~
  }
  class MeritCalculator {
    <<utility>>
    +cr(BigDecimal base, JobLevel level)$ BigDecimal
    +suggest(Bucket bucket, CrZone zone, List~MeritCell~ matrix)$ Optional~MeritCell~
    +validate(AdjustCheck check)$ List~String~
  }
  class DistributionCalculator {
    <<utility>>
    +compute(List~Bucket~ rated, Map target, BigDecimal tolerance)$ Distribution
  }
  class SeveranceCalculator {
    <<utility>>
    +serviceN(LocalDate hire, LocalDate lastDay)$ BigDecimal
    +calculate(SeveranceInput in)$ SeveranceResult
  }
  class VestingCalculator {
    <<utility>>
    +schedule(StockGrant g, LocalDate today, LocalDate lastDay)$ List~VestingEvent~
    +vestedSharesIn(StockGrant g, int year, LocalDate lastDay)$ int
  }
  class TenureCalculator {
    <<utility>>
    +badges(LocalDate hire, LocalDate today)$ List~Badge~
    +anniversaries(LocalDate hire, LocalDate today)$ List~TimelineEvent~
  }
  SeveranceCalculator ..> PayHistory : 平均工资
  SeveranceCalculator ..> ResignType : 倍数与代通知金
  MeritCalculator ..> MeritCell : 建议区间
  MeritCalculator ..> CrZone : 区间判定
  DistributionCalculator ..> Distribution : 结果
```

| 类 | 规则来源 | 必测用例（JUnit 5） |
| --- | --- | --- |
| PayHistory | 01 文档 5.7 节 | 生效日当天取新值；跨年拼接；只有 ONBOARD 一条时的平均值 |
| MeritCalculator | 01 文档 5.4 节 | CR 恰好等于 0.90 / 1.10 时的边界；无评级时不给建议；V1–V5 各有一个反例 |
| DistributionCalculator | 01 文档 5.5 节 | 偏离恰好 5 个百分点（不标红）与 5.1 个百分点（标红）；n = 0 |
| SeveranceCalculator | 01 文档 5.10 节 | 表格中的 4 个 N 示例；6 种离职类型；封顶前后各一例 |
| VestingCalculator | 01 文档 5.7 节 | 1000 股与 1001 股的切分；2 月 29 日授予；离职后作废 |
| TenureCalculator | 01 文档 5.8 节 | 满 1 年前一天和当天；“还差 N 天” |

---

## 6 Service 层

```mermaid
classDiagram
  direction TB
  class AuthService {
    +login(String username, String password) LoginUser
    +changePassword(LoginUser me, String oldPwd, String newPwd) void
    +isActive(int accountId) boolean
  }
  class AccountAdminService {
    +listActive(Integer deptId, String keyword) List~UserRow~
    +createUser(CreateUserCmd cmd, LoginUser hr) String
    +resetPassword(int empNo, LoginUser hr) String
  }
  class ProfileService {
    +get(int empNo) Employee
    +getReadonly(int empNo) ProfileView
    +save(int empNo, ProfileForm form) void
    +listHistory(int empNo) List~WorkHistory~
    +addHistory(int empNo, WorkHistory h) void
    +listActive(Integer deptId, String keyword) List~EmployeeRow~
  }
  class AchievementService {
    +submit(int empNo, String title, String detail) void
    +listMine(int empNo) List~Achievement~
    +pendingQueue(LoginUser hr, Integer deptId, Integer cycleId) List~PendingAchievementRow~
    +review(List~Integer~ ids, boolean approve, String comment, LoginUser hr) ReviewResult
    +countMinePending(int empNo) int
    +countPendingForReviewer(LoginUser hr) int
  }
  class SalaryService {
    +candidates(LoginUser mgr, Integer deptId) List~CandidateRow~
    +loadDesk(int empNo, LoginUser mgr) DeskView
    +adjust(AdjustCmd cmd, LoginUser mgr) void
    +listPayItems(Integer deptId) List~PayItemRow~
    +updatePayItems(PayItemsCmd cmd, LoginUser hr) void
  }
  class PerfService {
    +cycles() List~PerfCycle~
    +createCycle(String name, LocalDate start, LocalDate end) void
    +moveCycle(int cycleId, CycleStatus to) void
    +calibration(int cycleId, Integer deptId, LoginUser mgr) CalibrationView
    +rate(RateCmd cmd, LoginUser mgr) void
    +generateBonusDrafts(int cycleId, LoginUser mgr) int
    +latestRatingOf(int empNo) Optional~PerfRating~
  }
  class RewardService {
    +drafts(Integer cycleId) List~RewardRow~
    +confirmDraft(int id, BigDecimal amount, LoginUser mgr) void
    +cancelDraft(int id, LoginUser mgr) void
    +grantCash(CashRewardCmd cmd, LoginUser mgr) void
    +grantStock(StockGrantCmd cmd, LoginUser mgr) void
    +history(Integer empNo) List~RewardRow~
    +countDrafts() int
  }
  class PackageService {
    +view(int empNo) PackageView
    +summary(int empNo) PackageView
  }
  class TimelineService {
    +timeline(int empNo) List~TimelineEvent~
    +badges(int empNo) List~Badge~
  }
  class AnalyticsService {
    +data(List~Integer~ empNos) AnalyticsData
  }
  class SeveranceService {
    +preview(OffboardCmd cmd, LoginUser hr) SeveranceResult
    +offboard(OffboardCmd cmd, LoginUser hr) int
    +listResigned(ResignType type, Rehire rehire) List~ResignedRow~
    +resignedDetail(int empNo) ResignedView
  }
  class PdfService {
    +resume(int empNo, boolean withHistory) PdfFile
    +separationCert(int resignationId) PdfFile
  }
  class ConfigService {
    +socialAvgWage() BigDecimal
    +budgetRatio() BigDecimal
    +bonusBaseMonths() BigDecimal
    +targetDistribution() Map
    +tolerance() BigDecimal
    +stockPrice() BigDecimal
    +companyName() String
    +reload() void
  }
  SalaryService --> PackageService
  SalaryService --> ConfigService
  AnalyticsService --> PackageService
  PerfService --> ConfigService
  RewardService --> ConfigService
  SeveranceService --> ConfigService
  PackageService --> ConfigService
  PdfService --> ConfigService
  SalaryService ..> MeritCalculator
  PerfService ..> DistributionCalculator
  PackageService ..> VestingCalculator
  TimelineService ..> TenureCalculator
  SeveranceService ..> SeveranceCalculator
```

如果把 Service 对 DAO 的依赖也画进图里，连线会乱成一团，所以改用下表列出（全部通过构造函数注入）：

| Service | 依赖的 DAO | 依赖的规则类 / 其他 Service |
| --- | --- | --- |
| AuthService | UserAccountDao、EmployeeDao | PasswordUtil |
| AccountAdminService | EmployeeDao、UserAccountDao、SalaryDao、SalaryChangeDao、JobLevelDao、DepartmentDao | PasswordUtil |
| ProfileService | EmployeeDao、WorkHistoryDao、DepartmentDao | — |
| AchievementService | AchievementDao、PerfCycleDao | — |
| SalaryService | EmployeeDao、SalaryDao、SalaryChangeDao、JobLevelDao、MeritMatrixDao、GradeConfigDao、PerfCycleDao、PerfRatingDao、SalaryBudgetDao | MeritCalculator、PayHistory、PackageService、ConfigService |
| PerfService | PerfCycleDao、PerfRatingDao、AchievementDao、GradeConfigDao、SalaryDao、SpecialRewardDao、EmployeeDao | DistributionCalculator、ConfigService |
| RewardService | SpecialRewardDao、StockGrantDao、EmployeeDao | ConfigService |
| PackageService | SalaryDao、SalaryChangeDao、SpecialRewardDao、StockGrantDao | PayHistory、VestingCalculator、ConfigService |
| TimelineService | TimelineDao、EmployeeDao | TenureCalculator |
| AnalyticsService | EmployeeDao、SalaryChangeDao、PerfCycleDao、PerfRatingDao、AchievementDao | PayHistory、PackageService |
| SeveranceService | EmployeeDao、UserAccountDao、SalaryChangeDao、SpecialRewardDao、ResignationDao、WorkHistoryDao | SeveranceCalculator、PayHistory、ConfigService |
| PdfService | EmployeeDao、WorkHistoryDao、DepartmentDao、ResignationDao | ConfigService、OpenPDF |
| ConfigService | SysConfigDao | — |

---

## 7 Web 层

```mermaid
classDiagram
  direction TB
  class HttpServlet
  class BaseServlet {
    <<abstract>>
    #app() AppContext
    #me(HttpServletRequest req) LoginUser
    #subPath(HttpServletRequest req) String
    #render(HttpServletRequest req, HttpServletResponse resp, String view) void
    #redirect(HttpServletRequest req, HttpServletResponse resp, String path) void
    #json(HttpServletResponse resp, Object data) void
    #pdf(HttpServletResponse resp, PdfFile file) void
    #flash(HttpServletRequest req, String type, String msg) void
    #service(HttpServletRequest req, HttpServletResponse resp) void
    +normalizedPath(HttpServletRequest req)$ String
    -requireAreaRole(HttpServletRequest req)$ void
  }
  HttpServlet <|-- BaseServlet
  BaseServlet <|-- LoginServlet
  BaseServlet <|-- LogoutServlet
  BaseServlet <|-- HomeServlet
  BaseServlet <|-- PasswordServlet
  BaseServlet <|-- ProfileServlet
  BaseServlet <|-- WorkHistoryServlet
  BaseServlet <|-- MyAchievementServlet
  BaseServlet <|-- PackageServlet
  BaseServlet <|-- TimelineServlet
  BaseServlet <|-- ResumePdfServlet
  BaseServlet <|-- UserAdminServlet
  BaseServlet <|-- AchievementReviewServlet
  BaseServlet <|-- PayItemServlet
  BaseServlet <|-- OffboardServlet
  BaseServlet <|-- EmployeeServlet
  BaseServlet <|-- SalaryDeskServlet
  BaseServlet <|-- CalibrateServlet
  BaseServlet <|-- RewardServlet
  BaseServlet <|-- AnalyticsServlet
  BaseServlet <|-- ResignedServlet
  class HttpFilter
  class AuthFilter {
    -AuthService auth
    #doFilter(HttpServletRequest req, HttpServletResponse resp, FilterChain chain) void
    -isAjax(HttpServletRequest req) boolean
  }
  class CsrfFilter {
    #doFilter(HttpServletRequest req, HttpServletResponse resp, FilterChain chain) void
  }
  HttpFilter <|-- AuthFilter
  HttpFilter <|-- CsrfFilter
  class AppBootstrap {
    +contextInitialized(ServletContextEvent e) void
  }
  class AppContext {
    +AuthService auth
    +AccountAdminService accounts
    +ProfileService profile
    +AchievementService achievements
    +SalaryService salary
    +PerfService perf
    +RewardService rewards
    +PackageService packages
    +TimelineService timeline
    +AnalyticsService analytics
    +SeveranceService severance
    +PdfService pdf
    +ConfigService config
    +of(ServletContext sc)$ AppContext
  }
  AppBootstrap ..> AppContext : 创建
  BaseServlet ..> AppContext : 取 Service
  AuthFilter ..> AppContext : 取 AuthService
```

- `BaseServlet.service()` 统一处理异常：`ForbiddenException` 返回 403，`NotFoundException` 返回 404，未捕获的 `BizException` 写入 flash 后跳回来源页（AJAX 请求则返回 `{ok:false}`）。需要保留表单输入的页面（个人信息、新建用户）在自己的 `doPost` 里捕获 `BizException`，回填表单后重新渲染。
- Servlet 用 `@WebServlet({"/hr/users", "/hr/users/*"})` 注解映射，`subPath()` 返回 `/new`、`/reset`、`/view` 等子路径。Filter 在 `web.xml` 中声明，以保证执行顺序：先 Auth，后 Csrf。
- `Params` 工具类负责解析并校验参数，包括 `requiredInt`、`optionalInt`、`decimal`、`date`、`enumOf`、`intList`。格式错误统一抛出 `BizException("参数格式不正确：xxx")`。

### 7.1 启动装配（组合根）

```mermaid
sequenceDiagram
  participant T as Tomcat
  participant AB as AppBootstrap
  participant J as JNDI
  participant AC as AppContext
  T->>AB: contextInitialized
  AB->>J: lookup java:comp/env/jdbc/hr
  J-->>AB: DataSource（tomcat-jdbc 连接池）
  AB->>AC: new AppContext(ds)，执行 Db.init，创建 18 个 DAO 与 13 个 Service
  AB->>T: 把 AppContext 存入 ServletContext 属性 app
  Note over T,AC: Servlet 和 Filter 在 init() 中取出 AppContext，之后只调用 Service
```

没有用 Spring，只在 `AppContext` 的构造函数里手工 new 出对象并组装，这就是一个最小的“组合根”：所有依赖关系集中在一处，便于理解和替换。

---

## 8 设计模式与约定

| 模式 / 约定 | 体现在哪里 | 作用 |
| --- | --- | --- |
| MVC | Servlet / JSP / Service + DAO | JSP 体系下的标准分层 |
| 模板方法 | `BaseServlet` | 统一处理渲染、跳转、JSON、PDF 输出和异常 |
| 服务层 + 事务脚本 | Service 方法 + `Db.tx` | 一个用例对应一个方法和一个事务 |
| DAO | `dao` 包 | 把 SQL 隔离出来，Service 里看不到 SQL |
| 策略（用枚举实现） | `ResignType`、`CrZone.of` | 补偿规则、区间判定不写 if-else 链 |
| 快照日志 | `SalaryChange` + `PayHistory` | 任一天的薪资状态都可以重建 |
| 组合根 / 手工依赖注入 | `AppContext` | 不用框架也能把层与层解耦 |
| 乐观锁 + 悲观锁 | `salary.version` + `FOR UPDATE` | 处理并发调薪和预算扣减 |
| PRG | 所有表单 | 防止刷新页面导致重复提交 |
| 防御式双重校验 | 前端提示 + Service 校验 + 数据库约束 | 见 01 文档 3.4、6.5 节 |

**编码约定**：

- 金额统一经 `Money.of(…)` 处理（保留 2 位小数，`HALF_UP`），禁止用 `double` 计算金额。
- 按主键查单条记录返回 `Optional`；列表查询查不到时返回空列表，不返回 `null`。
- 只有 `LoginUser` 会存进 session，且实现了 `Serializable`，其他对象不要放进 session。
- 类和方法用英文命名；注释和用户可见的提示用中文；提示语集中写在 Service 中，便于统一措辞。
