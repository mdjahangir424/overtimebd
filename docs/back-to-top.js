/* Overtime BD – shared Back to Top control for every page. */
(function () {
  'use strict';

  var reduceMotion = window.matchMedia &&
    window.matchMedia('(prefers-reduced-motion: reduce)').matches;

  var backToTop = document.createElement('button');
  backToTop.type = 'button';
  backToTop.className = 'back-to-top';
  backToTop.setAttribute('aria-label', 'Back to top / উপরে যান');
  backToTop.innerHTML = '<span aria-hidden="true">↑</span><span class="back-to-top-label"><span data-l="bn">উপরে</span><span data-l="en">Top</span></span>';
  document.body.appendChild(backToTop);

  function updateVisibility() {
    backToTop.classList.toggle('is-visible', window.scrollY > 480);
  }

  backToTop.addEventListener('click', function () {
    window.scrollTo({ top: 0, behavior: reduceMotion ? 'auto' : 'smooth' });
  });
  window.addEventListener('scroll', updateVisibility, { passive: true });
  window.addEventListener('resize', updateVisibility, { passive: true });
  updateVisibility();
})();
