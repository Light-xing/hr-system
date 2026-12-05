// 我的总包（F3）：从 data-endpoint 取本人数据，画三张图——
// 构成环形图、股票归属时间线（已归属实心、待归属空心）、历年总包折线（预计值用虚线并标注“预计”）。
// 服务端已渲染全部数字与表格；脚本失败时页面仍可读。
import { $ } from '../core/dom.js';
import { getJson } from '../core/http.js';
import { money, compactMoney, num } from '../core/format.js';
import { initChart, palette, tokens, grid, tooltipEl } from '../core/chart-theme.js';

// 构成项的颜色跟着“项”走，不跟着顺序走
const PART_SLOT = { base: 0, allowance: 1, bonus: 2, cash: 3, stock: 4 };
const VEST_LABEL = { VESTED: '已归属', PENDING: '待归属', FORFEITED: '已作废' };

const root = $('.package[data-endpoint]');
if (root && window.echarts) load();

async function load() {
  let data;
  try {
    data = await getJson(root.dataset.endpoint);
  } catch (err) {
    console.error('[package] 取数失败', err);
    root.querySelectorAll('.chart').forEach((el) => {
      el.hidden = true;
    });
    return;
  }
  drawComposition(data);
  drawVesting(data);
  drawYearly(data);
}

function drawComposition(data) {
  const chart = initChart($('.chart[data-chart="composition"]', root));
  if (!chart) return;
  const items = (data.composition ?? []).filter((c) => Number(c.amount) > 0);
  const total = items.reduce((sum, c) => sum + Number(c.amount), 0);
  chart.setOption({
    tooltip: {
      trigger: 'item',
      formatter: (p) => tooltipEl(null, [{ color: p.color, name: p.name, value: `${money(p.value)}　${p.percent}%` }]),
    },
    legend: { bottom: 0, left: 'center' },
    series: [
      {
        type: 'pie',
        radius: ['50%', '72%'],
        center: ['50%', '45%'],
        avoidLabelOverlap: true,
        percentPrecision: 1,
        label: {
          color: tokens.textSecondary,
          fontFamily: tokens.fontNum,
          formatter: (p) => `${p.percent}%`,
        },
        labelLine: { length: 8, length2: 8, lineStyle: { color: tokens.axis } },
        data: items.map((c) => ({
          name: c.name,
          value: Number(c.amount),
          itemStyle: { color: palette[PART_SLOT[c.key] ?? 5] },
        })),
      },
    ],
    // 环心：年度总包（单个数字，用比例数字）
    graphic: total
      ? [
          {
            type: 'text',
            left: 'center',
            top: '41%',
            style: {
              text: compactMoney(total),
              fill: tokens.text,
              font: `600 22px ${tokens.fontNum}`,
              textAlign: 'center',
            },
          },
        ]
      : [],
  });
}

function drawVesting(data) {
  const el = $('.chart[data-chart="vesting"]', root);
  const vesting = data.vesting ?? [];
  if (!el || !vesting.length) return;
  // 每次授予一行，图高随行数变化（一行时不留大片空白）
  const grantCount = new Set(vesting.map((v) => v.grantId)).size;
  el.style.blockSize = `${Math.max(160, 96 + grantCount * 56)}px`;
  const chart = initChart(el);
  if (!chart) return;

  // 每次授予一行（纵轴），归属日在时间轴上；同一授予的各期用细线串起来
  const grants = [...new Set(vesting.map((v) => `${v.grantDate}#${v.grantId}`))];
  const rowOf = (v) => grants.indexOf(`${v.grantDate}#${v.grantId}`);
  const color = palette[0];
  const point = (v) => ({ value: [v.vestDate, rowOf(v)], raw: v });

  const statusSeries = (status, itemStyle) => ({
    name: VEST_LABEL[status],
    type: 'scatter',
    symbolSize: 12,
    z: 3,
    itemStyle,
    data: vesting.filter((v) => v.status === status).map(point),
  });

  chart.setOption({
    aria: { enabled: true, label: { description: '股票归属时间线，数据与上方归属表一致。' } },
    grid: grid({ top: 40, left: 8 }),
    legend: {
      top: 0,
      left: 0,
      data: Object.keys(VEST_LABEL).filter((k) => vesting.some((v) => v.status === k)).map((k) => VEST_LABEL[k]),
    },
    tooltip: {
      trigger: 'item',
      formatter: (p) => {
        const v = p.data?.raw;
        if (!v) return '';
        return tooltipEl(v.vestDate, [
          { color: p.color, name: VEST_LABEL[v.status], value: `${num(v.shares)} 股` },
          { name: `第 ${v.seq} 期`, value: money(v.value) },
        ]);
      },
    },
    xAxis: { type: 'time', boundaryGap: ['6%', '6%'], splitLine: { show: true, lineStyle: { color: tokens.grid } } },
    yAxis: {
      type: 'category',
      data: grants.map((g) => g.split('#')[0]),
      axisLine: { show: false },
      inverse: true,
    },
    series: [
      ...grants.map((g, i) => ({
        type: 'line',
        silent: true,
        symbol: 'none',
        lineStyle: { color: tokens.axis, width: 2 },
        z: 1,
        data: vesting
          .filter((v) => rowOf(v) === i)
          .sort((a, b) => a.vestDate.localeCompare(b.vestDate))
          .map((v) => [v.vestDate, i]),
        tooltip: { show: false },
      })),
      statusSeries('VESTED', { color, borderColor: tokens.surface, borderWidth: 2 }),
      statusSeries('PENDING', { color: tokens.surface, borderColor: color, borderWidth: 2 }),
      statusSeries('FORFEITED', { color: tokens.muted, borderColor: tokens.surface, borderWidth: 2 }),
    ],
  });
}

function drawYearly(data) {
  const chart = initChart($('.chart[data-chart="yearly"]', root));
  if (!chart) return;
  const yearly = data.yearly ?? [];
  const years = yearly.map((y) => String(y.year));
  const lastActual = yearly.findLastIndex((y) => !y.estimated);
  const actual = yearly.map((y, i) => (i <= lastActual ? Number(y.total) : null));
  // 预计段：从最后一个实际年份连到预计年份，用虚线（表示“尚未发生”）
  const estimate = yearly.map((y, i) => (i === lastActual || y.estimated ? Number(y.total) : null));
  const color = palette[0];

  chart.setOption({
    aria: { enabled: true, label: { description: '历年总包折线，数据与上方历年总包表一致，最后一年为预计值。' } },
    grid: grid({ top: 28, right: 32 }),
    tooltip: {
      trigger: 'axis',
      formatter: (items) => {
        const i = items[0]?.dataIndex ?? 0;
        const y = yearly[i];
        return y ? tooltipEl(String(y.year), [{ color, name: y.estimated ? '预计' : '总包', value: money(y.total) }]) : '';
      },
    },
    xAxis: { type: 'category', data: years, boundaryGap: false },
    yAxis: { type: 'value', scale: true, axisLabel: { formatter: compactMoney } },
    series: [
      { type: 'line', data: actual, itemStyle: { color }, lineStyle: { color }, z: 3 },
      {
        type: 'line',
        data: estimate,
        itemStyle: { color: tokens.surface, borderColor: color, borderWidth: 2 },
        lineStyle: { color, type: 'dashed' },
        symbolSize: 9,
        label: {
          show: true,
          position: 'top',
          color: tokens.textSecondary,
          formatter: (p) => (yearly[p.dataIndex]?.estimated ? '预计' : ''),
        },
        z: 2,
      },
    ],
  });
}
