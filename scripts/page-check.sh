#!/usr/bin/env bash
# 逐页巡检：三种角色登录后访问各自能访问的全部页面，检查状态码、内容类型，以及页面里是否出现异常堆栈。
# 用法：scripts/page-check.sh            （需要先部署并导入演示数据）
set -uo pipefail
cd "$(dirname "$0")/.." && source scripts/env.sh

BASE=${BASE:-http://localhost:8080/hr}
DEMO=${DEMO_PWD:-Demo@2026}
MYSQL=("$MYSQL_BIN/mysql.exe" -h"$DB_HOST" -u"$DB_USER" -p"$DB_PASS" --default-character-set=utf8mb4 -N -B "$DB_NAME")
q() { "${MYSQL[@]}" -e "$1" 2>/dev/null | head -1; }

TMP=$(mktemp -d)
trap 'rm -rf "$TMP"' EXIT
ok=0
bad=0

# check <jar> <url> [期望状态码] [期望内容类型前缀]
check() {
  local jar=$1 url=$2 expect=${3:-200} ctype=${4:-text/html}
  local body="$TMP/body" meta
  meta=$(curl -s -b "$jar" -c "$jar" -o "$body" -w '%{http_code} %{content_type}' "$BASE$url")
  local code=${meta%% *} type=${meta#* }
  local problem=""
  [ "$code" = "$expect" ] || problem="状态码 $code，期望 $expect"
  if [ -z "$problem" ] && [ "$expect" = "200" ] && [[ "$type" != "$ctype"* ]]; then
    problem="内容类型 $type，期望 $ctype"
  fi
  if [ -z "$problem" ] && [[ "$type" == text/html* ]] && grep -qE "Exception|org\.apache\.jasper|HTTP Status 5" "$body"; then
    problem="页面含异常信息"
  fi
  if [ -z "$problem" ]; then
    ok=$((ok + 1))
    printf '[OK]   %s %s\n' "$code" "$url"
  else
    bad=$((bad + 1))
    printf '[FAIL] %s %s —— %s\n' "$code" "$url" "$problem"
    grep -m 3 -oE "(Exception|JasperException|PropertyNotFoundException)[^<]{0,200}" "$body" | sed 's/^/         /'
  fi
}

login() {
  local jar=$1 user=$2 code
  code=$(curl -s -c "$jar" -b "$jar" -o /dev/null -w '%{http_code}' \
    --data-urlencode "username=$user" --data-urlencode "password=$DEMO" "$BASE/login")
  [ "$code" = "302" ] || { echo "登录失败：$user（$code）"; exit 1; }
}

code=$(curl -s -o /dev/null -w '%{http_code}' "$BASE/login")
[ "$code" = "200" ] || { echo "应用未启动（/login 返回 $code）"; exit 2; }

EMP=$(q "SELECT emp_no FROM user_account WHERE username='emp_zhang'")
MGR2=$(q "SELECT emp_no FROM user_account WHERE username='mgr_wu'")
GONE=$(q "SELECT emp_no FROM user_account WHERE username='emp_gone'")
RID=$(q "SELECT id FROM resignation ORDER BY id LIMIT 1")
PICK=$(q "SELECT GROUP_CONCAT(emp_no) FROM (SELECT emp_no FROM v_employee_active ORDER BY emp_no LIMIT 3) t")

me_pages() {
  local jar=$1
  check "$jar" /me/home
  check "$jar" /me/profile
  check "$jar" /me/history
  check "$jar" /me/achievements
  check "$jar" /me/package
  check "$jar" /me/package/data 200 application/json
  check "$jar" /me/timeline
  check "$jar" /me/password
  check "$jar" /me/resume.pdf 200 application/pdf
  check "$jar" "/me/resume.pdf?custom=1&s=history" 200 application/pdf
}

echo "== 员工 emp_zhang"
J="$TMP/emp"; login "$J" emp_zhang
me_pages "$J"
check "$J" /hr/users 403
check "$J" /mgr/employees 403

echo "== HR hr_zheng"
J="$TMP/hr"; login "$J" hr_zheng
me_pages "$J"
check "$J" /hr/users
check "$J" "/hr/users?keyword=%E5%BC%A0"
check "$J" /hr/users/new
check "$J" "/hr/users/view?empNo=$EMP"
check "$J" /hr/achievements
check "$J" /hr/pay-items
check "$J" /hr/offboard
check "$J" /hr/offboard/done 302
check "$J" /mgr/resigned 403

echo "== 管理者 mgr_zhou"
J="$TMP/mgr"; login "$J" mgr_zhou
me_pages "$J"
check "$J" /mgr/employees
check "$J" "/mgr/employees/view?empNo=$EMP"
check "$J" "/mgr/employees/timeline?empNo=$EMP"
check "$J" /mgr/salary/adjust
check "$J" "/mgr/salary/adjust?empNo=$EMP"
check "$J" "/mgr/salary/adjust?empNo=$MGR2"
check "$J" /mgr/perf/calibrate
check "$J" /mgr/rewards
check "$J" "/mgr/rewards?empNo=$EMP"
check "$J" /mgr/analytics
check "$J" "/mgr/analytics/data?empNos=$PICK" 200 application/json
check "$J" /mgr/resigned
[ -n "$GONE" ] && check "$J" "/mgr/resigned/view?empNo=$GONE"
[ -n "$RID" ] && check "$J" "/mgr/resigned/cert.pdf?id=$RID" 200 application/pdf
check "$J" /hr/users 403

echo
echo "通过 $ok，失败 $bad"
[ "$bad" -eq 0 ]
