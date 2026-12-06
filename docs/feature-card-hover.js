/* Interactive card hover enhancement for Overtime BD.
   Adds a subtle lift/zoom on pointer hover and keyboard focus.
   Supports feature, onboarding and privacy cards. */
(function () {
  'use strict';

  var reducedMotion = window.matchMedia &&
    window.matchMedia('(prefers-reduced-motion: reduce)').matches;
  var hoverPointer = window.matchMedia &&
    window.matchMedia('(hover: hover) and (pointer: fine)').matches;

  var groups = [
    { selector: '#features .grid.f3', cardSelector: '.feat', readyClass: 'feature-hover-ready' },
    { selector: '#how .steps3', cardSelector: 'li', readyClass: 'card-hover-ready' },
    { selector: '#privacy .trust', cardSelector: 'li', readyClass: 'card-hover-ready' }
  ];

  groups.forEach(function (group) {
    var container = document.querySelector(group.selector);
    if (!container) return;

    var cards = container.querySelectorAll(group.cardSelector);
    if (!cards.length) return;

    // Keep the original cards fully usable if JavaScript is unavailable.
    container.classList.add(group.readyClass);
    if (reducedMotion) return;

    cards.forEach(function (card) {
      if (hoverPointer) {
        card.addEventListener('pointerenter', function () {
          card.classList.add('is-feature-hovered');
        });
        card.addEventListener('pointerleave', function () {
          card.classList.remove('is-feature-hovered');
        });
      }

      card.addEventListener('focusin', function () {
        card.classList.add('is-feature-hovered');
      });
      card.addEventListener('focusout', function (event) {
        if (!card.contains(event.relatedTarget)) {
          card.classList.remove('is-feature-hovered');
        }
      });
    });
  });
})();
