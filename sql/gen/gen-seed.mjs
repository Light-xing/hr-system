#!/usr/bin/env node
/* ============================================================
 * gen-seed.mjs —— 演示数据生成器（固定种子，可复现）
 * 用法：node sql/gen/gen-seed.mjs > sql/03_seed_demo.sql
 * 时间基准：运行时本地日期，可用 SEED_TODAY=YYYY-MM-DD 覆盖
 * 只依赖 Node 内置模块，不需要第三方包。
 * ============================================================ */

// ---------------- 伪随机数（mulberry32） ----------------
function mulberry32(seed) {
  let a = seed >>> 0;
  return function () {
    a = (a + 0x6d2b79f5) >>> 0;
    let t = a;
    t = Math.imul(t ^ (t >>> 15), t | 1);
    t ^= t + Math.imul(t ^ (t >>> 7), t | 61);
    return ((t ^ (t >>> 14)) >>> 0) / 4294967296;
  };
}
const rng = mulberry32(20261106);
const ri = (min, max) => min + Math.floor(rng() * (max - min + 1));
const chance = (p) => rng() < p;
const pick = (arr) => arr[Math.floor(rng() * arr.length)];
function shuffle(arr) {
  for (let i = arr.length - 1; i > 0; i--) {
    const j = Math.floor(rng() * (i + 1));
    [arr[i], arr[j]] = [arr[j], arr[i]];
  }
  return arr;
}
function weighted(items) {
  let r = rng();
  let acc = 0;
  for (const [value, weight] of items) {
    acc += weight;
    if (r <= acc) return value;
  }
  return items[items.length - 1][0];
}

// ---------------- 日期工具（统一用 UTC 构造，避免时区偏移） ----------------
const DAY_MS = 86400000;
const pad2 = (n) => String(n).padStart(2, '0');

function parseDate(s) {
  const [y, m, d] = s.split('-').map(Number);
  return new Date(Date.UTC(y, m - 1, d));
}
function dstr(d) {
  return `${d.getUTCFullYear()}-${pad2(d.getUTCMonth() + 1)}-${pad2(d.getUTCDate())}`;
}
function daysInMonth(year, month1) {
  return new Date(Date.UTC(year, month1, 0)).getUTCDate();
}
function addDays(d, n) {
  return new Date(d.getTime() + n * DAY_MS);
}
function addMonths(d, n) {
  const total = d.getUTCFullYear() * 12 + d.getUTCMonth() + n;
  const y = Math.floor(total / 12);
  const m = total - y * 12;
  const day = Math.min(d.getUTCDate(), daysInMonth(y, m + 1));
  return new Date(Date.UTC(y, m, day));
}
function addYears(d, n) {
  return addMonths(d, n * 12);
}
function monthEnd(year, month1) {
  return `${year}-${pad2(month1)}-${pad2(daysInMonth(year, month1))}`;
}

function localToday() {
  const d = new Date();
  return `${d.getFullYear()}-${pad2(d.getMonth() + 1)}-${pad2(d.getDate())}`;
}
const TODAY_STR = process.env.SEED_TODAY || localToday();
const TODAY = parseDate(TODAY_STR);
const TODAY_YEAR = TODAY.getUTCFullYear();

const r2 = (x) => Math.round((x + Number.EPSILON) * 100) / 100;
const r4 = (x) => Math.round((x + Number.EPSILON) * 10000) / 10000;

// ---------------- 配置：职级带宽 ----------------
const LEVELS = {
  P5: { rank: 1, min: 12000, mid: 16000, max: 20000, title: '工程师' },
  P6: { rank: 2, min: 20000, mid: 27000, max: 34000, title: '高级工程师' },
  P7: { rank: 3, min: 30000, mid: 40000, max: 50000, title: '资深工程师' },
  P8: { rank: 4, min: 45000, mid: 58000, max: 72000, title: '专家' },
  M1: { rank: 3, min: 32000, mid: 42000, max: 52000, title: '主管' },
  M2: { rank: 4, min: 48000, mid: 62000, max: 76000, title: '经理' },
  M3: { rank: 5, min: 70000, mid: 88000, max: 106000, title: '总监' },
};
const GRADES = {
  O: { bucket: 'HIGH', coef: 2.0 },
  'E+': { bucket: 'HIGH', coef: 1.6 },
  E: { bucket: 'HIGH', coef: 1.3 },
  'M+': { bucket: 'MID', coef: 1.1 },
  M: { bucket: 'MID', coef: 1.0 },
  'M-': { bucket: 'LOW', coef: 0.7 },
  I: { bucket: 'LOW', coef: 0.3 },
  F: { bucket: 'LOW', coef: 0.0 },
};
const PASSWORD_HASH = '$2a$10$qJ1HCFhr3M/akkgWF/Hwa.VaLynZgZQpNYMPwyXuy.ZqMEyuEe9ra';

// 调薪轮次：生效日 -> 周期
const ROUNDS = [
  { d: '2025-03-01', c: 1 },
  { d: '2025-09-01', c: 2 },
  { d: '2026-03-01', c: 3 },
  { d: '2026-09-01', c: 4 },
];
const CYCLE = { '2024H2': 1, '2025H1': 2, '2025H2': 3, '2026H1': 4, '2026H2': 5 };

// ---------------- 部门 ----------------
const DEPARTMENTS = [
  { id: 1, name: '研发部' },
  { id: 2, name: '产品部' },
  { id: 3, name: '人力行政部' },
];

// ---------------- 员工定义 ----------------
const EMP_ZHANG_HIRE = dstr(addMonths(TODAY, -41)); // 约 TODAY 往前 3 年 5 个月
const EMP_LI_HIRE = dstr(addDays(TODAY, -20));

const EMP_DEFS = [
  { no: 10001, user: 'mgr_zhou', name: '周明远', py: 'zhoumingyuan', dept: 1, pos: '研发总监', level: 'M3', hire: '2018-04-02', role: 'MANAGER', gender: 'M' },
  { no: 10002, user: 'mgr_wu', name: '吴清和', py: 'wuqinghe', dept: 2, pos: '产品总监', level: 'M2', hire: '2019-06-17', role: 'MANAGER', gender: 'M' },
  { no: 10003, user: 'hr_zheng', name: '郑婉宁', py: 'zhengwanning', dept: 3, pos: '人力资源经理', level: 'P7', hire: '2020-03-09', role: 'HR', gender: 'F' },
  { no: 10004, user: 'hr_wang', name: '王思睿', py: 'wangsirui', dept: 3, pos: '招聘主管', level: 'P6', hire: '2021-08-23', role: 'HR', gender: 'F' },
  { no: 10005, user: 'emp_zhang', name: '张承宇', py: 'zhangchengyu', dept: 1, pos: '后端工程师', level: 'P6', hire: EMP_ZHANG_HIRE, role: 'EMPLOYEE', gender: 'M' },
  { no: 10006, user: 'emp_li', name: '李沐阳', py: 'limuyang', dept: 1, pos: '前端工程师', level: 'P5', hire: EMP_LI_HIRE, role: 'EMPLOYEE', gender: 'M' },
  { no: 10007, user: 'u10007', name: '陈书恒', py: 'chenshuheng', dept: 1, pos: '后端工程师', level: 'P6', hire: '2022-02-14', role: 'EMPLOYEE', gender: 'M' },
  { no: 10008, user: 'u10008', name: '林嘉树', py: 'linjiashu', dept: 1, pos: '后端工程师', level: 'P6', hire: '2019-11-04', role: 'EMPLOYEE', gender: 'M' },
  { no: 10009, user: 'u10009', name: '赵启明', py: 'zhaoqiming', dept: 1, pos: '架构师', level: 'P8', hire: '2018-09-03', role: 'EMPLOYEE', gender: 'M' },
  { no: 10010, user: 'u10010', name: '许安然', py: 'xuanran', dept: 1, pos: '前端工程师', level: 'P5', hire: '2024-05-20', role: 'EMPLOYEE', gender: 'F' },
  { no: 10011, user: 'u10011', name: '何雨桐', py: 'heyutong', dept: 1, pos: '前端工程师', level: 'P6', hire: '2021-04-12', role: 'EMPLOYEE', gender: 'F' },
  { no: 10012, user: 'u10012', name: '郭子航', py: 'guozihang', dept: 1, pos: '测试工程师', level: 'P5', hire: '2023-11-20', role: 'EMPLOYEE', gender: 'M' },
  { no: 10013, user: 'u10013', name: '沈若溪', py: 'shenruoxi', dept: 1, pos: '测试开发工程师', level: 'P5', hire: '2020-07-27', role: 'EMPLOYEE', gender: 'F' },
  { no: 10014, user: 'u10014', name: '蒋文博', py: 'jiangwenbo', dept: 1, pos: '测试工程师', level: 'P6', hire: '2022-10-10', role: 'EMPLOYEE', gender: 'M' },
  { no: 10015, user: 'u10015', name: '罗景川', py: 'luojingchuan', dept: 1, pos: '研发经理', level: 'M1', hire: '2018-07-16', role: 'EMPLOYEE', gender: 'M' },
  { no: 10016, user: 'u10016', name: '梁骁', py: 'liangxiao', dept: 1, pos: '后端工程师', level: 'P7', hire: '2023-03-01', role: 'EMPLOYEE', gender: 'M' },
  { no: 10017, user: 'u10017', name: '韩一诺', py: 'hanyinuo', dept: 1, pos: '前端工程师', level: 'P5', hire: '2025-02-24', role: 'EMPLOYEE', gender: 'F' },
  { no: 10018, user: 'u10018', name: '谢知远', py: 'xiezhiyuan', dept: 1, pos: '运维工程师', level: 'P6', hire: '2019-05-06', role: 'EMPLOYEE', gender: 'M' },
  { no: 10019, user: 'u10019', name: '唐婉清', py: 'tangwanqing', dept: 2, pos: '产品经理', level: 'M1', hire: '2020-12-01', role: 'EMPLOYEE', gender: 'F' },
  { no: 10020, user: 'u10020', name: '冯亦辰', py: 'fengyichen', dept: 2, pos: '交互设计师', level: 'P6', hire: '2022-06-13', role: 'EMPLOYEE', gender: 'M' },
  { no: 10021, user: 'u10021', name: '曹语汐', py: 'caoyuxi', dept: 2, pos: '交互设计师', level: 'P5', hire: '2024-09-02', role: 'EMPLOYEE', gender: 'F' },
  { no: 10022, user: 'u10022', name: '彭嘉禾', py: 'pengjiahe', dept: 2, pos: '运营专员', level: 'P5', hire: '2021-11-15', role: 'EMPLOYEE', gender: 'M' },
  { no: 10023, user: 'u10023', name: '董思远', py: 'dongsiyuan', dept: 2, pos: '产品经理', level: 'P7', hire: '2023-08-07', role: 'EMPLOYEE', gender: 'M' },
  { no: 10024, user: 'u10024', name: '袁静姝', py: 'yuanjingshu', dept: 2, pos: '用户研究员', level: 'P6', hire: '2019-02-25', role: 'EMPLOYEE', gender: 'F' },
  { no: 10025, user: 'u10025', name: '苏子墨', py: 'suzimo', dept: 2, pos: '产品助理', level: 'P5', hire: '2025-04-14', role: 'EMPLOYEE', gender: 'M' },
  { no: 10026, user: 'u10026', name: '杜明轩', py: 'dumingxuan', dept: 2, pos: '数据分析师', level: 'P6', hire: '2026-03-02', role: 'EMPLOYEE', gender: 'M' },
  { no: 10027, user: 'u10027', name: '卢诗涵', py: 'lushihan', dept: 2, pos: '运营专员', level: 'P5', hire: '2024-01-08', role: 'EMPLOYEE', gender: 'F' },
  { no: 10028, user: 'u10028', name: '汪慧玲', py: 'wanghuiling', dept: 3, pos: 'HRBP', level: 'P6', hire: '2022-05-16', role: 'EMPLOYEE', gender: 'F' },
  { no: 10029, user: 'u10029', name: '范晓彤', py: 'fanxiaotong', dept: 3, pos: '招聘专员', level: 'P5', hire: '2024-03-11', role: 'EMPLOYEE', gender: 'F' },
  { no: 10030, user: 'u10030', name: '石佳宁', py: 'shijianing', dept: 3, pos: '行政专员', level: 'P5', hire: '2021-07-05', role: 'EMPLOYEE', gender: 'F' },
  { no: 10031, user: 'u10031', name: '龚雪', py: 'gongxue', dept: 3, pos: '薪酬绩效专员', level: 'P6', hire: '2020-09-21', role: 'EMPLOYEE', gender: 'F' },
  { no: 10032, user: 'u10032', name: '段绍辉', py: 'duanshaohui', dept: 3, pos: '行政主管', level: 'M1', hire: '2018-12-17', role: 'EMPLOYEE', gender: 'M' },
  { no: 10033, user: 'emp_gone', name: '侯文静', py: 'houwenjing', dept: 3, pos: '行政专员', level: 'P5', hire: '2020-04-13', role: 'EMPLOYEE', gender: 'F' },
];

// 晋升：共 3 次（含 emp_zhang）
const PROMOTIONS = [
  { no: 10005, date: '2025-09-01', cycleId: 2, to: 'P7' },
  { no: 10013, date: '2025-09-01', cycleId: 2, to: 'P6' },
  { no: 10008, date: '2026-03-01', cycleId: 3, to: 'P7' },
];

// 薪酬构成调整：共 6 次
const PAY_ITEM_CHANGES = [
  { no: 10005, date: '2025-04-01', allowance: 1500 },
  { no: 10011, date: '2024-07-01', months: 14 },
  { no: 10015, date: '2025-11-01', allowance: 2000 },
  { no: 10020, date: '2025-04-01', months: 15 },
  { no: 10028, date: '2026-04-01', allowance: 1200 },
  { no: 10002, date: '2026-04-01', allowance: 2500 },
];

// 离职：最后工作日分别在 TODAY 前 1 / 3 / 6 个月
const RESIGN_DEFS = {
  10018: { type: 'LAYOFF_NO_NOTICE', monthsAgo: 6, multiplier: 1, rehire: 'NO', reason: '岗位编制收缩，公司未提前三十日书面通知即解除劳动合同。' },
  10027: { type: 'RESIGN', monthsAgo: 1, multiplier: 0, rehire: 'TBD', reason: '个人职业规划调整，主动提出离职。' },
  10033: { type: 'MUTUAL', monthsAgo: 3, multiplier: 1, rehire: 'YES', reason: '组织架构调整，双方协商一致解除劳动合同。' },
};

// ---------------- 档案素材 ----------------
const NATIVE_PLACES = ['湖北武汉', '湖南长沙', '四川成都', '河南郑州', '山东济南', '江苏南京', '浙江杭州', '安徽合肥', '江西南昌', '福建福州', '陕西西安', '辽宁沈阳', '广东广州', '广西南宁', '云南昆明'];
const SCHOOLS = ['华中科技大学', '西安电子科技大学', '武汉理工大学', '南京邮电大学', '杭州电子科技大学', '中南大学', '重庆邮电大学', '合肥工业大学', '东北大学', '福州大学', '郑州大学', '湖南大学'];
const MAJORS = {
  tech: ['计算机科学与技术', '软件工程', '信息安全', '通信工程', '电子信息工程'],
  product: ['工商管理', '信息管理与信息系统', '工业设计', '市场营销', '统计学'],
  hr: ['人力资源管理', '行政管理', '劳动与社会保障', '工商管理', '心理学'],
};
const CITIES = ['武汉市洪山区', '武汉市东湖高新区', '长沙市岳麓区', '成都市武侯区', '杭州市余杭区', '南京市建邺区', '合肥市蜀山区', '西安市雁塔区'];
const ROADS = ['光谷大道', '关山大道', '麓山南路', '天府三街', '文一西路', '江东中路', '黄山路', '科技路'];
const INTRO = {
  1: '热爱工程实践，关注系统稳定性与代码质量，习惯把复杂问题拆解成可验证的小步骤。业余时间喜欢阅读和长跑。',
  2: '关注用户价值与产品细节，擅长跨团队协作推动项目落地，喜欢用数据验证判断。',
  3: '做事细致，重视流程与员工体验，希望在组织发展中持续成长，业余喜欢烘焙和摄影。',
};

// ---------------- 生成员工对象 ----------------
const employees = EMP_DEFS.map((def) => {
  const emp = { ...def, startLevel: def.level, status: 'ACTIVE', lastDay: null };
  if (RESIGN_DEFS[def.no]) {
    emp.status = 'RESIGNED';
    emp.lastDay = dstr(addMonths(TODAY, -RESIGN_DEFS[def.no].monthsAgo));
  }
  return emp;
}).sort((a, b) => a.no - b.no);
const empByNo = new Map(employees.map((e) => [e.no, e]));

for (const emp of employees) {
  const hire = parseDate(emp.hire);
  if (emp.no === 10006) {
    // 新员工：档案尚未锁定，锁定字段与联系方式留空
    emp.gender = null;
    emp.birthDate = null;
    emp.nativePlace = null;
    emp.education = null;
    emp.school = null;
    emp.major = null;
    emp.phone = null;
    emp.email = null;
    emp.address = null;
    emp.emergencyContact = null;
    emp.emergencyPhone = null;
    emp.selfIntro = null;
    emp.infoLocked = 0;
    emp.profileSubmittedAt = null;
    continue;
  }
  const ageAtHire = ri(22, 36);
  emp.birthDate = dstr(addYears(hire, -ageAtHire));
  emp.nativePlace = pick(NATIVE_PLACES);
  const eduRoll = rng();
  emp.education = eduRoll < 0.1 ? 'COLLEGE' : eduRoll < 0.55 ? 'BACHELOR' : eduRoll < 0.95 ? 'MASTER' : 'DOCTOR';
  const pool = emp.dept === 1 ? MAJORS.tech : emp.dept === 2 ? MAJORS.product : MAJORS.hr;
  emp.school = pick(SCHOOLS);
  emp.major = pick(pool);
  const suffix = String(10000000 + emp.no * 37 + ri(0, 9)).slice(-8);
  emp.phone = '1' + pick(['36', '38', '39', '58', '86', '88']) + suffix;
  emp.email = `${emp.py}@xinghetech.cn`;
  emp.address = `${pick(CITIES)}${pick(ROADS)}${ri(1, 199)}号`;
  emp.emergencyContact = `${pick(['李', '王', '张', '刘', '陈', '杨', '黄', '周'])}${pick(['建国', '秀兰', '志强', '海燕', '明', '芳', '立新', '静'])}`;
  emp.emergencyPhone = '1' + pick(['35', '37', '50', '59', '87', '89']) + String(20000000 + emp.no * 53 + ri(0, 9)).slice(-8);
  emp.selfIntro = INTRO[emp.dept];
  emp.infoLocked = 1;
  const submitted = addDays(hire, ri(1, 10));
  emp.profileSubmittedAt = `${dstr(submitted)} ${pad2(ri(9, 18))}:${pad2(ri(0, 59))}:00`;
}

// ---------------- 绩效周期 ----------------
const CYCLES = [
  { id: 1, name: '2024H2', start: '2024-07-01', end: '2024-12-31', status: 'CLOSED', closedAt: '2025-01-15 18:00:00' },
  { id: 2, name: '2025H1', start: '2025-01-01', end: '2025-06-30', status: 'CLOSED', closedAt: '2025-07-15 18:00:00' },
  { id: 3, name: '2025H2', start: '2025-07-01', end: '2025-12-31', status: 'CLOSED', closedAt: '2026-01-15 18:00:00' },
  { id: 4, name: '2026H1', start: '2026-01-01', end: '2026-06-30', status: 'CLOSED', closedAt: '2026-07-15 18:00:00' },
  { id: 5, name: '2026H2', start: '2026-07-01', end: '2026-12-31', status: 'OPEN', closedAt: null },
];
const cycleById = new Map(CYCLES.map((c) => [c.id, c]));

function employedOn(emp, dateStr) {
  if (dateStr < emp.hire) return false;
  return emp.status === 'ACTIVE' || dateStr <= emp.lastDay;
}

// ---------------- 薪资快照生成 ----------------
function onboardPackage(emp) {
  const band = LEVELS[emp.startLevel];
  const base = r2(band.min + (band.mid - band.min) * (0.55 + rng() * 0.35));
  const allowance = ri(0, 20) * 100;
  const roll = rng();
  const months = roll < 0.55 ? 13 : roll < 0.85 ? 14 : roll < 0.95 ? 15 : 16;
  return { base: Math.min(base, band.max), allowance, months };
}

function managerOperator(emp, dateStr) {
  const d = parseDate(dateStr);
  if (emp.no === 10001) return d >= parseDate('2019-06-17') ? 10002 : null;
  if (emp.no === 10002) return 10001;
  if (emp.dept === 2 && d >= parseDate('2019-06-17')) return 10002;
  return 10001;
}

function hrOperator(emp) {
  return emp.no === 10003 ? 10004 : 10003;
}

function onboardOperator(emp) {
  return emp.no === 10003 ? 10001 : 10003;
}

const ADJUST_REASONS = ['年度绩效调薪', '司龄与绩效综合调薪', '绩效对标市场调薪', '岗位职责扩展调薪'];

const eventsByEmp = new Map();
const pendingDept1Round = new Set();
const pendingOtherRound = new Set();

for (const emp of employees) {
  const hire = parseDate(emp.hire);
  const cutoff = emp.status === 'RESIGNED' ? emp.lastDay : TODAY_STR;
  const events = [{ date: emp.hire, kind: 'ONBOARD' }];
  for (const p of PROMOTIONS.filter((x) => x.no === emp.no)) {
    events.push({ date: p.date, kind: 'PROMOTION', to: p.to, cycleId: p.cycleId });
  }
  for (const p of PAY_ITEM_CHANGES.filter((x) => x.no === emp.no)) {
    events.push({ date: p.date, kind: 'PAY_ITEMS', allowance: p.allowance, months: p.months });
  }
  const occupied = new Set(events.map((e) => e.date));

  for (let k = 1; ; k++) {
    const anniv = addYears(hire, k);
    if (dstr(anniv) > cutoff) break;
    if (dstr(anniv) < '2025-03-01') {
      if (!chance(0.6)) continue;
      const eff = dstr(anniv);
      if (occupied.has(eff)) continue;
      occupied.add(eff);
      events.push({ date: eff, kind: 'ADJUST', cycleId: null });
    } else {
      const round = ROUNDS.find((r) => parseDate(r.d) >= anniv);
      if (!round) continue;
      if (round.d > cutoff) continue;
      if (round.d === '2026-09-01') {
        if (emp.dept === 1 && emp.status === 'ACTIVE') {
          pendingDept1Round.add(emp.no);
        } else if (chance(0.55)) {
          pendingOtherRound.add(emp.no);
        }
        continue;
      }
      if (!chance(0.55)) continue;
      if (occupied.has(round.d)) continue;
      occupied.add(round.d);
      events.push({ date: round.d, kind: 'ADJUST', cycleId: round.c });
    }
  }
  eventsByEmp.set(emp.no, events);
}

const changeLists = new Map();

function buildPhase1(emp) {
  const events = eventsByEmp.get(emp.no).slice().sort((a, b) => a.date.localeCompare(b.date));
  const list = [];
  let cur = null;
  for (const ev of events) {
    if (ev.kind === 'ONBOARD') {
      const pkg = onboardPackage(emp);
      cur = { base: pkg.base, allowance: pkg.allowance, months: pkg.months, level: emp.startLevel };
      list.push({
        empNo: emp.no,
        changeType: 'ONBOARD',
        cycleId: null,
        oldBase: null,
        newBase: cur.base,
        oldLevel: null,
        newLevel: cur.level,
        oldAllowance: null,
        newAllowance: cur.allowance,
        oldMonths: null,
        newMonths: cur.months,
        raisePct: null,
        reason: '入职定薪',
        operator: onboardOperator(emp),
        effectiveDate: ev.date,
      });
      continue;
    }
    const oldBase = cur.base;
    const oldLevel = cur.level;
    const oldAllowance = cur.allowance;
    const oldMonths = cur.months;
    if (ev.kind === 'ADJUST') {
      const band = LEVELS[cur.level];
      if (oldBase * 1.03 > band.max) continue;
      const pct = 0.03 + rng() * 0.12;
      let newBase = r2(oldBase * (1 + pct));
      if (newBase > band.max) newBase = band.max;
      if (newBase <= oldBase) continue;
      const operator = managerOperator(emp, ev.date);
      if (operator == null) continue;
      list.push({
        empNo: emp.no,
        changeType: 'ADJUST',
        cycleId: ev.cycleId,
        oldBase,
        newBase,
        oldLevel,
        newLevel: cur.level,
        oldAllowance,
        newAllowance: cur.allowance,
        oldMonths,
        newMonths: cur.months,
        raisePct: r4((newBase - oldBase) / oldBase),
        reason: pick(ADJUST_REASONS),
        operator,
        effectiveDate: ev.date,
      });
      cur.base = newBase;
    } else if (ev.kind === 'PROMOTION') {
      const band = LEVELS[ev.to];
      if (LEVELS[ev.to].rank <= LEVELS[cur.level].rank) throw new Error(`promotion must raise rank: ${emp.no}`);
      let newBase = r2(Math.max(band.min, Math.min(band.max, oldBase * 1.18)));
      if (newBase <= oldBase) newBase = r2(Math.min(band.max, oldBase * 1.05));
      const operator = managerOperator(emp, ev.date);
      if (operator == null) throw new Error(`no promotion operator for ${emp.no}`);
      list.push({
        empNo: emp.no,
        changeType: 'PROMOTION',
        cycleId: ev.cycleId,
        oldBase,
        newBase,
        oldLevel,
        newLevel: ev.to,
        oldAllowance,
        newAllowance: cur.allowance,
        oldMonths,
        newMonths: cur.months,
        raisePct: r4((newBase - oldBase) / oldBase),
        reason: '晋升调薪',
        operator,
        effectiveDate: ev.date,
      });
      cur.base = newBase;
      cur.level = ev.to;
    } else if (ev.kind === 'PAY_ITEMS') {
      const newAllowance = ev.allowance != null ? ev.allowance : cur.allowance;
      const newMonths = ev.months != null ? ev.months : cur.months;
      if (newAllowance === cur.allowance && newMonths === cur.months) continue;
      list.push({
        empNo: emp.no,
        changeType: 'PAY_ITEMS',
        cycleId: null,
        oldBase,
        newBase: oldBase,
        oldLevel,
        newLevel: cur.level,
        oldAllowance,
        newAllowance,
        oldMonths,
        newMonths,
        raisePct: 0,
        reason: '薪酬结构调整',
        operator: hrOperator(emp),
        effectiveDate: ev.date,
      });
      cur.allowance = newAllowance;
      cur.months = newMonths;
    }
  }
  changeLists.set(emp.no, list);
}

function salaryAtPhase1(empNo, dateStr) {
  const list = changeLists.get(empNo) || [];
  let found = null;
  for (const c of list) if (c.effectiveDate <= dateStr) found = c;
  return found;
}

for (const emp of employees) buildPhase1(emp);

// ---- 研发部 2026H1 轮次预算（2026-09-01 生效）----
const ROUND_DATE = '2026-09-01';
const PRE_ROUND = '2026-08-31';
const dept1BasisEmps = employees.filter(
  (e) => e.dept === 1 && e.status === 'ACTIVE' && e.hire <= ROUND_DATE
);
const preRoundState = new Map();
let basisSum = 0;
for (const e of dept1BasisEmps) {
  const s = salaryAtPhase1(e.no, PRE_ROUND);
  if (!s) continue;
  preRoundState.set(e.no, s);
  basisSum += s.newBase;
}
const budgetTotal = r2(basisSum * 0.08);
const budgetTargetUsed = r2(budgetTotal * 0.6);

// 候选：2026-09 轮次对应司龄周年的研发部员工；容量不足时再补人
const participants = [];
for (const no of pendingDept1Round) {
  const e = empByNo.get(no);
  const s = preRoundState.get(no);
  if (!e || !s) continue;
  const headroom = LEVELS[s.newLevel].max - s.newBase;
  if (headroom >= s.newBase * 0.03) participants.push({ emp: e, state: s, preBase: s.newBase });
}
const had2026Adjust = (no) =>
  (changeLists.get(no) || []).some((c) => c.effectiveDate >= '2026-01-01' && c.effectiveDate < '2026-09-01');
const extras = dept1BasisEmps
  .filter((e) => !participants.some((p) => p.emp.no === e.no))
  .map((e) => ({ emp: e, state: preRoundState.get(e.no) }))
  .filter((x) => x.state && LEVELS[x.state.newLevel].max - x.state.newBase >= x.state.newBase * 0.03)
  .sort((a, b) => {
    const a2026 = had2026Adjust(a.emp.no);
    const b2026 = had2026Adjust(b.emp.no);
    if (a2026 !== b2026) return a2026 ? 1 : -1;
    return b.state.newBase - a.state.newBase;
  });

const upperOf = (p) => Math.min(p.preBase * 0.15, LEVELS[p.state.newLevel].max - p.preBase);
const lowerOf = (p) => p.preBase * 0.03;
const capacity = (list) => list.reduce((s, p) => s + upperOf(p), 0);
const baseTotal = (list) => list.reduce((s, p) => s + p.preBase, 0);

while (capacity(participants) < budgetTargetUsed && extras.length > 0) {
  const x = extras.shift();
  participants.push({ emp: x.emp, state: x.state, preBase: x.state.newBase });
}
while (participants.length > 1 && budgetTargetUsed < baseTotal(participants) * 0.03) {
  participants.sort((a, b) => a.preBase - b.preBase);
  participants.shift();
}
if (participants.length === 0) throw new Error('no dept1 participants for 2026H1 round');
if (budgetTargetUsed > capacity(participants) + 0.001) throw new Error('dept1 round capacity insufficient');
if (budgetTargetUsed < baseTotal(participants) * 0.03 - 0.001) throw new Error('dept1 round target below minimum');

// 统一比例分配；超出 15% 或带宽上限者封顶，余量按薪资比例分给其余人（迭代水填）
function allocateIncrements(list, target) {
  const n = list.length;
  const inc = new Array(n).fill(0);
  const fixed = new Array(n).fill(false);
  let remaining = target;
  let activeBase = baseTotal(list);
  for (;;) {
    if (activeBase <= 0) break;
    const pct = remaining / activeBase;
    let cappedAny = false;
    for (let i = 0; i < n; i++) {
      if (fixed[i]) continue;
      const want = list[i].preBase * pct;
      const up = upperOf(list[i]);
      if (want > up + 1e-9) {
        inc[i] = up;
        fixed[i] = true;
        remaining -= up;
        activeBase -= list[i].preBase;
        cappedAny = true;
      }
    }
    if (!cappedAny) {
      for (let i = 0; i < n; i++) if (!fixed[i]) inc[i] = list[i].preBase * pct;
      break;
    }
  }
  const rounded = inc.map((x) => r2(x));
  let diff = r2(target - rounded.reduce((s, x) => s + x, 0));
  for (let k = 0; k < n && Math.abs(diff) > 0.001; k++) {
    const roomUp = r2(upperOf(list[k]) - rounded[k]);
    const roomDown = r2(rounded[k] - lowerOf(list[k]));
    if (diff > 0 && roomUp >= diff) {
      rounded[k] = r2(rounded[k] + diff);
      diff = 0;
    } else if (diff < 0 && roomDown >= -diff) {
      rounded[k] = r2(rounded[k] + diff);
      diff = 0;
    }
  }
  if (Math.abs(diff) > 0.001) throw new Error('increment residual not distributed');
  return rounded;
}

const increments = allocateIncrements(participants, budgetTargetUsed);
for (let i = 0; i < participants.length; i++) {
  const pct = increments[i] / participants[i].preBase;
  if (pct < 0.03 - 1e-6 || pct > 0.15 + 1e-6) {
    throw new Error(`controlled adjust pct out of range: ${participants[i].emp.no} ${pct}`);
  }
}

for (let i = 0; i < participants.length; i++) {
  const { emp, state } = participants[i];
  const inc = increments[i];
  if (inc <= 0) continue;
  changeLists.get(emp.no).push({
    empNo: emp.no,
    changeType: 'ADJUST',
    cycleId: 4,
    oldBase: state.newBase,
    newBase: r2(state.newBase + inc),
    oldLevel: state.newLevel,
    newLevel: state.newLevel,
    oldAllowance: state.newAllowance,
    newAllowance: state.newAllowance,
    oldMonths: state.newMonths,
    newMonths: state.newMonths,
    raisePct: r4(inc / state.newBase),
    reason: '年度绩效调薪',
    operator: managerOperator(emp, ROUND_DATE),
    effectiveDate: ROUND_DATE,
  });
}

// 非研发部：2026-09-01 轮次按司龄周年随机调薪
for (const no of pendingOtherRound) {
  const emp = empByNo.get(no);
  if (!emp || emp.status !== 'ACTIVE') continue;
  const state = salaryAtPhase1(no, PRE_ROUND);
  if (!state) continue;
  const band = LEVELS[state.newLevel];
  if (state.newBase * 1.03 > band.max) continue;
  const pct = 0.03 + rng() * 0.12;
  const newBase = Math.min(band.max, r2(state.newBase * (1 + pct)));
  if (newBase <= state.newBase) continue;
  const operator = managerOperator(emp, ROUND_DATE);
  if (operator == null) continue;
  changeLists.get(no).push({
    empNo: no,
    changeType: 'ADJUST',
    cycleId: 4,
    oldBase: state.newBase,
    newBase,
    oldLevel: state.newLevel,
    newLevel: state.newLevel,
    oldAllowance: state.newAllowance,
    newAllowance: state.newAllowance,
    oldMonths: state.newMonths,
    newMonths: state.newMonths,
    raisePct: r4((newBase - state.newBase) / state.newBase),
    reason: '年度绩效调薪',
    operator,
    effectiveDate: ROUND_DATE,
  });
}

// 按日期排序，得到最终快照列表
for (const emp of employees) {
  const list = changeLists.get(emp.no);
  list.sort((a, b) => a.effectiveDate.localeCompare(b.effectiveDate));
  if (list.length === 0 || list[0].changeType !== 'ONBOARD') throw new Error(`missing onboard: ${emp.no}`);
  for (let i = 1; i < list.length; i++) {
    if (list[i].effectiveDate === list[i - 1].effectiveDate) throw new Error(`duplicate change date: ${emp.no}`);
    const prev = list[i - 1];
    const cur = list[i];
    if (cur.oldBase !== prev.newBase || cur.oldLevel !== prev.newLevel ||
        cur.oldAllowance !== prev.newAllowance || cur.oldMonths !== prev.newMonths) {
      throw new Error(`broken snapshot chain: ${emp.no} ${cur.effectiveDate}`);
    }
  }
  if (emp.status === 'RESIGNED' && list[list.length - 1].effectiveDate > emp.lastDay) {
    throw new Error(`change after last day: ${emp.no}`);
  }
  emp.finalLevel = list[list.length - 1].newLevel;
}

function salaryAt(empNo, dateStr) {
  const list = changeLists.get(empNo) || [];
  let found = null;
  for (const c of list) if (c.effectiveDate <= dateStr) found = c;
  return found;
}

// 预算 used
const budgetUsed = r2(
  employees
    .filter((e) => e.dept === 1)
    .flatMap((e) => changeLists.get(e.no))
    .filter((c) => c.effectiveDate === ROUND_DATE && (c.changeType === 'ADJUST' || c.changeType === 'PROMOTION'))
    .reduce((s, c) => s + (c.newBase - c.oldBase), 0)
);
if (!(budgetUsed <= budgetTotal)) throw new Error('budget used > total');
const usedRatio = budgetUsed / budgetTotal;
if (usedRatio < 0.55 || usedRatio > 0.65) throw new Error(`budget used ratio out of range: ${usedRatio}`);

// ---------------- 就职经历 ----------------
const COMPANIES = ['蓝海信息技术有限公司', '云帆网络科技有限公司', '启元软件有限公司', '远山数据服务有限公司', '同舟互联科技有限公司', '澄明信息科技有限公司', '新程数字技术有限公司', '知行网络有限公司'];
const HISTORY_DESC = ['负责业务系统开发与维护，参与需求评审和线上问题排查。', '承担模块设计与编码，配合测试完成版本交付。', '参与产品迭代与数据运营，输出周期性分析报告。', '负责日常行政与员工服务事务，维护人事档案与流程。'];

const workHistories = [];
let whId = 1;
for (const emp of employees) {
  if (emp.no === 10006) continue;
  const count = emp.no === 10005 ? 2 : ri(0, 3);
  let cursor = addDays(parseDate(emp.hire), -ri(20, 120));
  for (let i = 0; i < count; i++) {
    const duration = ri(365, 365 * 5);
    const end = cursor;
    const start = addDays(end, -duration);
    if (dstr(start) < '1995-01-01') break;
    workHistories.push({
      id: whId++,
      empNo: emp.no,
      company: pick(COMPANIES),
      position: pick([emp.pos, '工程师', '专员', '项目成员']),
      startDate: dstr(start),
      endDate: dstr(end),
      description: pick(HISTORY_DESC),
    });
    cursor = addDays(start, -ri(10, 60));
  }
}

// ---------------- 业绩模板 ----------------
const ACH = {
  backend: [
    { t: '订单服务拆分与灰度上线', d: '将订单写链路从单体拆分为独立服务，灰度两周内错误率由 0.8% 降至 0.05%，峰值 QPS 提升至 1.2 万。' },
    { t: '支付回调幂等改造', d: '重构支付回调处理逻辑，引入幂等键与重试队列，线上重复入账问题清零，日均处理回调 40 万次。' },
    { t: '核心接口性能优化', d: '通过缓存预热与慢查询治理，将商品详情接口 P99 从 680ms 降到 180ms，数据库 CPU 峰值下降 25%。' },
    { t: '灰度发布平台接入', d: '推动服务接入统一灰度发布平台，支持按用户分桶放量，季度内回滚次数由 7 次降至 1 次。' },
  ],
  frontend: [
    { t: '工作台首屏性能优化', d: '拆分路由与按需加载组件，首屏可交互时间从 4.2s 降到 1.9s，月度活跃用户留存提升 3 个百分点。' },
    { t: '组件库统一与迁移', d: '沉淀 28 个通用组件并完成三个业务线迁移，重复样式代码减少约 35%，需求交付周期缩短两天。' },
    { t: '移动端适配专项', d: '完成核心页面在 12 种机型上的适配与无障碍改造，兼容性问题工单下降 60%。' },
    { t: '前端监控体系落地', d: '接入错误采集与性能埋点，建立周报机制，季度内发现并修复 23 个线上隐患。' },
  ],
  qa: [
    { t: '自动化回归覆盖率提升', d: '补充 186 条接口自动化用例，核心链路回归时间由 6 小时缩短到 50 分钟，漏测率降至 0.4%。' },
    { t: '大促全链路压测', d: '牵头制定压测方案并执行三轮演练，定位 5 个容量瓶颈，保障大促期间零 P1 故障。' },
    { t: '测试环境治理', d: '梳理并清理 40 余套僵尸环境，建立环境申请与回收流程，环境准备时间从两天降到半天。' },
    { t: '质量门禁建设', d: '在流水线中增加静态扫描与冒烟用例门禁，阻断 31 次高风险合并，缺陷逃逸率下降 28%。' },
  ],
  architect: [
    { t: '核心链路重构方案落地', d: '主导交易核心链路重构，拆分领域边界并引入异步化，系统峰值承载能力提升 2.3 倍。' },
    { t: '技术债专项治理', d: '建立技术债台账并推动季度偿还，完成 14 项高风险治理，线上故障平均恢复时间缩短 40%。' },
    { t: '多活容灾架构设计', d: '设计同城双活方案并完成两次切换演练，RTO 控制在 5 分钟内，RPO 接近 0。' },
    { t: '研发规范与评审机制', d: '制定架构评审与技术方案模板，覆盖 9 个团队，方案返工率下降约 30%。' },
  ],
  devmanager: [
    { t: '研发团队季度交付', d: '带领 12 人团队完成 3 个版本交付，需求按期率 96%，线上 P1 故障为零。' },
    { t: '研发效能提升专项', d: '推动流水线并行化与用例分层，平均构建时长从 26 分钟降到 11 分钟，发布频率提升一倍。' },
    { t: '校招与梯队建设', d: '完成 6 名校招生带教与 2 名骨干晋升辅导，团队离职率低于部门平均水平。' },
    { t: '跨团队重大项目协同', d: '牵头与产品、数据团队共建实时报表链路，项目提前一周上线并稳定运行。' },
  ],
  product: [
    { t: '企业工作台 3.0 改版', d: '完成需求调研、方案设计与灰度验证，改版后核心任务完成率提升 12%，客诉下降 18%。' },
    { t: '客户续费提升专项', d: '梳理续费漏斗并设计提醒与权益策略，季度续费率由 78% 提升到 85%。' },
    { t: '开放平台能力建设', d: '规划并上线 9 个开放接口，接入 14 家合作方，带动月均调用量增长 40%。' },
    { t: '需求评审流程优化', d: '建立需求分级与验收标准，需求返工率下降 25%，版本范围变更次数明显减少。' },
  ],
  design: [
    { t: 'B 端工作台体验升级', d: '重构信息架构与关键任务流，可用性测试任务完成率从 72% 提升到 91%。' },
    { t: '设计规范 2.0 落地', d: '沉淀色彩、间距与组件规范并完成三端适配，设计交付返工减少约 30%。' },
    { t: '数据看板可视化改版', d: '优化图表选型与信息层级，关键指标定位时间缩短一半，获得客户书面好评。' },
    { t: '无障碍与适老化改造', d: '完成核心页面字号、对比度与键盘操作改造，通过内部无障碍走查。' },
  ],
  operations: [
    { t: '用户增长活动运营', d: '策划并执行两场拉新活动，新增注册用户 1.8 万，活动成本低于预算 12%。' },
    { t: '内容栏目改版', d: '重构内容栏目与推荐策略，栏目月阅读量提升 45%，分享率提升 9 个百分点。' },
    { t: '客户成功体系建设', d: '建立客户分层与触达机制，重点客户月活跃率提升到 82%，续约风险提前识别。' },
    { t: '运营数据日报自动化', d: '搭建自动化日报与异常预警，人工统计时间从每天两小时降到十分钟。' },
  ],
  hrbp: [
    { t: '研发团队人才盘点', d: '完成 60 人人才盘点与继任者地图，识别 8 名高潜并制定 individually 发展计划。' },
    { t: '组织氛围调研与改善', d: '组织年度敬业度调研并推动 6 项改善措施，团队敬业度得分提升 7 分。' },
    { t: '绩效校准支持', d: '协助两个部门完成绩效校准，输出分布分析与改进建议，校准会一次通过。' },
    { t: '关键岗位招聘交付', d: '支持 11 个关键岗位招聘，平均到岗周期缩短至 28 天，试用期通过率 100%。' },
  ],
  recruiting: [
    { t: '校招季招聘目标达成', d: '完成 42 名校招生签约，目标完成率 105%，offer 接受率同比提升 8 个百分点。' },
    { t: '招聘渠道结构优化', d: '优化渠道组合并建立内推激励，单个入职成本下降 18%，内推占比提升到 35%。' },
    { t: '面试官赋能项目', d: '组织 4 场结构化面试培训，覆盖 70 名面试官，面试评价一致性明显提升。' },
    { t: '雇主品牌内容运营', d: '策划技术专栏与校园宣讲，公众号招聘内容阅读量增长 60%，简历投递量提升 25%。' },
  ],
  admin: [
    { t: '办公区搬迁项目', d: '统筹 300 人办公区搬迁，完成供应商比价、资产盘点与网络割接，业务零中断。' },
    { t: '年度年会组织', d: '负责年会策划与现场执行，覆盖 420 名员工，预算控制在计划范围内。' },
    { t: '行政采购流程优化', d: '建立集中采购与比价机制，年度办公用品支出下降 12%，审批时长缩短一半。' },
    { t: '员工关怀活动落地', d: '组织健康月与节日关怀活动 9 场，活动满意度评分 4.7 分（满分 5 分）。' },
  ],
  comp: [
    { t: '年度薪酬盘点', d: '完成全公司薪酬盘点与 CR 分析，输出分部门调薪建议，支持预算制定。' },
    { t: '绩效奖金核算', d: '完成两个周期奖金核算与发放，覆盖 120 人次，零差错零投诉。' },
    { t: '社保公积金合规检查', d: '完成三地社保公积金基数核对，整改 14 项差异，规避用工风险。' },
    { t: '薪酬数据看板建设', d: '搭建人力成本月度看板，支持部门负责人实时查看编制与成本变化。' },
  ],
  data: [
    { t: '经营指标看板建设', d: '搭建覆盖 18 个核心指标的经营看板，管理层日报查看率提升到 90%。' },
    { t: '用户分层模型落地', d: '基于行为与价值构建分层模型，运营触达转化率提升 22%。' },
    { t: '数据质量治理', d: '建立字段口径与质量校验规则，核心表数据准确率提升到 99.5%。' },
    { t: '实验平台分析支持', d: '支持 12 个 A/B 实验设计与分析，其中 5 个实验结论进入正式版本。' },
  ],
  infra: [
    { t: '容器化迁移与稳定性治理', d: '完成 30 个服务容器化迁移，发布耗时下降 45%，资源利用率提升 20%。' },
    { t: '监控告警体系优化', d: '重构告警规则与分级机制，无效告警下降 70%，故障平均发现时间缩短至 3 分钟。' },
    { t: '成本优化专项', d: '通过资源画像与弹性伸缩策略，月度云资源成本下降 16%。' },
    { t: '生产环境安全加固', d: '完成主机与中间件基线加固，修复 26 项中高风险问题，通过内部安全审计。' },
  ],
};

function achKey(emp) {
  const p = emp.pos;
  if (p.includes('后端') || p.includes('研发经理')) return p.includes('研发经理') ? 'devmanager' : 'backend';
  if (p.includes('前端')) return 'frontend';
  if (p.includes('测试')) return 'qa';
  if (p.includes('架构')) return 'architect';
  if (p.includes('研发总监')) return 'devmanager';
  if (p.includes('产品')) return 'product';
  if (p.includes('交互') || p.includes('用户研究')) return 'design';
  if (p.includes('运营')) return 'operations';
  if (p.includes('HRBP')) return 'hrbp';
  if (p.includes('招聘')) return 'recruiting';
  if (p.includes('薪酬') || p.includes('绩效')) return 'comp';
  if (p.includes('行政')) return 'admin';
  if (p.includes('数据')) return 'data';
  if (p.includes('运维')) return 'infra';
  return 'backend';
}

function dtInRange(startStr, endStr, f0, f1) {
  const a = parseDate(startStr).getTime();
  const b = parseDate(endStr).getTime();
  const t = a + Math.floor((b - a) * (f0 + rng() * (f1 - f0)));
  const d = new Date(t);
  return `${dstr(d)} ${pad2(ri(9, 18))}:${pad2(ri(0, 59))}:00`;
}

function hrReviewer(empNo) {
  if (empNo === 10003) return 10004;
  if (empNo === 10004) return 10003;
  return chance(0.5) ? 10003 : 10004;
}

const achievements = [];

// 已关闭周期：每个符合条件员工每期 1～4 条 CONFIRMED
for (const cycle of CYCLES.filter((c) => c.status === 'CLOSED')) {
  const end = parseDate(cycle.end);
  for (const emp of employees) {
    if (!(end > parseDate(emp.hire))) continue;
    if (emp.status === 'RESIGNED' && cycle.end > emp.lastDay) continue;
    const templates = ACH[achKey(emp)];
    const n = ri(1, 4);
    for (let i = 0; i < n; i++) {
      const tpl = templates[i % templates.length];
      const createdAt = dtInRange(cycle.start, cycle.end, 0.05, 0.3);
      const reviewedAt = dtInRange(cycle.start, cycle.end, 0.5, 0.9);
      achievements.push({
        empNo: emp.no,
        cycleId: cycle.id,
        title: tpl.t,
        detail: tpl.d,
        status: 'CONFIRMED',
        reviewedBy: hrReviewer(emp.no),
        reviewedAt,
        reviewComment: null,
        createdAt,
      });
    }
  }
}

// 2026H2：PENDING 18 条（含 emp_zhang 2、hr_zheng 1、mgr_zhou 1），REJECTED 4 条
const openCycle = CYCLES.find((c) => c.status === 'OPEN');
const openStart = openCycle.start;
const openCap = TODAY_STR < openCycle.end ? TODAY_STR : openCycle.end;
const activeForPending = employees.filter((e) => e.status === 'ACTIVE' && e.no !== 10006);
const pendingForced = [10005, 10005, 10003, 10001];
const pendingCandidates = shuffle(activeForPending.filter((e) => ![10005, 10003, 10001].includes(e.no)));
const pendingTargets = pendingForced.slice();
while (pendingTargets.length < 18 && pendingCandidates.length) pendingTargets.push(pendingCandidates.shift().no);

for (const no of pendingTargets) {
  const emp = empByNo.get(no);
  const templates = ACH[achKey(emp)];
  const tpl = pick(templates);
  achievements.push({
    empNo: no,
    cycleId: openCycle.id,
    title: tpl.t,
    detail: tpl.d,
    status: 'PENDING',
    reviewedBy: null,
    reviewedAt: null,
    reviewComment: null,
    createdAt: dtInRange(openStart, openCap, 0.05, 0.85),
  });
}

const rejectedCandidates = shuffle(activeForPending.filter((e) => e.no !== 10005)).slice(0, 4);
const REJECT_COMMENTS = [
  '成果描述过于笼统，缺少可验证的交付物与量化结果，请补充后重新提交。',
  '所述内容与本周期岗位职责关联度不足，建议补充个人实际承担的部分。',
  '数据口径与团队周报不一致，请核对后重新提交。',
  '该事项属于团队共同成果，个人贡献描述不清晰，请补充职责边界。',
];
let commentIdx = 0;
for (const emp of rejectedCandidates) {
  const templates = ACH[achKey(emp)];
  const tpl = pick(templates);
  const createdAt = dtInRange(openStart, openCap, 0.05, 0.45);
  const reviewedAt = dtInRange(openStart, openCap, 0.55, 0.95);
  achievements.push({
    empNo: emp.no,
    cycleId: openCycle.id,
    title: tpl.t,
    detail: tpl.d,
    status: 'REJECTED',
    reviewedBy: hrReviewer(emp.no),
    reviewedAt,
    reviewComment: REJECT_COMMENTS[commentIdx++ % REJECT_COMMENTS.length],
    createdAt,
  });
}

// ---------------- 绩效定档 ----------------
const ratings = [];
const cycleRated = new Map();

function pickGrade(bucket) {
  if (bucket === 'HIGH') return weighted([['O', 0.15], ['E+', 0.35], ['E', 0.5]]);
  if (bucket === 'MID') return chance(0.5) ? 'M+' : 'M';
  return weighted([['M-', 0.6], ['I', 0.3], ['F', 0.1]]);
}

function ratedByFor(empNo) {
  return empNo === 10001 ? 10002 : 10001;
}

for (const cycle of CYCLES.filter((c) => c.status === 'CLOSED')) {
  const rated = employees.filter((e) =>
    achievements.some((a) => a.empNo === e.no && a.cycleId === cycle.id && a.status === 'CONFIRMED')
  );
  cycleRated.set(cycle.id, rated);
  const bucketMap = new Map();
  if (cycle.name === '2026H1') {
    const d1 = shuffle(rated.filter((e) => e.dept === 1));
    const others = shuffle(rated.filter((e) => e.dept !== 1));
    const highTotal = Math.round(rated.length * 0.2);
    const lowTotal = Math.round(rated.length * 0.1);
    const highD1 = Math.round(d1.length * 0.385);
    d1.forEach((e, i) => bucketMap.set(e.no, i < highD1 ? 'HIGH' : 'MID'));
    const highOthers = Math.max(0, highTotal - highD1);
    const lowOthers = lowTotal;
    others.forEach((e, i) => {
      if (i < highOthers) bucketMap.set(e.no, 'HIGH');
      else if (i < others.length - lowOthers) bucketMap.set(e.no, 'MID');
      else bucketMap.set(e.no, 'LOW');
    });
  } else {
    const arr = shuffle(rated.slice());
    const high = Math.round(arr.length * 0.2);
    const low = Math.round(arr.length * 0.1);
    const mid = arr.length - high - low;
    arr.forEach((e, i) => bucketMap.set(e.no, i < high ? 'HIGH' : i < high + mid ? 'MID' : 'LOW'));
  }
  for (const emp of rated) {
    const bucket = bucketMap.get(emp.no);
    const grade = pickGrade(bucket);
    const calib =
      cycle.name === '2026H1' && emp.dept === 1
        ? '研发部本期承担两个核心项目攻坚，交付强度明显高于其他部门，校准会同意将高档比例上浮至约 38%。'
        : null;
    ratings.push({
      cycleId: cycle.id,
      empNo: emp.no,
      grade,
      calibNote: calib,
      ratedBy: ratedByFor(emp.no),
      ratedAt: `${dstr(addDays(parseDate(cycle.end), 7))} 15:00:00`,
    });
  }
}

// ---------------- 特别奖励 ----------------
const rewards = [];
const stockGrants = [];
let rewardSeq = 0;

function managerNotSelf(empNo, dept) {
  if (empNo === 10001) return 10002;
  if (empNo === 10002) return 10001;
  return dept === 2 ? 10002 : 10001;
}

// 2025H2 绩效奖金（已发放）
const cycle2025H2 = cycleById.get(CYCLE['2025H2']);
for (const r of ratings.filter((x) => x.cycleId === cycle2025H2.id)) {
  const coef = GRADES[r.grade].coef;
  if (coef <= 0) continue;
  const emp = empByNo.get(r.empNo);
  if (!employedOn(emp, '2026-01-20')) continue;
  const s = salaryAt(emp.no, '2026-01-20');
  if (!s) continue;
  const amount = r2(s.newBase * 3 * coef);
  const op = managerNotSelf(emp.no, emp.dept);
  rewards.push({
    empNo: emp.no,
    type: 'BONUS',
    amount,
    suggestedAmount: amount,
    status: 'GRANTED',
    sourceCycleId: cycle2025H2.id,
    reason: '2025H2 绩效奖金',
    createdBy: op,
    grantedBy: op,
    grantedAt: '2026-01-20 10:00:00',
  });
}

// CASH 奖励 8 条
const CASH_REWARDS = [
  { no: 10007, amount: 8000, reason: '大促稳定性保障突出贡献', at: '2025-11-20 15:00:00' },
  { no: 10010, amount: 5000, reason: '前端性能优化专项', at: '2026-02-10 15:00:00' },
  { no: 10013, amount: 6000, reason: '自动化测试覆盖率提升', at: '2026-04-18 15:00:00' },
  { no: 10021, amount: 4000, reason: 'B 端工作台改版获客户好评', at: '2025-12-05 15:00:00' },
  { no: 10029, amount: 3000, reason: '校招季招聘目标超额完成', at: '2026-06-08 15:00:00' },
  { no: 10030, amount: 2000, reason: '年会与办公区搬迁组织得力', at: '2025-12-28 15:00:00' },
  { no: 10009, amount: 15000, reason: '核心链路重构与技术债清理', at: '2025-08-15 15:00:00' },
  { no: 10005, amount: 10000, reason: '支付网关高可用改造', at: '2026-05-12 15:00:00' },
];
for (const r of CASH_REWARDS) {
  const emp = empByNo.get(r.no);
  const op = managerNotSelf(emp.no, emp.dept);
  rewards.push({
    empNo: emp.no,
    type: 'CASH',
    amount: r.amount,
    suggestedAmount: null,
    status: 'GRANTED',
    sourceCycleId: null,
    reason: r.reason,
    createdBy: op,
    grantedBy: op,
    grantedAt: r.at,
  });
}

// STOCK 5 人（含 emp_zhang），授予日 2022～2025，emp_zhang 已归属 2 期
const STOCK_REWARDS = [
  { no: 10005, grantDate: '2024-08-01', shares: 1001, price: 95, reason: '核心业务骨干长期激励' },
  { no: 10009, grantDate: '2022-03-15', shares: 2000, price: 110, reason: '架构升级关键贡献长期激励' },
  { no: 10015, grantDate: '2023-07-01', shares: 1200, price: 105, reason: '研发管理梯队长期激励' },
  { no: 10019, grantDate: '2024-05-20', shares: 1500, price: 88, reason: '产品线突破长期激励' },
  { no: 10007, grantDate: '2025-06-10', shares: 800, price: 120, reason: '高潜人才长期激励' },
];
const stockRewardIndex = new Map();
for (const s of STOCK_REWARDS) {
  const emp = empByNo.get(s.no);
  const op = managerNotSelf(emp.no, emp.dept);
  const amount = r2(s.shares * s.price);
  const reward = {
    empNo: emp.no,
    type: 'STOCK',
    amount,
    suggestedAmount: null,
    status: 'GRANTED',
    sourceCycleId: null,
    reason: s.reason,
    createdBy: op,
    grantedBy: op,
    grantedAt: `${s.grantDate} 10:00:00`,
    stock: s,
  };
  rewards.push(reward);
  stockRewardIndex.set(s.no, reward);
}

// 奖励 id 与股票授予
for (const reward of rewards) reward.id = ++rewardSeq;
let sgId = 1;
for (const reward of rewards.filter((r) => r.type === 'STOCK')) {
  stockGrants.push({
    id: sgId++,
    rewardId: reward.id,
    grantDate: reward.stock.grantDate,
    shares: reward.stock.shares,
    pricePerShare: reward.stock.price,
    vestYears: 4,
  });
}

// ---------------- 离职补偿 ----------------
function fullYearsMonthsDays(startStr, endExclusiveStr) {
  const a = parseDate(startStr);
  const b = parseDate(endExclusiveStr);
  let years = b.getUTCFullYear() - a.getUTCFullYear();
  let months = b.getUTCMonth() - a.getUTCMonth();
  let days = b.getUTCDate() - a.getUTCDate();
  if (days < 0) {
    months -= 1;
    const pm = b.getUTCMonth(); // 0-based；上一个月
    const py = pm === 0 ? b.getUTCFullYear() - 1 : b.getUTCFullYear();
    const pmonth1 = pm === 0 ? 12 : pm;
    days += daysInMonth(py, pmonth1);
  }
  if (months < 0) {
    years -= 1;
    months += 12;
  }
  return { years, months, days };
}

function serviceN(hireDate, lastDay) {
  const p = fullYearsMonthsDays(hireDate, dstr(addDays(parseDate(lastDay), 1)));
  return p.years + (p.months >= 6 ? 1 : p.months > 0 || p.days > 0 ? 0.5 : 0);
}

function monthsEmployedInclusive(hireDate, lastDay) {
  const h = parseDate(hireDate);
  const l = parseDate(lastDay);
  return (l.getUTCFullYear() - h.getUTCFullYear()) * 12 + (l.getUTCMonth() - h.getUTCMonth()) + 1;
}

function severanceFor(emp) {
  const lastDay = emp.lastDay;
  let N = serviceN(emp.hire, lastDay);
  const k = Math.min(12, monthsEmployedInclusive(emp.hire, lastDay));
  const last = parseDate(lastDay);
  const windowMonths = [];
  for (let i = k - 1; i >= 0; i--) {
    const d = addMonths(new Date(Date.UTC(last.getUTCFullYear(), last.getUTCMonth(), 1)), -i);
    windowMonths.push({ y: d.getUTCFullYear(), m: d.getUTCMonth() + 1 });
  }
  const windowStart = `${windowMonths[0].y}-${pad2(windowMonths[0].m)}-01`;
  let sumMonthly = 0;
  for (const w of windowMonths) {
    const end = monthEnd(w.y, w.m);
    const s = salaryAt(emp.no, end);
    if (s) sumMonthly += s.newBase + s.newAllowance;
  }
  let rewardSum = 0;
  for (const r of rewards) {
    if (r.empNo !== emp.no) continue;
    if (r.type !== 'CASH' && r.type !== 'BONUS') continue;
    if (r.status !== 'GRANTED') continue;
    const gd = r.grantedAt.slice(0, 10);
    if (gd >= windowStart && gd <= lastDay) rewardSum += r.amount;
  }
  const avg = r2((sumMonthly + rewardSum) / k);
  const cap = 3 * 12000;
  let baseUsed = avg;
  let capped = 0;
  if (avg > cap) {
    baseUsed = cap;
    capped = 1;
    N = Math.min(N, 12);
  }
  const def = RESIGN_DEFS[emp.no];
  const noticePay = def.type === 'LAYOFF_NO_NOTICE' ? r2((salaryAt(emp.no, lastDay).newBase + salaryAt(emp.no, lastDay).newAllowance)) : 0;
  const compensation = r2(N * baseUsed * def.multiplier + noticePay);
  return {
    serviceN: N,
    avgMonthly: avg,
    baseUsed: r2(baseUsed),
    capped,
    multiplier: def.multiplier,
    noticePay,
    compensation,
    k,
    windowStart,
    windowMonths,
  };
}

const resignations = [];
let resignId = 1;
for (const emp of employees.filter((e) => e.status === 'RESIGNED').sort((a, b) => a.lastDay.localeCompare(b.lastDay))) {
  const def = RESIGN_DEFS[emp.no];
  const calc = severanceFor(emp);
  resignations.push({
    id: resignId++,
    empNo: emp.no,
    type: def.type,
    lastDay: emp.lastDay,
    reason: def.reason,
    rehire: def.rehire,
    serviceN: calc.serviceN,
    avgMonthly: calc.avgMonthly,
    baseUsed: calc.baseUsed,
    capped: calc.capped,
    multiplier: calc.multiplier,
    noticePay: calc.noticePay,
    compensation: calc.compensation,
    handledBy: 10003,
    calc,
  });
}

// ---------------- 一致性断言 ----------------
function assert(cond, msg) {
  if (!cond) throw new Error(msg);
}

assert(employees.length === 33, 'employee count');
assert(employees.filter((e) => e.status === 'ACTIVE').length === 30, 'active count');
assert(employees.filter((e) => e.status === 'RESIGNED').length === 3, 'resigned count');
assert(employees.filter((e) => e.dept === 1).length === 15, 'dept1 count');
assert(employees.filter((e) => e.dept === 2).length === 10, 'dept2 count');
assert(employees.filter((e) => e.dept === 3).length === 8, 'dept3 count');

// 薪资带宽与操作人
const allChanges = [];
for (const emp of employees) {
  const list = changeLists.get(emp.no);
  emp.changeCount = list.filter((c) => c.changeType !== 'ONBOARD').length;
  for (const c of list) {
    const band = LEVELS[c.newLevel];
    assert(c.newBase >= band.min && c.newBase <= band.max, `band violation ${emp.no} ${c.effectiveDate}`);
    assert(c.operator !== emp.no, `self operator ${emp.no} ${c.effectiveDate}`);
    allChanges.push(c);
  }
  const last = list[list.length - 1];
  emp.finalBase = last.newBase;
  emp.finalAllowance = last.newAllowance;
  emp.finalMonths = last.newMonths;
  emp.version = emp.changeCount;
}

// 定档：必须至少一条 CONFIRMED；不能自评
for (const r of ratings) {
  const has = achievements.some((a) => a.empNo === r.empNo && a.cycleId === r.cycleId && a.status === 'CONFIRMED');
  assert(has, `rating without confirmed achievement: ${r.empNo}/${r.cycleId}`);
  assert(r.ratedBy !== r.empNo, `self rating: ${r.empNo}`);
  assert(r.ratedBy === 10001 || r.ratedBy === 10002, `invalid rater: ${r.ratedBy}`);
}

// 业绩：确认人/驳回人不能是本人；已关闭周期的审核时间在周期内
for (const a of achievements) {
  if (a.reviewedBy != null) assert(a.reviewedBy !== a.empNo, `self review: ${a.empNo}`);
  if (a.status !== 'PENDING') {
    const cyc = cycleById.get(a.cycleId);
    assert(a.reviewedAt.slice(0, 10) >= cyc.start && a.reviewedAt.slice(0, 10) <= cyc.end, `review outside cycle: ${a.empNo}/${cyc.name}`);
  }
  if (a.status === 'REJECTED') assert(!!a.reviewComment, `rejected without comment: ${a.empNo}`);
}

// 2026H1 研发部高档比例
const r2026H1 = ratings.filter((r) => r.cycleId === CYCLE['2026H1']);
const d1Rated = r2026H1.filter((r) => empByNo.get(r.empNo).dept === 1);
const d1High = d1Rated.filter((r) => GRADES[r.grade].bucket === 'HIGH').length;
const d1Ratio = d1High / d1Rated.length;
assert(d1Ratio >= 0.35 && d1Ratio <= 0.4, `2026H1 dept1 high ratio: ${d1Ratio}`);

// 奖励：发放人不能是本人
for (const r of rewards) {
  assert(r.createdBy !== r.empNo, `self created reward: ${r.empNo}`);
  if (r.grantedBy != null) assert(r.grantedBy !== r.empNo, `self granted reward: ${r.empNo}`);
  assert(!(empByNo.get(r.empNo).status === 'RESIGNED' && r.status === 'DRAFT'), 'draft on resigned');
}

// 30 天内司龄周年
const upcoming = employees.filter((e) => {
  if (e.status !== 'ACTIVE') return false;
  const hire = parseDate(e.hire);
  let ann = new Date(Date.UTC(TODAY_YEAR, hire.getUTCMonth(), Math.min(hire.getUTCDate(), daysInMonth(TODAY_YEAR, hire.getUTCMonth() + 1))));
  if (ann <= TODAY) {
    ann = new Date(Date.UTC(TODAY_YEAR + 1, hire.getUTCMonth(), Math.min(hire.getUTCDate(), daysInMonth(TODAY_YEAR + 1, hire.getUTCMonth() + 1))));
  }
  const diff = Math.round((ann.getTime() - TODAY.getTime()) / DAY_MS);
  return diff > 0 && diff <= 30;
});
assert(upcoming.length >= 1, 'no upcoming anniversary within 30 days');

// 新员工约束
const li = empByNo.get(10006);
assert(li.infoLocked === 0 && li.profileSubmittedAt == null, 'emp_li lock');
assert(!achievements.some((a) => a.empNo === 10006), 'emp_li achievements');
assert(!ratings.some((r) => r.empNo === 10006), 'emp_li rating');
assert(!workHistories.some((w) => w.empNo === 10006), 'emp_li work history');

// ---------------- SQL 输出 ----------------
const out = [];
const S = (v) => (v == null ? 'NULL' : `'${String(v).replace(/\\/g, '\\\\').replace(/'/g, "''")}'`);
const N = (v) => (v == null ? 'NULL' : String(v));
const M2 = (v) => (v == null ? 'NULL' : v.toFixed(2));
const M1 = (v) => (v == null ? 'NULL' : v.toFixed(1));
const M4 = (v) => (v == null ? 'NULL' : v.toFixed(4));

function insertBlock(table, cols, rows, comment) {
  if (rows.length === 0) return;
  out.push(`-- ${comment}`);
  out.push(`INSERT INTO ${table} (${cols.join(', ')}) VALUES`);
  out.push(rows.map((r) => `  (${r.join(', ')})`).join(',\n') + ';\n');
}

out.push('-- ============================================================');
out.push(`-- 03_seed_demo.sql —— 演示数据（由 sql/gen/gen-seed.mjs 生成）`);
out.push(`-- 生成基准日期 TODAY = ${TODAY_STR}；固定随机种子 20261106`);
out.push('-- 演示口令统一为 Demo@2026');
out.push('-- ============================================================');
out.push('');
out.push('SET NAMES utf8mb4;');
out.push('USE hr_system;');
out.push('SET FOREIGN_KEY_CHECKS = 0;');
out.push('');
out.push('-- 按依赖反序清空业务表（配置表不动）');
out.push('DELETE FROM resignation;');
out.push('DELETE FROM stock_grant;');
out.push('DELETE FROM special_reward;');
out.push('DELETE FROM perf_rating;');
out.push('DELETE FROM achievement;');
out.push('DELETE FROM salary_budget;');
out.push('DELETE FROM salary_change;');
out.push('DELETE FROM salary;');
out.push('DELETE FROM work_history;');
out.push('DELETE FROM user_account;');
out.push('DELETE FROM employee;');
out.push('DELETE FROM perf_cycle;');
out.push('DELETE FROM department;');
out.push('');
out.push('ALTER TABLE employee AUTO_INCREMENT = 10001;');
for (const t of ['department', 'user_account', 'work_history', 'perf_cycle', 'salary_change', 'salary_budget', 'achievement', 'perf_rating', 'special_reward', 'stock_grant', 'resignation']) {
  out.push(`ALTER TABLE ${t} AUTO_INCREMENT = 1;`);
}
out.push('');

insertBlock('department', ['id', 'name'], DEPARTMENTS.map((d) => [N(d.id), S(d.name)]), '部门（3 个）');

insertBlock(
  'employee',
  ['emp_no', 'name', 'gender', 'birth_date', 'native_place', 'education', 'school', 'major', 'phone', 'email', 'address', 'emergency_contact', 'emergency_phone', 'self_intro', 'dept_id', '`position`', 'level_code', 'hire_date', 'status', 'info_locked', 'profile_submitted_at', 'created_at', 'updated_at'],
  employees.map((e) => [
    N(e.no), S(e.name), S(e.gender), S(e.birthDate), S(e.nativePlace), S(e.education), S(e.school), S(e.major),
    S(e.phone), S(e.email), S(e.address), S(e.emergencyContact), S(e.emergencyPhone), S(e.selfIntro),
    N(e.dept), S(e.pos), S(e.finalLevel), S(e.hire), S(e.status), N(e.infoLocked), S(e.profileSubmittedAt),
    S(`${e.hire} 09:00:00`), S(`${e.hire} 09:00:00`),
  ]),
  '员工（33 人：30 在职 + 3 离职）'
);

insertBlock(
  'user_account',
  ['id', 'emp_no', 'username', 'password_hash', 'role', 'enabled', 'must_change_pwd', 'last_login_at'],
  employees.map((e, idx) => [
    N(idx + 1), N(e.no), S(e.user), S(PASSWORD_HASH), S(e.role), N(e.status === 'ACTIVE' ? 1 : 0), N(e.no === 10006 ? 1 : 0), 'NULL',
  ]),
  '登录账号（33 个，口令统一 Demo@2026）'
);

insertBlock(
  'work_history',
  ['id', 'emp_no', 'company', '`position`', 'start_date', 'end_date', 'description'],
  workHistories.map((w) => [N(w.id), N(w.empNo), S(w.company), S(w.position), S(w.startDate), S(w.endDate), S(w.description)]),
  '曾经就职经历'
);

insertBlock(
  'perf_cycle',
  ['id', 'name', 'start_date', 'end_date', 'status', 'closed_at'],
  CYCLES.map((c) => [N(c.id), S(c.name), S(c.start), S(c.end), S(c.status), S(c.closedAt)]),
  '绩效周期（4 已关闭 + 1 开放）'
);

const changeRows = [];
allChanges.sort((a, b) => (a.empNo - b.empNo) || a.effectiveDate.localeCompare(b.effectiveDate));
allChanges.forEach((c, idx) => { c.id = idx + 1; });
for (const c of allChanges) {
  changeRows.push([
    N(c.id), N(c.empNo), S(c.changeType), N(c.cycleId), M2(c.oldBase), M2(c.newBase), S(c.oldLevel), S(c.newLevel),
    M2(c.oldAllowance), M2(c.newAllowance), M1(c.oldMonths), M1(c.newMonths), M4(c.raisePct), S(c.reason), N(c.operator), S(c.effectiveDate),
  ]);
}
insertBlock(
  'salary_change',
  ['id', 'emp_no', 'change_type', 'cycle_id', 'old_base', 'new_base', 'old_level', 'new_level', 'old_allowance', 'new_allowance', 'old_months', 'new_months', 'raise_pct', 'reason', 'operator_emp_no', 'effective_date'],
  changeRows,
  '调薪记录（每人一条 ONBOARD 起点的完整快照链）'
);

insertBlock(
  'salary',
  ['emp_no', 'base_monthly', 'months_per_year', 'allowance', 'version'],
  employees.map((e) => [N(e.no), M2(e.finalBase), M1(e.finalMonths), M2(e.finalAllowance), N(e.version)]),
  '当前薪酬（等于每人最后一条快照）'
);

insertBlock(
  'salary_budget',
  ['id', 'dept_id', 'cycle_id', 'total_amount', 'used_amount'],
  [[N(1), N(1), N(CYCLE['2026H1']), M2(budgetTotal), M2(budgetUsed)]],
  '调薪预算（仅研发部 2026H1）'
);

const achRows = [];
achievements.forEach((a, idx) => { a.id = idx + 1; });
for (const a of achievements) {
  achRows.push([
    N(a.id), N(a.empNo), N(a.cycleId), S(a.title), S(a.detail), S(a.status), N(a.reviewedBy), S(a.reviewedAt), S(a.reviewComment), S(a.createdAt),
  ]);
}
insertBlock(
  'achievement',
  ['id', 'emp_no', 'cycle_id', 'title', 'detail', 'status', 'reviewed_by', 'reviewed_at', 'review_comment', 'created_at'],
  achRows,
  '业绩（已关闭周期 CONFIRMED + 2026H2 PENDING/REJECTED）'
);

const ratingRows = [];
ratings.forEach((r, idx) => { r.id = idx + 1; });
for (const r of ratings) {
  ratingRows.push([N(r.id), N(r.cycleId), N(r.empNo), S(r.grade), S(r.calibNote), N(r.ratedBy), S(r.ratedAt)]);
}
insertBlock(
  'perf_rating',
  ['id', 'cycle_id', 'emp_no', 'grade', 'calib_note', 'rated_by', 'rated_at'],
  ratingRows,
  '绩效定档（仅本周期有 CONFIRMED 业绩的员工）'
);

const rewardRows = [];
for (const r of rewards) {
  rewardRows.push([
    N(r.id), N(r.empNo), S(r.type), M2(r.amount), M2(r.suggestedAmount), S(r.status), N(r.sourceCycleId), S(r.reason), N(r.createdBy), N(r.grantedBy), S(r.grantedAt),
  ]);
}
insertBlock(
  'special_reward',
  ['id', 'emp_no', 'type', 'amount', 'suggested_amount', 'status', 'source_cycle_id', 'reason', 'created_by', 'granted_by', 'granted_at'],
  rewardRows,
  '特别奖励（2025H2 奖金、现金奖励、股票奖励）'
);

insertBlock(
  'stock_grant',
  ['id', 'reward_id', 'grant_date', 'shares', 'price_per_share', 'vest_years'],
  stockGrants.map((s) => [N(s.id), N(s.rewardId), S(s.grantDate), N(s.shares), M2(s.pricePerShare), N(s.vestYears)]),
  '股票授予（5 人，归属年限 4 年）'
);

insertBlock(
  'resignation',
  ['id', 'emp_no', 'type', 'last_day', 'reason', 'rehire', 'service_n', 'avg_monthly', 'base_used', 'capped', 'multiplier', 'notice_pay', 'compensation', 'handled_by'],
  resignations.map((r) => [
    N(r.id), N(r.empNo), S(r.type), S(r.lastDay), S(r.reason), S(r.rehire), M1(r.serviceN), M2(r.avgMonthly), M2(r.baseUsed), N(r.capped), N(r.multiplier), M2(r.noticePay), M2(r.compensation), N(r.handledBy),
  ]),
  '离职记录（含补偿计算快照）'
);

// 末段：自增列对齐 MAX(id)+1
out.push('-- 自增列对齐到 MAX(id)+1');
const maxId = (arr) => (arr.length ? Math.max(...arr.map((x) => x.id)) : 0);
out.push(`ALTER TABLE department AUTO_INCREMENT = ${maxId(DEPARTMENTS) + 1};`);
out.push(`ALTER TABLE user_account AUTO_INCREMENT = ${employees.length + 1};`);
out.push(`ALTER TABLE work_history AUTO_INCREMENT = ${maxId(workHistories) + 1};`);
out.push(`ALTER TABLE perf_cycle AUTO_INCREMENT = ${maxId(CYCLES) + 1};`);
out.push(`ALTER TABLE salary_change AUTO_INCREMENT = ${maxId(allChanges) + 1};`);
out.push('ALTER TABLE salary_budget AUTO_INCREMENT = 2;');
out.push(`ALTER TABLE achievement AUTO_INCREMENT = ${maxId(achievements) + 1};`);
out.push(`ALTER TABLE perf_rating AUTO_INCREMENT = ${maxId(ratings) + 1};`);
out.push(`ALTER TABLE special_reward AUTO_INCREMENT = ${maxId(rewards) + 1};`);
out.push(`ALTER TABLE stock_grant AUTO_INCREMENT = ${maxId(stockGrants) + 1};`);
out.push(`ALTER TABLE resignation AUTO_INCREMENT = ${maxId(resignations) + 1};`);
out.push(`ALTER TABLE employee AUTO_INCREMENT = ${maxId(employees.map((e) => ({ id: e.no }))) + 1};`);
out.push('');
out.push('SET FOREIGN_KEY_CHECKS = 1;');
out.push('');

process.stdout.write(out.join('\n'));

// 生成摘要到 stderr（不污染 SQL）
const stats = {
  TODAY: TODAY_STR,
  employees: employees.length,
  active: employees.filter((e) => e.status === 'ACTIVE').length,
  resigned: employees.filter((e) => e.status === 'RESIGNED').length,
  salaryChanges: allChanges.length,
  achievements: achievements.length,
  confirmed: achievements.filter((a) => a.status === 'CONFIRMED').length,
  pending: achievements.filter((a) => a.status === 'PENDING').length,
  rejected: achievements.filter((a) => a.status === 'REJECTED').length,
  ratings: ratings.length,
  rewards: rewards.length,
  bonus: rewards.filter((r) => r.type === 'BONUS').length,
  cash: rewards.filter((r) => r.type === 'CASH').length,
  stock: rewards.filter((r) => r.type === 'STOCK').length,
  budgetTotal,
  budgetUsed,
  usedRatio: Number(usedRatio.toFixed(4)),
  dept1HighRatio2026H1: Number(d1Ratio.toFixed(4)),
};
console.error(JSON.stringify(stats, null, 2));
