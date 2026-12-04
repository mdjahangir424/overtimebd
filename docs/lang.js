/* Progressive enhancement only: the pages work without JavaScript (the in-app WebView has it off).
   With JS available we remember the chosen language and add Esc / keyboard support. */
(function () {
  var KEY = 'otbd-lang';
  var bn = document.getElementById('lang-bn'), en = document.getElementById('lang-en');
  var menu = document.getElementById('menu-toggle'), btn = document.getElementById('menuBtn');
  function get() { try { return localStorage.getItem(KEY); } catch (e) { return null; } }
  function put(v) { try { localStorage.setItem(KEY, v); } catch (e) {} }
  if (bn && en) {
    var hash = location.hash.replace('#', '');
    var start = (hash === 'en' || hash === 'bn') ? hash : (hash.indexOf('s-en-') === 0 ? 'en' : get());
    if (start === 'en') en.checked = true;
    bn.addEventListener('change', function () { if (bn.checked) put('bn'); });
    en.addEventListener('change', function () { if (en.checked) put('en'); });
  }
  if (menu && btn) {
    btn.addEventListener('keydown', function (e) { if (e.key === 'Enter' || e.key === ' ') { e.preventDefault(); menu.checked = !menu.checked; } });
    document.addEventListener('keydown', function (e) { if (e.key === 'Escape' && menu.checked) { menu.checked = false; btn.focus(); } });
  }
})();
