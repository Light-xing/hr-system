// flash 提示：成功 / 提示类 3 秒后淡出并收起高度（指针悬停或键盘聚焦时暂停计时），
// 错误类一直保留；点击任意提示可立即关闭。也供页面脚本显示 fetch 的错误信息。
import { $, $$, prefersReducedMotion } from '../core/dom.js';

const AUTO_HIDE_MS = 3000;

/** 收起并移除一条提示 */
export function dismiss(el) {
  if (!el || el.classList.contains('is-leaving')) return;
  if (prefersReducedMotion()) {
    el.classList.add('is-leaving');
    setTimeout(() => el.remove(), 200);
    return;
  }
  // 先把高度固定成当前值，再过渡到 0，避免内容区跳动
  el.style.blockSize = `${el.offsetHeight}px`;
  void el.offsetHeight; // 强制回流，让下一帧的变化产生过渡
  el.classList.add('is-leaving');
  Object.assign(el.style, {
    blockSize: '0px',
    marginBlockStart: '0px',
    paddingBlock: '0px',
    borderWidth: '0px',
  });
  const done = () => el.remove();
  el.addEventListener('transitionend', (e) => e.target === el && e.propertyName === 'opacity' && done());
  setTimeout(done, 400); // 兜底
}

function arm(el) {
  if (el.dataset.flashArmed) return;
  el.dataset.flashArmed = '1';
  el.addEventListener('click', () => dismiss(el));

  const isError = el.classList.contains('flash--error');
  if (isError) return;

  let timer = 0;
  const start = () => {
    clearTimeout(timer);
    timer = setTimeout(() => dismiss(el), AUTO_HIDE_MS);
  };
  const pause = () => clearTimeout(timer);
  el.addEventListener('pointerenter', pause);
  el.addEventListener('pointerleave', start);
  el.addEventListener('focusin', pause);
  el.addEventListener('focusout', start);
  start();
}

/** 初始化服务端渲染的 flash */
export function initFlash(root = document) {
  $$('[data-flash]', root).forEach(arm);
}

/**
 * 在顶栏下方显示一条提示（页面脚本用于展示 fetch 的业务错误）。
 * @param {string} message 文本（以 textContent 写入）
 * @param {'error'|'success'|'info'} type
 */
export function showFlash(message, type = 'error') {
  const main = $('.shell__main');
  const content = $('#main');
  if (!main || !content) {
    console.warn(message);
    return null;
  }
  // 同一时间只保留一条脚本生成的提示
  $$('[data-flash][data-flash-dynamic]').forEach((el) => el.remove());

  const el = document.createElement('div');
  el.className = `flash flash--${type}`;
  el.setAttribute('role', type === 'error' ? 'alert' : 'status');
  el.dataset.flash = '';
  el.dataset.flashDynamic = '';
  el.textContent = message;
  main.insertBefore(el, content);
  arm(el);
  return el;
}
