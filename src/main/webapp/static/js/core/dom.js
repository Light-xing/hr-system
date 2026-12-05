// 选择器、事件与页面上下文的小工具（原生 ES Module，无依赖）

/** 单个元素 */
export const $ = (selector, root = document) => root.querySelector(selector);

/** 元素数组 */
export const $$ = (selector, root = document) => Array.from(root.querySelectorAll(selector));

/** 读取 <meta name="…"> 的内容 */
export const meta = (name) => document.querySelector(`meta[name="${name}"]`)?.content ?? '';

/** 应用上下文路径，如 /hr */
export const contextPath = () => meta('context-path');

/** CSRF 令牌（fetch 写请求放在 X-CSRF-Token 头里） */
export const csrfToken = () => meta('csrf-token');

/**
 * 读取内嵌的只读页面数据 <script type="application/json" id="page-data">。
 * 解析失败时返回 null，调用方自行降级（页面结构与表单提交不依赖脚本）。
 */
export function readPageData(id = 'page-data') {
  const el = document.getElementById(id);
  if (!el) return null;
  try {
    return JSON.parse(el.textContent);
  } catch (err) {
    console.error(`[page-data] #${id} 不是合法 JSON`, err);
    return null;
  }
}

/** 用户是否要求减少动态效果（实时查询，系统设置可能在页面打开期间变化） */
export const prefersReducedMotion = () =>
  window.matchMedia('(prefers-reduced-motion: reduce)').matches;

/** 防抖 */
export function debounce(fn, wait = 150) {
  let timer = 0;
  return (...args) => {
    clearTimeout(timer);
    timer = setTimeout(() => fn(...args), wait);
  };
}

/** 窗口尺寸变化（防抖后）时回调；返回取消函数 */
export function onResize(callback, wait = 150) {
  const handler = debounce(callback, wait);
  window.addEventListener('resize', handler);
  return () => window.removeEventListener('resize', handler);
}

/** 把数字限制在 [min, max] */
export const clamp = (value, min, max) => Math.min(max, Math.max(min, value));

/** 把字符串转成有限数字；空串、非数字返回 null */
export function toNumber(value) {
  if (value === null || value === undefined) return null;
  const text = String(value).trim();
  if (text === '') return null;
  const n = Number(text);
  return Number.isFinite(n) ? n : null;
}
