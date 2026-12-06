/* Interactive feature-card hover enhancement for Overtime BD.
   Adds a subtle lift/zoom on pointer hover and keyboard focus.
   Touch devices and reduced-motion preferences remain unaffected. */
(function () {
  'use strict';

  var featureGrid = document.querySelector('#features .grid.f3');
  if (!featureGrid) return;

  var cards = featureGrid.querySelectorAll('.feat');
  if (!cards.length) return;

  var reducedMotion = window.matchMedia &&
    window.matchMedia('(prefers-reduced-motion: reduce)').matches;
  var hoverPointer = window.matchMedia &&
    window.matchMedia('(hover: hover) and (pointer: fine)').matches;

  // Enable the CSS enhancement only after JavaScript initializes successfully.
  featureGrid.classList.add('feature-hover-ready');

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
})();
