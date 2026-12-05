#!/usr/bin/env bash
# db-reset.sh —— 依次执行 01_schema.sql、02_config_data.sql，
# 若存在 03_seed_demo.sql 则执行；设置 MYSQL_ROOT_PWD 时再用 root 执行 99。
set -euo pipefail
cd "$(dirname "$0")/.."
source scripts/env.sh

MYSQL="$MYSQL_BIN/mysql.exe"

# 执行一个 SQL 文件，过滤掉命令行口令警告；其他错误输出后让脚本失败
run_sql() {
  local file="$1" user="$2" pass="$3"
  local err
  err="$(mktemp)"
  if ! "$MYSQL" -h"$DB_HOST" -u"$user" -p"$pass" \
        --default-character-set=utf8mb4 "$DB_NAME" < "$file" 2>"$err"; then
    grep -v 'Using a password on the command line' "$err" >&2 || true
    rm -f "$err"
    echo "错误：$file 执行失败" >&2
    return 1
  fi
  grep -v 'Using a password on the command line' "$err" >&2 || true
  rm -f "$err"
}

echo "正在执行 sql/01_schema.sql（建表与视图）..."
run_sql sql/01_schema.sql "$DB_USER" "$DB_PASS"

echo "正在执行 sql/02_config_data.sql（配置数据）..."
run_sql sql/02_config_data.sql "$DB_USER" "$DB_PASS"

if [ -f sql/03_seed_demo.sql ]; then
  echo "正在执行 sql/03_seed_demo.sql（演示数据）..."
  run_sql sql/03_seed_demo.sql "$DB_USER" "$DB_PASS"
else
  echo "未找到 sql/03_seed_demo.sql，跳过演示数据"
fi

if [ -n "${MYSQL_ROOT_PWD:-}" ]; then
  echo "正在用 root 执行 sql/99_optional_triggers.sql（触发器）..."
  run_sql sql/99_optional_triggers.sql root "$MYSQL_ROOT_PWD"
else
  echo "未设置 MYSQL_ROOT_PWD，跳过 sql/99_optional_triggers.sql"
fi

echo "完成"
