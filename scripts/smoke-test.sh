#!/usr/bin/env bash
# ============================================================
# smoke-test.sh —— 权限与回归自测（A1–A19，另加 B1–B3）
#
# 用法：
#   bash scripts/smoke-test.sh
#   BASE=http://localhost:8080/hr DEMO_PWD='Demo@2026' bash scripts/smoke-test.sh
#   RUN_DESTRUCTIVE=1 SMOKE_VICTIM=emp_li bash scripts/smoke-test.sh
#
# 说明：
#   - 应用需先部署并启动，否则以退出码 2 结束。
#   - 所有用例各自使用独立的 cookie jar，结束时统一清理。
#   - A9 会真实办理离职、破坏演示数据，默认跳过。
#   - 工号、姓名、业绩 id 等一律查库取得，不写死。
# ============================================================
set -uo pipefail

# 把参数值按 UTF-8 字节逐个做百分号编码。Git 自带的 curl 是原生 Windows 程序，
# 命令行里的中文会按 GBK 传入，用 --data-urlencode 会把 GBK 字节发给服务器，服务端按 UTF-8 解码就成了乱码。
u8() { printf '%s' "$1" | od -An -tx1 -v | tr -d ' \n' | sed 's/../%&/g'; }

BASE=${BASE:-http://localhost:8080/hr}
DEMO_PWD=${DEMO_PWD:-Demo@2026}
MYSQL=${MYSQL:-"/g/MySQL/mysql-8.0.46-winx64/bin/mysql.exe -h127.0.0.1 -uhr_app -pHrApp_2026 --default-character-set=utf8mb4 -N -B hr_system"}

# mysql 客户端路径可能含空格，拆成数组后再调用
read -r -a MYSQL_CMD <<< "$MYSQL"

WORK_DIR="$(mktemp -d)"
RESTORE_PHONE_EMP=""
RESTORE_PHONE_VALUE=""

cleanup() {
    # A13 中途失败时也要把 mgr_wu 的手机号还原
    if [ -n "$RESTORE_PHONE_EMP" ]; then
        local esc=${RESTORE_PHONE_VALUE//\'/\'\'}
        "${MYSQL_CMD[@]}" -e "UPDATE employee SET phone = NULLIF('$esc', '') WHERE emp_no = $RESTORE_PHONE_EMP" \
            >/dev/null 2>&1 || true
    fi
    rm -rf "$WORK_DIR"
}
trap cleanup EXIT

# 查询：过滤 mysql 的口令警告与 Windows 换行，只取第一行
dbq() {
    "${MYSQL_CMD[@]}" -e "$1" 2>/dev/null | tr -d '\r' | head -n 1
}
# 写入：静默执行
dbx() {
    "${MYSQL_CMD[@]}" -e "$1" >/dev/null 2>&1
}

PASS=0
FAIL=0
SKIP=0
pass() { PASS=$((PASS + 1)); printf '[PASS] %s\n' "$*"; }
fail() { FAIL=$((FAIL + 1)); printf '[FAIL] %s\n' "$*"; }
skip() { SKIP=$((SKIP + 1)); printf '[SKIP] %s\n' "$*"; }

# 每个用例一个独立的 cookie jar（mktemp 创建）
jar() { mktemp "$WORK_DIR/$1.XXXXXX"; }

# 登录：返回 "状态码 跳转地址"
login() {
    local user=$1 jar_file=$2
    curl -s -c "$jar_file" -b "$jar_file" -o /dev/null \
        -w '%{http_code} %{redirect_url}' \
        --data "username=$(u8 "$user")" \
        --data "password=$(u8 "$DEMO_PWD")" \
        "$BASE/login" 2>/dev/null || true
}

# 只取状态码
status_get() {
    curl -s -o /dev/null -w '%{http_code}' "$@" 2>/dev/null || true
}

# 状态码 + 跳转地址
meta_get() {
    curl -s -o /dev/null -w '%{http_code} %{redirect_url}' "$@" 2>/dev/null || true
}

# 从登录后的页面提取 CSRF token（meta 标签）
csrf() {
    local jar_file=$1
    curl -s -b "$jar_file" -c "$jar_file" "$BASE/me/home" 2>/dev/null \
        | sed -n 's/.*<meta name="csrf-token" content="\([^"]*\)".*/\1/p' \
        | head -n 1
}

# ------------------------------------------------------------
# 0. 应用可用性预检
# ------------------------------------------------------------
start_code="$(status_get --max-time 5 "$BASE/login")"
if [ "$start_code" != "200" ]; then
    printf '应用未启动（%s/login 返回 %s），请先部署并启动 Tomcat。\n' "$BASE" "${start_code:-无响应}"
    exit 2
fi

if [ -z "$(dbq 'SELECT 1')" ]; then
    printf '警告：数据库查询不可用，依赖演示数据的用例将跳过。\n' >&2
fi

# ------------------------------------------------------------
# 预取演示数据（不写死工号）
# ------------------------------------------------------------
EMP_ZHANG_NO="$(dbq "SELECT e.emp_no FROM user_account u JOIN employee e ON e.emp_no = u.emp_no WHERE u.username = 'emp_zhang'")"
MGR_ZHOU_NO="$(dbq "SELECT e.emp_no FROM user_account u JOIN employee e ON e.emp_no = u.emp_no WHERE u.username = 'mgr_zhou'")"
MGR_WU_NO="$(dbq "SELECT e.emp_no FROM user_account u JOIN employee e ON e.emp_no = u.emp_no WHERE u.username = 'mgr_wu'")"
GONE_NAME="$(dbq "SELECT name FROM employee WHERE status = 'RESIGNED' ORDER BY emp_no LIMIT 1")"

# ------------------------------------------------------------
# A1 未登录 GET /me/home → 302 到 /login
# ------------------------------------------------------------
meta="$(meta_get "$BASE/me/home")"
read -r a1_code a1_url <<< "$meta"
if [ "$a1_code" = "302" ] && [[ "$a1_url" == *"/login" ]]; then
    pass "A1 未登录访问 /me/home 返回 302 并跳转 /login"
else
    fail "A1 未登录访问 /me/home（期望 302 → /login，实际 ${a1_code:-无} → ${a1_url:-无}）"
fi

# ------------------------------------------------------------
# A2 EMPLOYEE（emp_zhang）GET /hr/users → 403
# ------------------------------------------------------------
a2_jar="$(jar a2)"
login emp_zhang "$a2_jar" >/dev/null
a2_code="$(status_get -b "$a2_jar" -c "$a2_jar" "$BASE/hr/users")"
if [ "$a2_code" = "403" ]; then
    pass "A2 员工访问 /hr/users 返回 403"
else
    fail "A2 员工访问 /hr/users（期望 403，实际 ${a2_code:-无}）"
fi

# ------------------------------------------------------------
# A3 EMPLOYEE GET /mgr/analytics/data → 403，且响应体为 JSON
# ------------------------------------------------------------
a3_jar="$(jar a3)"
login emp_zhang "$a3_jar" >/dev/null
a3_code="$(curl -s -b "$a3_jar" -c "$a3_jar" -o "$WORK_DIR/a3.body" -w '%{http_code}' \
    -G --data "empNos=$(u8 "$EMP_ZHANG_NO")" "$BASE/mgr/analytics/data" 2>/dev/null || true)"
if [ "$a3_code" = "403" ] && grep -q '"ok":false' "$WORK_DIR/a3.body" 2>/dev/null; then
    pass "A3 员工访问 /mgr/analytics/data 返回 403 JSON"
else
    fail "A3 员工访问 /mgr/analytics/data（期望 403 + JSON \"ok\":false，实际 ${a3_code:-无}，响应体：$(head -c 120 "$WORK_DIR/a3.body" 2>/dev/null)）"
fi

# ------------------------------------------------------------
# A4 HR（hr_zheng）GET /mgr/resigned → 403
# ------------------------------------------------------------
a4_jar="$(jar a4)"
login hr_zheng "$a4_jar" >/dev/null
a4_code="$(status_get -b "$a4_jar" -c "$a4_jar" "$BASE/mgr/resigned")"
if [ "$a4_code" = "403" ]; then
    pass "A4 HR 访问 /mgr/resigned 返回 403"
else
    fail "A4 HR 访问 /mgr/resigned（期望 403，实际 ${a4_code:-无}）"
fi

# ------------------------------------------------------------
# A5 HR GET /hr/users?keyword=<离职员工姓名> → 200，列表不含该员工
#    页面会把 keyword 回显在搜索框里，判定时排除该输入框所在行。
# ------------------------------------------------------------
if [ -z "$GONE_NAME" ]; then
    skip "A5 HR 搜索离职员工（数据库中没有 RESIGNED 员工）"
else
    a5_jar="$(jar a5)"
    login hr_zheng "$a5_jar" >/dev/null
    a5_code="$(curl -s -b "$a5_jar" -c "$a5_jar" -o "$WORK_DIR/a5.body" -w '%{http_code}' \
        -G --data "keyword=$(u8 "$GONE_NAME")" "$BASE/hr/users" 2>/dev/null || true)"
    grep -v 'name="keyword"' "$WORK_DIR/a5.body" > "$WORK_DIR/a5.filtered" 2>/dev/null || true
    # 正向对照：同样的搜索方式搜一名在职员工，必须能搜到，证明搜索本身生效（排除“乱码关键字恰好搜不到”的假通过）
    a5_active="$(dbq "SELECT name FROM v_employee_active ORDER BY emp_no DESC LIMIT 1")"
    curl -s -b "$a5_jar" -c "$a5_jar" -o "$WORK_DIR/a5c.body" \
        -G --data "keyword=$(u8 "$a5_active")" "$BASE/hr/users" 2>/dev/null || true
    grep -v 'name="keyword"' "$WORK_DIR/a5c.body" > "$WORK_DIR/a5c.filtered" 2>/dev/null || true
    if [ "$a5_code" = "200" ] && ! grep -qF "$GONE_NAME" "$WORK_DIR/a5.filtered" \
        && grep -qF "$a5_active" "$WORK_DIR/a5c.filtered"; then
        pass "A5 HR 搜索离职员工“$GONE_NAME”返回 200 且查无此人；对照搜索在职员工“$a5_active”能搜到"
    else
        fail "A5 HR 搜索离职员工“$GONE_NAME”（期望 200 且列表不含该姓名、对照能搜到“$a5_active”，实际 ${a5_code:-无}）"
    fi
fi

# ------------------------------------------------------------
# A6 EMPLOYEE GET /me/package/data?empNo=<mgr_zhou 工号>
#    仍返回本人数据：带参数与不带参数的响应体必须完全一致。
# ------------------------------------------------------------
if [ -z "$MGR_ZHOU_NO" ]; then
    skip "A6 总包接口越权（数据库中没有 mgr_zhou）"
else
    a6_jar="$(jar a6)"
    login emp_zhang "$a6_jar" >/dev/null
    a6_with_code="$(curl -s -b "$a6_jar" -c "$a6_jar" -o "$WORK_DIR/a6.with.json" -w '%{http_code}' \
        -G --data "empNo=$(u8 "$MGR_ZHOU_NO")" "$BASE/me/package/data" 2>/dev/null || true)"
    a6_self_code="$(curl -s -b "$a6_jar" -c "$a6_jar" -o "$WORK_DIR/a6.self.json" -w '%{http_code}' \
        "$BASE/me/package/data" 2>/dev/null || true)"
    if [ "$a6_with_code" = "200" ] && [ "$a6_self_code" = "200" ] \
        && grep -q '"ok":true' "$WORK_DIR/a6.with.json" 2>/dev/null \
        && cmp -s "$WORK_DIR/a6.with.json" "$WORK_DIR/a6.self.json"; then
        pass "A6 员工带他人工号请求总包，仍返回本人数据（两次响应完全一致）"
    else
        fail "A6 员工带他人工号请求总包（期望 200、\"ok\":true 且与不带参数一致，实际 ${a6_with_code:-无}/${a6_self_code:-无}）"
    fi
fi

# ------------------------------------------------------------
# A7 已登录 EMPLOYEE POST /me/achievements，不带 _csrf → 403
# ------------------------------------------------------------
a7_jar="$(jar a7)"
login emp_zhang "$a7_jar" >/dev/null
a7_code="$(curl -s -b "$a7_jar" -c "$a7_jar" -o /dev/null -w '%{http_code}' \
    --data "title=$(u8 "csrf-test")" --data "detail=$(u8 "no-token")" \
    "$BASE/me/achievements" 2>/dev/null || true)"
if [ "$a7_code" = "403" ]; then
    pass "A7 已登录用户 POST 表单不带 _csrf 返回 403"
else
    fail "A7 已登录用户 POST 表单不带 _csrf（期望 403，实际 ${a7_code:-无}）"
fi

# ------------------------------------------------------------
# A8 已离职账号 emp_gone POST /login（口令正确）→ 200，页面含“账号已失效”
# ------------------------------------------------------------
a8_jar="$(jar a8)"
a8_code="$(curl -s -c "$a8_jar" -b "$a8_jar" -o "$WORK_DIR/a8.body" -w '%{http_code}' \
    --data "username=$(u8 "emp_gone")" --data "password=$(u8 "$DEMO_PWD")" \
    "$BASE/login" 2>/dev/null || true)"
if [ "$a8_code" = "200" ] && grep -qF "账号已失效" "$WORK_DIR/a8.body" 2>/dev/null; then
    pass "A8 已离职账号登录被拒，提示“账号已失效”"
else
    fail "A8 已离职账号登录（期望 200 且含“账号已失效”，实际 ${a8_code:-无}）"
fi

# ------------------------------------------------------------
# A9 已登录后被办理离职 → 302 到 /login?expired=1
#    破坏性用例：默认跳过，需 RUN_DESTRUCTIVE=1 且 SMOKE_VICTIM=<用户名>
# ------------------------------------------------------------
if [ "${RUN_DESTRUCTIVE:-0}" != "1" ] || [ -z "${SMOKE_VICTIM:-}" ]; then
    skip "A9 登录后被办理离职（破坏性用例，需 RUN_DESTRUCTIVE=1 且 SMOKE_VICTIM=<用户名>）"
else
    victim_no="$(dbq "SELECT e.emp_no FROM user_account u JOIN employee e ON e.emp_no = u.emp_no WHERE u.username = '${SMOKE_VICTIM}'")"
    if [ -z "$victim_no" ]; then
        skip "A9 登录后被办理离职（找不到用户 $SMOKE_VICTIM 或对应员工）"
    else
        victim_jar="$(jar a9_victim)"
        read -r a9_login_code a9_login_url <<< "$(login "$SMOKE_VICTIM" "$victim_jar")"
        if [ "$a9_login_code" != "302" ]; then
            fail "A9 办理离职前登录 $SMOKE_VICTIM（期望 302，实际 ${a9_login_code:-无} → ${a9_login_url:-无}）"
        else
            a9_hr_jar="$(jar a9_hr)"
            login hr_zheng "$a9_hr_jar" >/dev/null
            a9_csrf="$(csrf "$a9_hr_jar")"
            a9_today="$(date +%F)"
            a9_preview_code="$(curl -s -b "$a9_hr_jar" -c "$a9_hr_jar" -o "$WORK_DIR/a9.preview" -w '%{http_code}' \
                --data "empNo=$(u8 "$victim_no")" \
                --data "type=$(u8 "RESIGN")" \
                --data "lastDay=$(u8 "$a9_today")" \
                --data "rehire=$(u8 "TBD")" \
                --data "_csrf=$(u8 "$a9_csrf")" \
                "$BASE/hr/offboard/preview" 2>/dev/null || true)"
            if [ "$a9_preview_code" != "200" ] || ! grep -q '"ok":true' "$WORK_DIR/a9.preview" 2>/dev/null; then
                fail "A9 离职预览失败（期望 200 + JSON \"ok\":true，实际 ${a9_preview_code:-无}）"
            else
                a9_off_code="$(curl -s -b "$a9_hr_jar" -c "$a9_hr_jar" -o /dev/null -w '%{http_code}' \
                    --data "empNo=$(u8 "$victim_no")" \
                    --data "type=$(u8 "RESIGN")" \
                    --data "lastDay=$(u8 "$a9_today")" \
                    --data "rehire=$(u8 "TBD")" \
                    --data "confirmed=$(u8 "1")" \
                    --data "_csrf=$(u8 "$a9_csrf")" \
                    "$BASE/hr/offboard" 2>/dev/null || true)"
                meta="$(meta_get -b "$victim_jar" -c "$victim_jar" "$BASE/me/home")"
                read -r a9_code a9_url <<< "$meta"
                if [ "$a9_off_code" = "302" ] && [ "$a9_code" = "302" ] \
                    && [[ "$a9_url" == *"/login?expired=1" ]]; then
                    pass "A9 员工被办理离职后，旧会话请求 /me/home 返回 302 到 /login?expired=1"
                else
                    fail "A9 员工被办理离职后旧会话失效（期望办理 302、旧会话 302 → /login?expired=1，实际 ${a9_off_code:-无}、${a9_code:-无} → ${a9_url:-无}）"
                fi
            fi
        fi
    fi
fi

# ------------------------------------------------------------
# A10 HR 批量确认中包含本人 PENDING 业绩 → 本人那条被跳过，仍为 PENDING
# ------------------------------------------------------------
HR_PENDING_ID="$(dbq "SELECT a.id FROM achievement a JOIN user_account u ON u.emp_no = a.emp_no WHERE u.username = 'hr_zheng' AND a.status = 'PENDING' ORDER BY a.id LIMIT 1")"
if [ -z "$HR_PENDING_ID" ]; then
    skip "A10 HR 确认本人业绩（数据库中 hr_zheng 没有 PENDING 业绩）"
else
    a10_jar="$(jar a10)"
    login hr_zheng "$a10_jar" >/dev/null
    a10_csrf="$(csrf "$a10_jar")"
    a10_code="$(curl -s -b "$a10_jar" -c "$a10_jar" -o /dev/null -w '%{http_code}' \
        --data "ids=$(u8 "$HR_PENDING_ID")" \
        --data "action=$(u8 "approve")" \
        --data "_csrf=$(u8 "$a10_csrf")" \
        "$BASE/hr/achievements" 2>/dev/null || true)"
    a10_status="$(dbq "SELECT status FROM achievement WHERE id = $HR_PENDING_ID")"
    if [ "$a10_code" = "302" ] && [ "$a10_status" = "PENDING" ]; then
        pass "A10 HR 确认本人业绩被跳过，业绩 #$HR_PENDING_ID 仍为 PENDING"
    else
        fail "A10 HR 确认本人业绩（期望 302 且仍为 PENDING，实际 ${a10_code:-无}，状态=${a10_status:-无}）"
    fi
fi

# ------------------------------------------------------------
# A11 MANAGER（mgr_zhou）给自己调薪 → 403，或 302 后 flash 含“不能给自己调薪”
#     同时确认 salary.base_monthly 未变。
# ------------------------------------------------------------
MGR_ZHOU_LEVEL="$(dbq "SELECT level_code FROM employee WHERE emp_no = $MGR_ZHOU_NO")"
MGR_ZHOU_BASE="$(dbq "SELECT base_monthly FROM salary WHERE emp_no = $MGR_ZHOU_NO")"
if [ -z "$MGR_ZHOU_NO" ] || [ -z "$MGR_ZHOU_LEVEL" ] || [ -z "$MGR_ZHOU_BASE" ]; then
    skip "A11 管理者给自己调薪（缺少 mgr_zhou 的工号、职级或薪资记录）"
else
    a11_jar="$(jar a11)"
    login mgr_zhou "$a11_jar" >/dev/null
    a11_csrf="$(csrf "$a11_jar")"
    meta="$(curl -s -b "$a11_jar" -c "$a11_jar" -o "$WORK_DIR/a11.body" -w '%{http_code} %{redirect_url}' \
        --data "empNo=$(u8 "$MGR_ZHOU_NO")" \
        --data "newBase=$(u8 "999999")" \
        --data "version=$(u8 "0")" \
        --data "newLevel=$(u8 "$MGR_ZHOU_LEVEL")" \
        --data "reason=$(u8 "x")" \
        --data "_csrf=$(u8 "$a11_csrf")" \
        "$BASE/mgr/salary/adjust" 2>/dev/null || true)"
    read -r a11_code a11_url <<< "$meta"
    a11_rejected=0
    if [ "$a11_code" = "403" ]; then
        a11_rejected=1
    elif [ "$a11_code" = "302" ] && [ -n "$a11_url" ]; then
        curl -s -b "$a11_jar" -c "$a11_jar" -o "$WORK_DIR/a11.flash" "$a11_url" 2>/dev/null || true
        if grep -qF "不能给自己调薪" "$WORK_DIR/a11.flash" 2>/dev/null; then
            a11_rejected=1
        fi
    fi
    a11_base_after="$(dbq "SELECT base_monthly FROM salary WHERE emp_no = $MGR_ZHOU_NO")"
    if [ "$a11_rejected" = "1" ] && [ "$a11_base_after" = "$MGR_ZHOU_BASE" ]; then
        pass "A11 管理者给自己调薪被拒绝，月薪保持 $MGR_ZHOU_BASE"
    else
        fail "A11 管理者给自己调薪（期望 403 或 flash“不能给自己调薪”，且月薪不变；实际 ${a11_code:-无}，月薪 ${a11_base_after:-无}）"
    fi
fi

# ------------------------------------------------------------
# A12 登录后 GET /WEB-INF/jsp/me/home.jsp → 404
#     需先登录，否则 AuthFilter 会先跳转 /login。
# ------------------------------------------------------------
a12_jar="$(jar a12)"
login emp_zhang "$a12_jar" >/dev/null
a12_code="$(status_get -b "$a12_jar" -c "$a12_jar" "$BASE/WEB-INF/jsp/me/home.jsp")"
if [ "$a12_code" = "404" ]; then
    pass "A12 直接访问 /WEB-INF/jsp/me/home.jsp 返回 404"
else
    fail "A12 直接访问 /WEB-INF/jsp/me/home.jsp（期望 404，实际 ${a12_code:-无}）"
fi

# ------------------------------------------------------------
# A13 MANAGER（mgr_wu）POST /me/profile，额外带 emp_zhang 的 empNo
#     只修改本人信息；测完还原 mgr_wu 的手机号。
# ------------------------------------------------------------
if [ -z "$MGR_WU_NO" ] || [ -z "$EMP_ZHANG_NO" ]; then
    skip "A13 个人信息越权（数据库中没有 mgr_wu 或 emp_zhang）"
else
    wu_name="$(dbq "SELECT COALESCE(name, '') FROM employee WHERE emp_no = $MGR_WU_NO")"
    wu_phone="$(dbq "SELECT COALESCE(phone, '') FROM employee WHERE emp_no = $MGR_WU_NO")"
    wu_email="$(dbq "SELECT COALESCE(email, '') FROM employee WHERE emp_no = $MGR_WU_NO")"
    wu_addr="$(dbq "SELECT COALESCE(address, '') FROM employee WHERE emp_no = $MGR_WU_NO")"
    wu_ec="$(dbq "SELECT COALESCE(emergency_contact, '') FROM employee WHERE emp_no = $MGR_WU_NO")"
    wu_ep="$(dbq "SELECT COALESCE(emergency_phone, '') FROM employee WHERE emp_no = $MGR_WU_NO")"
    wu_intro="$(dbq "SELECT COALESCE(self_intro, '') FROM employee WHERE emp_no = $MGR_WU_NO")"
    zh_phone_before="$(dbq "SELECT COALESCE(phone, '') FROM employee WHERE emp_no = $EMP_ZHANG_NO")"

    # 先登记还原信息，避免中途失败留下脏数据
    RESTORE_PHONE_EMP="$MGR_WU_NO"
    RESTORE_PHONE_VALUE="$wu_phone"

    a13_jar="$(jar a13)"
    login mgr_wu "$a13_jar" >/dev/null
    a13_csrf="$(csrf "$a13_jar")"
    a13_code="$(curl -s -b "$a13_jar" -c "$a13_jar" -o /dev/null -w '%{http_code}' \
        --data "empNo=$(u8 "$EMP_ZHANG_NO")" \
        --data "name=$(u8 "$wu_name")" \
        --data "phone=$(u8 "13900000000")" \
        --data "email=$(u8 "$wu_email")" \
        --data "address=$(u8 "$wu_addr")" \
        --data "emergencyContact=$(u8 "$wu_ec")" \
        --data "emergencyPhone=$(u8 "$wu_ep")" \
        --data "selfIntro=$(u8 "$wu_intro")" \
        --data "_csrf=$(u8 "$a13_csrf")" \
        "$BASE/me/profile" 2>/dev/null || true)"

    zh_phone_after="$(dbq "SELECT COALESCE(phone, '') FROM employee WHERE emp_no = $EMP_ZHANG_NO")"
    wu_phone_after="$(dbq "SELECT COALESCE(phone, '') FROM employee WHERE emp_no = $MGR_WU_NO")"

    # 还原 mgr_wu 的手机号（空串还原为 NULL）
    wu_phone_esc=${wu_phone//\'/\'\'}
    dbx "UPDATE employee SET phone = NULLIF('$wu_phone_esc', '') WHERE emp_no = $MGR_WU_NO"
    RESTORE_PHONE_EMP=""
    RESTORE_PHONE_VALUE=""

    if [ "$a13_code" = "302" ] \
        && [ "$zh_phone_after" = "$zh_phone_before" ] \
        && [ "$wu_phone_after" = "13900000000" ]; then
        pass "A13 管理者保存个人信息时多带他人工号，仅本人手机号被更新"
    else
        fail "A13 管理者保存个人信息越权（期望 302、emp_zhang 手机号不变、mgr_wu 手机号变为 13900000000；实际 ${a13_code:-无}，emp_zhang=${zh_phone_after:-无}，mgr_wu=${wu_phone_after:-无}）"
    fi
fi

# ------------------------------------------------------------
# A14 EMPLOYEE（emp_zhang，已锁定）POST /me/profile 改 name → name 不变
# ------------------------------------------------------------
if [ -z "$EMP_ZHANG_NO" ]; then
    skip "A14 锁定档案改名（数据库中没有 emp_zhang）"
else
    zh_locked="$(dbq "SELECT info_locked FROM employee WHERE emp_no = $EMP_ZHANG_NO")"
    if [ "$zh_locked" != "1" ]; then
        # 未锁定时提交会真的改名并锁定，破坏演示数据，因此跳过
        skip "A14 锁定档案改名（emp_zhang 的 info_locked=$zh_locked，不是已锁定状态）"
    else
        zh_name_before="$(dbq "SELECT COALESCE(name, '') FROM employee WHERE emp_no = $EMP_ZHANG_NO")"
        zh_phone0="$(dbq "SELECT COALESCE(phone, '') FROM employee WHERE emp_no = $EMP_ZHANG_NO")"
        zh_email0="$(dbq "SELECT COALESCE(email, '') FROM employee WHERE emp_no = $EMP_ZHANG_NO")"
        zh_addr0="$(dbq "SELECT COALESCE(address, '') FROM employee WHERE emp_no = $EMP_ZHANG_NO")"
        zh_ec0="$(dbq "SELECT COALESCE(emergency_contact, '') FROM employee WHERE emp_no = $EMP_ZHANG_NO")"
        zh_ep0="$(dbq "SELECT COALESCE(emergency_phone, '') FROM employee WHERE emp_no = $EMP_ZHANG_NO")"
        zh_intro0="$(dbq "SELECT COALESCE(self_intro, '') FROM employee WHERE emp_no = $EMP_ZHANG_NO")"

        a14_jar="$(jar a14)"
        login emp_zhang "$a14_jar" >/dev/null
        a14_csrf="$(csrf "$a14_jar")"
        a14_code="$(curl -s -b "$a14_jar" -c "$a14_jar" -o /dev/null -w '%{http_code}' \
            --data "name=$(u8 "改名测试")" \
            --data "phone=$(u8 "$zh_phone0")" \
            --data "email=$(u8 "$zh_email0")" \
            --data "address=$(u8 "$zh_addr0")" \
            --data "emergencyContact=$(u8 "$zh_ec0")" \
            --data "emergencyPhone=$(u8 "$zh_ep0")" \
            --data "selfIntro=$(u8 "$zh_intro0")" \
            --data "_csrf=$(u8 "$a14_csrf")" \
            "$BASE/me/profile" 2>/dev/null || true)"

        zh_name_after="$(dbq "SELECT COALESCE(name, '') FROM employee WHERE emp_no = $EMP_ZHANG_NO")"
        if [ "$a14_code" = "302" ] && [ "$zh_name_after" = "$zh_name_before" ]; then
            pass "A14 已锁定档案改名被忽略，姓名仍为“$zh_name_before”"
        else
            fail "A14 已锁定档案改名（期望 302 且姓名不变，实际 ${a14_code:-无}，姓名 ${zh_name_after:-无}）"
        fi
    fi
fi

# ------------------------------------------------------------
# B1 三种角色登录后 GET /me/home → 200；按角色出现对应导航分组
# ------------------------------------------------------------
b1_ok=1
b1_detail=""

b1_hr_jar="$(jar b1_hr)"
login hr_zheng "$b1_hr_jar" >/dev/null
b1_hr_code="$(curl -s -b "$b1_hr_jar" -c "$b1_hr_jar" -o "$WORK_DIR/b1_hr.body" -w '%{http_code}' "$BASE/me/home" 2>/dev/null || true)"
if [ "$b1_hr_code" != "200" ] || ! grep -qF "人事工作台" "$WORK_DIR/b1_hr.body" 2>/dev/null; then
    b1_ok=0
    b1_detail="HR 首页 ${b1_hr_code:-无} 或缺少“人事工作台”"
fi

b1_mgr_jar="$(jar b1_mgr)"
login mgr_zhou "$b1_mgr_jar" >/dev/null
b1_mgr_code="$(curl -s -b "$b1_mgr_jar" -c "$b1_mgr_jar" -o "$WORK_DIR/b1_mgr.body" -w '%{http_code}' "$BASE/me/home" 2>/dev/null || true)"
if [ "$b1_mgr_code" != "200" ] || ! grep -qF "管理中心" "$WORK_DIR/b1_mgr.body" 2>/dev/null; then
    b1_ok=0
    b1_detail="${b1_detail:+$b1_detail；}管理者首页 ${b1_mgr_code:-无} 或缺少“管理中心”"
fi

b1_emp_jar="$(jar b1_emp)"
login emp_zhang "$b1_emp_jar" >/dev/null
b1_emp_code="$(curl -s -b "$b1_emp_jar" -c "$b1_emp_jar" -o "$WORK_DIR/b1_emp.body" -w '%{http_code}' "$BASE/me/home" 2>/dev/null || true)"
if [ "$b1_emp_code" != "200" ] \
    || grep -qF "人事工作台" "$WORK_DIR/b1_emp.body" 2>/dev/null \
    || grep -qF "管理中心" "$WORK_DIR/b1_emp.body" 2>/dev/null; then
    b1_ok=0
    b1_detail="${b1_detail:+$b1_detail；}员工首页 ${b1_emp_code:-无} 或出现了管理导航"
fi

if [ "$b1_ok" = "1" ]; then
    pass "B1 三种角色首页均返回 200，导航分组按角色正确显示"
else
    fail "B1 三种角色首页与导航（$b1_detail）"
fi

# ------------------------------------------------------------
# B2 emp_li 首次登录 → 302 到 /me/password（不实际改密）
# ------------------------------------------------------------
b2_jar="$(jar b2)"
read -r b2_code b2_url <<< "$(login emp_li "$b2_jar")"
if [ "$b2_code" = "302" ] && [[ "$b2_url" == *"/me/password" ]]; then
    pass "B2 新员工 emp_li 首次登录被强制跳转 /me/password"
else
    fail "B2 新员工 emp_li 首次登录（期望 302 → /me/password，实际 ${b2_code:-无} → ${b2_url:-无}）"
fi

# ------------------------------------------------------------
# B3 中文无乱码：GET /login 页面包含“人事管理系统”
# ------------------------------------------------------------
b3_code="$(curl -s -o "$WORK_DIR/b3.body" -w '%{http_code}' "$BASE/login" 2>/dev/null || true)"
if [ "$b3_code" = "200" ] && grep -qF "人事管理系统" "$WORK_DIR/b3.body" 2>/dev/null; then
    pass "B3 登录页中文正常显示“人事管理系统”"
else
    fail "B3 登录页中文编码（期望 200 且含“人事管理系统”，实际 ${b3_code:-无}）"
fi

# ------------------------------------------------------------
# A15–A18 路径规范化绕过：AuthFilter 必须按容器规范化后的路径判断前缀。
#   --path-as-is 让 curl 原样发送 //、/../ 等写法，不在客户端先规范化。
# ------------------------------------------------------------
a15_jar="$(jar a15)"
login emp_zhang "$a15_jar" >/dev/null
a15_bad=""
for p in "//mgr/employees" "/me/../mgr/employees" "/%6dgr/employees" "/./mgr/employees" "//hr/users" "/me/../hr/pay-items" "//mgr/rewards"; do
    c="$(status_get --path-as-is -b "$a15_jar" -c "$a15_jar" "$BASE$p")"
    [ "$c" = "403" ] || a15_bad="$a15_bad $p→${c:-无}"
done
if [ -z "$a15_bad" ]; then
    pass "A15 员工用 //、/../、%6d 写法访问 /mgr/*、/hr/* 全部返回 403"
else
    fail "A15 员工绕过前缀判断（期望全部 403，实际：$a15_bad）"
fi

a16_bad=""
for p in "/static/../mgr/employees" "/static/../hr/users" "//mgr/employees" "/static/../me/home"; do
    read -r c u <<< "$(meta_get --path-as-is "$BASE$p")"
    # 未登录：跳登录页（302）或拒绝（403），绝不能是 200
    if [ "$c" = "200" ]; then a16_bad="$a16_bad $p→200"; fi
done
if [ -z "$a16_bad" ]; then
    pass "A16 匿名用 /static/../ 与 // 访问受保护页面不会得到 200"
else
    fail "A16 匿名访问越权（$a16_bad）"
fi

a17_jar="$(jar a17)"
login hr_zheng "$a17_jar" >/dev/null
a17_code="$(status_get --path-as-is -b "$a17_jar" -c "$a17_jar" "$BASE//mgr/employees")"
a17_ok="$(status_get --path-as-is -b "$a17_jar" -c "$a17_jar" "$BASE//hr/users")"
if [ "$a17_code" = "403" ] && [ "$a17_ok" = "200" ]; then
    pass "A17 HR 经 // 写法访问 /mgr/* 被拒（403），访问自己的 /hr/* 仍正常（200）"
else
    fail "A17 HR 路径规范化（期望 403 与 200，实际 ${a17_code:-无} 与 ${a17_ok:-无}）"
fi

# A18 搜索框里的 % 与 _ 是普通字符，不是 LIKE 通配符
a18_jar="$(jar a18)"
login hr_zheng "$a18_jar" >/dev/null
curl -s -b "$a18_jar" -c "$a18_jar" -o "$WORK_DIR/a18_all.body" "$BASE/hr/users" 2>/dev/null
curl -s -b "$a18_jar" -c "$a18_jar" -o "$WORK_DIR/a18_pct.body" "$BASE/hr/users?keyword=%25" 2>/dev/null
curl -s -b "$a18_jar" -c "$a18_jar" -o "$WORK_DIR/a18_us.body" "$BASE/hr/users?keyword=_" 2>/dev/null
n_all="$(grep -c '<tr' "$WORK_DIR/a18_all.body" || true)"
n_pct="$(grep -c '<tr' "$WORK_DIR/a18_pct.body" || true)"
n_us="$(grep -c '<tr' "$WORK_DIR/a18_us.body" || true)"
if [ "${n_pct:-1}" -lt "${n_all:-0}" ] && [ "${n_us:-1}" -lt "${n_all:-0}" ]; then
    pass "A18 搜索 % 与 _ 不再匹配全部员工（全部 $n_all 行，% → $n_pct 行，_ → $n_us 行）"
else
    fail "A18 搜索通配符（% 与 _ 应少于全部 $n_all 行，实际 % → $n_pct，_ → $n_us）"
fi

# A19 HR 不能为管理者办理离职：候选列表没有管理者；对管理者预览 / 办理都被拒（403），且管理者仍在职
if [ -z "$MGR_WU_NO" ]; then
    skip "A19 HR 为管理者办理离职（缺少 mgr_wu）"
else
    a19_jar="$(jar a19)"
    login hr_zheng "$a19_jar" >/dev/null
    a19_csrf="$(csrf "$a19_jar")"
    curl -s -b "$a19_jar" -c "$a19_jar" -o "$WORK_DIR/a19_form.body" "$BASE/hr/offboard" 2>/dev/null || true
    a19_listed="$(grep -c "value=\"$MGR_WU_NO\"" "$WORK_DIR/a19_form.body" || true)"
    a19_listed_ok="$(grep -c 'value="1[0-9]\{4\}"' "$WORK_DIR/a19_form.body" || true)"
    a19_prev="$(curl -s -b "$a19_jar" -c "$a19_jar" -o /dev/null -w '%{http_code}' \
        --data "empNo=$(u8 "$MGR_WU_NO")" --data "type=$(u8 "RESIGN")" \
        --data "lastDay=$(date +%F)" --data "_csrf=$(u8 "$a19_csrf")" \
        "$BASE/hr/offboard/preview" 2>/dev/null || true)"
    a19_do="$(curl -s -b "$a19_jar" -c "$a19_jar" -o /dev/null -w '%{http_code}' \
        --data "empNo=$(u8 "$MGR_WU_NO")" --data "type=$(u8 "RESIGN")" \
        --data "lastDay=$(date +%F)" --data "confirmed=1" --data "_csrf=$(u8 "$a19_csrf")" \
        "$BASE/hr/offboard" 2>/dev/null || true)"
    a19_status="$(dbq "SELECT status FROM employee WHERE emp_no = $MGR_WU_NO")"
    if [ "$a19_listed" = "0" ] && [ "${a19_listed_ok:-0}" -gt 0 ] && [ "$a19_prev" = "403" ] \
        && [ "$a19_do" = "403" ] && [ "$a19_status" = "ACTIVE" ]; then
        pass "A19 HR 不能为管理者办理离职（候选列表无管理者，预览 403，办理 403，状态仍为 ACTIVE）"
    else
        fail "A19 HR 为管理者办理离职（候选含管理者=$a19_listed，候选总数=$a19_listed_ok，预览=${a19_prev:-无}，办理=${a19_do:-无}，状态=${a19_status:-无}）"
    fi
fi

# ------------------------------------------------------------
# 汇总
# ------------------------------------------------------------
printf '\n汇总：PASS=%d FAIL=%d SKIP=%d\n' "$PASS" "$FAIL" "$SKIP"
if [ "$FAIL" -gt 0 ]; then
    exit 1
fi
exit 0
