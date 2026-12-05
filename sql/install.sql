-- ============================================================
-- install.sql —— 一键初始化：建库建账号 → 建表 → 配置数据 → 演示数据
-- 用法（在 sql/ 目录下执行，SOURCE 按当前目录解析）：
--   mysql -uroot -p --default-character-set=utf8mb4 < install.sql
-- 说明：00 需要 root 权限；01–03 使用应用账号 hr_app 授权范围内的库。
-- ============================================================

SOURCE 00_create_db_and_user.sql;
SOURCE 01_schema.sql;
SOURCE 02_config_data.sql;
SOURCE 03_seed_demo.sql;
