/* W2IN Minimal Input - a template, not a product Input. */
(function () {
  'use strict';

  var W2IN = window.W2IN;
  var transportEl = document.getElementById('transport');
  var webEl = document.getElementById('web');
  var viewportEl = document.getElementById('viewport');
  var textEl = document.getElementById('text');
  var noteEl = document.getElementById('note');
  var padEl = document.getElementById('pad');
  var logEl = document.getElementById('log');

  var logLines = [];
  function log(line) {
    logLines.push(String(line));
    while (logLines.length > 5) logLines.shift();
    logEl.textContent = logLines.join('\n');
  }

  function ack(name, result) {
    if (result && result.ok === false) {
      log(name + ': ' + (result.error ? result.error.code : 'rejected'));
    } else {
      log(name + ': ok');
    }
    return result;
  }

  function updateStatus() {
    var state = W2IN.transport || 'disconnected';
    transportEl.textContent = 'TCP: ' + state;
    transportEl.className = 'pill ' + (state === 'connected' ? 'ok' : (state === 'connecting' ? '' : 'bad'));
    webEl.textContent = 'web: ' + (W2IN.ready ? 'ready' : 'waiting');
    webEl.className = 'pill ' + (W2IN.ready ? 'ok' : '');
  }

  function showViewport(viewport) {
    if (!viewport) return;
    viewportEl.textContent =
      'widthCss: ' + viewport.widthCss + '\n' +
      'heightCss: ' + viewport.heightCss + '\n' +
      'devicePixelRatio: ' + viewport.devicePixelRatio + '\n' +
      'densityDpi: ' + viewport.densityDpi + '\n' +
      'orientation: ' + viewport.orientation + '\n' +
      'displayId: ' + viewport.displayId;
  }

  document.getElementById('send-a').addEventListener('click', function () {
    ack('key A', W2IN.key.tap('A'));
    W2IN.haptic.play('tap');
  });

  document.getElementById('send-text').addEventListener('click', function () {
    if (!textEl.value) return;
    ack('text', W2IN.text(textEl.value));
  });

  document.getElementById('click-left').addEventListener('click', function () {
    ack('left click', W2IN.pointer.click('left'));
  });
  document.getElementById('click-right').addEventListener('click', function () {
    ack('right click', W2IN.pointer.click('right'));
  });
  document.getElementById('scroll-down').addEventListener('click', function () {
    ack('scroll', W2IN.pointer.scroll(0, 120));
  });

  document.getElementById('note-save').addEventListener('click', function () {
    W2IN.storage.set('note', noteEl.value).then(function () {
      log('note saved');
      W2IN.haptic.play('confirm');
    }).catch(function (error) { log('note save failed: ' + error.message); });
  });
  document.getElementById('note-load').addEventListener('click', function () {
    W2IN.storage.get('note').then(function (value) {
      noteEl.value = value || '';
      log('note loaded');
    }).catch(function (error) { log('note load failed: ' + error.message); });
  });
  document.getElementById('note-clear').addEventListener('click', function () {
    noteEl.value = '';
    W2IN.storage.set('note', '').catch(function () {});
  });

  document.getElementById('file-open').addEventListener('click', function () {
    W2IN.document.open({ mimeTypes: ['text/plain', 'application/json'] }).then(function (result) {
      if (result.cancelled) { log('file open cancelled'); return; }
      noteEl.value = result.text || '';
      log('opened ' + (result.name || 'file'));
    }).catch(function (error) { log('file open failed: ' + error.message); });
  });
  document.getElementById('file-save').addEventListener('click', function () {
    W2IN.document.save(noteEl.value, {
      suggestedName: 'w2in-note.txt',
      mimeType: 'text/plain'
    }).then(function (result) {
      log(result.cancelled ? 'file save cancelled' : 'file saved');
    }).catch(function (error) { log('file save failed: ' + error.message); });
  });
  document.getElementById('copy').addEventListener('click', function () {
    ack('copy', W2IN.clipboard.write(noteEl.value));
  });
  document.getElementById('share').addEventListener('click', function () {
    ack('share', W2IN.share.text(noteEl.value, 'W2IN note'));
  });
  document.getElementById('haptic').addEventListener('click', function () {
    ack('haptic', W2IN.haptic.play('tap'));
  });

  // Minimal trackpad: one finger moves/taps/holds, two fingers scroll.
  var pointers = Object.create(null);
  var gesture = null;
  var leftHeld = false;

  function releaseLeft() {
    if (!leftHeld) return;
    leftHeld = false;
    W2IN.pointer.button('left', false);
  }

  padEl.addEventListener('pointerdown', function (event) {
    event.preventDefault();
    try { padEl.setPointerCapture(event.pointerId); } catch (_) {}
    pointers[event.pointerId] = { x: event.clientX, y: event.clientY };
    var ids = Object.keys(pointers).map(Number);
    if (ids.length === 1) {
      gesture = {
        mode: 'move', id: event.pointerId,
        lastX: event.clientX, lastY: event.clientY,
        total: 0,
        timer: setTimeout(function () {
          if (!gesture || gesture.mode !== 'move') return;
          if (gesture.total >= 24) return;
          leftHeld = true;
          W2IN.pointer.button('left', true);
          W2IN.haptic.play('long-press');
        }, 420)
      };
    } else if (ids.length === 2) {
      if (gesture) clearTimeout(gesture.timer);
      gesture = { mode: 'scroll', a: ids[0], b: ids[1], lastY: (pointers[ids[0]].y + pointers[ids[1]].y) / 2 };
    }
  });

  padEl.addEventListener('pointermove', function (event) {
    var pointer = pointers[event.pointerId];
    if (!pointer || !gesture) return;
    event.preventDefault();
    var dx = event.clientX - pointer.x;
    var dy = event.clientY - pointer.y;
    pointer.x = event.clientX;
    pointer.y = event.clientY;

    if (gesture.mode === 'move' && gesture.id === event.pointerId) {
      gesture.total += Math.hypot(dx, dy);
      W2IN.pointer.move(Math.round(dx), Math.round(dy));
    } else if (gesture.mode === 'scroll') {
      var a = pointers[gesture.a];
      var b = pointers[gesture.b];
      if (!a || !b) return;
      var midY = (a.y + b.y) / 2;
      var scrollY = Math.trunc(midY - gesture.lastY);
      gesture.lastY = midY;
      if (scrollY) W2IN.pointer.scroll(0, scrollY);
    }
  });

  function finish(event, cancelled) {
    delete pointers[event.pointerId];
    if (!gesture) return;
    if (gesture.mode === 'move' && gesture.id === event.pointerId) {
      clearTimeout(gesture.timer);
      var tapped = !cancelled && !leftHeld && gesture.total < 24;
      releaseLeft();
      if (tapped) W2IN.pointer.click('left');
      gesture = null;
    } else if (gesture.mode === 'scroll') {
      gesture = null;
    }
  }

  padEl.addEventListener('pointerup', function (event) { finish(event, false); });
  padEl.addEventListener('pointercancel', function (event) { finish(event, true); });
  padEl.addEventListener('contextmenu', function (event) { event.preventDefault(); });

  W2IN.on('ready', function (session) {
    updateStatus();
    showViewport(session.viewport);
    log('session ready; permissions=' + (session.permissions || []).join(','));
    if (session.display) document.body.classList.toggle('light', session.display.theme === 'light');
  });
  W2IN.on('config', function (config) {
    document.body.classList.toggle('light', config.theme === 'light');
    log('config: ' + (config.uiLanguage || 'auto') + ' / ' + (config.theme || 'auto'));
  });
  W2IN.on('transport', updateStatus);
  W2IN.on('viewport', showViewport);
  W2IN.on('released', function (event) {
    releaseLeft();
    log('released ' + event.count + ' input(s): ' + event.reason);
  });
  W2IN.on('error', function (error) {
    if (error.code !== 'NOT_CONNECTED') log('error ' + error.code + ': ' + error.message);
  });

  document.addEventListener('visibilitychange', function () {
    if (document.hidden) {
      releaseLeft();
      W2IN.releaseAll();
    }
  });

  updateStatus();
  log('minimal Input loaded');
})();
