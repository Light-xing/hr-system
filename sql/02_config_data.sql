-- ============================================================
-- 02_config_data.sql —— 配置数据（job_level / grade_config /
-- merit_matrix / sys_config）
-- 采用 MySQL 8 行别名 upsert 写法，可单独反复执行
-- 不含任何演示数据（部门、员工、账号见 03_seed_demo.sql）
-- ============================================================

SET NAMES utf8mb4;
USE hr_system;

-- 职级带宽（7 行）
INSERT INTO job_level (code, track, rank_order, title, salary_min, salary_mid, salary_max)
VALUES
  ('P5', 'P', 1, '工程师',       12000.00, 16000.00,  20000.00),
  ('P6', 'P', 2, '高级工程师',   20000.00, 27000.00,  34000.00),
  ('P7', 'P', 3, '资深工程师',   30000.00, 40000.00,  50000.00),
  ('P8', 'P', 4, '专家',         45000.00, 58000.00,  72000.00),
  ('M1', 'M', 3, '主管',         32000.00, 42000.00,  52000.00),
  ('M2', 'M', 4, '经理',         48000.00, 62000.00,  76000.00),
  ('M3', 'M', 5, '总监',         70000.00, 88000.00, 106000.00)
AS new
ON DUPLICATE KEY UPDATE
  track      = new.track,
  rank_order = new.rank_order,
  title      = new.title,
  salary_min = new.salary_min,
  salary_mid = new.salary_mid,
  salary_max = new.salary_max;

-- 绩效等级（8 行，sort_order 按下拉框顺序）
INSERT INTO grade_config (grade, bucket, score, bonus_coef, label, sort_order)
VALUES
  ('O',  'HIGH', 8, 2.00, '卓越',      1),
  ('E+', 'HIGH', 7, 1.60, '超出预期+', 2),
  ('E',  'HIGH', 6, 1.30, '超出预期',  3),
  ('M+', 'MID',  5, 1.10, '符合预期+', 4),
  ('M',  'MID',  4, 1.00, '符合预期',  5),
  ('M-', 'LOW',  3, 0.70, '基本符合',  6),
  ('I',  'LOW',  2, 0.30, '需改进',    7),
  ('F',  'LOW',  1, 0.00, '不合格',    8)
AS new
ON DUPLICATE KEY UPDATE
  bucket     = new.bucket,
  score      = new.score,
  bonus_coef = new.bonus_coef,
  label      = new.label,
  sort_order = new.sort_order;

-- 调薪矩阵（9 行：bucket × cr_zone）
INSERT INTO merit_matrix (bucket, cr_zone, min_pct, max_pct)
VALUES
  ('HIGH', 'LOW',  0.1500, 0.2000),
  ('HIGH', 'MID',  0.1000, 0.1500),
  ('HIGH', 'HIGH', 0.0500, 0.0800),
  ('MID',  'LOW',  0.0800, 0.1200),
  ('MID',  'MID',  0.0500, 0.0800),
  ('MID',  'HIGH', 0.0000, 0.0300),
  ('LOW',  'LOW',  0.0000, 0.0300),
  ('LOW',  'MID',  0.0000, 0.0000),
  ('LOW',  'HIGH', 0.0000, 0.0000)
AS new
ON DUPLICATE KEY UPDATE
  min_pct = new.min_pct,
  max_pct = new.max_pct;

-- 系统配置（10 行）
INSERT INTO sys_config (cfg_key, cfg_value, remark)
VALUES
  ('company_name',      '星河科技有限公司', '离职证明抬头（公司名称）'),
  ('social_avg_wage',   '12000.00',        'F5 离职补偿 3 倍封顶的社平工资基数'),
  ('budget_ratio',      '0.08',            'F1 部门调薪预算比例'),
  ('bonus_base_months', '3',               'F2 奖金基准月数'),
  ('dist_target_high',  '0.20',            'F2 目标分布（271）高档比例'),
  ('dist_target_mid',   '0.70',            'F2 目标分布（271）中档比例'),
  ('dist_target_low',   '0.10',            'F2 目标分布（271）低档比例'),
  ('dist_tolerance',    '0.05',            'F2 允许的分布偏离幅度'),
  ('stock_price',       '120.00',          'F3 股票估值（元/股）'),
  ('vest_years',        '4',               'F3 股票归属年限')
AS new
ON DUPLICATE KEY UPDATE
  cfg_value = new.cfg_value,
  remark    = new.remark;
