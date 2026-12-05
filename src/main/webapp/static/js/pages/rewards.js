// 管理者特别奖励：股票授予价值实时计算、草稿金额修改标记。
// 标签页、确认弹窗与筛选自动提交由 app.js 处理；本页不使用 ECharts。
import { $, $$, toNumber } from '../core/dom.js';
import { money } from '../core/format.js';

// 股票价值 = 股数 × 授予价；任一输入无效时清空输出
function initStockValue() {
  const sharesInput = $('input[name="shares"]');
  const form = sharesInput?.closest('form');
  if (!form) return;

  const priceInput = form.querySelector('input[name="pricePerShare"]');
  const output = form.querySelector('[data-stock-value]');
  if (!priceInput || !output) return;

  const update = () => {
    const shares = toNumber(sharesInput.value);
    const price = toNumber(priceInput.value);

    if (shares === null || price === null || shares < 0 || price < 0) {
      output.textContent = '';
      return;
    }

    output.textContent = money(shares * price);
  };

  sharesInput.addEventListener('input', update);
  priceInput.addEventListener('input', update);
  update();
}

// 草稿金额与原始金额不一致时加 is-changed（仅样式表现，不输出文字）
function initDraftAmounts() {
  const table = $('table[data-table="reward-drafts"]');
  if (!table) return;

  const inputs = $$('input[name="amount"][data-suggested]', table);
  if (inputs.length === 0) return;

  const sync = (input) => {
    const current = toNumber(input.value);
    const original = toNumber(input.dataset.suggested);
    // 空值或无法解析的金额一律视为已修改；差值小于 0.005 视为相等
    const changed =
      current === null || original === null || Math.abs(current - original) >= 0.005;
    input.classList.toggle('is-changed', changed);
  };

  inputs.forEach((input) => {
    input.addEventListener('input', () => sync(input));
    sync(input);
  });
}

initStockValue();
initDraftAmounts();
