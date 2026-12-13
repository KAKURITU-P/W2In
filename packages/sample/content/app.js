/* W2IN Sample Pad — reference package content (Beta) */
(function () {
  'use strict';

  var W2IN = window.W2IN;
  var logEl = document.getElementById('log');
  var transportEl = document.getElementById('transport');
  var webEl = document.getElementById('web');
  var gestureEl = document.getElementById('gesture');
  var cursorEl = document.getElementById('cursor');
  var pad = document.getElementById('trackpad');
  var textInput = document.getElementById('text');
  var touchButton = document.getElementById('touch-toggle');

  var logLines = [];
  var gestureTimer = 0;
  var naturalScroll = false;
  var displayTouch = true;
  var selfTestRunning = false;
  var selfTestRetries = 0;

  var modButtons = Array.prototype.slice.call(document.querySelectorAll('[data-mod]'));
  var modState = Object.create(null); // code -> 'oneshot' | 'locked'
  var keyPointers = Object.create(null); // pointerId -> { code, repeat }

  function now() {
    return (window.performance && performance.now) ? performance.now() : Date.now();
  }

  function sleep(ms) {
    return new Promise(function (resolve) { setTimeout(resolve, ms); });
  }

  function log(line, isError) {
    var text = String(line);
    logLines.push(text);
    while (logLines.length > 5) logLines.shift();
    logEl.textContent = logLines.join('\n');
    logEl.className = 'log' + (isError ? ' err' : '');
    try {
      if (window.W2INNative && window.W2INNative.log) window.W2INNative.log(text);
    } catch (_) {
    }
  }

  function showGesture(text) {
    if (!text) {
      gestureEl.classList.remove('show');
      return;
    }
    gestureEl.textContent = text;
    gestureEl.classList.add('show');
    clearTimeout(gestureTimer);
    gestureTimer = setTimeout(function () { gestureEl.classList.remove('show'); }, 700);
  }

  function setPill(el, text, state) {
    el.textContent = text;
    el.className = 'pill' + (state ? ' ' + state : '');
  }

  function updateTransport() {
    var state = W2IN.transport || 'disconnected';
    setPill(transportEl, 'TCP: ' + state,
      state === 'connected' ? 'ok' : (state === 'connecting' ? '' : 'bad'));
    webEl.textContent = 'web: ' + (W2IN.ready ? 'ready' : 'waiting');
    webEl.className = 'pill' + (W2IN.ready ? ' ok' : '');
  }

  function applyConfig(config) {
    if (!config) return;
    naturalScroll = !!config.naturalScroll;
    if (config.theme === 'light') document.body.classList.add('light');
    else if (config.theme === 'dark') document.body.classList.remove('light');
    log('config: layout=' + (config.keyboardLayout || 'auto') +
      ' theme=' + (config.theme || 'auto') +
      ' naturalScroll=' + naturalScroll);
  }

  // ---------- keyboard ----------

  function ackOk(ack) {
    if (!ack || ack.ok !== false) return true;
    var code = ack.error && ack.error.code ? ack.error.code : 'error';
    if (code !== 'NOT_CONNECTED') log('input rejected: ' + code, true);
    return false;
  }

  function releaseOneShotMods() {
    Object.keys(modState).forEach(function (code) {
      if (modState[code] === 'oneshot') {
        W2IN.key.up(code);
        delete modState[code];
        paintMods();
      }
    });
  }

  function paintMods() {
    modButtons.forEach(function (button) {
      var code = button.getAttribute('data-mod');
      var state = modState[code];
      button.classList.toggle('held', !!state);
      button.classList.toggle('locked', state === 'locked');
    });
  }

  function setMod(code, state) {
    var current = modState[code];
    if (state === 'locked' && current !== 'locked') {
      if (!current) W2IN.key.down(code);
      modState[code] = 'locked';
    } else if (state === 'oneshot' && !current) {
      W2IN.key.down(code);
      modState[code] = 'oneshot';
    } else if (state === 'off' && current) {
      W2IN.key.up(code);
      delete modState[code];
    }
    paintMods();
  }

  function clearMods() {
    Object.keys(modState).forEach(function (code) {
      W2IN.key.up(code);
      delete modState[code];
    });
    paintMods();
  }

  modButtons.forEach(function (button) {
    var code = button.getAttribute('data-mod');
    var timer = 0;
    var longFired = false;

    button.addEventListener('pointerdown', function (event) {
      event.preventDefault();
      if (event.pointerId != null) {
        try { button.setPointerCapture(event.pointerId); } catch (_) {}
      }
      longFired = false;
      timer = setTimeout(function () {
        longFired = true;
        setMod(code, modState[code] === 'locked' ? 'off' : 'locked');
        showGesture(code + (modState[code] === 'locked' ? ' locked' : ' released'));
      }, 500);
    });

    function finish() {
      clearTimeout(timer);
      if (longFired) return;
      var current = modState[code];
      if (current === 'locked') setMod(code, 'off');
      else if (current === 'oneshot') setMod(code, 'off');
      else setMod(code, 'oneshot');
      showGesture(code + (modState[code] ? ' held' : ' off'));
    }

    button.addEventListener('pointerup', function (event) {
      event.preventDefault();
      finish();
    });
    button.addEventListener('pointercancel', function () {
      clearTimeout(timer);
    });
  });

  function sendKeyDown(code) {
    ackOk(W2IN.key.down(code));
  }

  function sendKeyUp(code) {
    ackOk(W2IN.key.up(code));
    releaseOneShotMods();
  }

  function startRepeat(button, code) {
    ackOk(W2IN.key.tap(code));
    var timeout = setTimeout(function () {
      var interval = setInterval(function () {
        ackOk(W2IN.key.tap(code));
      }, 55);
      button.__w2inRepeatInterval = interval;
    }, 420);
    button.__w2inRepeatTimeout = timeout;
  }

  function stopRepeat(button) {
    clearTimeout(button.__w2inRepeatTimeout);
    clearInterval(button.__w2inRepeatInterval);
    button.__w2inRepeatTimeout = 0;
    button.__w2inRepeatInterval = 0;
  }

  Array.prototype.slice.call(document.querySelectorAll('.key[data-code]')).forEach(function (button) {
    var code = button.getAttribute('data-code');
    var repeat = button.hasAttribute('data-repeat');

    button.addEventListener('pointerdown', function (event) {
      event.preventDefault();
      if (event.pointerId != null) {
        try { button.setPointerCapture(event.pointerId); } catch (_) {}
      }
      button.classList.add('active');
      if (repeat) {
        startRepeat(button, code);
        return;
      }
      keyPointers[event.pointerId] = { code: code };
      sendKeyDown(code);
    });

    function finish(event) {
      button.classList.remove('active');
      if (repeat) {
        stopRepeat(button);
        releaseOneShotMods();
        return;
      }
      var held = event && event.pointerId != null ? keyPointers[event.pointerId] : null;
      if (!held) return;
      delete keyPointers[event.pointerId];
      sendKeyUp(held.code);
    }

    button.addEventListener('pointerup', function (event) {
      event.preventDefault();
      finish(event);
    });
    button.addEventListener('pointercancel', function (event) {
      button.classList.remove('active');
      if (repeat) {
        stopRepeat(button);
        return;
      }
      var held = event && event.pointerId != null ? keyPointers[event.pointerId] : null;
      if (held) {
        delete keyPointers[event.pointerId];
        W2IN.key.up(held.code);
      }
    });
  });

  Array.prototype.slice.call(document.querySelectorAll('[data-chord]')).forEach(function (button) {
    button.addEventListener('click', function () {
      var parts = button.getAttribute('data-chord').split(',');
      var code = parts.pop();
      ackOk(W2IN.key.chord(parts, code));
      releaseOneShotMods();
      showGesture(button.textContent);
    });
  });

  Array.prototype.slice.call(document.querySelectorAll('[data-tap]')).forEach(function (button) {
    button.addEventListener('click', function () {
      ackOk(W2IN.key.tap(button.getAttribute('data-tap')));
      releaseOneShotMods();
    });
  });

  // ---------- trackpad ----------

  var pointers = Object.create(null);
  var single = null;
  var scrollGesture = null;
  var leftHeld = false;
  var cursorX = 0;
  var cursorY = 0;

  function padPoint(event) {
    var rect = pad.getBoundingClientRect();
    return {
      x: event.clientX - rect.left,
      y: event.clientY - rect.top,
      w: rect.width,
      h: rect.height,
    };
  }

  function moveCursor(dx, dy) {
    var rect = pad.getBoundingClientRect();
    cursorX = Math.max(8, Math.min(rect.width - 8, cursorX + dx * 1.6));
    cursorY = Math.max(8, Math.min(rect.height - 8, cursorY + dy * 1.6));
    cursorEl.style.left = cursorX + 'px';
    cursorEl.style.top = cursorY + 'px';
  }

  function resetCursor() {
    var rect = pad.getBoundingClientRect();
    cursorX = rect.width / 2;
    cursorY = rect.height * 0.55;
    cursorEl.style.left = cursorX + 'px';
    cursorEl.style.top = cursorY + 'px';
  }

  function releaseLeft() {
    if (leftHeld) {
      leftHeld = false;
      W2IN.pointer.button('left', false);
    }
  }

  function startSingle(event) {
    var point = padPoint(event);
    single = {
      id: event.pointerId,
      startX: point.x,
      startY: point.y,
      lastX: point.x,
      lastY: point.y,
      startTime: now(),
      moved: 0,
      mode: 'pending',
      suppressTap: false,
      timer: setTimeout(function () {
        if (!single || single.mode !== 'pending') return;
        single.mode = 'hold';
        leftHeld = true;
        W2IN.pointer.button('left', true);
        showGesture('left button held');
      }, 420),
    };
  }

  function stopSingle() {
    if (single) clearTimeout(single.timer);
    single = null;
  }

  function startScroll() {
    stopSingle();
    releaseLeft();
    scrollGesture = {
      accX: 0,
      accY: 0,
      total: 0,
      sent: false,
      startTime: now(),
    };
    showGesture('scroll');
  }

  function feedScroll(dx, dy) {
    if (!scrollGesture) return;
    scrollGesture.total += Math.hypot(dx, dy) / 2;
    scrollGesture.accX += dx / 2;
    scrollGesture.accY += dy / 2;
    var stepX = Math.trunc(scrollGesture.accX / 34);
    var stepY = Math.trunc(scrollGesture.accY / 34);
    if (stepX === 0 && stepY === 0) return;
    scrollGesture.accX -= stepX * 34;
    scrollGesture.accY -= stepY * 34;
    var direction = naturalScroll ? -1 : 1;
    scrollGesture.sent = true;
    ackOk(W2IN.pointer.scroll(stepX * 120 * direction, stepY * 120 * direction));
    showGesture('scroll ' + (stepY !== 0 ? stepY * 120 * direction : stepX * 120 * direction));
  }

  pad.addEventListener('pointerdown', function (event) {
    event.preventDefault();
    try { pad.setPointerCapture(event.pointerId); } catch (_) {}
    var point = padPoint(event);
    pointers[event.pointerId] = { x: point.x, y: point.y };
    pad.classList.add('active');
    if (Object.keys(pointers).length === 1) {
      startSingle(event);
    } else if (Object.keys(pointers).length === 2) {
      startScroll();
    }
  });

  pad.addEventListener('pointermove', function (event) {
    var pointer = pointers[event.pointerId];
    if (!pointer) return;
    event.preventDefault();
    var point = padPoint(event);
    var dx = point.x - pointer.x;
    var dy = point.y - pointer.y;
    pointer.x = point.x;
    pointer.y = point.y;

    if (scrollGesture) {
      feedScroll(dx, dy);
      return;
    }
    if (!single || single.id !== event.pointerId) return;

    single.moved += Math.hypot(dx, dy);
    if (single.mode === 'pending') {
      if (single.moved <= 6) return;
      single.mode = 'move';
      clearTimeout(single.timer);
    }
    if (single.mode === 'move' || single.mode === 'hold') {
      ackOk(W2IN.pointer.move(Math.round(dx), Math.round(dy)));
      moveCursor(dx, dy);
    }
  });

  function endPointer(event, cancelled) {
    var pointer = pointers[event.pointerId];
    if (!pointer) return;
    delete pointers[event.pointerId];

    if (scrollGesture) {
      var wasTap = !scrollGesture.sent &&
        scrollGesture.total < 24 &&
        now() - scrollGesture.startTime < 280;
      if (Object.keys(pointers).length < 2) {
        scrollGesture = null;
        if (wasTap && !cancelled) {
          ackOk(W2IN.pointer.click('right'));
          showGesture('right click (2-finger tap)');
        }
        var remaining = Object.keys(pointers)[0];
        if (remaining != null && !cancelled) {
          var p = pointers[remaining];
          single = {
            id: Number(remaining),
            startX: p.x,
            startY: p.y,
            lastX: p.x,
            lastY: p.y,
            startTime: now(),
            moved: 0,
            mode: 'move',
            suppressTap: true,
            timer: 0,
          };
        }
      }
    } else if (single && single.id === event.pointerId) {
      clearTimeout(single.timer);
      var mode = single.mode;
      var moved = single.moved;
      var duration = now() - single.startTime;
      single = null;
      if (mode === 'hold') {
        releaseLeft();
        if (!cancelled && moved < 10) {
          ackOk(W2IN.pointer.click('right'));
          showGesture('right click (long press)');
        }
      } else if (!cancelled && mode === 'pending' && duration < 280) {
        ackOk(W2IN.pointer.click('left'));
        showGesture('left click');
      }
    }

    if (Object.keys(pointers).length === 0) {
      pad.classList.remove('active');
      stopSingle();
      if (scrollGesture) scrollGesture = null;
      releaseLeft();
      resetCursor();
    }
  }

  pad.addEventListener('pointerup', function (event) {
    event.preventDefault();
    endPointer(event, false);
  });
  pad.addEventListener('pointercancel', function (event) {
    endPointer(event, true);
  });
  pad.addEventListener('contextmenu', function (event) { event.preventDefault(); });

  // ---------- text / actions ----------

  function sendText() {
    var value = textInput.value;
    if (!value) return;
    if (ackOk(W2IN.text(value))) {
      log('text sent: ' + value);
      textInput.value = '';
    }
    textInput.focus();
  }

  document.getElementById('send-text').addEventListener('click', sendText);
  textInput.addEventListener('keydown', function (event) {
    if (event.key === 'Enter') {
      event.preventDefault();
      sendText();
    }
  });

  touchButton.addEventListener('click', function () {
    var next = !displayTouch;
    if (ackOk(W2IN.displayTouch(next))) {
      displayTouch = next;
      touchButton.textContent = 'Display touch: ' + (displayTouch ? 'on' : 'off');
      log('display touch ' + (displayTouch ? 'enabled' : 'disabled'));
    }
  });

  document.getElementById('release').addEventListener('click', function () {
    W2IN.releaseAll();
    clearMods();
    stopSingle();
    releaseLeft();
    Object.keys(keyPointers).forEach(function (id) { delete keyPointers[id]; });
    log('released all held input');
  });

  var disconnectDialog = document.getElementById('disconnect-dialog');

  function disconnectNow() {
    releaseLeft();
    clearMods();
    ackOk(W2IN.disconnect());
    log('RDP disconnect requested');
  }

  document.getElementById('disconnect').addEventListener('click', function () {
    // Native JS dialogs are blocked by the runtime; use an HTML <dialog>.
    if (disconnectDialog && typeof disconnectDialog.showModal === 'function') {
      disconnectDialog.returnValue = '';
      disconnectDialog.showModal();
    } else {
      disconnectNow();
    }
  });

  if (disconnectDialog) {
    disconnectDialog.addEventListener('close', function () {
      if (disconnectDialog.returnValue === 'confirm') disconnectNow();
    });
  }

  document.getElementById('save').addEventListener('click', function () {
    var preset = JSON.stringify({
      text: textInput.value,
      naturalScroll: naturalScroll,
      savedAt: new Date().toISOString(),
    });
    W2IN.storage.set('preset.current', preset).then(function () {
      log('preset saved');
    }).catch(function (error) {
      log('preset save failed: ' + error.message, true);
    });
  });

  document.getElementById('load').addEventListener('click', function () {
    W2IN.storage.get('preset.current').then(function (value) {
      if (!value) {
        log('no saved preset');
        return;
      }
      try {
        var preset = JSON.parse(value);
        textInput.value = preset.text || '';
        log('preset loaded (' + (preset.savedAt || 'unknown') + ')');
      } catch (_) {
        log('preset is corrupted', true);
      }
    }).catch(function (error) {
      log('preset load failed: ' + error.message, true);
    });
  });

  // ---------- self-test ----------

  function dispatchPointer(target, type, id, x, y) {
    var event = new PointerEvent(type, {
      bubbles: true,
      cancelable: true,
      pointerId: id,
      pointerType: 'touch',
      isPrimary: true,
      clientX: x,
      clientY: y,
    });
    target.dispatchEvent(event);
  }

  async function selfTest() {
    if (selfTestRunning) return;
    selfTestRunning = true;
    selfTestRetries = 0;
    log('self-test starting');
    while (W2IN.transport !== 'connected' && selfTestRetries < 20) {
      selfTestRetries++;
      log('self-test waiting for TCP (' + selfTestRetries + '/20)');
      await sleep(500);
    }
    if (W2IN.transport !== 'connected') {
      log('self-test aborted: TCP is not connected', true);
      selfTestRunning = false;
      return;
    }

    var failures = [];
    function check(name, ack) {
      if (ack && ack.ok === false) {
        failures.push(name + '=' + (ack.error && ack.error.code));
        log('self-test ' + name + ': FAIL', true);
      } else {
        log('self-test ' + name + ': ok');
      }
    }

    try {
      check('key A down', W2IN.key.down('A'));
      await sleep(120);
      check('key A up', W2IN.key.up('A'));
      await sleep(120);

      check('shift down', W2IN.key.down('SHIFT'));
      check('A while shift', W2IN.key.down('A'));
      check('A up', W2IN.key.up('A'));
      check('shift up', W2IN.key.up('SHIFT'));
      await sleep(160);

      check('ctrl down', W2IN.key.down('CTRL'));
      check('alt down', W2IN.key.down('ALT'));
      check('delete down', W2IN.key.down('DELETE'));
      check('delete up', W2IN.key.up('DELETE'));
      check('alt up', W2IN.key.up('ALT'));
      check('ctrl up', W2IN.key.up('CTRL'));
      await sleep(160);

      check('enter tap', W2IN.key.tap('ENTER'));
      await sleep(120);

      check('pointer move', W2IN.pointer.move(24, 12));
      check('left click', W2IN.pointer.click('left'));
      check('drag down', W2IN.pointer.button('left', true));
      check('drag move', W2IN.pointer.move(12, 12));
      check('drag up', W2IN.pointer.button('left', false));
      check('wheel up', W2IN.pointer.scroll(0, -120));
      check('wheel down', W2IN.pointer.scroll(0, 120));
      await sleep(160);

      check('unicode text', W2IN.text('W2IN テスト'));
      check('display touch', W2IN.displayTouch(true));
      await sleep(160);

      try {
        await W2IN.storage.set('selftest.at', new Date().toISOString());
        var value = await W2IN.storage.get('selftest.at');
        if (!value) failures.push('storage=empty');
        log('self-test storage: ' + (value ? 'ok' : 'FAIL'), !value);
      } catch (error) {
        failures.push('storage=' + error.message);
        log('self-test storage: FAIL ' + error.message, true);
      }

      // Synthetic long-press: verifies the repeat timer and pointer gesture paths.
      var backspace = document.querySelector('[data-repeat="BACKSPACE"]');
      var rect = backspace.getBoundingClientRect();
      dispatchPointer(backspace, 'pointerdown', 9001, rect.left + rect.width / 2, rect.top + rect.height / 2);
      await sleep(560);
      dispatchPointer(backspace, 'pointerup', 9001, rect.left + rect.width / 2, rect.top + rect.height / 2);
      log('self-test long-press repeat: dispatched');

      var padRect = pad.getBoundingClientRect();
      dispatchPointer(pad, 'pointerdown', 9002, padRect.left + padRect.width / 2, padRect.top + padRect.height / 2);
      await sleep(520);
      dispatchPointer(pad, 'pointermove', 9002, padRect.left + padRect.width / 2 + 16, padRect.top + padRect.height / 2 + 16);
      dispatchPointer(pad, 'pointerup', 9002, padRect.left + padRect.width / 2 + 16, padRect.top + padRect.height / 2 + 16);
      log('self-test long-press drag: dispatched');
      await sleep(160);

      W2IN.releaseAll();
      clearMods();
      releaseLeft();

      if (failures.length) {
        log('self-test FAILED: ' + failures.join(', '), true);
      } else {
        log('self-test PASSED (session ' + (W2IN.session && W2IN.session.sessionId ?
          W2IN.session.sessionId.slice(0, 8) : '?') + ')');
      }
    } catch (error) {
      log('self-test crashed: ' + (error && error.message ? error.message : error), true);
    } finally {
      selfTestRunning = false;
    }
  }

  window.runW2inSelfTest = selfTest;

  /**
   * Holds several inputs, then asks the runtime to disconnect.
   * The runtime must release them and flush the frames before closing the socket.
   */
  window.runW2inDisconnectTest = async function () {
    if (W2IN.transport !== 'connected') {
      log('disconnect test aborted: TCP is not connected', true);
      return;
    }
    log('disconnect test: holding A, Shift, left button');
    ackOk(W2IN.key.down('A'));
    ackOk(W2IN.key.down('SHIFT'));
    ackOk(W2IN.pointer.button('left', true));
    await sleep(300);
    ackOk(W2IN.disconnect());
    log('disconnect test: release and disconnect requested');
  };

  // ---------- native events ----------

  W2IN.on('ready', function (session) {
    updateTransport();
    log('session ready: proto ' + session.protocolVersion +
      ' caps=' + (session.capabilities || []).join(','));
    log('package: ' + session.package.id + ' ' + session.package.version +
      ' signature=' + session.package.signatureVerified);
    if (session.display) applyConfig(session.display);
  });

  W2IN.on('config', applyConfig);

  W2IN.on('transport', function (event) {
    updateTransport();
    if (event.state === 'connected') log('TCP connected to WingRDP Display');
    if (event.state === 'disconnected') {
      log('TCP disconnected' + (event.detail ? ': ' + event.detail : ''), true);
      clearMods();
      stopSingle();
      releaseLeft();
    }
  });

  W2IN.on('viewport', function (viewport) {
    log('viewport: ' + viewport.widthCss + 'x' + viewport.heightCss +
      ' dpr=' + viewport.devicePixelRatio + ' ' + viewport.orientation);
  });

  W2IN.on('released', function (event) {
    clearMods();
    releaseLeft();
    log('native released ' + event.count + ' input(s): ' + event.reason);
  });

  W2IN.on('error', function (error) {
    if (error.code === 'NOT_CONNECTED') return;
    log('error ' + error.code + ': ' + error.message, true);
  });

  document.addEventListener('visibilitychange', function () {
    if (document.hidden) {
      clearMods();
      stopSingle();
      releaseLeft();
      W2IN.releaseAll();
    }
  });

  document.getElementById('selftest').addEventListener('click', selfTest);

  // Initial paint.
  resetCursor();
  updateTransport();
  log('sample pad loaded; web ' + (W2IN.ready ? 'ready' : 'waiting'));

  if (!W2IN.ready) {
    log('waiting for client.hello…');
  }
})();
