(function () {
  var ctx = window.PDFSEAL_CTX || '/';
  if (ctx.charAt(ctx.length - 1) !== '/') { ctx += '/'; }

  var $ = function (id) { return document.getElementById(id); };
  var pageImg = $('pageImg');
  var sealImg = $('sealImg');
  var stage = $('stage');
  var markerLayer = $('markerLayer');
  var docType = $('docType');
  var fixedStampBtn = $('fixedStampBtn');

  var pdfInfo = null;
  var pdfFileName = '';
  var sealFile = null;
  var placements = [];
  var currentPage = 1;
  var sealRatio = 1;
  var baseWidth = 0;
  var positioned = false;
  var inferredRotations = [];
  var dragging = false;
  var startX = 0, startY = 0, originLeft = 0, originTop = 0;

  function ok(res) {
    return res && (res.code === 0 || res.code === 200);
  }

  function msg(text) {
    $('msg').textContent = text || '';
  }

  function refreshButtons() {
    var ready = !!(pdfInfo && sealFile && !sealImg.hidden);
    $('addStampBtn').disabled = !ready;
    fixedStampBtn.disabled = !(ready && docType.value);
    $('exportBtn').disabled = !(ready && placements.length > 0);
    $('clearStampsBtn').disabled = placements.length === 0;
    $('stampCount').textContent = placements.length;
    $('prevPage').disabled = !pdfInfo || currentPage <= 1;
    $('nextPage').disabled = !pdfInfo || currentPage >= pdfInfo.pages;
  }

  function rotationOf(pageIndex) {
    var rotations = pdfInfo && pdfInfo.rotations;
    var value = (rotations && rotations[pageIndex] != null)
      ? rotations[pageIndex] : inferredRotations[pageIndex];
    if (value == null) { return 0; }
    return ((value % 360) + 360) % 360;
  }

  function visualSize(pageIndex) {
    var mediaW = pdfInfo.widths[pageIndex];
    var mediaH = pdfInfo.heights[pageIndex];
    return (rotationOf(pageIndex) === 90 || rotationOf(pageIndex) === 270)
      ? { w: mediaH, h: mediaW } : { w: mediaW, h: mediaH };
  }

  function clampPercent(value) {
    return Math.max(0, Math.min(100, value));
  }

  function currentPlacement() {
    if (!pdfInfo || sealImg.hidden || !pageImg.clientWidth || !pageImg.clientHeight) { return null; }
    var pageIndex = currentPage - 1;
    var mediaW = pdfInfo.widths[pageIndex];
    var mediaH = pdfInfo.heights[pageIndex];
    var rot = rotationOf(pageIndex);
    var visual = visualSize(pageIndex);
    var sx = visual.w / pageImg.clientWidth;
    var sy = visual.h / pageImg.clientHeight;
    var vx = (sealImg.offsetLeft + sealImg.offsetWidth / 2) * sx;
    var vyTop = (sealImg.offsetTop + sealImg.offsetHeight / 2) * sy;
    var vw = sealImg.offsetWidth * sx;
    var vh = sealImg.offsetHeight * sy;
    var x, y;
    if (rot === 90) {
      x = vyTop; y = vx;
    } else if (rot === 270) {
      x = mediaW - vyTop; y = mediaH - vx;
    } else if (rot === 180) {
      x = mediaW - vx; y = mediaH - vyTop;
    } else {
      x = vx; y = visual.h - vyTop;
    }
    return {
      page: currentPage,
      x: x,
      y: y,
      width: vw,
      height: vh,
      rotation: parseFloat($('rotateRange').value) - rot,
      opacity: parseInt($('opacityRange').value, 10) / 100
    };
  }

  function renderStampList() {
    var list = $('stampList');
    list.innerHTML = '';
    if (!placements.length) {
      var empty = document.createElement('div');
      empty.className = 'empty';
      empty.textContent = '尚未添加盖章，摆放印章后点击「添加盖章」';
      list.appendChild(empty);
      return;
    }
    placements.forEach(function (placement, index) {
      var item = document.createElement('div');
      item.className = 'stamp-item';
      var info = document.createElement('span');
      info.className = 'stamp-info';
      info.textContent = '#' + (index + 1) + ' 第' + placement.page + '页 · '
        + Math.round(placement.width) + '×' + Math.round(placement.height) + ' pt';
      var remove = document.createElement('button');
      remove.type = 'button';
      remove.className = 'stamp-del';
      remove.textContent = '删除';
      remove.addEventListener('click', function () {
        placements.splice(index, 1);
        afterListChange('已删除第 ' + (index + 1) + ' 处盖章');
      });
      item.appendChild(info);
      item.appendChild(remove);
      list.appendChild(item);
    });
  }

  function renderMarkers() {
    markerLayer.innerHTML = '';
    if (!pdfInfo) { return; }
    var pageIndex = currentPage - 1;
    var mediaW = pdfInfo.widths[pageIndex];
    var mediaH = pdfInfo.heights[pageIndex];
    var rot = rotationOf(pageIndex);
    var visual = visualSize(pageIndex);
    placements.forEach(function (placement, index) {
      if (placement.page !== currentPage) { return; }
      var left, top;
      if (rot === 90) {
        left = placement.y - placement.width / 2;
        top = placement.x - placement.height / 2;
      } else if (rot === 270) {
        left = mediaH - placement.y - placement.width / 2;
        top = mediaW - placement.x - placement.height / 2;
      } else if (rot === 180) {
        left = mediaW - placement.x - placement.width / 2;
        top = mediaH - placement.y - placement.height / 2;
      } else {
        left = placement.x - placement.width / 2;
        top = visual.h - placement.y - placement.height / 2;
      }
      var width = placement.width;
      var height = placement.height;
      var marker = document.createElement('div');
      marker.className = 'stamp-marker';
      marker.style.left = clampPercent(left / visual.w * 100) + '%';
      marker.style.top = clampPercent(top / visual.h * 100) + '%';
      marker.style.width = clampPercent(width / visual.w * 100) + '%';
      marker.style.height = clampPercent(height / visual.h * 100) + '%';
      marker.textContent = String(index + 1);
      markerLayer.appendChild(marker);
    });
  }

  function afterListChange(text) {
    renderStampList();
    renderMarkers();
    refreshButtons();
    msg(text || '');
  }

  function buildFixedPlacement(pageIndex, preset) {
    var mediaW = pdfInfo.widths[pageIndex];
    var mediaH = pdfInfo.heights[pageIndex];
    var rot = rotationOf(pageIndex);
    var visual = visualSize(pageIndex);
    var width = preset.size * visual.w;
    var height = width / (sealRatio || 1);
    var vx = preset.cx * visual.w;
    var vy = preset.fromBottom * visual.h;
    var x, y;
    if (rot === 90) {
      x = visual.h - vy;
      y = vx;
    } else if (rot === 270) {
      x = vy;
      y = mediaH - vx;
    } else if (rot === 180) {
      x = mediaW - vx;
      y = vy;
    } else {
      x = vx;
      y = vy;
    }
    x = Math.max(width / 2, Math.min(mediaW - width / 2, x));
    y = Math.max(height / 2, Math.min(mediaH - height / 2, y));
    return {
      page: pageIndex + 1,
      x: x,
      y: y,
      width: width,
      height: height,
      rotation: preset.rotation - rot,
      opacity: preset.opacity
    };
  }

  function ensureRotations(done) {
    if (pdfInfo.rotations && pdfInfo.rotations.length === pdfInfo.pages) { done(); return; }
    if (inferredRotations.length === pdfInfo.pages) { done(); return; }
    inferredRotations = [];
    for (var i = 0; i < pdfInfo.pages; i++) { inferredRotations.push(0); }
    var pending = pdfInfo.pages;
    msg('正在识别页面方向…');
    for (var j = 0; j < pdfInfo.pages; j++) {
      (function (index) {
        var probe = new Image();
        probe.onload = function () {
          var mediaW = pdfInfo.widths[index];
          var mediaH = pdfInfo.heights[index];
          if ((probe.naturalWidth > probe.naturalHeight) !== (mediaW > mediaH)) {
            inferredRotations[index] = 90;
          }
          pending--;
          if (pending === 0) { done(); }
        };
        probe.onerror = function () {
          pending--;
          if (pending === 0) { done(); }
        };
        probe.src = ctx + 'pdfseal/preview?token=' + encodeURIComponent(pdfInfo.token)
          + '&page=' + (index + 1) + '&dpi=40';
      })(j);
    }
  }

  function applyFixedStamp() {
    if (!pdfInfo || !sealFile || sealImg.hidden || !docType.value) {
      msg('请先上传 PDF 和印章，并选择单据类型');
      return;
    }
    ensureRotations(function () {
      var layouts = (window.PDFSEAL_PRESETS && window.PDFSEAL_PRESETS.layouts) || {};
      var typeLabel = docType.options[docType.selectedIndex].text;
      var pageCount = docType.value === 'customs'
        ? Math.max(0, pdfInfo.pages - 1) : pdfInfo.pages;
      if (pageCount === 0) {
        placements = [];
        afterListChange('报关单最后一页不盖章，当前文件没有需要盖章的页面');
        return;
      }
      var next = [];
      for (var i = 0; i < pageCount; i++) {
        var preset;
        if (docType.value === 'customs') {
          var visual = visualSize(i);
          preset = visual.w > visual.h ? layouts.customsLandscape : layouts.customsPortrait;
        } else {
          preset = layouts.noticePortrait;
        }
        if (!preset) { msg('固定盖章配置缺失，请刷新页面'); return; }
        next.push(buildFixedPlacement(i, preset));
      }
      placements = next;
      afterListChange('已按「' + typeLabel + '」在 ' + pageCount + ' 页生成固定盖章，可继续手动添加或导出');
    });
  }

  function setSealSize() {
    var pct = parseInt($('sizeRange').value, 10);
    var w = Math.max(24, baseWidth * pct / 100);
    sealImg.style.width = Math.round(w) + 'px';
    sealImg.style.height = Math.round(w / sealRatio) + 'px';
    $('sizeVal').textContent = pct + '%';
  }

  function applyTransform() {
    sealImg.style.transform = 'rotate(' + $('rotateRange').value + 'deg)';
    sealImg.style.opacity = parseInt($('opacityRange').value, 10) / 100;
    $('rotateVal').textContent = $('rotateRange').value + '°';
    $('opacityVal').textContent = $('opacityRange').value + '%';
  }

  function placeDefault() {
    if (sealImg.hidden || !pageImg.clientWidth) { return; }
    baseWidth = pageImg.clientWidth * 0.22;
    setSealSize();
    var left = pageImg.clientWidth - sealImg.offsetWidth - 18;
    var top = pageImg.clientHeight - sealImg.offsetHeight - 26;
    sealImg.style.left = Math.max(0, left) + 'px';
    sealImg.style.top = Math.max(0, top) + 'px';
    positioned = true;
  }

  function loadPage() {
    if (!pdfInfo) { return; }
    pageImg.onload = function () {
      if (!positioned) { placeDefault(); }
      renderMarkers();
    };
    pageImg.src = ctx + 'pdfseal/preview?token=' + encodeURIComponent(pdfInfo.token)
      + '&page=' + currentPage + '&dpi=130';
    $('pageLabel').textContent = currentPage + ' / ' + pdfInfo.pages;
    renderMarkers();
    refreshButtons();
  }

  docType.addEventListener('change', refreshButtons);
  fixedStampBtn.addEventListener('click', applyFixedStamp);

  $('pdfFile').addEventListener('change', function (e) {
    var file = e.target.files[0];
    if (!file) { return; }
    msg('正在读取 PDF…');
    var fd = new FormData();
    fd.append('file', file);
    fetch(ctx + 'pdfseal/uploadPdf', { method: 'POST', body: fd })
      .then(function (r) { return r.json(); })
      .then(function (res) {
        if (!ok(res)) { msg(res.msg || 'PDF 上传失败'); return; }
        pdfInfo = res.data;
        pdfFileName = file.name || '';
        currentPage = 1;
        positioned = false;
        inferredRotations = [];
        placements = [];
        afterListChange('');
        $('pdfName').textContent = file.name + '（' + pdfInfo.pages + ' 页）';
        loadPage();
        msg('');
      })
      .catch(function () { msg('PDF 上传失败，请检查网络或文件格式'); });
  });

  $('sealFile').addEventListener('change', function (e) {
    var file = e.target.files[0];
    if (!file) { return; }
    msg('正在读取印章…');
    var fd = new FormData();
    fd.append('file', file);
    fetch(ctx + 'pdfseal/uploadSeal', { method: 'POST', body: fd })
      .then(function (r) { return r.json(); })
      .then(function (res) {
        if (!ok(res)) { msg(res.msg || '印章读取失败'); return; }
        sealFile = file;
        placements = [];
        sealImg.onload = function () {
          sealRatio = sealImg.naturalWidth / sealImg.naturalHeight;
          placeDefault();
          applyTransform();
        };
        sealImg.src = res.data;
        sealImg.hidden = false;
        $('sealName').textContent = file.name;
        afterListChange('');
      })
      .catch(function () { msg('印章读取失败，请检查文件格式'); });
  });

  $('prevPage').addEventListener('click', function () {
    if (currentPage > 1) { currentPage--; loadPage(); }
  });
  $('nextPage').addEventListener('click', function () {
    if (pdfInfo && currentPage < pdfInfo.pages) { currentPage++; loadPage(); }
  });

  $('sizeRange').addEventListener('input', function () {
    if (!sealImg.hidden) { setSealSize(); }
  });
  $('opacityRange').addEventListener('input', applyTransform);
  $('rotateRange').addEventListener('input', applyTransform);
  $('resetBtn').addEventListener('click', placeDefault);

  $('addStampBtn').addEventListener('click', function () {
    var placement = currentPlacement();
    if (!placement) { msg('请先上传 PDF 和印章'); return; }
    placements.push(placement);
    afterListChange('已添加第 ' + placement.page + ' 页盖章，共 ' + placements.length + ' 处');
  });
  $('clearStampsBtn').addEventListener('click', function () {
    placements = [];
    afterListChange('已清空盖章列表');
  });

  sealImg.addEventListener('mousedown', function (e) {
    if (sealImg.hidden) { return; }
    dragging = true;
    startX = e.clientX;
    startY = e.clientY;
    originLeft = sealImg.offsetLeft;
    originTop = sealImg.offsetTop;
    e.preventDefault();
  });
  document.addEventListener('mousemove', function (e) {
    if (!dragging) { return; }
    var x = originLeft + e.clientX - startX;
    var y = originTop + e.clientY - startY;
    x = Math.max(0, Math.min(x, stage.clientWidth - sealImg.offsetWidth));
    y = Math.max(0, Math.min(y, stage.clientHeight - sealImg.offsetHeight));
    sealImg.style.left = Math.round(x) + 'px';
    sealImg.style.top = Math.round(y) + 'px';
  });
  document.addEventListener('mouseup', function () { dragging = false; });

  $('exportBtn').addEventListener('click', function () {
    if (!pdfInfo || !sealFile || sealImg.hidden || !placements.length) {
      msg('请先添加盖章位置');
      return;
    }
    msg('正在生成盖章 PDF…');
    $('exportBtn').disabled = true;

    var fd = new FormData();
    fd.append('token', pdfInfo.token);
    fd.append('sealFile', sealFile);
    fd.append('positions', JSON.stringify(placements));

    fetch(ctx + 'pdfseal/stampBatch', { method: 'POST', body: fd })
      .then(function (r) {
        if (!r.ok) { throw new Error('export failed'); }
        return r.blob();
      })
      .then(function (blob) {
        var url = URL.createObjectURL(blob);
        var a = document.createElement('a');
        a.href = url;
        a.download = pdfFileName
          ? pdfFileName.replace(/\.pdf$/i, '') + '.pdf' : '盖章文件.pdf';
        document.body.appendChild(a);
        a.click();
        document.body.removeChild(a);
        URL.revokeObjectURL(url);
        msg('');
      })
      .catch(function () { msg('导出失败，请稍后重试'); })
      .then(function () { refreshButtons(); });
  });

  renderStampList();
  refreshButtons();
})();
