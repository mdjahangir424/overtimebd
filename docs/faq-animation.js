/* Smooth, accessible FAQ accordion for Overtime BD.
   Native <details> remains functional when JavaScript is unavailable. */
(function () {
  'use strict';

  var faq = document.querySelector('.faq');
  if (!faq) return;

  var reducedMotion = window.matchMedia &&
    window.matchMedia('(prefers-reduced-motion: reduce)').matches;
  var items = faq.querySelectorAll('details');

  document.documentElement.classList.add('js-faq');

  function setExpanded(details, expanded) {
    var summary = details.querySelector('summary');
    var panel = details.querySelector('.faq-answer');
    if (!summary || !panel) return;

    details._faqToken = (details._faqToken || 0) + 1;
    var token = details._faqToken;
    details.dataset.faqExpanded = expanded ? 'true' : 'false';
    summary.setAttribute('aria-expanded', expanded ? 'true' : 'false');

    if (reducedMotion) {
      details.open = expanded;
      panel.style.height = expanded ? 'auto' : '0px';
      return;
    }

    if (expanded) {
      details.open = true;
      panel.style.height = getComputedStyle(panel).height;
      panel.getBoundingClientRect();
      requestAnimationFrame(function () {
        if (details._faqToken !== token) return;
        panel.style.height = panel.scrollHeight + 'px';
      });
    } else {
      if (!details.open) return;
      panel.style.height = getComputedStyle(panel).height;
      panel.getBoundingClientRect();
      requestAnimationFrame(function () {
        if (details._faqToken !== token) return;
        panel.style.height = '0px';
      });
    }
  }

  items.forEach(function (details) {
    var summary = details.querySelector('summary');
    var panel = details.querySelector('.faq-answer');
    if (!summary || !panel) return;

    details.dataset.faqExpanded = details.open ? 'true' : 'false';
    summary.setAttribute('aria-expanded', details.open ? 'true' : 'false');
    if (details.open) panel.style.height = 'auto';

    summary.addEventListener('click', function (event) {
      event.preventDefault();
      var expanded = details.dataset.faqExpanded === 'true';
      setExpanded(details, !expanded);
    });

    panel.addEventListener('transitionend', function (event) {
      if (event.propertyName !== 'height') return;
      if (details.dataset.faqExpanded === 'true') {
        panel.style.height = 'auto';
      } else {
        details.open = false;
        panel.style.height = '0px';
      }
    });
  });
})();
