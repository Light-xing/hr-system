// 全选与批量按钮联动：data-check-all / data-check-item / data-check-count / data-needs-check，
// 属性值区分同页的多组。勾选变化时更新计数、全选框的半选状态、所在行的高亮，
// 没有任何勾选时禁用带 data-needs-check 的按钮。点击行内空白处也能切换该行的勾选。

const ATTRS = ['checkAll', 'checkItem', 'checkCount', 'needsCheck'];
const INTERACTIVE = 'a, button, input, select, textarea, label, summary, details, [contenteditable]';

function groupsIn(root) {
  const names = new Set();
  root
    .querySelectorAll('[data-check-all],[data-check-item],[data-check-count],[data-needs-check]')
    .forEach((el) => ATTRS.forEach((attr) => el.dataset[attr] && names.add(el.dataset[attr])));
  return names;
}

function setupGroup(group, root) {
  const sel = (attr) => `[data-${attr}="${CSS.escape(group)}"]`;
  const items = () => Array.from(root.querySelectorAll(sel('check-item'))).filter((i) => !i.disabled);
  const alls = Array.from(root.querySelectorAll(sel('check-all')));
  const counts = Array.from(root.querySelectorAll(sel('check-count')));
  const needs = Array.from(root.querySelectorAll(sel('needs-check')));

  const update = () => {
    const list = items();
    const checked = list.filter((i) => i.checked).length;
    counts.forEach((c) => {
      c.textContent = String(checked);
      c.dataset.count = String(checked);
    });
    needs.forEach((b) => {
      b.disabled = checked === 0;
    });
    alls.forEach((a) => {
      a.checked = list.length > 0 && checked === list.length;
      a.indeterminate = checked > 0 && checked < list.length;
    });
    list.forEach((i) => i.closest('tr')?.classList.toggle('is-selected', i.checked));
  };

  alls.forEach((all) =>
    all.addEventListener('change', () => {
      items().forEach((i) => {
        i.checked = all.checked;
      });
      update();
    }),
  );

  root.addEventListener('change', (event) => {
    if (event.target.matches?.(sel('check-item'))) update();
  });

  // 点击行内非交互区域切换勾选（选中文字时不切换）
  items().forEach((item) => {
    const row = item.closest('tr');
    if (!row || row.dataset.rowToggle) return;
    row.dataset.rowToggle = '1';
    row.addEventListener('click', (event) => {
      if (event.target.closest(INTERACTIVE)) return;
      if (!window.getSelection()?.isCollapsed) return;
      if (item.disabled) return;
      item.checked = !item.checked;
      item.dispatchEvent(new Event('change', { bubbles: true }));
    });
  });

  update();
  return update;
}

/** 初始化页面上所有勾选组；返回 {组名: 刷新函数}，供页面脚本在批量修改后调用 */
export function initCheckAll(root = document) {
  const refreshers = {};
  groupsIn(root).forEach((group) => {
    refreshers[group] = setupGroup(group, root);
  });
  return refreshers;
}
