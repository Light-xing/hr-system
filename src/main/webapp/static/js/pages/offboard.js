// 离职办理（/hr/offboard）：补偿预览、预览失效、步骤条与提交按钮联动。
// 没有脚本时表单仍可直接提交，服务端会重新计算补偿。
import { postForm, RequestError } from '../core/http.js';
import { money, trimZeros } from '../core/format.js';
import { $, $$ } from '../core/dom.js';

function init() {
  // 办理表单：action 以 /hr/offboard 结尾，并且含预览按钮（顶栏退出表单不含该按钮）
  const form = $('form[action$="/hr/offboard"]');
  if (!form) return;
  const previewBtn = $('button[data-preview]', form);
  if (!previewBtn) return;

  const previewEl = document.getElementById('severance-preview');
  const submitBtn = $('button[data-requires-preview]', form);
  if (!previewEl || !submitBtn) return;

  const empNo = $('select[name="empNo"]', form);
  const type = $('select[name="type"]', form);
  const lastDay = $('input[name="lastDay"]', form);
  const confirmed = $('input[name="confirmed"]', form);

  const stepsList = document.querySelector('ol.steps');
  const stepItems = stepsList ? $$('.steps__item', stepsList) : [];

  // 预览字段挂载点：dd 与计算过程 ol 共用 data-field
  const fields = new Map($$('[data-field]', previewEl).map((el) => [el.dataset.field, el]));

  let previewValid = false; // 当前预览是否与表单内容一致
  let previewing = false; // 预览请求是否在途
  let previewSeq = 0; // 请求序号：表单被修改后丢弃过期响应
  let errorEl = null; // 复用同一条错误提示

  /** 写入单个预览字段（一律 textContent） */
  function setField(name, text) {
    const el = fields.get(name);
    if (el) el.textContent = text;
  }

  /** 清空预览字段，含计算过程列表 */
  function clearPreviewFields() {
    for (const el of fields.values()) el.replaceChildren();
  }

  function clearError() {
    if (errorEl) errorEl.remove();
  }

  /** 在预览区之前显示服务端（或网络）错误 */
  function showError(message) {
    if (!errorEl) {
      errorEl = document.createElement('div');
      errorEl.className = 'alert alert--error';
      errorEl.setAttribute('role', 'alert');
    }
    errorEl.textContent = message;
    previewEl.before(errorEl);
  }

  function fillPreview(data) {
    setField('serviceN', trimZeros(data.serviceN));
    setField('avgMonthly', money(data.avgMonthly));
    setField('capped', data.capped ? '已封顶' : '未封顶');
    setField('multiplier', String(Number(data.multiplier)));
    setField('noticePay', money(data.noticePay));
    setField('compensation', money(data.compensation));

    const stepsField = fields.get('steps');
    if (stepsField) {
      stepsField.replaceChildren();
      const steps = Array.isArray(data.steps) ? data.steps : [];
      for (const step of steps) {
        const li = document.createElement('li');
        li.textContent = String(step);
        stepsField.append(li);
      }
    }
  }

  /** 提交按钮：预览有效才可用（契约要求）。“已核对”是原生必填项，提交时由浏览器提示，不靠禁用按钮 */
  function refreshSubmit() {
    submitBtn.disabled = !previewValid;
  }
  if (confirmed) confirmed.required = true;

  /** 步骤条：已完成项加 is-done，第一个未完成项加 is-current */
  function refreshSteps() {
    if (!stepItems.length) return;

    const hasEmp = Boolean(empNo?.value);
    const hasInfo = hasEmp && Boolean(type?.value) && Boolean(lastDay?.value);
    const hasPreview = hasInfo && previewValid;
    const hasConfirmed = hasPreview && Boolean(confirmed?.checked);
    const done = [hasEmp, hasInfo, hasPreview, hasConfirmed];

    let currentMarked = false;
    stepItems.forEach((item, index) => {
      const isDone = Boolean(done[index]);
      item.classList.toggle('is-done', isDone);
      const isCurrent = !isDone && !currentMarked;
      if (isCurrent) currentMarked = true;
      item.classList.toggle('is-current', isCurrent);
    });
  }

  function refresh() {
    refreshSubmit();
    refreshSteps();
  }

  /** 表单内容变化：预览立即失效，要求重新预览 */
  function invalidatePreview() {
    previewSeq += 1; // 在途的预览响应随即作废
    previewValid = false;
    previewEl.hidden = true;
    clearPreviewFields();
    clearError();
    refresh();
  }

  previewBtn.addEventListener('click', async () => {
    if (previewing) return;

    // 依次检查三个必填控件，只提示第一个不合法的
    const invalid = [empNo, type, lastDay].find((el) => el && !el.checkValidity());
    if (invalid) {
      invalid.reportValidity();
      return;
    }

    const url = previewBtn.dataset.previewUrl;
    if (!url) return;

    clearError(); // 每次重新预览前移除上一条错误
    const seq = ++previewSeq;
    previewing = true;
    previewBtn.disabled = true;
    previewBtn.setAttribute('aria-busy', 'true');

    try {
      const data = await postForm(url, form);
      if (seq !== previewSeq) return; // 请求期间表单被修改，响应已过期
      if (!data || typeof data !== 'object') throw new RequestError('预览失败');

      fillPreview(data);
      previewEl.hidden = false;
      previewValid = true;
      refresh();
    } catch (err) {
      if (seq !== previewSeq) return;
      previewValid = false;
      previewEl.hidden = true;
      clearPreviewFields();
      showError(err instanceof Error ? err.message : String(err));
      refresh();
    } finally {
      previewing = false;
      previewBtn.disabled = false;
      previewBtn.removeAttribute('aria-busy');
    }
  });

  // 除“已核对”外的任何改动都会让预览失效；已核对只影响按钮与步骤条
  function onFormEdit(event) {
    const target = event.target;
    if (target instanceof Element && target.matches('input[name="confirmed"]')) {
      refresh();
      return;
    }
    invalidatePreview();
  }

  form.addEventListener('input', onFormEdit);
  form.addEventListener('change', onFormEdit);

  // 真正提交后禁用按钮，避免重复提交；延后到本次提交开始后再改
  form.addEventListener('submit', (event) => {
    if (event.defaultPrevented) return;
    setTimeout(() => {
      submitBtn.disabled = true;
    }, 0);
  });

  // 表单可能是服务端回填的，首次也刷新一次
  refresh();
}

init();
