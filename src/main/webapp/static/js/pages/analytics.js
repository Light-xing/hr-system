// 数据分析（R8）：勾选员工（最多 data-max 人）→ 请求 /mgr/analytics/data → 画五张图。
// 颜色跟着员工走：每人选中时分到一个固定的分类色槽位，取消别人不会让他换色；
// 选人列表里同时显示该员工的系列色。点击薪资曲线跳到该员工的调薪决策台。
import { $, $$ } from '../core/dom.js';
import { getJson } from '../core/http.js';
import { money, compactMoney, num } from '../core/format.js';
import { showFlash } from '../components/toast.js';
import { initChart, disposeChart, palette, tokens, grid, tint, tooltipEl } from '../core/chart-theme.js';

// 绩效档分数 → 档位（grade_config：O 8 … F 1），纵轴直接显示档位
const GRADE_BY_SCORE = { 8: 'O', 7: 'E+', 6: 'E', 5: 'M+', 4: 'M', 3: 'M-', 2: 'I', 1: 'F' };
// 薪资构成五项：同一员工用同一色相，由深到浅区分构成项
const PARTS = [
  ['base', '月薪'],
  ['allowance', '补贴'],
  ['bonus', '绩效奖金'],
  ['cash', '特别奖励'],
  ['stock', '股票'],
];
const PART_TINT = [0, 0.28, 0.48, 0.64, 0.76];

const root = $('.analytics[data-endpoint]');
if (root && window.echarts) init();

function init() {
  const picker = $('.analytics__picker', root);
  const boxes = $$('input[data-pick]', picker ?? root);
  const max = Number(picker?.dataset.max) || 8;
  const chartsWrap = $('.analytics__charts', root);
  const empty = $('[data-empty-for="charts"]', root);
  const cards = $$(':scope > .card', chartsWrap);
  const chartEls = Object.fromEntries($$('[data-chart]', chartsWrap).map((el) => [el.dataset.chart, el]));
  const slots = new Map(); // 工号 → 色槽（选中期间保持不变）
  let controller = null;
  let seq = 0;

  const selected = () => boxes.filter((b) => b.checked).map((b) => b.value);
  const colorOf = (empNo) => palette[slots.get(String(empNo)) ?? 0];

  function assignSlots(empNos) {
    for (const key of [...slots.keys()]) if (!empNos.includes(key)) slots.delete(key);
    const used = new Set(slots.values());
    for (const no of empNos) {
      if (slots.has(no)) continue;
      let i = 0;
      while (used.has(i)) i += 1;
      slots.set(no, i);
      used.add(i);
    }
  }

  function updatePicker() {
    const count = selected().length;
    boxes.forEach((box) => {
      box.disabled = !box.checked && count >= max;
      const label = box.closest('.analytics__person');
      if (!label) return;
      if (box.checked) label.style.setProperty('--series', colorOf(box.value));
      else label.style.removeProperty('--series');
    });
  }

  function setEmpty(isEmpty) {
    if (empty) empty.hidden = !isEmpty;
    cards.forEach((card) => {
      card.hidden = isEmpty;
    });
    if (isEmpty) Object.values(chartEls).forEach(disposeChart);
  }

  async function load() {
    const empNos = selected();
    assignSlots(empNos);
    updatePicker();
    controller?.abort();
    if (!empNos.length) {
      seq += 1;
      chartsWrap?.classList.remove('is-loading');
      setEmpty(true);
      return;
    }
    setEmpty(false);
    chartsWrap?.classList.add('is-loading');
    controller = new AbortController();
    const mine = ++seq;
    try {
      const data = await getJson(root.dataset.endpoint, { empNos }, { signal: controller.signal });
      if (mine !== seq) return;
      render(data);
    } catch (err) {
      if (err?.name === 'AbortError') return;
      showFlash(err.message || '数据加载失败', 'error');
    } finally {
      if (mine === seq) chartsWrap?.classList.remove('is-loading');
    }
  }

  function render(data) {
    const employees = data.employees ?? [];
    const empNoAt = (i) => employees[i]?.empNo;
    const legendTop = { top: 0, left: 0, type: 'scroll' };

    // ① 薪资比例：饼图
    const share = initChart(chartEls.salaryShare);
    share?.setOption(
      {
        tooltip: {
          trigger: 'item',
          formatter: (p) => tooltipEl(null, [{ color: p.color, name: p.name, value: `${money(p.value)}　${p.percent}%` }]),
        },
        legend: { bottom: 0, left: 'center', type: 'scroll' },
        series: [
          {
            type: 'pie',
            radius: '66%',
            percentPrecision: 1,
            center: ['50%', '45%'],
            label: { color: tokens.textSecondary, fontFamily: tokens.fontNum, formatter: (p) => `${p.percent}%` },
            labelLine: { length: 8, length2: 8, lineStyle: { color: tokens.axis } },
            data: (data.salaryShare ?? []).map((d, i) => ({
              name: d.name,
              value: Number(d.value),
              itemStyle: { color: colorOf(empNoAt(i)) },
            })),
          },
        ],
      },
      { notMerge: true },
    );

    // ② 薪资构成：堆叠柱，每人一根；构成项由深到浅，段与段之间 2px 白缝
    const composition = initChart(chartEls.composition);
    const rows = data.composition ?? [];
    const neutral = [tokens.textSecondary, '#7b8794', '#9aa5b1', '#bcc5ce', '#d9dee4'];
    composition?.setOption(
      {
        grid: grid(),
        legend: { ...legendTop, data: PARTS.map(([, label]) => label) },
        tooltip: {
          trigger: 'axis',
          axisPointer: { type: 'shadow' },
          formatter: (items) => {
            const i = items[0]?.dataIndex ?? 0;
            const row = rows[i] ?? {};
            const total = PARTS.reduce((sum, [key]) => sum + Number(row[key] ?? 0), 0);
            return tooltipEl(row.name ?? '', [
              ...items.map((p) => ({ color: p.color, name: p.seriesName, value: money(p.value) })),
              { name: '合计', value: money(total) },
            ]);
          },
        },
        xAxis: { type: 'category', data: rows.map((r) => r.name) },
        yAxis: { type: 'value', axisLabel: { formatter: compactMoney } },
        series: PARTS.map(([key, label], k) => ({
          name: label,
          type: 'bar',
          stack: 'total',
          barMaxWidth: 24,
          itemStyle: {
            color: neutral[k],
            borderColor: tokens.surface,
            borderWidth: 1,
            borderRadius: k === PARTS.length - 1 ? [4, 4, 0, 0] : 0,
          },
          data: rows.map((r, i) => ({
            value: Number(r[key] ?? 0),
            itemStyle: { color: tint(colorOf(empNoAt(i)), PART_TINT[k]) },
          })),
        })),
      },
      { notMerge: true },
    );

    // ③ 薪资曲线：阶梯折线（时间轴），点击跳到调薪决策台
    const curves = initChart(chartEls.salaryCurves);
    const curveData = data.salaryCurves ?? [];
    const curveSummary = curveData
      .map((s) => {
        const pts = s.points ?? [];
        return pts.length ? `${s.name}：${money(pts[0][1])}（${pts[0][0]}）至 ${money(pts.at(-1)[1])}` : s.name;
      })
      .join('；');
    curves?.setOption(
      {
        aria: { enabled: true, label: { description: `薪资曲线。${curveSummary}。` } },
        grid: grid(),
        legend: legendTop,
        tooltip: {
          trigger: 'axis',
          formatter: (items) => {
            const day = items[0]?.value?.[0];
            const title = typeof day === 'string' ? day : window.echarts.time.format(day, '{yyyy}-{MM}-{dd}', false);
            return tooltipEl(
              title,
              [...items]
                .sort((a, b) => b.value[1] - a.value[1])
                .map((p) => ({ color: p.color, name: p.seriesName, value: money(p.value[1]) })),
            );
          },
        },
        xAxis: { type: 'time' },
        yAxis: { type: 'value', scale: true, axisLabel: { formatter: compactMoney } },
        series: curveData.map((s) => ({
          name: s.name,
          type: 'line',
          step: 'end',
          triggerLineEvent: true,
          cursor: 'pointer',
          itemStyle: { color: colorOf(s.empNo) },
          lineStyle: { color: colorOf(s.empNo) },
          emphasis: { focus: 'series' },
          data: (s.points ?? []).map(([day, value]) => [day, Number(value)]),
        })),
      },
      { notMerge: true },
    );
    curves?.off('click');
    curves?.on('click', (p) => {
      const empNo = curveData[p.seriesIndex]?.empNo;
      if (empNo && root.dataset.deskUrl) window.location.assign(root.dataset.deskUrl + encodeURIComponent(empNo));
    });

    // ④ 绩效曲线：纵轴为档位，未定档的周期断开
    const perf = initChart(chartEls.perfCurves);
    const cycles = data.cycles ?? [];
    const perfSummary = (data.perfCurves ?? [])
      .map((s) => `${s.name}：${cycles.map((c, i) => `${c} ${GRADE_BY_SCORE[s.scores?.[i]] ?? '未定档'}`).join('，')}`)
      .join('；');
    perf?.setOption(
      {
        aria: { enabled: true, label: { description: `绩效曲线。${perfSummary}。` } },
        grid: grid(),
        legend: legendTop,
        tooltip: {
          trigger: 'axis',
          formatter: (items) =>
            tooltipEl(
              items[0]?.axisValueLabel ?? '',
              items
                .filter((p) => p.value !== null && p.value !== undefined)
                .map((p) => ({ color: p.color, name: p.seriesName, value: GRADE_BY_SCORE[p.value] ?? String(p.value), text: true })),
            ),
        },
        xAxis: { type: 'category', data: cycles, boundaryGap: false },
        yAxis: {
          type: 'value',
          min: 1,
          max: 8,
          interval: 1,
          // 档位是字母，用正文字体（DIN 风格字体里 O 与 0 难以区分）
          axisLabel: { formatter: (v) => GRADE_BY_SCORE[v] ?? '', fontFamily: tokens.fontSans, fontWeight: 600 },
        },
        series: (data.perfCurves ?? []).map((s) => ({
          name: s.name,
          type: 'line',
          connectNulls: false,
          itemStyle: { color: colorOf(s.empNo) },
          lineStyle: { color: colorOf(s.empNo) },
          emphasis: { focus: 'series' },
          data: s.scores ?? [],
        })),
      },
      { notMerge: true },
    );

    // ⑤ 业绩曲线：每个周期已确认的业绩条数，分组柱
    const counts = initChart(chartEls.achievementCounts);
    counts?.setOption(
      {
        grid: grid(),
        legend: legendTop,
        tooltip: {
          trigger: 'axis',
          axisPointer: { type: 'shadow' },
          formatter: (items) =>
            tooltipEl(
              items[0]?.axisValueLabel ?? '',
              items.map((p) => ({ color: p.color, name: p.seriesName, value: `${num(p.value)} 条` })),
            ),
        },
        xAxis: { type: 'category', data: cycles },
        yAxis: { type: 'value', minInterval: 1 },
        series: (data.achievementCounts ?? []).map((s) => ({
          name: s.name,
          type: 'bar',
          barMaxWidth: 24,
          barGap: '15%',
          itemStyle: { color: colorOf(s.empNo) },
          data: s.counts ?? [],
        })),
      },
      { notMerge: true },
    );
  }

  picker?.addEventListener('change', (event) => {
    if (event.target.matches?.('input[data-pick]')) load();
  });

  // 选人表单不提交（复选框只用于收集工号）
  picker?.addEventListener('submit', (event) => event.preventDefault());

  load();
}
