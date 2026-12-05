// 绩效校准（F2）：等级下拉框变化时在前端重算强制分布、标红偏离档位、切换校准说明必填，
// 支持批量设档，并用柱状图对比实际占比与目标占比。后端保存时会合并本次提交重新校验。
import { $, $$, readPageData } from '../core/dom.js';
import { pct } from '../core/format.js';
import { initChart, tokens, palette, grid, tooltipEl } from '../core/chart-theme.js';

const BUCKETS = ['HIGH', 'MID', 'LOW'];
const BUCKET_LABEL = { HIGH: '高', MID: '中', LOW: '低' };
const EPS = 1e-9;

const data = readPageData();
if (data) init(data);

function init(page) {
  const target = page.target ?? { HIGH: 0.2, MID: 0.7, LOW: 0.1 };
  const tolerance = Number(page.tolerance ?? 0.05);
  const bucketOf = new Map((page.grades ?? []).map((g) => [g.grade, g.bucket]));
  const gradeOf = new Map((page.rows ?? []).map((r) => [String(r.empNo), r.grade ?? null]));

  const selects = $$('select[data-grade-select]');
  const initial = new Map(selects.map((s) => [s.dataset.empNo, s.value]));
  const note = $('textarea[data-calib-note]');
  const rows = Object.fromEntries(BUCKETS.map((b) => [b, $(`.cal__dist tr[data-bucket="${b}"]`)]));
  const chartEl = $('.chart[data-chart="distribution"]');
  const chart = initChart(chartEl);
  const form = $('form.cal__rate');

  function distribution() {
    selects.forEach((s) => gradeOf.set(s.dataset.empNo, s.value || null));
    const counts = { HIGH: 0, MID: 0, LOW: 0 };
    let total = 0;
    for (const grade of gradeOf.values()) {
      const bucket = grade ? bucketOf.get(grade) : null;
      if (bucket && bucket in counts) {
        counts[bucket] += 1;
        total += 1;
      }
    }
    const actual = {};
    const flagged = {};
    for (const b of BUCKETS) {
      actual[b] = total > 0 ? counts[b] / total : 0;
      // 严格大于容忍度才标红（恰好偏离 5 个百分点不标红，与 DistributionCalculator 一致）
      flagged[b] = total > 0 && Math.abs(actual[b] - Number(target[b] ?? 0)) - tolerance > EPS;
    }
    return { counts, actual, flagged, total };
  }

  function renderTable(dist) {
    for (const b of BUCKETS) {
      const row = rows[b];
      if (!row) continue;
      const cells = row.cells;
      if (cells[1]) cells[1].textContent = String(dist.counts[b]);
      if (cells[2]) cells[2].textContent = pct(dist.actual[b]);
      if (cells[3]) cells[3].textContent = pct(target[b]);
      row.classList.toggle('is-flagged', dist.flagged[b]);
    }
  }

  function renderChart(dist) {
    if (!chart) return;
    const actualColor = palette[0];
    chart.setOption({
      aria: { enabled: true, label: { description: '实际占比与目标占比柱状图，数据与分布表一致。' } },
      grid: grid({ top: 40 }),
      legend: { top: 0, left: 0, data: ['实际占比', '目标占比'] },
      tooltip: {
        trigger: 'axis',
        axisPointer: { type: 'shadow' },
        formatter: (items) =>
          tooltipEl(
            items[0]?.axisValueLabel ?? '',
            items.map((p) => ({ color: p.color, name: p.seriesName, value: pct(p.value) })),
          ),
      },
      xAxis: { type: 'category', data: BUCKETS.map((b) => BUCKET_LABEL[b]) },
      yAxis: {
        type: 'value',
        min: 0,
        max: 1,
        interval: 0.25,
        axisLabel: { formatter: (v) => `${Math.round(v * 100)}%` },
      },
      series: [
        {
          name: '实际占比',
          type: 'bar',
          barGap: '25%',
          itemStyle: { color: actualColor },
          // 偏离的档位用危险色；表格同一行另有标红与警示图标
          data: BUCKETS.map((b) => ({
            value: dist.actual[b],
            itemStyle: dist.flagged[b] ? { color: tokens.danger } : undefined,
          })),
          label: {
            show: true,
            position: 'top',
            color: tokens.textSecondary,
            fontFamily: tokens.fontNum,
            formatter: (p) => pct(p.value),
          },
        },
        {
          name: '目标占比',
          type: 'bar',
          itemStyle: { color: tokens.muted },
          data: BUCKETS.map((b) => Number(target[b] ?? 0)),
        },
      ],
    });
  }

  function markChanged() {
    selects.forEach((s) => s.classList.toggle('is-changed', s.value !== initial.get(s.dataset.empNo)));
  }

  function refresh() {
    const dist = distribution();
    renderTable(dist);
    renderChart(dist);
    if (note && page.editable) note.required = BUCKETS.some((b) => dist.flagged[b]);
    markChanged();
  }

  // 只有可定档（CALIBRATING）时绑定交互；否则只画图表与表格
  if (page.cycleId && page.editable) {
    selects.forEach((s) => s.addEventListener('change', refresh));

    const batchSelect = $('select[data-batch-grade]');
    const batchApply = $('button[data-batch-apply]');
    batchApply?.addEventListener('click', () => {
      const grade = batchSelect?.value;
      if (!grade) {
        batchSelect?.focus();
        return;
      }
      const picked = $$('input[data-check-item="cal"]:checked');
      if (!picked.length) {
        $('input[data-check-all="cal"]')?.focus();
        return;
      }
      picked.forEach((box) => {
        const select = $(`select[data-grade-select][data-emp-no="${CSS.escape(box.value)}"]`);
        if (select) select.value = grade;
      });
      refresh();
    });

    // 有未保存的定档时离开页面先提醒（浏览器自带对话框）
    let submitting = false;
    form?.addEventListener('submit', () => {
      submitting = true;
    });
    window.addEventListener('beforeunload', (event) => {
      if (submitting) return;
      if (selects.some((s) => s.classList.contains('is-changed'))) {
        event.preventDefault();
        event.returnValue = '';
      }
    });
  }

  refresh();
}
