-- ============================================================
-- 01_schema.sql —— 建库对象（17 张表 + 1 个视图）
-- 依据：docs/02-数据库设计与E-R图.md 第 5、6 节
-- 可反复执行：先删视图，再按依赖逆序删表，最后按依赖顺序建表
-- ============================================================

SET NAMES utf8mb4;
USE hr_system;
SET FOREIGN_KEY_CHECKS = 0;

DROP VIEW IF EXISTS v_employee_active;
DROP TABLE IF EXISTS resignation;
DROP TABLE IF EXISTS stock_grant;
DROP TABLE IF EXISTS special_reward;
DROP TABLE IF EXISTS merit_matrix;
DROP TABLE IF EXISTS perf_rating;
DROP TABLE IF EXISTS grade_config;
DROP TABLE IF EXISTS achievement;
DROP TABLE IF EXISTS salary_budget;
DROP TABLE IF EXISTS salary_change;
DROP TABLE IF EXISTS perf_cycle;
DROP TABLE IF EXISTS salary;
DROP TABLE IF EXISTS work_history;
DROP TABLE IF EXISTS user_account;
DROP TABLE IF EXISTS employee;
DROP TABLE IF EXISTS job_level;
DROP TABLE IF EXISTS department;
DROP TABLE IF EXISTS sys_config;

SET FOREIGN_KEY_CHECKS = 1;

-- ------------------------------------------------------------
-- 组织与账号
-- ------------------------------------------------------------

CREATE TABLE department (
  id         INT         NOT NULL AUTO_INCREMENT COMMENT '部门主键',
  name       VARCHAR(50) NOT NULL                COMMENT '部门名称',
  created_at DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (id),
  UNIQUE KEY uk_department_name (name)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='部门';

CREATE TABLE job_level (
  code       VARCHAR(8)    NOT NULL COMMENT '职级编码（P5–P8、M1–M3）',
  track      ENUM('P','M') NOT NULL COMMENT '序列：P 专业序列 / M 管理序列',
  rank_order TINYINT       NOT NULL COMMENT '全局级别序',
  title      VARCHAR(30)   NOT NULL COMMENT '职级称谓',
  salary_min DECIMAL(12,2) NOT NULL COMMENT '月薪下限',
  salary_mid DECIMAL(12,2) NOT NULL COMMENT '月薪中位值（CR 的分母）',
  salary_max DECIMAL(12,2) NOT NULL COMMENT '月薪上限',
  PRIMARY KEY (code),
  CONSTRAINT ck_job_level_band CHECK (salary_min < salary_mid AND salary_mid < salary_max)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='职级带宽（配置）';

CREATE TABLE employee (
  emp_no               INT          NOT NULL AUTO_INCREMENT COMMENT '工号（自增起点 10001）',
  name                 VARCHAR(30)  NOT NULL COMMENT '姓名，首次提交后锁定',
  gender               ENUM('M','F') NULL    COMMENT '性别，锁定',
  birth_date           DATE         NULL      COMMENT '出生日期，锁定',
  native_place         VARCHAR(50)  NULL      COMMENT '籍贯，锁定',
  education            ENUM('COLLEGE','BACHELOR','MASTER','DOCTOR','OTHER') NULL COMMENT '最高学历，锁定',
  school               VARCHAR(60)  NULL      COMMENT '毕业院校，锁定',
  major                VARCHAR(60)  NULL      COMMENT '专业，锁定',
  phone                VARCHAR(20)  NULL      COMMENT '手机号，可维护',
  email                VARCHAR(100) NULL      COMMENT '邮箱，可维护',
  address              VARCHAR(200) NULL      COMMENT '住址，可维护',
  emergency_contact    VARCHAR(30)  NULL      COMMENT '紧急联系人，可维护',
  emergency_phone      VARCHAR(20)  NULL      COMMENT '紧急联系人电话，可维护',
  self_intro           VARCHAR(1000) NULL     COMMENT '自我介绍，可维护',
  dept_id              INT          NOT NULL  COMMENT '部门',
  `position`           VARCHAR(50)  NOT NULL  COMMENT '岗位',
  level_code           VARCHAR(8)   NOT NULL  COMMENT '当前职级，只能经调薪流程变更',
  hire_date            DATE         NOT NULL  COMMENT '入职日期',
  status               ENUM('ACTIVE','RESIGNED') NOT NULL DEFAULT 'ACTIVE' COMMENT '在职状态',
  info_locked          TINYINT(1)   NOT NULL DEFAULT 0 COMMENT '锁定字段是否已提交（1 为已锁定）',
  profile_submitted_at DATETIME     NULL      COMMENT '首次提交时间',
  created_at           DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  updated_at           DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (emp_no),
  KEY idx_emp_dept_status (dept_id, status),
  CONSTRAINT fk_employee_dept_id    FOREIGN KEY (dept_id)    REFERENCES department (id),
  CONSTRAINT fk_employee_level_code FOREIGN KEY (level_code) REFERENCES job_level (code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='员工档案' AUTO_INCREMENT=10001;

CREATE TABLE user_account (
  id              INT         NOT NULL AUTO_INCREMENT COMMENT '账号主键',
  emp_no          INT         NOT NULL COMMENT '工号，与员工一对一',
  username        VARCHAR(30) NOT NULL COMMENT '登录用户名',
  password_hash   CHAR(60)    NOT NULL COMMENT 'BCrypt 口令哈希',
  role            ENUM('MANAGER','HR','EMPLOYEE') NOT NULL COMMENT '角色',
  enabled         TINYINT(1)  NOT NULL DEFAULT 1 COMMENT '是否启用，离职时置 0',
  must_change_pwd TINYINT(1)  NOT NULL DEFAULT 1 COMMENT '是否必须先改口令',
  last_login_at   DATETIME    NULL     COMMENT '最后登录时间',
  created_at      DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (id),
  UNIQUE KEY uk_user_account_username (username),
  UNIQUE KEY uk_user_account_emp_no (emp_no),
  CONSTRAINT fk_user_account_emp_no FOREIGN KEY (emp_no) REFERENCES employee (emp_no)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='登录账号';

CREATE TABLE work_history (
  id          INT          NOT NULL AUTO_INCREMENT COMMENT '经历主键',
  emp_no      INT          NOT NULL COMMENT '工号',
  company     VARCHAR(100) NOT NULL COMMENT '公司名称',
  `position`  VARCHAR(50)  NOT NULL COMMENT '职位',
  start_date  DATE         NOT NULL COMMENT '开始日期',
  end_date    DATE         NOT NULL COMMENT '结束日期',
  description VARCHAR(500) NULL     COMMENT '工作描述',
  created_at  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (id),
  KEY idx_work_history_emp_no (emp_no),
  CONSTRAINT ck_work_history_dates CHECK (start_date < end_date),
  CONSTRAINT fk_work_history_emp_no FOREIGN KEY (emp_no) REFERENCES employee (emp_no)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='曾经就职经历（只增不改）';

-- ------------------------------------------------------------
-- 薪酬与调薪
-- ------------------------------------------------------------

CREATE TABLE salary (
  emp_no         INT           NOT NULL COMMENT '工号',
  base_monthly   DECIMAL(12,2) NOT NULL COMMENT '月薪',
  months_per_year DECIMAL(3,1) NOT NULL DEFAULT 13.0 COMMENT 'N 薪（年薪月数）',
  allowance      DECIMAL(12,2) NOT NULL DEFAULT 0 COMMENT '月补贴',
  version        INT           NOT NULL DEFAULT 0 COMMENT '乐观锁版本号',
  updated_at     DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (emp_no),
  CONSTRAINT ck_salary_base_monthly CHECK (base_monthly > 0),
  CONSTRAINT ck_salary_allowance    CHECK (allowance >= 0),
  CONSTRAINT ck_salary_months       CHECK (months_per_year BETWEEN 12 AND 18),
  CONSTRAINT fk_salary_emp_no FOREIGN KEY (emp_no) REFERENCES employee (emp_no)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='当前薪酬';

CREATE TABLE perf_cycle (
  id         INT         NOT NULL AUTO_INCREMENT COMMENT '周期主键',
  name       VARCHAR(10) NOT NULL COMMENT '周期名称，如 2026H1',
  start_date DATE        NOT NULL COMMENT '开始日期',
  end_date   DATE        NOT NULL COMMENT '结束日期',
  status     ENUM('OPEN','CALIBRATING','CLOSED') NOT NULL DEFAULT 'OPEN' COMMENT '周期状态，只能单向流转',
  closed_at  DATETIME    NULL     COMMENT '关闭时间',
  PRIMARY KEY (id),
  UNIQUE KEY uk_perf_cycle_name (name),
  CONSTRAINT ck_perf_cycle_dates CHECK (start_date < end_date)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='绩效周期';

CREATE TABLE salary_change (
  id              INT           NOT NULL AUTO_INCREMENT COMMENT '调薪记录主键',
  emp_no          INT           NOT NULL COMMENT '被调薪人',
  change_type     ENUM('ONBOARD','ADJUST','PROMOTION','PAY_ITEMS') NOT NULL COMMENT '变更类型',
  cycle_id        INT           NULL     COMMENT '调薪轮次（ADJUST/PROMOTION 必填）',
  old_base        DECIMAL(12,2) NULL     COMMENT '调整前月薪（ONBOARD 为空）',
  new_base        DECIMAL(12,2) NOT NULL COMMENT '调整后月薪',
  old_level       VARCHAR(8)    NULL     COMMENT '调整前职级',
  new_level       VARCHAR(8)    NOT NULL COMMENT '调整后职级',
  old_allowance   DECIMAL(12,2) NULL     COMMENT '调整前月补贴',
  new_allowance   DECIMAL(12,2) NOT NULL COMMENT '调整后月补贴',
  old_months      DECIMAL(3,1)  NULL     COMMENT '调整前 N 薪',
  new_months      DECIMAL(3,1)  NOT NULL COMMENT '调整后 N 薪',
  raise_pct       DECIMAL(6,4)  NULL     COMMENT '涨幅（新 − 旧）÷ 旧',
  reason          VARCHAR(200)  NULL     COMMENT '调薪原因',
  operator_emp_no INT           NOT NULL COMMENT '操作人（管理者或 HR）',
  effective_date  DATE          NOT NULL COMMENT '生效日期',
  created_at      DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (id),
  KEY idx_sc_emp_date (emp_no, effective_date),
  CONSTRAINT fk_salary_change_emp_no          FOREIGN KEY (emp_no)          REFERENCES employee (emp_no),
  CONSTRAINT fk_salary_change_cycle_id        FOREIGN KEY (cycle_id)        REFERENCES perf_cycle (id),
  CONSTRAINT fk_salary_change_old_level       FOREIGN KEY (old_level)       REFERENCES job_level (code),
  CONSTRAINT fk_salary_change_new_level       FOREIGN KEY (new_level)       REFERENCES job_level (code),
  CONSTRAINT fk_salary_change_operator_emp_no FOREIGN KEY (operator_emp_no) REFERENCES employee (emp_no)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='调薪记录（只增不改，保存完整快照）';

CREATE TABLE salary_budget (
  id           INT           NOT NULL AUTO_INCREMENT COMMENT '预算主键',
  dept_id      INT           NOT NULL COMMENT '部门',
  cycle_id     INT           NOT NULL COMMENT '调薪轮次',
  total_amount DECIMAL(12,2) NOT NULL COMMENT '预算总额快照：部门月薪合计 × budget_ratio',
  used_amount  DECIMAL(12,2) NOT NULL DEFAULT 0 COMMENT '已用月度增量合计',
  created_at   DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (id),
  UNIQUE KEY uk_salary_budget_dept_id_cycle_id (dept_id, cycle_id),
  CONSTRAINT ck_salary_budget_used CHECK (used_amount >= 0 AND used_amount <= total_amount),
  CONSTRAINT fk_salary_budget_dept_id  FOREIGN KEY (dept_id)  REFERENCES department (id),
  CONSTRAINT fk_salary_budget_cycle_id FOREIGN KEY (cycle_id) REFERENCES perf_cycle (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='部门调薪预算';

-- ------------------------------------------------------------
-- 绩效、奖励与股权
-- ------------------------------------------------------------

CREATE TABLE achievement (
  id             INT          NOT NULL AUTO_INCREMENT COMMENT '业绩主键',
  emp_no         INT          NOT NULL COMMENT '提交人',
  cycle_id       INT          NOT NULL COMMENT '所属周期',
  title          VARCHAR(100) NOT NULL COMMENT '业绩标题',
  detail         VARCHAR(2000) NOT NULL COMMENT '业绩详情',
  status         ENUM('PENDING','CONFIRMED','REJECTED') NOT NULL DEFAULT 'PENDING' COMMENT '审核状态',
  reviewed_by    INT          NULL     COMMENT '确认人（HR）',
  reviewed_at    DATETIME     NULL     COMMENT '确认时间',
  review_comment VARCHAR(200) NULL     COMMENT '审核意见（驳回时必填）',
  created_at     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (id),
  KEY idx_ach_emp_cycle (emp_no, cycle_id),
  KEY idx_ach_status_cycle (status, cycle_id),
  CONSTRAINT fk_achievement_emp_no      FOREIGN KEY (emp_no)      REFERENCES employee (emp_no),
  CONSTRAINT fk_achievement_cycle_id    FOREIGN KEY (cycle_id)    REFERENCES perf_cycle (id),
  CONSTRAINT fk_achievement_reviewed_by FOREIGN KEY (reviewed_by) REFERENCES employee (emp_no)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='业绩（内容只增不改，状态单向流转）';

CREATE TABLE grade_config (
  grade      VARCHAR(2)   NOT NULL COMMENT '绩效等级（O、E+、E、M+、M、M-、I、F）',
  bucket     ENUM('HIGH','MID','LOW') NOT NULL COMMENT '所属桶',
  score      TINYINT      NOT NULL COMMENT '分值 8～1',
  bonus_coef DECIMAL(3,2) NOT NULL COMMENT '奖金系数',
  label      VARCHAR(20)  NOT NULL COMMENT '中文名',
  sort_order TINYINT      NOT NULL COMMENT '下拉框排序',
  PRIMARY KEY (grade)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='绩效等级（配置）';

CREATE TABLE perf_rating (
  id         INT         NOT NULL AUTO_INCREMENT COMMENT '定档主键',
  cycle_id   INT         NOT NULL COMMENT '所属周期',
  emp_no     INT         NOT NULL COMMENT '员工',
  grade      VARCHAR(2)  NOT NULL COMMENT '绩效等级',
  calib_note VARCHAR(300) NULL    COMMENT '校准说明（分布偏离时必填）',
  rated_by   INT         NOT NULL COMMENT '定档的管理者',
  rated_at   DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '定档时间',
  PRIMARY KEY (id),
  UNIQUE KEY uk_perf_rating_cycle_id_emp_no (cycle_id, emp_no),
  CONSTRAINT fk_perf_rating_cycle_id FOREIGN KEY (cycle_id) REFERENCES perf_cycle (id),
  CONSTRAINT fk_perf_rating_emp_no   FOREIGN KEY (emp_no)   REFERENCES employee (emp_no),
  CONSTRAINT fk_perf_rating_grade    FOREIGN KEY (grade)    REFERENCES grade_config (grade),
  CONSTRAINT fk_perf_rating_rated_by FOREIGN KEY (rated_by) REFERENCES employee (emp_no)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='绩效定档';

CREATE TABLE merit_matrix (
  bucket  ENUM('HIGH','MID','LOW') NOT NULL COMMENT '绩效桶',
  cr_zone ENUM('LOW','MID','HIGH') NOT NULL COMMENT 'CR 区间',
  min_pct DECIMAL(5,4) NOT NULL COMMENT '建议涨幅下限',
  max_pct DECIMAL(5,4) NOT NULL COMMENT '建议涨幅上限',
  PRIMARY KEY (bucket, cr_zone),
  CONSTRAINT ck_merit_matrix_pct CHECK (min_pct <= max_pct)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='调薪矩阵（配置）';

CREATE TABLE special_reward (
  id               INT           NOT NULL AUTO_INCREMENT COMMENT '奖励主键',
  emp_no           INT           NOT NULL COMMENT '获奖人',
  type             ENUM('CASH','BONUS','STOCK') NOT NULL COMMENT '奖励类型',
  amount           DECIMAL(12,2) NOT NULL COMMENT '实际金额；股票为股数 × 授予价',
  suggested_amount DECIMAL(12,2) NULL     COMMENT '系统建议额（仅 BONUS 草稿）',
  status           ENUM('DRAFT','GRANTED','CANCELLED') NOT NULL COMMENT '奖励状态',
  source_cycle_id  INT           NULL     COMMENT 'BONUS 的来源周期',
  reason           VARCHAR(200)  NOT NULL COMMENT '奖励理由',
  created_by       INT           NOT NULL COMMENT '创建人',
  granted_by       INT           NULL     COMMENT '发放人',
  granted_at       DATETIME      NULL     COMMENT '发放时间',
  created_at       DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (id),
  UNIQUE KEY uk_special_reward_emp_no_type_source_cycle_id (emp_no, type, source_cycle_id),
  KEY idx_special_reward_emp_no_status (emp_no, status),
  CONSTRAINT ck_special_reward_amount CHECK (amount > 0),
  CONSTRAINT fk_special_reward_emp_no          FOREIGN KEY (emp_no)          REFERENCES employee (emp_no),
  CONSTRAINT fk_special_reward_source_cycle_id FOREIGN KEY (source_cycle_id) REFERENCES perf_cycle (id),
  CONSTRAINT fk_special_reward_created_by      FOREIGN KEY (created_by)      REFERENCES employee (emp_no),
  CONSTRAINT fk_special_reward_granted_by      FOREIGN KEY (granted_by)      REFERENCES employee (emp_no)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='特别奖励';

CREATE TABLE stock_grant (
  id              INT           NOT NULL AUTO_INCREMENT COMMENT '授予主键',
  reward_id       INT           NOT NULL COMMENT '关联的股票类奖励',
  grant_date      DATE          NOT NULL COMMENT '授予日',
  shares          INT           NOT NULL COMMENT '授予股数',
  price_per_share DECIMAL(10,2) NOT NULL COMMENT '授予价',
  vest_years      TINYINT       NOT NULL DEFAULT 4 COMMENT '归属年限',
  PRIMARY KEY (id),
  UNIQUE KEY uk_stock_grant_reward_id (reward_id),
  CONSTRAINT ck_stock_grant_shares CHECK (shares > 0),
  CONSTRAINT fk_stock_grant_reward_id FOREIGN KEY (reward_id) REFERENCES special_reward (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='股票授予（与奖励一对一）';

-- ------------------------------------------------------------
-- 离职与系统配置
-- ------------------------------------------------------------

CREATE TABLE resignation (
  id           INT           NOT NULL AUTO_INCREMENT COMMENT '离职记录主键（证明编号 LZ-年份-id 由它生成）',
  emp_no       INT           NOT NULL COMMENT '员工',
  type         ENUM('RESIGN','MUTUAL','CONTRACT_END','LAYOFF_NOTICED','LAYOFF_NO_NOTICE','ILLEGAL') NOT NULL COMMENT '离职类型',
  last_day     DATE          NOT NULL COMMENT '最后工作日',
  reason       VARCHAR(300)  NULL     COMMENT '离职原因（仅内部查看）',
  rehire       ENUM('YES','NO','TBD') NOT NULL DEFAULT 'TBD' COMMENT '是否可回聘',
  service_n    DECIMAL(4,1)  NOT NULL COMMENT '封顶后的补偿年限 N',
  avg_monthly  DECIMAL(12,2) NOT NULL COMMENT '前 12 个月平均月工资',
  base_used    DECIMAL(12,2) NOT NULL COMMENT '实际采用的计算基数',
  capped       TINYINT(1)    NOT NULL DEFAULT 0 COMMENT '是否触发 3 倍封顶',
  multiplier   TINYINT       NOT NULL COMMENT '补偿倍数 0/1/2',
  notice_pay   DECIMAL(12,2) NOT NULL DEFAULT 0 COMMENT '代通知金',
  compensation DECIMAL(12,2) NOT NULL COMMENT '补偿合计',
  handled_by   INT           NOT NULL COMMENT '经办 HR',
  created_at   DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '办理时间',
  PRIMARY KEY (id),
  UNIQUE KEY uk_resignation_emp_no (emp_no),
  CONSTRAINT fk_resignation_emp_no   FOREIGN KEY (emp_no)     REFERENCES employee (emp_no),
  CONSTRAINT fk_resignation_handled_by FOREIGN KEY (handled_by) REFERENCES employee (emp_no)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='离职记录（含计算快照）';

CREATE TABLE sys_config (
  cfg_key   VARCHAR(50)  NOT NULL COMMENT '配置键',
  cfg_value VARCHAR(200) NOT NULL COMMENT '配置值（一律存字符串）',
  remark    VARCHAR(200) NULL     COMMENT '用途说明',
  PRIMARY KEY (cfg_key)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='系统配置';

-- ------------------------------------------------------------
-- 在职视图：包含 employee 的全部 23 列，便于 DAO 复用行映射器
-- ------------------------------------------------------------

CREATE VIEW v_employee_active AS
SELECT emp_no, name, gender, birth_date, native_place, education, school, major,
       phone, email, address, emergency_contact, emergency_phone, self_intro,
       dept_id, `position`, level_code, hire_date, status, info_locked,
       profile_submitted_at, created_at, updated_at
  FROM employee
 WHERE status = 'ACTIVE';
