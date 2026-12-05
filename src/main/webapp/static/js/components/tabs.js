// 标签页：服务端输出全部面板，脚本隐藏非当前面板。
// 初始标签的优先级：URL #<键> → data-tab-default → 服务端标记的 .is-active → 第一个。
// 键盘：←/→ 切换，Home/End 到首尾（自动激活）。
// 面板里的表单提交时在 action 末尾补上 #<键>：POST 之后服务端 302 回来，仍停在同一个标签。

let seq = 0;

export function initTabs(root = document) {
  root.querySelectorAll('[data-tabs]').forEach((tabsEl) => {
    if (tabsEl.dataset.tabsReady) return;
    tabsEl.dataset.tabsReady = '1';
    const n = ++seq;

    const tabs = Array.from(tabsEl.querySelectorAll(':scope > .tabs__list > [data-tab]'));
    const panels = Array.from(tabsEl.querySelectorAll(':scope > [data-tab-panel]'));
    if (!tabs.length) return;
    const keys = tabs.map((t) => t.dataset.tab);

    tabs.forEach((tab) => {
      const panel = panels.find((p) => p.dataset.tabPanel === tab.dataset.tab);
      tab.id ||= `tab-${n}-${tab.dataset.tab}`;
      if (panel) {
        panel.id ||= `tabpanel-${n}-${tab.dataset.tab}`;
        tab.setAttribute('aria-controls', panel.id);
        panel.setAttribute('aria-labelledby', tab.id);
      }
    });

    const activate = (key, { focus = false, updateHash = false } = {}) => {
      tabs.forEach((tab) => {
        const active = tab.dataset.tab === key;
        tab.classList.toggle('is-active', active);
        tab.setAttribute('aria-selected', String(active));
        tab.tabIndex = active ? 0 : -1;
        if (active && focus) tab.focus();
      });
      panels.forEach((panel) => {
        panel.hidden = panel.dataset.tabPanel !== key;
      });
      if (updateHash) history.replaceState(history.state, '', `#${encodeURIComponent(key)}`);
      tabsEl.dispatchEvent(new CustomEvent('tabs:change', { bubbles: true, detail: { key } }));
    };

    const hashKey = () => decodeURIComponent(window.location.hash.slice(1));
    const initial = keys.includes(hashKey())
      ? hashKey()
      : keys.includes(tabsEl.dataset.tabDefault)
        ? tabsEl.dataset.tabDefault
        : (tabs.find((t) => t.classList.contains('is-active'))?.dataset.tab ?? keys[0]);
    activate(initial);

    tabs.forEach((tab, index) => {
      tab.addEventListener('click', () => activate(tab.dataset.tab, { updateHash: true }));
      tab.addEventListener('keydown', (event) => {
        let next = null;
        if (event.key === 'ArrowRight') next = (index + 1) % tabs.length;
        else if (event.key === 'ArrowLeft') next = (index - 1 + tabs.length) % tabs.length;
        else if (event.key === 'Home') next = 0;
        else if (event.key === 'End') next = tabs.length - 1;
        if (next === null) return;
        event.preventDefault();
        activate(tabs[next].dataset.tab, { focus: true, updateHash: true });
      });
    });

    window.addEventListener('hashchange', () => {
      if (keys.includes(hashKey())) activate(hashKey());
    });

    tabsEl.addEventListener('submit', (event) => {
      const form = event.target;
      const panel = form.closest?.('[data-tab-panel]');
      if (!panel || !tabsEl.contains(panel)) return;
      try {
        const url = new URL(form.getAttribute('action') || window.location.href, window.location.href);
        if (!url.hash && url.origin === window.location.origin) {
          url.hash = panel.dataset.tabPanel;
          form.setAttribute('action', url.pathname + url.search + url.hash);
        }
      } catch {
        // action 不是合法 URL 时保持原样
      }
    });
  });
}
