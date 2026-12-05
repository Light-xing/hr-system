// 筛选自动提交：select[data-autosubmit] / input[data-autosubmit] 值变化后提交所在表单
export function initAutosubmit(root = document) {
  root.addEventListener('change', (event) => {
    const el = event.target;
    if (!(el instanceof Element) || !el.matches('[data-autosubmit]')) return;
    const form = el.form;
    if (!form) return;
    form.requestSubmit();
  });
}
