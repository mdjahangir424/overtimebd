/* Overtime BD landing-page interactions.
   Progressive enhancement: this file only adds visual/navigation helpers.
   It does not modify language, release metadata, downloads, Firebase, or app data. */
(function () {
  'use strict';

  var reduceMotion = window.matchMedia &&
    window.matchMedia('(prefers-reduced-motion: reduce)').matches;

  // Reading progress indicator.
  var progress = document.createElement('div');
  progress.className = 'reading-progress';
  progress.setAttribute('aria-hidden', 'true');
  var progressBar = document.createElement('span');
  progress.appendChild(progressBar);
  document.body.insertBefore(progress, document.body.firstChild);

  var ticking = false;
  function updateScrollUI() {
    var doc = document.documentElement;
    var maxScroll = doc.scrollHeight - window.innerHeight;
    var percent = maxScroll > 0 ? (window.scrollY / maxScroll) * 100 : 0;
    progressBar.style.width = Math.min(100, Math.max(0, percent)) + '%';
    if (backToTop) {
      backToTop.classList.toggle('is-visible', window.scrollY > 480);
    }
    ticking = false;
  }
  window.addEventListener('scroll', function () {
    if (!ticking) {
      ticking = true;
      window.requestAnimationFrame(updateScrollUI);
    }
  }, { passive: true });
  window.addEventListener('resize', updateScrollUI, { passive: true });

  // Back-to-top control.
  var backToTop = document.createElement('button');
  backToTop.type = 'button';
  backToTop.className = 'back-to-top';
  backToTop.setAttribute('aria-label', 'Back to top / উপরে যান');
  backToTop.innerHTML = '<span aria-hidden="true">↑</span><span class="back-to-top-label"><span data-l="bn">উপরে</span><span data-l="en">Top</span></span>';
  document.body.appendChild(backToTop);
  backToTop.addEventListener('click', function () {
    window.scrollTo({ top: 0, behavior: reduceMotion ? 'auto' : 'smooth' });
  });
  updateScrollUI();

  // Reveal content as it enters the viewport. Without IntersectionObserver,
  // content remains visible rather than being hidden.
  var revealTargets = document.querySelectorAll(
    '.hero2 .wrap > div, .sec h2, .sec .sub, .feat, .shot, .steps3 li, .formula, .trust li, .faq details, .cta-band .wrap'
  );
  if ('IntersectionObserver' in window && !reduceMotion) {
    var revealObserver = new IntersectionObserver(function (entries, observer) {
      entries.forEach(function (entry) {
        if (entry.isIntersecting) {
          entry.target.classList.add('is-visible');
          observer.unobserve(entry.target);
        }
      });
    }, { threshold: 0.12, rootMargin: '0px 0px -35px 0px' });

    revealTargets.forEach(function (element) {
      element.classList.add('js-reveal');
      revealObserver.observe(element);
    });
  }

  // Highlight the current section in the desktop navigation.
  var navLinks = Array.prototype.slice.call(
    document.querySelectorAll('.appbar-links a[href^="#"]')
  );
  var sections = navLinks.map(function (link) {
    return document.querySelector(link.getAttribute('href'));
  }).filter(Boolean);

  function setActiveSection(id) {
    navLinks.forEach(function (link) {
      if (link.getAttribute('href') === '#' + id) {
        link.setAttribute('aria-current', 'location');
      } else {
        link.removeAttribute('aria-current');
      }
    });
  }

  if ('IntersectionObserver' in window && sections.length) {
    var sectionObserver = new IntersectionObserver(function (entries) {
      var visible = entries.filter(function (entry) {
        return entry.isIntersecting;
      }).sort(function (a, b) {
        return b.intersectionRatio - a.intersectionRatio;
      });
      if (visible.length) setActiveSection(visible[0].target.id);
    }, { rootMargin: '-18% 0px -65% 0px', threshold: [0, 0.15, 0.4] });
    sections.forEach(function (section) {
      sectionObserver.observe(section);
    });
  }

  // Close the mobile drawer after choosing a destination.
  var menuToggle = document.getElementById('menu-toggle');
  var drawer = document.getElementById('drawer');
  if (menuToggle && drawer) {
    drawer.querySelectorAll('a').forEach(function (link) {
      link.addEventListener('click', function () {
        menuToggle.checked = false;
      });
    });
  }
})();
