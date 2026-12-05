// 提交前确认：form[data-confirm] 拦截整个表单，button[data-confirm] 只拦截该按钮。
// 用原生 <dialog> 代替 window.confirm，确认后用 requestSubmit 重新提交（保留按钮的 name/value）。
// 没有脚本时表单直接提交，服务端照常校验。

let dialog = null;

function ensureDialog() {
  if (dialog) return dialog;
  dialog = document.createElement('dialog');
  dialog.className = 'dialog';
  dialog.setAttribute('aria-labelledby', 'confirm-dialog-msg');

  const form = document.createElement('form');
  form.method = 'dialog';

  const body = document.createElement('div');
  body.className = 'dialog__body';
  const msg = document.createElement('p');
  msg.className = 'dialog__msg';
  msg.id = 'confirm-dialog-msg';
  body.append(msg);

  const actions = document.createElement('div');
  actions.className = 'dialog__actions';
  const cancel = document.createElement('button');
  cancel.type = 'submit';
  cancel.value = 'cancel';
  cancel.className = 'btn btn--ghost';
  cancel.textContent = '取消';
  const ok = document.createElement('button');
  ok.type = 'submit';
  ok.value = 'confirm';
  ok.className = 'btn btn--primary';
  ok.textContent = '确认';
  ok.dataset.role = 'confirm';
  actions.append(cancel, ok);

  form.append(body, actions);
  dialog.append(form);
  document.body.append(dialog);
  return dialog;
}

/**
 * 显示确认对话框。
 * @returns {Promise<boolean>} 用户点“确认”时为 true；取消、Esc 为 false
 */
export function confirmDialog(message, { danger = false } = {}) {
  const dlg = ensureDialog();
  dlg.querySelector('.dialog__msg').textContent = message;
  dlg.classList.toggle('dialog--danger', danger);
  const ok = dlg.querySelector('[data-role="confirm"]');
  ok.classList.toggle('btn--danger', danger);
  ok.classList.toggle('btn--primary', !danger);
  dlg.returnValue = '';

  return new Promise((resolve) => {
    dlg.addEventListener('close', () => resolve(dlg.returnValue === 'confirm'), { once: true });
    dlg.showModal();
    // 不可逆操作默认聚焦“取消”，避免误按回车
    dlg.querySelector('button[value="cancel"]').focus();
  });
}

export function initConfirm() {
  document.addEventListener('submit', async (event) => {
    if (event.defaultPrevented) return;
    const form = event.target;
    if (!(form instanceof HTMLFormElement)) return;

    const submitter = event.submitter;
    const message = submitter?.dataset.confirm ?? form.dataset.confirm;
    if (!message) return;

    // 第二次（确认后由 requestSubmit 触发）直接放行
    if (form.dataset.confirmed === '1') {
      delete form.dataset.confirmed;
      return;
    }

    event.preventDefault();
    const trigger = submitter ?? form.querySelector('[type="submit"]');
    const danger = Boolean(trigger?.classList.contains('btn--danger'));
    const confirmed = await confirmDialog(message, { danger });
    if (!confirmed) {
      trigger?.focus();
      return;
    }

    form.dataset.confirmed = '1';
    if (submitter && submitter.form === form) form.requestSubmit(submitter);
    else form.requestSubmit();
  });
}
