// 全局脚本入口（所有使用 layout 的页面都加载，type="module"）。
// 只做通用组件的初始化；页面专属逻辑在 static/js/pages/*.js。
// 每个初始化步骤独立 try/catch：一处失败不影响其他交互，页面结构与表单提交也不依赖脚本。
import { initFlash } from '../components/toast.js';
import { initConfirm } from '../components/confirm.js';
import { initCollapse } from '../components/collapse.js';
import { initCheckAll } from '../components/check-all.js';
import { initTabs } from '../components/tabs.js';
import { initAutosubmit } from '../components/autosubmit.js';
import { initCopy } from '../components/copy.js';

// 只有 aria-label 的装饰性图标需要 role="img" 才会被读屏读出（锁定标记）
function labelIcons() {
  document.querySelectorAll('.lock-mark[aria-label]:not([role])').forEach((el) => el.setAttribute('role', 'img'));
}

// 窄屏下导航条横向滚动：把当前项滚到可见位置（只滚导航条，不滚页面）
function revealActiveNav() {
  const nav = document.querySelector('.nav');
  const active = nav?.querySelector('.nav__link.is-active');
  if (!nav || !active || nav.scrollWidth <= nav.clientWidth) return;
  nav.scrollLeft = active.offsetLeft - nav.clientWidth / 2 + active.offsetWidth / 2;
}

const steps = {
  flash: initFlash,
  confirm: initConfirm,
  collapse: initCollapse,
  checkAll: initCheckAll,
  tabs: initTabs,
  autosubmit: () => initAutosubmit(document),
  copy: () => initCopy(document),
  labelIcons,
  revealActiveNav,
};

for (const [name, init] of Object.entries(steps)) {
  try {
    init();
  } catch (err) {
    console.error(`[app] ${name} 初始化失败`, err);
  }
}

document.documentElement.classList.add('js');
