/* Shared page motion system for Overtime BD's secondary pages.
   Progressive enhancement: content remains visible without JavaScript. */
(function () {
  'use strict';
  var reduce = window.matchMedia && window.matchMedia('(prefers-reduced-motion: reduce)').matches;
  var hover = window.matchMedia && window.matchMedia('(hover: hover) and (pointer: fine)').matches;
  var targets = document.querySelectorAll(
    'main > div > section, main > div > .summary, main > div > .toc, main > section, main > .summary, main > .toc'
  );
  if (!targets.length) return;

  if (!reduce && 'IntersectionObserver' in window) {
    var observer = new IntersectionObserver(function (entries) {
      entries.forEach(function (entry) {
        if (entry.isIntersecting) {
          entry.target.classList.add('is-page-visible');
          observer.unobserve(entry.target);
        }
      });
    }, { threshold: 0.08, rootMargin: '0px 0px -35px 0px' });
    targets.forEach(function (target) {
      target.classList.add('page-motion-item');
      observer.observe(target);
    });
    document.documentElement.classList.add('page-motion-ready');
  }

  if (hover && !reduce) {
    document.querySelectorAll('.contact-list a, .page-nav a, .toc a, .chips li')
      .forEach(function (item) { item.classList.add('page-hover-item'); });
  }
})();
