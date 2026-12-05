// [data-copy="文本"]：点击后复制到剪贴板（临时口令）。成功时按钮短暂显示对勾，
// 并通过读屏专用的状态区播报“已复制”。非安全上下文（用 IP 访问）时退回 execCommand。

let live = null;

function ensureLiveRegion() {
  if (live) return live;
  live = document.createElement('div');
  live.setAttribute('role', 'status');
  live.className = 'visually-hidden';
  document.body.append(live);
  return live;
}

function announce(message) {
  ensureLiveRegion();
  live.textContent = '';
  requestAnimationFrame(() => {
    live.textContent = message;
  });
}

async function copyText(text) {
  try {
    if (navigator.clipboard && window.isSecureContext) {
      await navigator.clipboard.writeText(text);
      return true;
    }
  } catch {
    // 继续尝试旧方法
  }
  const area = document.createElement('textarea');
  area.value = text;
  area.setAttribute('readonly', '');
  area.style.position = 'fixed';
  area.style.opacity = '0';
  document.body.append(area);
  area.select();
  let ok = false;
  try {
    ok = document.execCommand('copy');
  } catch {
    ok = false;
  }
  area.remove();
  return ok;
}

export function initCopy(root = document) {
  if (root.querySelector('[data-copy]')) ensureLiveRegion();
  root.addEventListener('click', async (event) => {
    const button = event.target.closest?.('[data-copy]');
    if (!button) return;
    event.preventDefault();
    const ok = await copyText(button.dataset.copy ?? '');
    if (!ok) return;
    button.classList.add('is-copied');
    announce('已复制');
    clearTimeout(Number(button.dataset.copyTimer));
    button.dataset.copyTimer = String(setTimeout(() => button.classList.remove('is-copied'), 2000));
  });
}
