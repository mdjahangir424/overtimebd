/* Live date and time for Overtime BD — always uses Bangladesh Standard Time. */
(function () {
  'use strict';

  var dateNode = document.getElementById('live-date');
  var timeNode = document.getElementById('live-time');
  var bnToggle = document.getElementById('lang-bn');
  var enToggle = document.getElementById('lang-en');
  if (!dateNode || !timeNode) return;

  var timeZone = 'Asia/Dhaka';

  function updateDateTime() {
    var now = new Date();
    var isEnglish = !!(enToggle && enToggle.checked);
    var locale = isEnglish ? 'en-GB' : 'bn-BD';

    try {
      dateNode.textContent = new Intl.DateTimeFormat(locale, {
        timeZone: timeZone,
        weekday: 'long',
        day: 'numeric',
        month: 'long',
        year: 'numeric'
      }).format(now);

      timeNode.textContent = new Intl.DateTimeFormat(locale, {
        timeZone: timeZone,
        hour: 'numeric',
        minute: '2-digit',
        second: '2-digit',
        hour12: true
      }).format(now);
    } catch (error) {
      // Keep the clock usable on older browsers without timezone-aware Intl.
      dateNode.textContent = now.toLocaleDateString(locale);
      timeNode.textContent = now.toLocaleTimeString(locale);
    }
  }

  updateDateTime();
  window.setInterval(updateDateTime, 1000);

  if (bnToggle) bnToggle.addEventListener('change', updateDateTime);
  if (enToggle) enToggle.addEventListener('change', updateDateTime);
  document.addEventListener('visibilitychange', function () {
    if (!document.hidden) updateDateTime();
  });
})();
