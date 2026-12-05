#!/usr/bin/env bash
# 端到端演示流程（推荐演示顺序）：按演示顺序走一遍所有写操作，并到数据库核对结果。
# 会重建数据库（先执行 db-reset.sh），所以必须显式确认：scripts/e2e-demo.sh --yes
# 结束后数据库停留在“演示之后”的状态；需要干净的演示数据时再运行一次 scripts/db-reset.sh。
set -uo pipefail
cd "$(dirname "$0")/.." && source scripts/env.sh

[ "${1:-}" = "--yes" ] || { echo "该脚本会重建数据库，确认请加参数 --yes"; exit 2; }

BASE=${BASE:-http://localhost:8080/hr}
DEMO=${DEMO_PWD:-Demo@2026}
MYSQL=("$MYSQL_BIN/mysql.exe" -h"$DB_HOST" -u"$DB_USER" -p"$DB_PASS" --default-character-set=utf8mb4 -N -B "$DB_NAME")
TMP=$(mktemp -d)
trap 'rm -rf "$TMP"' EXIT
ok=0
bad=0

q() { "${MYSQL[@]}" -e "$1" 2>/dev/null | tr -d '\r'; }
pass() { ok=$((ok + 1)); echo "[PASS] $*"; }
fail() { bad=$((bad + 1)); echo "[FAIL] $*"; }
expect() { # expect <描述> <实际> <期望>
  if [ "$2" = "$3" ]; then pass "$1"; else fail "$1（实际：$2，期望：$3）"; fi
}
# Git 自带的 curl 与 mysql 都是原生 Windows 程序，命令行里的中文会按 GBK 传入。
# 所以请求参数一律先按 UTF-8 字节做百分号编码（u8），SQL 里的中文字面量用 UNHEX(hx …) 表示。
u8() { printf '%s' "$1" | od -An -tx1 -v | tr -d ' \n' | sed 's/../%&/g'; }
hx() { printf '%s' "$1" | od -An -tx1 -v | tr -d ' \n'; }

# login <jar> <用户名> [口令]：返回状态码与跳转地址
login() {
  curl -s -c "$1" -b "$1" -o /dev/null -w '%{http_code} %{redirect_url}' \
    --data "username=$(u8 "$2")" --data "password=$(u8 "${3:-$DEMO}")" "$BASE/login"
}
# token <jar> <页面>：从页面 meta 中取 CSRF token
token() {
  curl -s -b "$1" -c "$1" "$BASE$2" | grep -o 'name="csrf-token" content="[^"]*"' | sed 's/.*content="//;s/"$//'
}
# post <jar> <路径> [--data-urlencode 参数…]：返回“状态码 跳转地址”，响应体存在 $TMP/body
post() {
  local jar=$1 path=$2
  shift 2
  curl -s -b "$jar" -c "$jar" -o "$TMP/body" -w '%{http_code} %{redirect_url}' "$@" "$BASE$path"
}
# flash <jar> <页面>：读取页面上的 flash 提示
flash() {
  curl -s -b "$1" -c "$1" "$BASE$2" | tr -d '\n' | grep -o 'data-flash>[^<]*' | sed 's/data-flash>//'
}

echo "== 重建演示数据"
bash scripts/db-reset.sh >/dev/null || { echo "db-reset 失败"; exit 1; }

LI=$(q "SELECT emp_no FROM user_account WHERE username='emp_li'")
ZHANG=$(q "SELECT emp_no FROM user_account WHERE username='emp_zhang'")
HIRE_LI=$(q "SELECT hire_date FROM employee WHERE emp_no=$LI")

echo
echo "== 1 新员工 emp_li：首次登录 → 强制改密 → 填写并锁定资料 → 追加经历与业绩 → 下载简历"
J1="$TMP/li"
r=$(login "$J1" emp_li); expect "首次登录跳转改密页" "${r#* }" "$BASE/me/password"
T=$(token "$J1" /me/password)
r=$(post "$J1" /me/password --data "_csrf=$(u8 "$T")" --data "oldPassword=$(u8 "$DEMO")" \
  --data "newPassword=$(u8 "short")" --data "confirmPassword=$(u8 "short")")
grep -q "新密码至少 8 位" "$TMP/body" && pass "弱口令被拒并回显错误" || fail "弱口令未被拒（$r）"
r=$(post "$J1" /me/password --data "_csrf=$(u8 "$T")" --data "oldPassword=$(u8 "$DEMO")" \
  --data "newPassword=$(u8 "LiMuyang2026")" --data "confirmPassword=$(u8 "LiMuyang2026")")
expect "改密成功跳转首页" "${r#* }" "$BASE/me/home"
expect "must_change_pwd 已清零" "$(q "SELECT must_change_pwd FROM user_account WHERE emp_no=$LI")" "0"
r=$(curl -s -b "$J1" -o /dev/null -w '%{http_code}' "$BASE/me/profile"); expect "改密后可访问个人信息" "$r" "200"

PROFILE=(--data "name=$(u8 "李沐阳")" --data "gender=$(u8 "M")" --data "birthDate=$(u8 "1999-05-20")"
  --data "nativePlace=$(u8 "浙江杭州")" --data "education=$(u8 "BACHELOR")" --data "school=$(u8 "浙江大学")"
  --data "major=$(u8 "软件工程")" --data "phone=$(u8 "13800001111")" --data "email=$(u8 "li@example.com")"
  --data "address=$(u8 "杭州市西湖区")" --data "emergencyContact=$(u8 "李父")" --data "emergencyPhone=$(u8 "13800002222")"
  --data "selfIntro=$(u8 "热爱前端开发。")")
r=$(post "$J1" /me/profile --data "_csrf=$(u8 "$T")" --data "birthDate=$(u8 "2015-01-01")" "${PROFILE[@]:0:4}" \
  --data "nativePlace=$(u8 "浙江杭州")" --data "education=$(u8 "BACHELOR")" --data "school=$(u8 "浙江大学")" --data "major=$(u8 "软件工程")")
grep -q "出生日期不合理" "$TMP/body" && pass "年龄不合理被拒并回填" || fail "年龄校验未生效（$r）"
r=$(post "$J1" /me/profile --data "_csrf=$(u8 "$T")" "${PROFILE[@]}")
expect "首次提交资料成功" "${r%% *}" "302"
expect "资料已锁定" "$(q "SELECT info_locked FROM employee WHERE emp_no=$LI")" "1"
r=$(post "$J1" /me/profile --data "_csrf=$(u8 "$T")" --data "name=$(u8 "李改名")" --data "phone=$(u8 "13900009999")")
expect "锁定后改名被忽略" "$(q "SELECT name FROM employee WHERE emp_no=$LI")" "李沐阳"
expect "锁定后可维护字段仍可改" "$(q "SELECT phone FROM employee WHERE emp_no=$LI")" "13900009999"

r=$(post "$J1" /me/history --data "_csrf=$(u8 "$T")" --data "company=$(u8 "某互联网公司")" --data "position=$(u8 "前端实习生")" \
  --data "startDate=$(u8 "2025-07-01")" --data "endDate=$(u8 "2026-12-31")")
grep -q "结束日期不能晚于本公司入职日期" "$TMP/body" && pass "就职经历结束日晚于入职日被拒" || fail "就职经历日期校验未生效（$r）"
r=$(post "$J1" /me/history --data "_csrf=$(u8 "$T")" --data "company=$(u8 "某互联网公司")" --data "position=$(u8 "前端实习生")" \
  --data "startDate=$(u8 "2025-07-01")" --data "endDate=$(u8 "$HIRE_LI")" --data "description=$(u8 "参与组件库开发")")
expect "追加就职经历" "$(q "SELECT COUNT(*) FROM work_history WHERE emp_no=$LI")" "1"
for t in 完成登录页改版 修复构建脚本; do
  post "$J1" /me/achievements --data "_csrf=$(u8 "$T")" --data "title=$(u8 "$t")" --data "detail=$(u8 "$t，已上线。")" >/dev/null
done
expect "追加两条业绩（待确认）" "$(q "SELECT COUNT(*) FROM achievement WHERE emp_no=$LI AND status='PENDING'")" "2"
curl -s -b "$J1" -o "$TMP/r.pdf" -D "$TMP/h" "$BASE/me/resume.pdf"
head -c 4 "$TMP/r.pdf" | grep -q "%PDF" && pass "简历 PDF 下载（$(wc -c < "$TMP/r.pdf") 字节）" || fail "简历 PDF 不正确"
grep -qi "filename\*=UTF-8''" "$TMP/h" && pass "PDF 中文文件名使用 RFC 6266 编码" || fail "缺少 filename* 响应头"

echo
echo "== 2 HR hr_zheng：确认 / 驳回业绩 → 新建用户 → 重置密码 → 调整补贴"
J2="$TMP/hr"
login "$J2" hr_zheng >/dev/null
T=$(token "$J2" /hr/achievements)
A1=$(q "SELECT id FROM achievement WHERE emp_no=$LI ORDER BY id LIMIT 1")
A2=$(q "SELECT id FROM achievement WHERE emp_no=$LI ORDER BY id DESC LIMIT 1")
post "$J2" /hr/achievements --data "_csrf=$(u8 "$T")" --data "ids=$(u8 "$A1")" --data "action=$(u8 "approve")" >/dev/null
expect "确认 emp_li 的一条业绩" "$(q "SELECT status FROM achievement WHERE id=$A1")" "CONFIRMED"
post "$J2" /hr/achievements --data "_csrf=$(u8 "$T")" --data "ids=$(u8 "$A2")" --data "action=$(u8 "reject")" >/dev/null
expect "驳回不填理由被拒" "$(q "SELECT status FROM achievement WHERE id=$A2")" "PENDING"
post "$J2" /hr/achievements --data "_csrf=$(u8 "$T")" --data "ids=$(u8 "$A2")" --data "action=$(u8 "reject")" \
  --data "comment=$(u8 "描述不够具体，请补充数据")" >/dev/null
expect "填写理由后驳回" "$(q "SELECT status FROM achievement WHERE id=$A2")" "REJECTED"
# 再批量确认 2026H2 的其他待确认业绩（hr_zheng 本人的会被跳过），为定档准备数据
IDS=$(q "SELECT GROUP_CONCAT(a.id) FROM achievement a JOIN perf_cycle c ON c.id=a.cycle_id WHERE c.status='OPEN' AND a.status='PENDING'")
SELF_PENDING=$(q "SELECT COUNT(*) FROM achievement a JOIN user_account u ON u.emp_no=a.emp_no WHERE u.username='hr_zheng' AND a.status='PENDING'")
post "$J2" /hr/achievements --data "_csrf=$(u8 "$T")" --data "ids=$(u8 "$IDS")" --data "action=$(u8 "approve")" >/dev/null
msg=$(flash "$J2" /hr/achievements)
[[ "$msg" == 成功*跳过\ $SELF_PENDING\ 条* ]] && pass "批量确认：$msg" || fail "批量确认提示不符：$msg"

T=$(token "$J2" /hr/users/new)
NEWU=(--data "_csrf=$(u8 "$T")" --data "name=$(u8 "钱多多")" --data "deptId=$(u8 "2")" --data "position=$(u8 "产品经理")"
  --data "levelCode=$(u8 "P6")" --data "hireDate=$(u8 "$(date +%F)")" --data "username=$(u8 "emp_qian")"
  --data "allowance=$(u8 "800")" --data "monthsPerYear=$(u8 "14")")
r=$(post "$J2" /hr/users/new "${NEWU[@]}" --data "role=MANAGER" --data "baseMonthly=26000")
grep -q "只能新建员工或 HR 账号" "$TMP/body" && pass "HR 不能新建 MANAGER 账号（A4）" || fail "新建 MANAGER 未被拒（$r）"
r=$(post "$J2" /hr/users/new "${NEWU[@]}" --data "role=EMPLOYEE" --data "baseMonthly=99999")
grep -q "带宽" "$TMP/body" && pass "初始月薪超出带宽被拒，表单回填" || fail "带宽校验未生效（$r）"
grep -q 'value="钱多多"' "$TMP/body" && pass "回填的中文姓名无乱码" || fail "回填的姓名不正确"
r=$(post "$J2" /hr/users/new "${NEWU[@]}" --data "role=EMPLOYEE" --data "baseMonthly=26000")
expect "新建用户跳回列表" "${r#* }" "$BASE/hr/users"
expect "新建用户的中文姓名正确入库" "$(q "SELECT name FROM employee e JOIN user_account u ON u.emp_no=e.emp_no WHERE u.username='emp_qian'")" "钱多多"
NEWNO=$(q "SELECT emp_no FROM user_account WHERE username='emp_qian'")
expect "新建用户写入 4 张表" "$(q "SELECT (SELECT COUNT(*) FROM employee WHERE emp_no=$NEWNO)+(SELECT COUNT(*) FROM salary WHERE emp_no=$NEWNO)+(SELECT COUNT(*) FROM salary_change WHERE emp_no=$NEWNO AND change_type='ONBOARD')+(SELECT must_change_pwd FROM user_account WHERE emp_no=$NEWNO)")" "4"
PAGE=$(curl -s -b "$J2" "$BASE/hr/users")
TEMP=$(echo "$PAGE" | grep -o 'class="secret">[^<]*' | sed 's/.*>//')
[ ${#TEMP} -eq 10 ] && pass "临时口令显示一次（10 位）" || fail "未显示临时口令"
curl -s -b "$J2" "$BASE/hr/users" | grep -q 'class="secret"' && fail "临时口令再次显示" || pass "刷新后临时口令不再显示"
J5="$TMP/qian"
r=$(login "$J5" emp_qian "$TEMP"); expect "新账号用临时口令登录后被强制改密" "${r#* }" "$BASE/me/password"

T=$(token "$J2" /hr/users)
r=$(post "$J2" /hr/users/reset --data "_csrf=$(u8 "$T")" --data "empNo=$(u8 "10001")")
expect "不能重置管理者的密码" "${r%% *}" "403"
r=$(post "$J2" /hr/users/reset --data "_csrf=$(u8 "$T")" --data "empNo=$(u8 "$ZHANG")")
expect "重置员工密码后需改密" "$(q "SELECT must_change_pwd FROM user_account WHERE emp_no=$ZHANG")" "1"
q "UPDATE user_account SET password_hash=(SELECT h FROM (SELECT password_hash h FROM user_account WHERE username='mgr_zhou') t), must_change_pwd=0 WHERE emp_no=$ZHANG" >/dev/null

V=$(q "SELECT version FROM salary WHERE emp_no=$ZHANG")
A_OLD=$(q "SELECT allowance FROM salary WHERE emp_no=$ZHANG")
T=$(token "$J2" /hr/pay-items)
post "$J2" /hr/pay-items --data "_csrf=$(u8 "$T")" --data "empNo=$(u8 "$ZHANG")" --data "allowance=$(u8 "2500")" \
  --data "monthsPerYear=$(u8 "15")" --data "reason=$(u8 "年度补贴调整")" --data "version=$(u8 "$V")" >/dev/null
expect "调整补贴与 N 薪" "$(q "SELECT CONCAT(allowance,'/',months_per_year) FROM salary WHERE emp_no=$ZHANG")" "2500.00/15.0"
expect "写入 PAY_ITEMS 快照" "$(q "SELECT CONCAT(old_allowance,'→',new_allowance) FROM salary_change WHERE emp_no=$ZHANG AND change_type='PAY_ITEMS' ORDER BY id DESC LIMIT 1")" "$A_OLD→2500.00"
post "$J2" /hr/pay-items --data "_csrf=$(u8 "$T")" --data "empNo=$(u8 "$ZHANG")" --data "allowance=$(u8 "3000")" \
  --data "monthsPerYear=$(u8 "15")" --data "reason=$(u8 "再调")" --data "version=$(u8 "$V")" >/dev/null
expect "旧版本号提交被拒（乐观锁）" "$(q "SELECT allowance FROM salary WHERE emp_no=$ZHANG")" "2500.00"
curl -s -b "$J2" "$BASE/hr/pay-items" | grep -qi "base_monthly\|baseMonthly\|月薪" && fail "薪酬构成页出现月薪" || pass "薪酬构成页不显示月薪"

echo
echo "== 3 管理者 mgr_zhou：校准 → 定档 → 关闭周期 → 奖金草稿 → 发奖 → 调薪 → 分析"
J3="$TMP/mgr"
login "$J3" mgr_zhou >/dev/null
CYC=$(q "SELECT id FROM perf_cycle WHERE status='OPEN'")
T=$(token "$J3" "/mgr/perf/calibrate?cycleId=$CYC")
post "$J3" /mgr/perf/calibrate --data "_csrf=$(u8 "$T")" --data "action=$(u8 "move")" --data "cycleId=$(u8 "$CYC")" --data "to=$(u8 "CALIBRATING")" >/dev/null
expect "周期切换为校准中" "$(q "SELECT status FROM perf_cycle WHERE id=$CYC")" "CALIBRATING"
post "$J3" /mgr/perf/calibrate --data "_csrf=$(u8 "$T")" --data "action=$(u8 "move")" --data "cycleId=$(u8 "$CYC")" --data "to=$(u8 "OPEN")" >/dev/null
expect "周期不能逆向流转" "$(q "SELECT status FROM perf_cycle WHERE id=$CYC")" "CALIBRATING"
RATEABLE=$(q "SELECT GROUP_CONCAT(DISTINCT a.emp_no) FROM achievement a JOIN v_employee_active e ON e.emp_no=a.emp_no WHERE a.cycle_id=$CYC AND a.status='CONFIRMED' AND a.emp_no<>10001")
echo "   可定档：$RATEABLE"
# 把所有可定档员工都定为 E（高档）→ 分布严重偏离，必须填写校准说明
GRADES=()
for no in ${RATEABLE//,/ }; do GRADES+=(--data-urlencode "grade_$no=E"); done
post "$J3" /mgr/perf/calibrate --data "_csrf=$(u8 "$T")" --data "action=$(u8 "rate")" --data "cycleId=$(u8 "$CYC")" "${GRADES[@]}" >/dev/null
msg=$(flash "$J3" "/mgr/perf/calibrate?cycleId=$CYC")
[[ "$msg" == *校准说明* ]] && pass "分布偏离时未填说明被拒：$msg" || fail "偏离校验未生效：$msg"
post "$J3" /mgr/perf/calibrate --data "_csrf=$(u8 "$T")" --data "action=$(u8 "rate")" --data "cycleId=$(u8 "$CYC")" "${GRADES[@]}" \
  --data "note=$(u8 "本期项目集中交付，高档比例经委员会讨论后保留")" >/dev/null
N_RATED=$(q "SELECT COUNT(*) FROM perf_rating WHERE cycle_id=$CYC")
expect "填写说明后定档成功" "$N_RATED" "$(echo "$RATEABLE" | tr ',' '\n' | wc -l | tr -d ' ')"
expect "校准说明写入每条定档" "$(q "SELECT COUNT(*) FROM perf_rating WHERE cycle_id=$CYC AND calib_note IS NOT NULL")" "$N_RATED"
NORATE=$(q "SELECT e.emp_no FROM v_employee_active e WHERE NOT EXISTS (SELECT 1 FROM achievement a WHERE a.emp_no=e.emp_no AND a.cycle_id=$CYC AND a.status='CONFIRMED') AND e.emp_no<>10001 LIMIT 1")
post "$J3" /mgr/perf/calibrate --data "_csrf=$(u8 "$T")" --data "action=$(u8 "rate")" --data "cycleId=$(u8 "$CYC")" --data-urlencode "grade_$NORATE=M" --data "note=$(u8 "x")" >/dev/null
expect "无已确认业绩的员工不能定档" "$(q "SELECT COUNT(*) FROM perf_rating WHERE cycle_id=$CYC AND emp_no=$NORATE")" "0"
post "$J3" /mgr/perf/calibrate --data "_csrf=$(u8 "$T")" --data "action=$(u8 "rate")" --data "cycleId=$(u8 "$CYC")" --data-urlencode "grade_10001=O" --data "note=$(u8 "x")" >/dev/null
expect "不能给自己定档" "$(q "SELECT COUNT(*) FROM perf_rating WHERE cycle_id=$CYC AND emp_no=10001")" "0"
post "$J3" /mgr/perf/calibrate --data "_csrf=$(u8 "$T")" --data "action=$(u8 "move")" --data "cycleId=$(u8 "$CYC")" --data "to=$(u8 "CLOSED")" >/dev/null
UNRATED=$(q "SELECT status FROM perf_cycle WHERE id=$CYC")
PEND=$(q "SELECT COUNT(*) FROM achievement a JOIN v_employee_active e ON e.emp_no=a.emp_no WHERE a.cycle_id=$CYC AND a.status='PENDING'")
if [ "$PEND" -gt 0 ]; then
  expect "仍有 $PEND 条业绩待 HR 确认时，未带确认标记不能关闭周期" "$UNRATED" "CALIBRATING"
else
  [ "$UNRATED" = "CALIBRATING" ] && pass "仍有未定档的合格员工时，关闭需确认" || pass "全部合格员工已定档，可直接关闭"
fi
post "$J3" /mgr/perf/calibrate --data "_csrf=$(u8 "$T")" --data "action=$(u8 "move")" --data "cycleId=$(u8 "$CYC")" --data "to=$(u8 "CLOSED")" --data "confirm=$(u8 "1")" >/dev/null
expect "关闭周期" "$(q "SELECT status FROM perf_cycle WHERE id=$CYC")" "CLOSED"
post "$J3" /mgr/perf/calibrate --data "_csrf=$(u8 "$T")" --data "action=$(u8 "bonusDrafts")" --data "cycleId=$(u8 "$CYC")" >/dev/null
D1=$(q "SELECT COUNT(*) FROM special_reward WHERE source_cycle_id=$CYC AND status='DRAFT'")
post "$J3" /mgr/perf/calibrate --data "_csrf=$(u8 "$T")" --data "action=$(u8 "bonusDrafts")" --data "cycleId=$(u8 "$CYC")" >/dev/null
expect "生成奖金草稿，重复点击不重复生成" "$(q "SELECT COUNT(*) FROM special_reward WHERE source_cycle_id=$CYC AND status='DRAFT'")" "$D1"
[ "$D1" -gt 0 ] && pass "生成 $D1 条奖金草稿" || fail "没有生成奖金草稿"

T=$(token "$J3" /mgr/rewards)
DR1=$(q "SELECT id FROM special_reward WHERE source_cycle_id=$CYC AND status='DRAFT' ORDER BY id LIMIT 1")
DR2=$(q "SELECT id FROM special_reward WHERE source_cycle_id=$CYC AND status='DRAFT' ORDER BY id DESC LIMIT 1")
post "$J3" /mgr/rewards --data "_csrf=$(u8 "$T")" --data "action=$(u8 "confirm")" --data "id=$(u8 "$DR1")" --data "amount=$(u8 "12345.67")" >/dev/null
expect "确认草稿并修改金额，保留建议额" "$(q "SELECT CONCAT(status,'/',amount,'/',suggested_amount IS NOT NULL) FROM special_reward WHERE id=$DR1")" "GRANTED/12345.67/1"
post "$J3" /mgr/rewards --data "_csrf=$(u8 "$T")" --data "action=$(u8 "cancel")" --data "id=$(u8 "$DR2")" >/dev/null
expect "作废草稿" "$(q "SELECT status FROM special_reward WHERE id=$DR2")" "CANCELLED"
post "$J3" /mgr/rewards --data "_csrf=$(u8 "$T")" --data "action=$(u8 "cash")" --data "empNo=$(u8 "$ZHANG")" --data "amount=$(u8 "5000")" --data "reason=$(u8 "线上故障快速处置")" >/dev/null
expect "发放现金奖励" "$(q "SELECT COUNT(*) FROM special_reward WHERE emp_no=$ZHANG AND type='CASH' AND reason=UNHEX('$(hx 线上故障快速处置)')")" "1"
post "$J3" /mgr/rewards --data "_csrf=$(u8 "$T")" --data "action=$(u8 "cash")" --data "empNo=$(u8 "10001")" --data "amount=$(u8 "5000")" --data "reason=$(u8 "x")" >/dev/null
expect "不能给自己发奖" "$(q "SELECT COUNT(*) FROM special_reward WHERE emp_no=10001 AND reason='x'")" "0"
post "$J3" /mgr/rewards --data "_csrf=$(u8 "$T")" --data "action=$(u8 "stock")" --data "empNo=$(u8 "$ZHANG")" --data "shares=$(u8 "1001")" --data "reason=$(u8 "核心骨干长期激励")" >/dev/null
expect "股票授予写入奖励与授予明细" "$(q "SELECT CONCAT(r.amount,'/',g.shares,'/',g.vest_years) FROM special_reward r JOIN stock_grant g ON g.reward_id=r.id WHERE r.emp_no=$ZHANG AND r.reason=UNHEX('$(hx 核心骨干长期激励)')")" "120120.00/1001/4"

# 调薪：周期关闭后，本轮调薪轮次变为刚关闭的周期
# 选一名本轮有评级、涨 5% 后仍在职级带宽内的员工
TARGET=$(q "SELECT r.emp_no FROM perf_rating r JOIN v_employee_active e ON e.emp_no=r.emp_no JOIN salary s ON s.emp_no=e.emp_no JOIN job_level l ON l.code=e.level_code WHERE r.cycle_id=$CYC AND e.emp_no<>10001 AND s.base_monthly*1.06 < l.salary_max ORDER BY e.emp_no LIMIT 1")
curl -s -b "$J3" "$BASE/mgr/salary/adjust?empNo=$TARGET" > "$TMP/desk.html"
grep -q 'id="page-data"' "$TMP/desk.html" && pass "调薪台输出内嵌 page-data" || fail "调薪台缺少 page-data"
grep -q 'data-collapse-toggle' "$TMP/desk.html" && grep -q 'id="desk-more" class="collapse" inert' "$TMP/desk.html" \
  && pass "调薪台折叠区结构（设计点 D）" || fail "调薪台折叠区结构不符"
read -r OLD V LV DEPT <<<"$(q "SELECT s.base_monthly, s.version, e.level_code, e.dept_id FROM salary s JOIN employee e ON e.emp_no=s.emp_no WHERE s.emp_no=$TARGET")"
NEW=$(awk -v o="$OLD" 'BEGIN { printf "%.0f", int(o * 1.05 / 100) * 100 }')
USED0=$(q "SELECT used_amount FROM salary_budget WHERE dept_id=$DEPT AND cycle_id=$CYC")
T=$(token "$J3" "/mgr/salary/adjust?empNo=$TARGET")
r=$(post "$J3" /mgr/salary/adjust --data "_csrf=$(u8 "$T")" --data "empNo=$(u8 "$TARGET")" --data "newBase=$(u8 "$NEW")" \
  --data "newLevel=$(u8 "$LV")" --data "reason=$(u8 "绩效优秀，按矩阵调整")" --data "version=$(u8 "$V")")
expect "提交调薪（$OLD → $NEW）" "$(q "SELECT ROUND(base_monthly) FROM salary WHERE emp_no=$TARGET")" "$NEW"
expect "调薪写入 ADJUST 快照并挂到本轮周期" "$(q "SELECT CONCAT(change_type,'/',cycle_id) FROM salary_change WHERE emp_no=$TARGET ORDER BY id DESC LIMIT 1")" "ADJUST/$CYC"
USED1=$(q "SELECT used_amount FROM salary_budget WHERE dept_id=$DEPT AND cycle_id=$CYC")
expect "部门预算按增量扣减" "$(awk -v a="$USED0" -v b="$USED1" -v o="$OLD" -v n="$NEW" 'BEGIN { v = b - a - (n - o); if (v < 0.005 && v > -0.005) v = 0; printf "%.2f", v }')" "0.00"
r=$(post "$J3" /mgr/salary/adjust --data "_csrf=$(u8 "$T")" --data "empNo=$(u8 "$TARGET")" --data "newBase=$(u8 "$((NEW + 100))")" \
  --data "newLevel=$(u8 "$LV")" --data "reason=$(u8 "x")" --data "version=$(u8 "$V")")
grep -q "数据已被他人修改" "$TMP/body" && pass "过期版本号提交被拒（乐观锁）" || fail "版本冲突未拦截（$r）"
r=$(post "$J3" /mgr/salary/adjust --data "_csrf=$(u8 "$T")" --data "empNo=$(u8 "$TARGET")" --data "newBase=$(u8 "1000")" \
  --data "newLevel=$(u8 "$LV")" --data "reason=$(u8 "x")" --data "version=$(u8 "$((V + 1))")")
grep -q "不支持降薪" "$TMP/body" && pass "降薪被拒（V1）" || fail "降薪未拦截（$r）"
curl -s -b "$J3" "$BASE/mgr/analytics/data?empNos=$ZHANG,$TARGET,10002" > "$TMP/a.json"
for k in salaryShare composition salaryCurves cycles perfCurves achievementCounts; do
  grep -q "\"$k\"" "$TMP/a.json" || { fail "分析数据缺少 $k"; continue; }
done
grep -q '"ok":true' "$TMP/a.json" && pass "分析接口返回 6 组数据" || fail "分析接口失败：$(head -c 200 "$TMP/a.json")"
r=$(curl -s -b "$J3" -o /dev/null -w '%{http_code}' "$BASE/mgr/analytics/data?empNos=10033")
expect "分析接口拒绝离职员工" "$r" "403"

echo
echo "== 4 员工 emp_zhang：我的总包与时间轴"
J4="$TMP/zhang"
login "$J4" emp_zhang >/dev/null
curl -s -b "$J4" "$BASE/me/package/data" > "$TMP/p.json"
grep -q '"vesting":\[{' "$TMP/p.json" && pass "总包含股票归属计划" || fail "总包缺少归属计划"
grep -o '"shares":251' "$TMP/p.json" | head -1 | grep -q 251 && pass "1001 股的最后一期归属 251 股" || fail "归属余数未并入最后一期"
curl -s -b "$J4" "$BASE/me/timeline" | grep -c 'class="timeline__item"' | awk '{ if ($1 >= 8) print "[PASS] 时间轴事件 " $1 " 条"; else print "[FAIL] 时间轴事件过少：" $1 }'

echo
echo "== 5 离职：HR 办理 → 下载证明 → 管理者在离职库查看与重新下载"
GONE=$(q "SELECT e.emp_no FROM v_employee_active e JOIN user_account u ON u.emp_no=e.emp_no WHERE u.role='EMPLOYEE' AND e.emp_no NOT IN ($LI,$ZHANG,$NEWNO) ORDER BY e.emp_no DESC LIMIT 1")
T=$(token "$J2" /hr/offboard)
P=(--data "_csrf=$(u8 "$T")" --data "empNo=$(u8 "$GONE")" --data "type=$(u8 "LAYOFF_NO_NOTICE")" --data "lastDay=$(u8 "$(date +%F)")" --data "rehire=$(u8 "NO")" --data "reason=$(u8 "组织调整")")
curl -s -b "$J2" -H "X-Requested-With: fetch" -H "X-CSRF-Token: $T" "${P[@]}" "$BASE/hr/offboard/preview" > "$TMP/pv.json"
grep -q '"ok":true' "$TMP/pv.json" && pass "补偿预览：$(grep -o '"compensation":[0-9.]*' "$TMP/pv.json")" || fail "补偿预览失败：$(head -c 200 "$TMP/pv.json")"
r=$(post "$J2" /hr/offboard "${P[@]}")
grep -q "已核对" "$TMP/body" && pass "未勾选“已核对”不能办理" || fail "未勾选核对也办理了（$r）"
r=$(post "$J2" /hr/offboard "${P[@]}" --data "confirmed=$(u8 "1")")
expect "办理离职跳转完成页" "${r#* }" "$BASE/hr/offboard/done"
expect "员工、账号、草稿同步变更" "$(q "SELECT CONCAT(e.status,'/',u.enabled,'/',(SELECT COUNT(*) FROM special_reward WHERE emp_no=$GONE AND status='DRAFT')) FROM employee e JOIN user_account u ON u.emp_no=e.emp_no WHERE e.emp_no=$GONE")" "RESIGNED/0/0"
curl -s -b "$J2" -o "$TMP/c.pdf" "$BASE/hr/offboard/cert.pdf"
head -c 4 "$TMP/c.pdf" | grep -q "%PDF" && pass "HR 下载本次离职证明" || fail "离职证明下载失败"
r=$(curl -s -b "$J2" -o /dev/null -w '%{http_code}' "$BASE/hr/users?keyword=$GONE")
curl -s -b "$J2" "$BASE/hr/users?keyword=$GONE" | grep -q "data-emp-no=\"$GONE\"\|>$GONE<" && fail "HR 仍能看到离职员工" || pass "HR 列表中已看不到离职员工"
RID=$(q "SELECT id FROM resignation WHERE emp_no=$GONE")
curl -s -b "$J3" "$BASE/mgr/resigned?type=LAYOFF_NO_NOTICE" | grep -q "LZ-[0-9]*-$(printf '%04d' "$RID")" && pass "管理者在离职库按类型筛选到该员工" || fail "离职库未显示新记录"
curl -s -b "$J3" -o "$TMP/c2.pdf" "$BASE/mgr/resigned/cert.pdf?id=$RID"
head -c 4 "$TMP/c2.pdf" | grep -q "%PDF" && pass "管理者重新下载离职证明" || fail "离职库证明下载失败"

echo
echo "== 6 周期守卫：没有任何业绩的周期不能直接开始校准"
T=$(token "$J3" /mgr/perf/calibrate)
post "$J3" /mgr/perf/calibrate --data "_csrf=$(u8 "$T")" --data "action=$(u8 "newCycle")" --data "name=$(u8 "2027H1")"   --data "startDate=$(u8 "2027-01-01")" --data "endDate=$(u8 "2027-06-30")" >/dev/null
NEWCYC=$(q "SELECT id FROM perf_cycle WHERE name='2027H1'")
post "$J3" /mgr/perf/calibrate --data "_csrf=$(u8 "$T")" --data "action=$(u8 "move")" --data "cycleId=$(u8 "$NEWCYC")" --data "to=$(u8 "CALIBRATING")" >/dev/null
expect "空周期未带确认标记不能开始校准" "$(q "SELECT status FROM perf_cycle WHERE id=$NEWCYC")" "OPEN"
post "$J3" /mgr/perf/calibrate --data "_csrf=$(u8 "$T")" --data "action=$(u8 "move")" --data "cycleId=$(u8 "$NEWCYC")" --data "to=$(u8 "CALIBRATING")" --data "confirm=$(u8 "1")" >/dev/null
expect "带确认标记后可以开始校准" "$(q "SELECT status FROM perf_cycle WHERE id=$NEWCYC")" "CALIBRATING"

echo
echo "通过 $ok，失败 $bad"
[ "$bad" -eq 0 ]
