/* W2IN VN Pad - functional WingRDPad-VN interaction port (Beta). */
(function () {
  'use strict';

  var W2IN = window.W2IN;
  var transportEl = document.getElementById('transport');
  var webEl = document.getElementById('web');
  var gestureEl = document.getElementById('gesture');
  var cursorEl = document.getElementById('cursor');
  var pad = document.getElementById('trackpad');
  var textInput = document.getElementById('text');
  var shortcutsEl = document.getElementById('shortcuts');
  var logEl = document.getElementById('log');
  var presetDialog = document.getElementById('preset-dialog');
  var presetText = document.getElementById('preset-text');
  var disconnectDialog = document.getElementById('disconnect-dialog');
  var helpDialog = document.getElementById('help-dialog');

  var HOLD_MS = 420;
  var TAP_MAX_MS = 280;
  var TAP_MAX_PX = 24;
  var SCROLL_STEP_PX = 34;
  var SCROLL_STEP_WHEEL = 120;
  var FLICK_MIN_PX = 60;
  var FLICK_MAX_MS = 260;
  var PRESET_KEY = 'vn.preset.current';

  var logLines = [];
  var naturalScroll = false;
  var gestureTimer = 0;
  var pointers = Object.create(null);
  var single = null;
  var scrollGesture = null;
  var leftHeld = false;
  var cursorX = 0;
  var cursorY = 0;

  var modState = Object.create(null);
  var keyPointers = Object.create(null);
  var modButtons = Array.prototype.slice.call(document.querySelectorAll('[data-mod]'));

  var presets = [];
  var activePreset = '';

  function now() {
    return (window.performance && performance.now) ? performance.now() : Date.now();
  }

  function sleep(ms) {
    return new Promise(function (resolve) { setTimeout(resolve, ms); });
  }

  function log(line, isError) {
    var text = String(line);
    logLines.push(text);
    while (logLines.length > 4) logLines.shift();
    logEl.textContent = logLines.join('\n');
    logEl.className = 'log' + (isError ? ' err' : '');
    try {
      if (window.W2INNative && window.W2INNative.log) window.W2INNative.log(text);
    } catch (_) {
    }
  }

  function showGesture(text, duration) {
    if (!text) {
      gestureEl.classList.remove('show');
      return;
    }
    gestureEl.textContent = text;
    gestureEl.classList.add('show');
    clearTimeout(gestureTimer);
    gestureTimer = setTimeout(function () { gestureEl.classList.remove('show'); }, duration || 700);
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

  function ackOk(ack) {
    if (!ack || ack.ok !== false) return true;
    var code = ack.error && ack.error.code ? ack.error.code : 'error';
    if (code !== 'NOT_CONNECTED') log('input rejected: ' + code, true);
    return false;
  }

  function applyConfig(config) {
    if (!config) return;
    naturalScroll = !!config.naturalScroll;
    document.body.classList.toggle('light', config.theme === 'light');
    log('config: layout=' + (config.keyboardLayout || 'auto') +
      ' theme=' + (config.theme || 'auto') +
      ' naturalScroll=' + naturalScroll);
  }

  // ---------- modifiers and keys ----------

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

  function releaseOneShotMods() {
    Object.keys(modState).forEach(function (code) {
      if (modState[code] === 'oneshot') {
        W2IN.key.up(code);
        delete modState[code];
      }
    });
    paintMods();
  }

  modButtons.forEach(function (button) {
    var code = button.getAttribute('data-mod');
    var timer = 0;
    var longFired = false;

    button.addEventListener('pointerdown', function (event) {
      event.preventDefault();
      try { button.setPointerCapture(event.pointerId); } catch (_) {}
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
      if (modState[code] === 'locked' || modState[code] === 'oneshot') {
        setMod(code, 'off');
      } else {
        setMod(code, 'oneshot');
      }
      showGesture(code + (modState[code] ? ' held' : ' off'));
    }

    button.addEventListener('pointerup', function (event) {
      event.preventDefault();
      finish();
    });
    button.addEventListener('pointercancel', function () { clearTimeout(timer); });
  });

  function startRepeat(button, code) {
    ackOk(W2IN.key.tap(code));
    var timeout = setTimeout(function () {
      button.__repeat = setInterval(function () { ackOk(W2IN.key.tap(code)); }, 55);
    }, HOLD_MS);
    button.__repeatTimeout = timeout;
  }

  function stopRepeat(button) {
    clearTimeout(button.__repeatTimeout);
    clearInterval(button.__repeat);
    button.__repeatTimeout = 0;
    button.__repeat = 0;
  }

  Array.prototype.slice.call(document.querySelectorAll('[data-key]')).forEach(function (button) {
    var code = button.getAttribute('data-key');
    var repeat = button.hasAttribute('data-repeat');

    button.addEventListener('pointerdown', function (event) {
      event.preventDefault();
      try { button.setPointerCapture(event.pointerId); } catch (_) {}
      button.classList.add('active');
      if (repeat) {
        startRepeat(button, code);
        return;
      }
      keyPointers[event.pointerId] = code;
      ackOk(W2IN.key.down(code));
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
      ackOk(W2IN.key.up(held));
      releaseOneShotMods();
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
        W2IN.key.up(held);
      }
    });
  });

  // ---------- trackpad ----------

  function padPoint(event) {
    var rect = pad.getBoundingClientRect();
    return {
      x: event.clientX - rect.left,
      y: event.clientY - rect.top,
      w: rect.width,
      h: rect.height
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
      totalX: 0,
      totalY: 0,
      moved: 0,
      startTime: now(),
      mode: 'pending',
      timer: setTimeout(function () {
        if (!single || single.mode !== 'pending') return;
        single.mode = 'hold';
        leftHeld = true;
        W2IN.pointer.button('left', true);
        showGesture('left button held');
      }, HOLD_MS)
    };
  }

  function stopSingle() {
    if (single) clearTimeout(single.timer);
    single = null;
  }

  function startScroll() {
    stopSingle();
    releaseLeft();
    scrollGesture = { accX: 0, accY: 0, total: 0, sent: false, startTime: now() };
    showGesture('scroll');
  }

  function feedScroll(dx, dy) {
    if (!scrollGesture) return;
    scrollGesture.total += Math.hypot(dx, dy) / 2;
    scrollGesture.accX += dx / 2;
    scrollGesture.accY += dy / 2;
    var stepX = Math.trunc(scrollGesture.accX / SCROLL_STEP_PX);
    var stepY = Math.trunc(scrollGesture.accY / SCROLL_STEP_PX);
    if (stepX === 0 && stepY === 0) return;
    scrollGesture.accX -= stepX * SCROLL_STEP_PX;
    scrollGesture.accY -= stepY * SCROLL_STEP_PX;
    var direction = naturalScroll ? -1 : 1;
    scrollGesture.sent = true;
    ackOk(W2IN.pointer.scroll(
      stepX * SCROLL_STEP_WHEEL * direction,
      stepY * SCROLL_STEP_WHEEL * direction
    ));
    showGesture('scroll ' + (stepY !== 0 ? stepY * SCROLL_STEP_WHEEL * direction : stepX * SCROLL_STEP_WHEEL * direction));
  }

  pad.addEventListener('pointerdown', function (event) {
    event.preventDefault();
    try { pad.setPointerCapture(event.pointerId); } catch (_) {}
    var point = padPoint(event);
    pointers[event.pointerId] = { x: point.x, y: point.y };
    pad.classList.add('active');
    if (Object.keys(pointers).length === 1) startSingle(event);
    else if (Object.keys(pointers).length === 2) startScroll();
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

    single.totalX += dx;
    single.totalY += dy;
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
        now() - scrollGesture.startTime < TAP_MAX_MS;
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
            startX: p.x, startY: p.y, lastX: p.x, lastY: p.y,
            totalX: 0, totalY: 0, moved: 0, startTime: now(),
            mode: 'move', timer: 0
          };
        }
      }
    } else if (single && single.id === event.pointerId) {
      clearTimeout(single.timer);
      var mode = single.mode;
      var moved = single.moved;
      var totalX = single.totalX;
      var totalY = single.totalY;
      var duration = now() - single.startTime;
      single = null;

      if (mode === 'hold') {
        releaseLeft();
        if (!cancelled && moved < 10) {
          ackOk(W2IN.pointer.click('right'));
          showGesture('right click (long press)');
        }
      } else if (!cancelled && mode === 'pending' && duration < TAP_MAX_MS && moved <= TAP_MAX_PX) {
        ackOk(W2IN.pointer.click('left'));
        showGesture('left click');
      } else if (!cancelled && mode === 'move' && duration < FLICK_MAX_MS &&
                 Math.abs(totalY) > FLICK_MIN_PX && Math.abs(totalY) > Math.abs(totalX)) {
        ackOk(W2IN.key.tap(totalY < 0 ? 'PAGEUP' : 'PAGEDOWN'));
        showGesture(totalY < 0 ? 'flick PageUp' : 'flick PageDown');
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

  // ---------- text ----------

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

  // ---------- presets ----------

  function defaultPresets() {
    return [
      {
        id: 'vn-main',
        name: 'VN Main',
        shortcuts: [
          { label: 'Ctrl+S', type: 'chord', modifiers: ['CTRL'], code: 'S' },
          { label: 'Ctrl+L', type: 'chord', modifiers: ['CTRL'], code: 'L' },
          { label: 'Ctrl+Z', type: 'chord', modifiers: ['CTRL'], code: 'Z' },
          { label: 'Auto', type: 'key', code: 'A' },
          { label: 'Skip', type: 'key', code: 'TAB' },
          { label: 'Backlog', type: 'key', code: 'PAGEUP' },
          { label: 'Log', type: 'key', code: 'PAGEDOWN' },
          { label: 'Fullscreen', type: 'key', code: 'F11' }
        ]
      },
      {
        id: 'vn-nav',
        name: 'VN Navigation',
        shortcuts: [
          { label: 'Home', type: 'key', code: 'HOME' },
          { label: 'End', type: 'key', code: 'END' },
          { label: 'PgUp', type: 'key', code: 'PAGEUP' },
          { label: 'PgDn', type: 'key', code: 'PAGEDOWN' },
          { label: 'Alt+Tab', type: 'chord', modifiers: ['ALT'], code: 'TAB' },
          { label: 'Alt+F4', type: 'chord', modifiers: ['ALT'], code: 'F4' }
        ]
      }
    ];
  }

  function activePresetObject() {
    for (var i = 0; i < presets.length; i++) if (presets[i].id === activePreset) return presets[i];
    return presets[0] || null;
  }

  function renderShortcuts() {
    var preset = activePresetObject();
    shortcutsEl.textContent = '';
    if (!preset) return;
    preset.shortcuts.forEach(function (shortcut) {
      var button = document.createElement('button');
      button.type = 'button';
      button.textContent = shortcut.label;
      button.addEventListener('click', function () { executeShortcut(shortcut); });
      shortcutsEl.appendChild(button);
    });
  }

  function executeShortcut(shortcut) {
    if (!shortcut) return;
    if (shortcut.type === 'chord') {
      ackOk(W2IN.key.chord(shortcut.modifiers || [], shortcut.code));
      releaseOneShotMods();
    } else if (shortcut.type === 'text') {
      ackOk(W2IN.text(shortcut.text));
    } else {
      ackOk(W2IN.key.tap(shortcut.code));
      releaseOneShotMods();
    }
    showGesture(shortcut.label);
  }

  function normalizePreset(raw) {
    if (!raw || typeof raw !== 'object') throw new Error('preset must be an object');
    var list = raw.presets;
    if (!Array.isArray(list)) {
      // Accept a single preset object as a convenience.
      if (Array.isArray(raw.shortcuts)) list = [raw];
      else throw new Error('presets array is missing');
    }
    var normalized = [];
    list.slice(0, 32).forEach(function (preset, index) {
      if (!preset || typeof preset !== 'object') return;
      var id = String(preset.id || ('preset-' + index)).slice(0, 64);
      var name = String(preset.name || id).slice(0, 64);
      var shortcuts = Array.isArray(preset.shortcuts) ? preset.shortcuts : [];
      var items = [];
      shortcuts.slice(0, 64).forEach(function (shortcut) {
        if (!shortcut || typeof shortcut !== 'object') return;
        var label = String(shortcut.label || shortcut.code || 'Key').slice(0, 24);
        if (shortcut.type === 'text') {
          var text = String(shortcut.text || '').slice(0, 64);
          if (text) items.push({ label: label, type: 'text', text: text });
          return;
        }
        var code = shortcut.code;
        if (typeof code === 'number' || (typeof code === 'string' && code.length)) {
          items.push({
            label: label,
            type: shortcut.type === 'chord' ? 'chord' : 'key',
            code: code,
            modifiers: Array.isArray(shortcut.modifiers) ? shortcut.modifiers.slice(0, 4) : []
          });
        }
      });
      normalized.push({ id: id, name: name, shortcuts: items });
    });
    if (!normalized.length) throw new Error('preset list is empty');
    return normalized;
  }

  function applyPresetState(state) {
    var list = normalizePreset(state);
    presets = list;
    activePreset = state && state.activePreset ? String(state.activePreset) : list[0].id;
    if (!activePresetObject()) activePreset = list[0].id;
    renderShortcuts();
  }

  function currentPresetState() {
    return {
      format: 'w2in.presets',
      version: 1,
      activePreset: activePreset,
      presets: presets
    };
  }

  function savePresets() {
    W2IN.storage.set(PRESET_KEY, JSON.stringify(currentPresetState())).then(function () {
      showGesture('preset saved', 550);
      log('preset saved: ' + activePreset);
    }).catch(function (error) {
      log('preset save failed: ' + error.message, true);
    });
  }

  function loadPresets() {
    W2IN.storage.get(PRESET_KEY).then(function (value) {
      if (!value) {
        showGesture('no saved preset', 550);
        return;
      }
      applyPresetState(JSON.parse(value));
      showGesture('preset loaded', 550);
      log('preset loaded: ' + activePreset);
    }).catch(function (error) {
      log('preset load failed: ' + error.message, true);
    });
  }

  document.getElementById('save').addEventListener('click', savePresets);
  document.getElementById('load').addEventListener('click', loadPresets);

  document.getElementById('preset-open').addEventListener('click', function () {
    presetText.value = JSON.stringify(currentPresetState(), null, 2);
    if (typeof presetDialog.showModal === 'function') presetDialog.showModal();
  });

  document.getElementById('preset-export').addEventListener('click', function () {
    presetText.value = JSON.stringify(currentPresetState(), null, 2);
  });

  document.getElementById('preset-import').addEventListener('click', function () {
    try {
      var parsed = JSON.parse(presetText.value);
      applyPresetState(parsed);
      W2IN.storage.set(PRESET_KEY, JSON.stringify(currentPresetState()));
      showGesture('preset imported', 550);
      presetDialog.close();
    } catch (error) {
      log('preset import failed: ' + error.message, true);
      showGesture('preset import failed', 900);
    }
  });

  // ---------- reference self-test ----------

  function dispatchPointer(target, type, id, x, y) {
    target.dispatchEvent(new PointerEvent(type, {
      bubbles: true,
      cancelable: true,
      pointerId: id,
      pointerType: 'touch',
      isPrimary: true,
      clientX: x,
      clientY: y
    }));
  }

  async function vnSelfTest() {
    var failures = [];
    function check(name, ack) {
      if (ack && ack.ok === false) {
        failures.push(name + '=' + (ack.error && ack.error.code));
        log('VN test ' + name + ': FAIL', true);
      } else {
        log('VN test ' + name + ': ok');
      }
    }

    try {
      var retries = 0;
      while (W2IN.transport !== 'connected' && retries++ < 20) await sleep(500);
      if (W2IN.transport !== 'connected') {
        log('VN test aborted: TCP is not connected', true);
        return;
      }

      check('key A down', W2IN.key.down('A'));
      await sleep(100);
      check('key A up', W2IN.key.up('A'));
      check('shift down', W2IN.key.down('SHIFT'));
      check('A with shift', W2IN.key.down('A'));
      check('A up', W2IN.key.up('A'));
      check('shift up', W2IN.key.up('SHIFT'));
      check('pointer move', W2IN.pointer.move(20, 10));
      check('left click', W2IN.pointer.click('left'));
      check('drag down', W2IN.pointer.button('left', true));
      check('drag move', W2IN.pointer.move(10, 10));
      check('drag up', W2IN.pointer.button('left', false));
      check('wheel', W2IN.pointer.scroll(0, 120));
      check('text', W2IN.text('VNテスト'));

      try {
        await W2IN.storage.set('vn.selftest', 'ok');
        var value = await W2IN.storage.get('vn.selftest');
        if (value !== 'ok') failures.push('storage=' + value);
        log('VN test storage: ' + (value === 'ok' ? 'ok' : 'FAIL'), value !== 'ok');
      } catch (error) {
        failures.push('storage=' + error.message);
        log('VN test storage: FAIL ' + error.message, true);
      }

      var rect = pad.getBoundingClientRect();
      var cx = rect.left + rect.width / 2;
      var cy = rect.top + rect.height / 2;
      // Tap gesture.
      dispatchPointer(pad, 'pointerdown', 9101, cx, cy);
      await sleep(60);
      dispatchPointer(pad, 'pointerup', 9101, cx, cy);
      await sleep(120);
      // 420 ms hold then drag.
      dispatchPointer(pad, 'pointerdown', 9102, cx, cy);
      await sleep(480);
      dispatchPointer(pad, 'pointermove', 9102, cx + 16, cy + 16);
      dispatchPointer(pad, 'pointerup', 9102, cx + 16, cy + 16);
      await sleep(120);
      // Flick up.
      dispatchPointer(pad, 'pointerdown', 9103, cx, cy + 40);
      dispatchPointer(pad, 'pointermove', 9103, cx, cy - 50);
      dispatchPointer(pad, 'pointerup', 9103, cx, cy - 50);
      await sleep(120);
      // Key repeat.
      var repeatButton = document.querySelector('[data-repeat]');
      if (repeatButton) {
        var repeatRect = repeatButton.getBoundingClientRect();
        dispatchPointer(repeatButton, 'pointerdown', 9104,
          repeatRect.left + repeatRect.width / 2, repeatRect.top + repeatRect.height / 2);
        await sleep(560);
        dispatchPointer(repeatButton, 'pointerup', 9104,
          repeatRect.left + repeatRect.width / 2, repeatRect.top + repeatRect.height / 2);
      }

      W2IN.releaseAll();
      clearMods();
      releaseLeft();
      stopSingle();
      log(failures.length ? 'VN test FAILED: ' + failures.join(', ') : 'VN test PASSED',
        failures.length > 0);
    } catch (error) {
      log('VN test crashed: ' + (error && error.message ? error.message : error), true);
    }
  }

  window.runW2inVnTest = vnSelfTest;

  // ---------- session actions ----------

  document.getElementById('release').addEventListener('click', function () {
    W2IN.releaseAll();
    clearMods();
    stopSingle();
    releaseLeft();
    Object.keys(keyPointers).forEach(function (id) { delete keyPointers[id]; });
    log('released all held input');
  });

  document.getElementById('disconnect').addEventListener('click', function () {
    if (typeof disconnectDialog.showModal === 'function') disconnectDialog.showModal();
  });

  disconnectDialog.addEventListener('close', function () {
    if (disconnectDialog.returnValue !== 'confirm') return;
    releaseLeft();
    clearMods();
    ackOk(W2IN.disconnect());
    log('input session disconnect requested');
  });

  document.getElementById('help').addEventListener('click', function () {
    if (typeof helpDialog.showModal === 'function') helpDialog.showModal();
  });

  // ---------- native events ----------

  W2IN.on('ready', function (session) {
    updateTransport();
    log('session ready: proto ' + session.protocolVersion +
      ' permissions=' + (session.permissions || []).join(','));
    if (session.display) applyConfig(session.display);
  });

  W2IN.on('config', applyConfig);

  W2IN.on('transport', function (event) {
    updateTransport();
    if (event.state === 'connected') log('TCP connected');
    if (event.state === 'disconnected') {
      log('TCP disconnected' + (event.detail ? ': ' + event.detail : ''), true);
      clearMods();
      stopSingle();
      releaseLeft();
    }
  });

  W2IN.on('permissions', function (event) {
    log('permissions: ' + ((event.permissions || []).join(',') || '-'));
  });

  W2IN.on('viewport', function (viewport) {
    log('viewport: ' + viewport.widthCss + 'x' + viewport.heightCss +
      ' dpr=' + viewport.devicePixelRatio);
    resetCursor();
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

  presets = defaultPresets();
  activePreset = presets[0].id;
  renderShortcuts();
  resetCursor();
  updateTransport();
  log('VN pad loaded; web ' + (W2IN.ready ? 'ready' : 'waiting'));
})();
