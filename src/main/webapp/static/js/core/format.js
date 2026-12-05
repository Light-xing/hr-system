// 金额、数字、百分比格式化，与服务端 EL 函数 f:money / f:num / f:pct 的输出保持一致

const moneyFormat = new Intl.NumberFormat('zh-CN', {
  minimumFractionDigits: 2,
  maximumFractionDigits: 2,
});

const numberFormat = new Intl.NumberFormat('zh-CN', {
  minimumFractionDigits: 0,
  maximumFractionDigits: 2,
});

const isNum = (v) => v !== null && v !== '' && Number.isFinite(Number(v));

/** 26000 → ¥26,000.00（与 f:money 一致）；非数字返回空串 */
export function money(value) {
  if (!isNum(value)) return '';
  const n = Number(value);
  return (n < 0 ? '-¥' : '¥') + moneyFormat.format(Math.abs(n));
}

/** 26000 → 26,000；3.5 → 3.5（与 f:num 一致） */
export function num(value) {
  return isNum(value) ? numberFormat.format(Number(value)) : '';
}

/** 0.1 → 10.0%（与 f:pct 一致，默认一位小数） */
export function pct(ratio, digits = 1) {
  return isNum(ratio) ? `${(Number(ratio) * 100).toFixed(digits)}%` : '';
}

/** 去掉无意义的尾零：3.50 → 3.5，4.0 → 4 */
export function trimZeros(value) {
  return isNum(value) ? String(Number(value)) : '';
}

/** 固定小数位：fixed(1.234, 2) → 1.23 */
export function fixed(value, digits = 2) {
  return isNum(value) ? Number(value).toFixed(digits) : '';
}

/** 图表坐标轴用的紧凑金额：26000 → 2.6万；1200000 → 120万 */
export function compactMoney(value) {
  if (!isNum(value)) return '';
  const n = Number(value);
  if (Math.abs(n) >= 10000) {
    const wan = n / 10000;
    return `${Number.isInteger(wan) ? wan : wan.toFixed(1)}万`;
  }
  return numberFormat.format(n);
}
