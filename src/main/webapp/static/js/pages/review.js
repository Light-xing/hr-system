// HR 业绩确认：驳回时必须填写审核意见。
// 监听器挂在审核表单本身，先于 document 上的通用确认逻辑执行。
import { $ } from '../core/dom.js';

function init() {
  const form = $('form.review__form');
  if (!form) return;

  const comment = form.querySelector('textarea[name="comment"]');
  if (!comment) return;

  form.addEventListener('submit', (event) => {
    // 只有带 data-require-comment 的提交按钮（驳回）才要求理由
    const submitter = event.submitter;
    if (!submitter || !submitter.hasAttribute('data-require-comment')) return;
    if (comment.value.trim() !== '') return;

    event.preventDefault();
    comment.classList.add('is-invalid');
    comment.setAttribute('aria-invalid', 'true');
    comment.focus();
  });

  // 填入非空内容后立即撤销校验态
  comment.addEventListener('input', () => {
    if (comment.value.trim() !== '') {
      comment.classList.remove('is-invalid');
      comment.removeAttribute('aria-invalid');
    }
  });
}

init();
