// 调薪决策台（F1）：读取 page-data，实时计算涨幅、CR、建议命中、带宽位置、预算占用，
// 并按 V1–V6 逐条提示（与 MeritCalculator.validate 对齐，后端仍会重新校验）。
// 计算口径见视图契约 04 篇“salary-desk.js 计算口径”。
import { $, $$, clamp, readPageData, toNumber } from '../core/dom.js';
import { money, num, pct } from '../core/format.js';

const data = readPageData();
const form = $('.desk__form');
const baseInput = $('[data-desk-base]', form ?? document);
const levelSelect = $('[data-desk-level]', form ?? document);

if (data && form && baseInput && levelSelect) init();

function init() {
  const slider = $('[data-desk-slider]', form);
  const reason = $('[data-desk-reason]', form);
  const submit = $('[data-desk-submit]', form);
  const violationsEl = $('#desk-violations');
  const out = {
    pct: $('[data-desk-out="pct"]', form),
    hit: $('[data-desk-out="hit"]', form),
    cr: $('[data-desk-out="cr"]', form),
    budget: $('[data-desk-out="budget"]', form),
  };
  const band = $('.band-bar');
  const track = band && $('.band-bar__track', band);
  const markerCurrent = band && $('.band-bar__marker--current', band);
  const markerNew = band && $('.band-bar__marker--new', band);
  const bandLabels = band ? $$('.band-bar__label', band) : [];
  const progress = $('.progress[data-total]');
  const usedBar = progress && $('.progress__bar:not(.progress__bar--pending)', progress);
  const pendingBar = progress && $('.progress__bar--pending', progress);

  const oldBase = Number(data.oldBase);
  const step = Number(data.step) || 100;
  const EPS = 0.005;

  // 建议区间：bucket 与（按旧月薪、当前职级算出的）crZone 在矩阵中对应的那一格
  const suggestion = data.bucket
    ? (data.matrix ?? []).find((c) => c.bucket === data.bucket && c.crZone === data.crZone) ?? null
    : null;

  // 数字框允许任意金额（后端不要求整百；原生 step=100 以旧月薪为基准，会把 38000 判成步长不匹配），
  // 滑块仍按整百移动，下限取旧月薪向下取整到百位，拖到旧月薪以下时回到旧月薪。
  baseInput.step = 'any';
  if (slider) {
    slider.step = String(step);
    slider.min = String(Math.floor(oldBase / step) * step);
  }

  // 服务端回填（POST 失败）时立即显示逐条原因；否则等用户动过再显示
  let touched = Boolean($('.alert--error', document)) || toNumber(baseInput.value) !== oldBase;

  const level = () => {
    const option = levelSelect.selectedOptions[0];
    return {
      code: option?.value ?? data.levelCode,
      min: Number(option?.dataset.min),
      mid: Number(option?.dataset.mid),
      max: Number(option?.dataset.max),
      rank: Number(option?.dataset.rank),
    };
  };

  const pctStyle = (ratio) => `${(clamp(ratio, 0, 1) * 100).toFixed(3)}%`;

  function syncSlider(newBase, lv) {
    if (!slider) return;
    const max = Math.ceil(Math.max(lv.max || oldBase, oldBase) / step) * step;
    slider.max = String(max);
    if (newBase !== null) slider.value = String(clamp(newBase, Number(slider.min), max));
    const span = max - Number(slider.min);
    const fill = span > 0 ? (Number(slider.value) - Number(slider.min)) / span : 0;
    slider.style.setProperty('--fill', pctStyle(fill));
  }

  function drawBand(newBase, lv, outOfBand) {
    if (!band || !track) return;
    const range = lv.max - lv.min;
    const pos = (v) => pctStyle(range > 0 ? (v - lv.min) / range : 0);
    track.style.setProperty('--mid', pos(lv.mid));
    track.style.setProperty('--z-lo', pos(lv.mid * 0.9));
    track.style.setProperty('--z-hi', pos(lv.mid * 1.1));
    band.dataset.min = String(lv.min);
    band.dataset.mid = String(lv.mid);
    band.dataset.max = String(lv.max);
    if (bandLabels[0]) bandLabels[0].textContent = num(lv.min);
    if (bandLabels[1]) bandLabels[1].textContent = num(lv.max);
    if (markerCurrent) {
      markerCurrent.style.setProperty('--pos', pos(oldBase));
      markerCurrent.dataset.value = num(Math.round(oldBase));
    }
    if (markerNew) {
      markerNew.style.setProperty('--pos', pos(newBase ?? oldBase));
      markerNew.dataset.value = newBase === null ? '' : num(Math.round(newBase));
      markerNew.classList.toggle('band-bar__marker--over', outOfBand);
    }
    band.classList.add('is-ready');
  }

  function drawBudget(newBase) {
    if (!progress || !data.budget) return false;
    const total = Number(data.budget.total);
    const used = Number(data.budget.used);
    const delta = newBase === null ? 0 : Math.max(0, newBase - oldBase);
    const usedRatio = total > 0 ? used / total : 1;
    if (usedBar) usedBar.style.inlineSize = pctStyle(usedRatio);
    if (pendingBar) pendingBar.style.inlineSize = pctStyle(Math.min(total > 0 ? delta / total : 0, 1 - clamp(usedRatio, 0, 1)));
    const over = used + delta > total + EPS;
    progress.classList.toggle('is-over', over);

    if (out.budget) {
      const usedPart = document.createElement('span');
      usedPart.textContent = `已用 ${pct(usedRatio)}`;
      if (delta > EPS && total > 0) usedPart.textContent += ` → ${pct((used + delta) / total)}`;
      const leftPart = document.createElement('span');
      leftPart.textContent = `剩余 ${money(total - used - delta)}`;
      out.budget.replaceChildren(usedPart, leftPart);
    }
    return over;
  }

  function recompute() {
    const lv = level();
    const newBase = toNumber(baseInput.value);
    const levelChanged = lv.code !== data.levelCode;
    const violations = [];

    // V1 不支持降薪
    if (newBase === null) violations.push('请输入新月薪');
    else if (newBase < oldBase - EPS) violations.push('不支持降薪');

    // V2 月薪或职级至少变化一项
    if (newBase !== null && Math.abs(newBase - oldBase) < EPS && !levelChanged) violations.push('没有任何变化');

    // V3 不支持降级
    if (Number.isFinite(lv.rank) && lv.rank < Number(data.levelRank)) violations.push('不支持降级');

    // V4 新月薪须在所选职级带宽内
    const outOfBand = newBase !== null && (newBase < lv.min - EPS || newBase > lv.max + EPS);
    if (outOfBand) violations.push('超出带宽');

    // 涨幅与建议命中
    const raise = newBase !== null && oldBase > 0 ? newBase / oldBase - 1 : null;
    if (out.pct) out.pct.textContent = raise === null ? '' : pct(raise);
    let hit = null;
    if (suggestion && raise !== null) {
      hit = raise >= Number(suggestion.minPct) - 1e-9 && raise <= Number(suggestion.maxPct) + 1e-9;
    }
    if (out.hit) {
      const show = hit !== null && touched;
      out.hit.textContent = show ? (hit ? '命中建议' : '偏离建议') : '';
      if (show) out.hit.dataset.state = hit ? 'hit' : 'miss';
      else delete out.hit.dataset.state;
    }

    // V5 偏离建议或职级变化时理由必填
    const needReason = hit === false || levelChanged;
    if (reason) {
      reason.required = needReason;
      if (needReason && !reason.value.trim()) violations.push('请填写调薪理由');
    }

    // 调整后 CR = 新月薪 ÷ 新职级中位
    if (out.cr) out.cr.textContent = newBase !== null && lv.mid > 0 ? (newBase / lv.mid).toFixed(2) : '';

    // V6 部门预算
    if (drawBudget(newBase)) violations.push('超出部门调薪预算');

    drawBand(newBase, lv, outOfBand);

    if (violationsEl) {
      const items = touched
        ? violations.map((text) => {
            const li = document.createElement('li');
            li.textContent = text;
            return li;
          })
        : [];
      violationsEl.replaceChildren(...items);
    }
    if (submit) submit.disabled = !data.canSubmit || violations.length > 0;
    return violations;
  }

  baseInput.addEventListener('input', () => {
    touched = true;
    syncSlider(toNumber(baseInput.value), level());
    recompute();
  });

  slider?.addEventListener('input', () => {
    touched = true;
    const value = Math.max(Number(slider.value), oldBase);
    baseInput.value = Number.isInteger(value) ? String(value) : value.toFixed(2);
    syncSlider(value, level());
    recompute();
  });

  levelSelect.addEventListener('change', () => {
    touched = true;
    syncSlider(toNumber(baseInput.value), level());
    recompute();
  });

  reason?.addEventListener('input', recompute);

  // 兜底：校验不通过时不提交（按钮本已禁用，这里防止回车提交）
  form.addEventListener('submit', (event) => {
    touched = true;
    if (recompute().length > 0 || !data.canSubmit) event.preventDefault();
  });

  syncSlider(toNumber(baseInput.value), level());
  recompute();
}
