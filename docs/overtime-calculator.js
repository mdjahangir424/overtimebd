(function () {
  'use strict';
  var ids = ['basic', 'extra', 'hours'].map(function (id) { return document.getElementById(id); });
  function num(el) {
    var s = el.value.replace(/[০-৯]/g, function (d) { return '০১২৩৪৫৬৭৮৯'.indexOf(d); }).replace(/,/g, '').trim();
    var n = Number(s);
    return isFinite(n) && n > 0 ? n : 0;
  }
  function money(n) { return '৳ ' + n.toLocaleString('en-IN', { minimumFractionDigits: 2, maximumFractionDigits: 2 }); }
  function update() {
    var rate = (num(ids[0]) + num(ids[1])) / 208 * 2;
    document.getElementById('rate').textContent = money(rate);
    document.getElementById('total').textContent = money(rate * num(ids[2]));
  }
  ids.forEach(function (el) { el.addEventListener('input', update); });
  var grade = document.getElementById('grade');
  grade.addEventListener('change', function () { if (grade.value) { ids[0].value = grade.value; update(); } });
  ids[0].addEventListener('input', function () { grade.value = ''; });
  update();
})();
