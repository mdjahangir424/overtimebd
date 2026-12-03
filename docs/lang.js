(function () {
  var root = document.documentElement, KEY = 'otbd-lang';
  function get() { try { return localStorage.getItem(KEY); } catch (e) { return null; } }
  function put(v) { try { localStorage.setItem(KEY, v); } catch (e) {} }
  function set(l, save) {
    root.setAttribute('data-lang', l);
    document.querySelectorAll('[data-set]').forEach(function (b) {
      b.setAttribute('aria-pressed', String(b.getAttribute('data-set') === l));
    });
    if (save) put(l);
  }
  var hash = location.hash.replace('#', '');
  var start = (hash === 'en' || hash === 'bn') ? hash : (get() || 'bn');
  set(start === 'en' ? 'en' : 'bn', false);
  document.querySelectorAll('[data-set]').forEach(function (b) {
    b.addEventListener('click', function () { set(b.getAttribute('data-set'), true); });
  });
})();
