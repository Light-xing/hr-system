// HR 新建用户：把所选职级的带宽同步为初始月薪输入框的 min / max 约束。
// 只改原生约束属性，不输出任何说明文字。
import { $, toNumber } from '../core/dom.js';

function init() {
  const levelSelect = $('select[name="levelCode"]');
  const salaryInput = $('input[name="baseMonthly"]');
  if (!levelSelect || !salaryInput) return;

  const syncBounds = () => {
    const option = levelSelect.selectedOptions[0];
    const min = toNumber(option?.dataset.min);
    const max = toNumber(option?.dataset.max);

    // 带宽缺失或不是数字时回到无上限的默认约束
    if (min === null || max === null) {
      salaryInput.min = '0';
      salaryInput.removeAttribute('max');
      return;
    }

    salaryInput.min = String(min);
    salaryInput.max = String(max);
  };

  syncBounds();
  levelSelect.addEventListener('change', syncBounds);
}

init();
