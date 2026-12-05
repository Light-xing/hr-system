// 成长时间轴：节点进入视口时渐显；同一次回调里进入的节点依次错开出现。
import { $, $$, prefersReducedMotion } from '../core/dom.js';

function init() {
  const list = $('ol.timeline');
  if (!list) return;

  const items = $$('.timeline__item', list);
  if (items.length === 0) return;

  // 减少动态效果或浏览器不支持观察器时，直接显示全部节点
  if (prefersReducedMotion() || !('IntersectionObserver' in window)) {
    items.forEach((item) => item.classList.add('is-visible'));
    return;
  }

  // 先让样式隐藏节点，再由观察器逐个点亮
  list.classList.add('is-enhanced');

  const observer = new IntersectionObserver(
    (entries) => {
      const entering = entries.filter((entry) => entry.isIntersecting);
      entering.forEach((entry, index) => {
        const item = entry.target;
        // 同批节点按顺序错开，最多错开 4 档
        item.style.transitionDelay = `${Math.min(index, 4) * 100}ms`;
        item.classList.add('is-visible');

        // 动画结束后清除延迟，避免影响后续过渡
        const clearDelay = (event) => {
          if (event.target !== item) return;
          item.style.transitionDelay = '';
          item.removeEventListener('transitionend', clearDelay);
        };
        item.addEventListener('transitionend', clearDelay);

        observer.unobserve(item);
      });
    },
    { threshold: 0.15, rootMargin: '0px 0px -8% 0px' },
  );

  items.forEach((item) => observer.observe(item));
}

init();
