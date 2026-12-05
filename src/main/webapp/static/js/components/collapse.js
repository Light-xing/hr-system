// 折叠区（设计点 D）
// 点击开关同时切换三处：区块的 is-open、按钮的 aria-expanded、区块的 inert；
// 按钮文字在 data-label-closed / data-label-open 间切换；展开状态存 sessionStorage（collapse:<区块 id>）。

const storageKey = (id) => `collapse:${id}`;

function readState(id) {
  try {
    return sessionStorage.getItem(storageKey(id)) === '1';
  } catch {
    return false;
  }
}

function writeState(id, open) {
  try {
    sessionStorage.setItem(storageKey(id), open ? '1' : '0');
  } catch {
    // 隐私模式等禁止存储时忽略
  }
}

export function initCollapse(root = document) {
  root.querySelectorAll('[data-collapse-toggle]').forEach((button) => {
    const id = button.getAttribute('aria-controls');
    const region = id ? document.getElementById(id) : null;
    if (!region || button.dataset.collapseReady) return;
    button.dataset.collapseReady = '1';

    // 把按钮文字包进胶囊，并加一个箭头（不新增文字）
    const closedLabel = button.dataset.labelClosed || button.textContent.trim();
    const openLabel = button.dataset.labelOpen || closedLabel;
    const pill = document.createElement('span');
    pill.className = 'collapse__label';
    const text = document.createElement('span');
    text.className = 'collapse__text';
    const chevron = document.createElement('span');
    chevron.className = 'collapse__chevron';
    chevron.setAttribute('aria-hidden', 'true');
    pill.append(text, chevron);
    button.replaceChildren(pill);

    const apply = (open, instant = false) => {
      if (instant) region.classList.add('is-instant');
      region.classList.toggle('is-open', open);
      region.inert = !open;
      button.setAttribute('aria-expanded', String(open));
      text.textContent = open ? openLabel : closedLabel;
      if (instant) {
        requestAnimationFrame(() => requestAnimationFrame(() => region.classList.remove('is-instant')));
      }
    };

    apply(readState(id), true);

    button.addEventListener('click', () => {
      const open = button.getAttribute('aria-expanded') !== 'true';
      apply(open);
      writeState(id, open);
    });
  });
}
