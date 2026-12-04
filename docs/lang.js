(function () {
  var root = document.documentElement, body = document.body, KEY = 'otbd-lang';
  function get() { try { return localStorage.getItem(KEY); } catch (e) { return null; } }
  function put(v) { try { localStorage.setItem(KEY, v); } catch (e) {} }
  function setLang(l, save) {
    root.setAttribute('data-lang', l);
    document.querySelectorAll('[data-set]').forEach(function (b) {
      b.setAttribute('aria-pressed', String(b.getAttribute('data-set') === l));
    });
    if (save) put(l);
  }
  var hash = location.hash.replace('#', '');
  var start = (hash === 'en' || hash === 'bn') ? hash : (hash.indexOf('s-en-') === 0 ? 'en' : (get() || 'bn'));
  setLang(start === 'en' ? 'en' : 'bn', false);
  document.querySelectorAll('[data-set]').forEach(function (b) {
    b.addEventListener('click', function () { setLang(b.getAttribute('data-set'), true); });
  });

  /* Left drawer */
  var btn = document.getElementById('menuBtn'), drawer = document.getElementById('drawer'), scrim = document.getElementById('scrim');
  if (!btn || !drawer || !scrim) return;
  function setOpen(open) {
    body.classList.toggle('menu-open', open);
    btn.setAttribute('aria-expanded', String(open));
    drawer.setAttribute('aria-hidden', String(!open));
    if (open) { setTimeout(function () { var first = drawer.querySelector('a'); if (first) first.focus(); }, 60); } else { btn.focus(); }
  }
  btn.addEventListener('click', function () { setOpen(!body.classList.contains('menu-open')); });
  scrim.addEventListener('click', function () { setOpen(false); });
  drawer.addEventListener('click', function (e) { if (e.target.closest('a')) body.classList.remove('menu-open'); });
  document.addEventListener('keydown', function (e) { if (e.key === 'Escape' && body.classList.contains('menu-open')) setOpen(false); });
})();
