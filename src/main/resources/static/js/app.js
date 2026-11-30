(function () {
  var ctx = window.PDFSEAL_CTX || '/';
  if (ctx.charAt(ctx.length - 1) !== '/') { ctx += '/'; }

  var frame = document.getElementById('contentFrame');
  var loading = document.getElementById('frameLoading');
  var breadcrumbCurrent = document.getElementById('breadcrumbCurrent');
  var pageTitle = document.getElementById('pageTitle');
  var clock = document.getElementById('clock');
  var items = document.querySelectorAll('.menu-item:not(.disabled)');

  function setLoading(visible) {
    if (loading) {
      loading.classList.toggle('hidden', !visible);
    }
  }

  Array.prototype.forEach.call(items, function (item) {
    item.addEventListener('click', function () {
      Array.prototype.forEach.call(items, function (other) {
        other.classList.remove('active');
      });
      item.classList.add('active');
      var title = item.getAttribute('data-title') || '工具';
      if (pageTitle) { pageTitle.textContent = title; }
      if (breadcrumbCurrent) { breadcrumbCurrent.textContent = title; }
      setLoading(true);
      frame.src = ctx + item.getAttribute('data-frame').replace(/^\//, '');
    });
  });

  if (frame) {
    frame.addEventListener('load', function () { setLoading(false); });
  }

  function tick() {
    var now = new Date();
    var two = function (n) { return n < 10 ? '0' + n : String(n); };
    clock.textContent = two(now.getHours()) + ':' + two(now.getMinutes()) + ':' + two(now.getSeconds());
  }

  tick();
  setInterval(tick, 1000);
})();
