// ECharts 主题：运行时读取 :root 上的 CSS 变量（由 Sass 的 map 生成），注册为 'hr' 主题，
// 图表与页面因此共用同一套配色和字体。图元规格按 dataviz 方法：
// 线 2px、数据点 8px 带 2px 白环、柱宽 ≤ 24px 且顶端 4px 圆角、网格线为实线细线、两个以上系列必有图例。
// ECharts 以普通 <script> 引入，挂在 window.echarts 上。

const style = getComputedStyle(document.documentElement);

/** 读取 CSS 自定义属性 */
export const cssVar = (name, fallback = '') => style.getPropertyValue(name).trim() || fallback;

/** 8 个分类色（顺序固定，按系列依次分配，不循环） */
export const palette = Array.from({ length: 8 }, (_, i) => cssVar(`--chart-${i + 1}`, '#236bcf'));

export const tokens = {
  text: cssVar('--color-text-primary', '#1f2933'),
  textSecondary: cssVar('--color-text-secondary', '#52606d'),
  textTertiary: cssVar('--color-text-tertiary', '#838d9a'),
  surface: cssVar('--color-bg-surface', '#ffffff'),
  grid: cssVar('--color-border-separator', '#e4e7eb'),
  axis: cssVar('--color-border', '#d6dbe2'),
  muted: cssVar('--color-border-strong', '#838d9a'),
  danger: cssVar('--color-danger-solid', '#e03131'),
  fontSans: cssVar('--font-sans', 'sans-serif'),
  fontNum: cssVar('--font-num', 'sans-serif'),
};

/** 颜色与白色混合（t = 0 原色，t = 1 白色），用于同一员工不同构成项的深浅 */
export function tint(hex, t) {
  const m = /^#?([\da-f]{2})([\da-f]{2})([\da-f]{2})$/i.exec(hex.trim());
  if (!m) return hex;
  const mix = (c) => Math.round(parseInt(c, 16) + (255 - parseInt(c, 16)) * t);
  return `rgb(${mix(m[1])}, ${mix(m[2])}, ${mix(m[3])})`;
}

function axis({ split = false, line = true } = {}) {
  return {
    axisLine: { show: line, lineStyle: { color: tokens.axis, width: 1 } },
    axisTick: { show: false },
    axisLabel: { color: tokens.textSecondary, fontFamily: tokens.fontNum, fontSize: 12, margin: 10 },
    splitLine: { show: split, lineStyle: { color: tokens.grid, width: 1, type: 'solid' } },
    nameTextStyle: { color: tokens.textTertiary },
  };
}

const theme = {
  color: palette,
  backgroundColor: 'transparent',
  textStyle: { fontFamily: tokens.fontSans, color: tokens.textSecondary, fontSize: 12 },
  legend: {
    textStyle: { color: tokens.textSecondary, fontSize: 12 },
    itemWidth: 14,
    itemHeight: 8,
    itemGap: 16,
    icon: 'roundRect',
    inactiveColor: tokens.grid,
  },
  tooltip: {
    backgroundColor: tokens.surface,
    borderColor: tokens.grid,
    borderWidth: 1,
    padding: [8, 12],
    textStyle: { color: tokens.text, fontSize: 12, fontFamily: tokens.fontSans },
    extraCssText: 'border-radius: 8px; box-shadow: 0 8px 24px -6px rgba(31, 41, 51, 0.22);',
    axisPointer: {
      lineStyle: { color: tokens.muted, width: 1 },
      shadowStyle: { color: 'rgba(31, 41, 51, 0.05)' },
    },
  },
  categoryAxis: axis(),
  valueAxis: axis({ split: true, line: false }),
  timeAxis: axis(),
  line: {
    symbol: 'circle',
    symbolSize: 8,
    lineStyle: { width: 2, cap: 'round', join: 'round' },
    itemStyle: { borderWidth: 2, borderColor: tokens.surface },
    emphasis: { lineStyle: { width: 2 } },
  },
  bar: {
    barMaxWidth: 24,
    itemStyle: { borderRadius: [4, 4, 0, 0] },
  },
  pie: {
    itemStyle: { borderColor: tokens.surface, borderWidth: 2 },
  },
  scatter: {
    symbolSize: 12,
    itemStyle: { borderColor: tokens.surface, borderWidth: 2 },
  },
};

/** 统一的坐标网格：标签收在网格内（ECharts 6 用 outerBounds 取代 containLabel） */
export const grid = (extra = {}) => ({
  left: 4,
  right: 16,
  top: 44,
  bottom: 4,
  outerBoundsMode: 'same',
  outerBoundsContain: 'axisLabel',
  ...extra,
});

let registered = false;

/**
 * 初始化图表：注册主题、SVG 渲染（文字清晰，字体跟随页面），
 * 并用 ResizeObserver 在容器尺寸变化（含窗口缩放）时 resize()。
 */
export function initChart(el) {
  const echarts = window.echarts;
  if (!el || !echarts) return null;
  if (!registered) {
    echarts.registerTheme('hr', theme);
    registered = true;
  }
  const existing = echarts.getInstanceByDom(el);
  if (existing) return existing;
  const chart = echarts.init(el, 'hr', { renderer: 'svg', locale: 'ZH' });
  // 每次 setOption 都带上 aria：读屏软件可读到 ECharts 生成的图表摘要（notMerge 时也不丢）
  const setOption = chart.setOption.bind(chart);
  chart.setOption = (option, ...rest) => setOption({ aria: { enabled: true }, ...option }, ...rest);
  if (!el.dataset.chartObserved && 'ResizeObserver' in window) {
    el.dataset.chartObserved = '1';
    new ResizeObserver(() => chart.resize()).observe(el);
  }
  return chart;
}

/** 释放图表 */
export function disposeChart(el) {
  const chart = el && window.echarts?.getInstanceByDom(el);
  if (chart) chart.dispose();
}

/**
 * 提示框内容（DOM，文字一律 textContent）：数值在前、名称在后，用短线标出系列色。
 * @param {string|null} title
 * @param {{color?: string, name: string, value: string, text?: boolean}[]} rows  text 为真时数值用正文字体（如绩效档字母）
 */
export function tooltipEl(title, rows) {
  const root = document.createElement('div');
  root.className = 'chart-tip';
  if (title) {
    const head = document.createElement('div');
    head.className = 'chart-tip__title';
    head.textContent = title;
    root.append(head);
  }
  for (const row of rows) {
    const line = document.createElement('div');
    line.className = 'chart-tip__row';
    const key = document.createElement('span');
    key.className = 'chart-tip__key';
    if (row.color) key.style.background = row.color;
    const value = document.createElement('strong');
    value.className = row.text ? 'chart-tip__value chart-tip__value--text' : 'chart-tip__value';
    value.textContent = row.value;
    const name = document.createElement('span');
    name.className = 'chart-tip__name';
    name.textContent = row.name;
    line.append(key, value, name);
    root.append(line);
  }
  return root;
}
