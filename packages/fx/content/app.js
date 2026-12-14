/* W2IN FX Pad - functional WingRDPad-FX grid port (Beta). */
(function () {
  'use strict';

  var W2IN = window.W2IN;
  var MODEL = window.W2IN_FX_MODEL;

  var transportEl = document.getElementById('transport');
  var webEl = document.getElementById('web');
  var systemRow = document.getElementById('system-row');
  var gridEl = document.getElementById('grid');
  var overlay = document.getElementById('trackpad-overlay');
  var overlayCursor = document.getElementById('overlay-cursor');
  var textInput = document.getElementById('text');
  var logEl = document.getElementById('log');
  var presetDialog = document.getElementById('preset-dialog');
  var presetText = document.getElementById('preset-text');
  var buttonDialog = document.getElementById('button-dialog');
  var buttonTitle = document.getElementById('button-title');
  var editLabel = document.getElementById('edit-label');
  var entryEditors = document.getElementById('entry-editors');
  var disconnectDialog = document.getElementById('disconnect-dialog');
  var helpDialog = document.getElementById('help-dialog');

  var state = MODEL.createEmpty();
  var mode = null;
  var editMode = false;
  var editTarget = null;
  var leftHeld = false;
  var naturalScroll = false;
  var logLines = [];
  var modState = Object.create(null);

  var overlayGesture = null;
  var overlayScroll = { accX: 0, accY: 0 };
  var overlayCursorX = 0;
  var overlayCursorY = 0;

  var STORAGE_KEY = 'fx.grid.current';
  var HOLD_MS = 500;
  var TAP_MS = 280;
  var TAP_PX = 24;
  var SCROLL_STEP_PX = 34;
  var SCROLL_STEP_WHEEL = 120;

  var systemButtons = [
    { label: 'Esc', key: 'ESC' },
    { label: 'Tab', key: 'TAB' },
    { label: 'Enter', key: 'ENTER' },
    { label: 'Space', key: 'SPACE' },
    { label: '⌫', key: 'BACKSPACE' },
    { label: 'Del', key: 'DELETE' },
    { label: 'PgUp', key: 'PAGEUP' },
    { label: 'PgDn', key: 'PAGEDOWN' },
    { label: 'Home', key: 'HOME' },
    { label: 'End', key: 'END' },
    { label: 'Ctrl', mod: 'CTRL' },
    { label: 'Shift', mod: 'SHIFT' },
    { label: 'Alt', mod: 'ALT' },
    { label: '←', key: 'LEFT' },
    { label: '↑', key: 'UP' },
    { label: '↓', key: 'DOWN' },
    { label: '→', key: 'RIGHT' },
    { label: 'TRACK', mode: 'trackpad' },
    { label: 'SCROLL', mode: 'scroll' },
    { label: 'Preset', action: 'preset' }
  ];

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

  function ackOk(ack) {
    if (!ack || ack.ok !== false) return true;
    var code = ack.error && ack.error.code ? ack.error.code : 'error';
    if (code !== 'NOT_CONNECTED') log('input rejected: ' + code, true);
    return false;
  }

  function setPill(el, text, stateName) {
    el.textContent = text;
    el.className = 'pill' + (stateName ? ' ' + stateName : '');
  }

  function updateTransport() {
    var value = W2IN.transport || 'disconnected';
    setPill(transportEl, 'TCP: ' + value,
      value === 'connected' ? 'ok' : (value === 'connecting' ? '' : 'bad'));
    webEl.textContent = 'web: ' + (W2IN.ready ? 'ready' : 'waiting');
    webEl.className = 'pill' + (W2IN.ready ? ' ok' : '');
  }

  function applyConfig(config) {
    if (!config) return;
    naturalScroll = !!config.naturalScroll;
    document.body.classList.toggle('light', config.theme === 'light');
    log('config: layout=' + (config.keyboardLayout || 'auto') +
      ' theme=' + (config.theme || 'auto') + ' naturalScroll=' + naturalScroll);
  }

  // ---------- modifiers ----------

  function paintMods() {
    Array.prototype.slice.call(systemRow.querySelectorAll('[data-mod]')).forEach(function (button) {
      var code = button.getAttribute('data-mod');
      button.classList.toggle('active', !!modState[code]);
    });
  }

  function setMod(code, next) {
    var current = modState[code];
    if (next === 'locked' && current !== 'locked') {
      if (!current) W2IN.key.down(code);
      modState[code] = 'locked';
    } else if (next === 'oneshot' && !current) {
      W2IN.key.down(code);
      modState[code] = 'oneshot';
    } else if (next === 'off' && current) {
      W2IN.key.up(code);
      delete modState[code];
    }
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

  function clearMods() {
    Object.keys(modState).forEach(function (code) {
      W2IN.key.up(code);
      delete modState[code];
    });
    paintMods();
  }

  // ---------- system row ----------

  function buildSystemRow() {
    systemButtons.forEach(function (item) {
      var button = document.createElement('button');
      button.type = 'button';
      button.textContent = item.label;
      if (item.mod) button.setAttribute('data-mod', item.mod);
      if (item.mode) button.setAttribute('data-mode', item.mode);

      if (item.mod) {
        var timer = 0;
        var longFired = false;
        button.addEventListener('pointerdown', function (event) {
          event.preventDefault();
          longFired = false;
          timer = setTimeout(function () {
            longFired = true;
            setMod(item.mod, modState[item.mod] === 'locked' ? 'off' : 'locked');
          }, HOLD_MS);
        });
        button.addEventListener('pointerup', function () {
          clearTimeout(timer);
          if (longFired) return;
          setMod(item.mod, modState[item.mod] ? 'off' : 'oneshot');
        });
        button.addEventListener('pointercancel', function () { clearTimeout(timer); });
      } else if (item.mode) {
        button.addEventListener('click', function () { setMode(item.mode); });
      } else if (item.action === 'preset') {
        button.addEventListener('click', openPresetDialog);
      } else {
        button.addEventListener('pointerdown', function (event) {
          event.preventDefault();
          ackOk(W2IN.key.down(item.key));
        });
        button.addEventListener('pointerup', function (event) {
          event.preventDefault();
          ackOk(W2IN.key.up(item.key));
          releaseOneShotMods();
        });
        button.addEventListener('pointercancel', function () {
          W2IN.key.up(item.key);
        });
      }
      systemRow.appendChild(button);
    });
  }

  // ---------- grid ----------

  function renderGrid() {
    if (!gridEl.childElementCount) {
      for (var row = MODEL.SYSTEM_ROWS; row < MODEL.ROWS; row++) {
        for (var column = 0; column < MODEL.COLUMNS; column++) {
          var button = document.createElement('button');
          button.type = 'button';
          button.setAttribute('data-row', row);
          button.setAttribute('data-column', column);
          attachGridEvents(button, row, column);
          gridEl.appendChild(button);
        }
      }
    }
    for (var r = MODEL.SYSTEM_ROWS; r < MODEL.ROWS; r++) {
      for (var c = 0; c < MODEL.COLUMNS; c++) {
        updateGridButton(r, c);
      }
    }
  }

  function updateGridButton(row, column) {
    var button = gridEl.querySelector('[data-row="' + row + '"][data-column="' + column + '"]');
    if (!button) return;
    var data = MODEL.buttonAt(state, row, column);
    var hasEntries = data && data.entries.length;
    button.textContent = hasEntries ? (data.label || data.entries[0].label || 'Key') : '·';
    button.className = (hasEntries ? '' : 'empty') + (editMode ? ' editing' : '');
    if (data && data.entries.length > 1) {
      var count = document.createElement('span');
      count.className = 'count';
      count.textContent = String(data.entries.length);
      button.appendChild(count);
    }
    button.title = data && data.entries.length
      ? data.entries.map(function (entry) { return entry.label || entry.type; }).join(' / ')
      : '';
  }

  function attachGridEvents(button, row, column) {
    var holdTimer = 0;
    var longFired = false;
    var singleTimer = 0;
    var downAt = 0;

    button.addEventListener('pointerdown', function (event) {
      event.preventDefault();
      try { button.setPointerCapture(event.pointerId); } catch (_) {}
      longFired = false;
      downAt = now();
      holdTimer = setTimeout(function () {
        longFired = true;
        if (editMode) openEditor(row, column);
        else executeEntry(row, column, 1);
      }, HOLD_MS);
    });

    function finish(event) {
      clearTimeout(holdTimer);
      if (longFired) return;
      if (editMode) {
        openEditor(row, column);
        return;
      }
      var data = MODEL.buttonAt(state, row, column);
      if (!data || !data.entries.length) return;
      if (data.entries.length >= 3) {
        clearTimeout(singleTimer);
        singleTimer = setTimeout(function () { executeEntry(row, column, 0); }, 220);
      } else {
        executeEntry(row, column, 0);
      }
      void event;
    }

    button.addEventListener('pointerup', finish);
    button.addEventListener('pointercancel', function () {
      clearTimeout(holdTimer);
      clearTimeout(singleTimer);
    });
    button.addEventListener('dblclick', function (event) {
      event.preventDefault();
      if (editMode) return;
      clearTimeout(singleTimer);
      executeEntry(row, column, 2);
    });
    button.addEventListener('contextmenu', function (event) { event.preventDefault(); });
    void downAt;
  }

  function executeEntry(row, column, index) {
    var data = MODEL.buttonAt(state, row, column);
    if (!data || !data.entries[index]) return;
    execute(data.entries[index]);
  }

  function execute(entry) {
    if (!entry) return;
    if (entry.type === 'text') {
      ackOk(W2IN.text(entry.text));
      releaseOneShotMods();
      return;
    }
    if (entry.type === 'macro') {
      runMacro(entry.steps);
      return;
    }
    if (entry.modifiers && entry.modifiers.length) {
      ackOk(W2IN.key.chord(entry.modifiers, entry.code));
    } else {
      ackOk(W2IN.key.tap(entry.code));
    }
    releaseOneShotMods();
  }

  async function runMacro(steps) {
    for (var i = 0; i < steps.length; i++) {
      execute(steps[i]);
      await sleep(40);
    }
  }

  // ---------- editor ----------

  function buildEntryEditors() {
    for (var i = 0; i < 3; i++) {
      var row = document.createElement('div');
      row.className = 'entry-editor';
      row.setAttribute('data-index', i);
      var type = document.createElement('select');
      type.className = 'entry-type';
      type.innerHTML = '<option value="">none</option><option value="key">key</option><option value="text">text</option>';
      var value = document.createElement('input');
      value.className = 'entry-value';
      value.placeholder = 'code or text';
      value.autocomplete = 'off';
      var mods = document.createElement('input');
      mods.className = 'entry-mods';
      mods.placeholder = 'CTRL,SHIFT';
      mods.autocomplete = 'off';
      row.appendChild(type);
      row.appendChild(value);
      row.appendChild(mods);
      entryEditors.appendChild(row);
    }
  }

  function openEditor(row, column) {
    editTarget = { row: row, column: column };
    buttonTitle.textContent = 'Edit ' + row + ':' + column;
    var data = MODEL.buttonAt(state, row, column);
    editLabel.value = data ? data.label : '';
    var editors = entryEditors.querySelectorAll('.entry-editor');
    for (var i = 0; i < editors.length; i++) {
      var type = editors[i].querySelector('.entry-type');
      var value = editors[i].querySelector('.entry-value');
      var mods = editors[i].querySelector('.entry-mods');
      var entry = data && data.entries[i];
      type.value = entry ? (entry.type === 'text' ? 'text' : 'key') : '';
      value.value = entry ? (entry.type === 'text' ? entry.text : String(entry.code)) : '';
      mods.value = entry && entry.modifiers ? entry.modifiers.join(',') : '';
    }
    if (typeof buttonDialog.showModal === 'function') buttonDialog.showModal();
  }

  function saveEditor() {
    if (!editTarget) return;
    var row = editTarget.row;
    var column = editTarget.column;
    var entries = [];
    var editors = entryEditors.querySelectorAll('.entry-editor');
    for (var i = 0; i < editors.length; i++) {
      var type = editors[i].querySelector('.entry-type').value;
      var value = editors[i].querySelector('.entry-value').value.trim();
      var mods = editors[i].querySelector('.entry-mods').value.split(',').map(function (m) {
        return m.trim().toUpperCase();
      }).filter(Boolean);
      if (!type || !value) continue;
      if (type === 'text') entries.push({ type: 'text', text: value.slice(0, 64), label: value.slice(0, 24) });
      else entries.push({ type: 'key', code: value, modifiers: mods, label: value.slice(0, 24) });
    }
    MODEL.setButton(state, row, column, {
      label: editLabel.value.trim() || (entries[0] ? entries[0].label : ''),
      entries: entries
    });
    renderGrid();
    persist();
    buttonDialog.close();
  }

  document.getElementById('edit-save').addEventListener('click', saveEditor);
  document.getElementById('edit-delete').addEventListener('click', function () {
    if (!editTarget) return;
    MODEL.setButton(state, editTarget.row, editTarget.column, null);
    renderGrid();
    persist();
    buttonDialog.close();
  });

  document.getElementById('edit-toggle').addEventListener('click', function () {
    editMode = !editMode;
    this.classList.toggle('active', editMode);
    renderGrid();
  });

  // ---------- trackpad overlay ----------

  function setMode(next) {
    releaseLeft();
    mode = mode === next ? null : next;
    overlay.hidden = !mode;
    Array.prototype.slice.call(systemRow.querySelectorAll('[data-mode]')).forEach(function (button) {
      button.classList.toggle('active', button.getAttribute('data-mode') === mode);
    });
    if (!mode) releaseLeft();
    log('mode: ' + (mode || 'grid'));
  }

  function releaseLeft() {
    if (leftHeld) {
      leftHeld = false;
      W2IN.pointer.button('left', false);
    }
  }

  function overlayPoint(event) {
    var rect = overlay.getBoundingClientRect();
    return { x: event.clientX - rect.left, y: event.clientY - rect.top, w: rect.width, h: rect.height };
  }

  function overlayMoveCursor(dx, dy) {
    var rect = overlay.getBoundingClientRect();
    overlayCursorX = Math.max(8, Math.min(rect.width - 8, overlayCursorX + dx * 1.6));
    overlayCursorY = Math.max(8, Math.min(rect.height - 8, overlayCursorY + dy * 1.6));
    overlayCursor.style.left = overlayCursorX + 'px';
    overlayCursor.style.top = overlayCursorY + 'px';
  }

  overlay.addEventListener('pointerdown', function (event) {
    event.preventDefault();
    try { overlay.setPointerCapture(event.pointerId); } catch (_) {}
    var point = overlayPoint(event);
    overlayGesture = {
      id: event.pointerId,
      lastX: point.x,
      lastY: point.y,
      moved: 0,
      startTime: now(),
      timer: setTimeout(function () {
        if (!overlayGesture) return;
        leftHeld = true;
        W2IN.pointer.button('left', true);
        log('trackpad: left button held');
      }, HOLD_MS)
    };
    overlayScroll.accX = 0;
    overlayScroll.accY = 0;
    overlayCursorX = point.x;
    overlayCursorY = point.y;
    overlayCursor.style.left = point.x + 'px';
    overlayCursor.style.top = point.y + 'px';
  });

  overlay.addEventListener('pointermove', function (event) {
    if (!overlayGesture || overlayGesture.id !== event.pointerId) return;
    event.preventDefault();
    var point = overlayPoint(event);
    var dx = point.x - overlayGesture.lastX;
    var dy = point.y - overlayGesture.lastY;
    overlayGesture.lastX = point.x;
    overlayGesture.lastY = point.y;
    overlayGesture.moved += Math.hypot(dx, dy);

    if (mode === 'scroll') {
      overlayScroll.accX += dx / 2;
      overlayScroll.accY += dy / 2;
      var stepX = Math.trunc(overlayScroll.accX / SCROLL_STEP_PX);
      var stepY = Math.trunc(overlayScroll.accY / SCROLL_STEP_PX);
      if (stepX || stepY) {
        overlayScroll.accX -= stepX * SCROLL_STEP_PX;
        overlayScroll.accY -= stepY * SCROLL_STEP_PX;
        var direction = naturalScroll ? -1 : 1;
        ackOk(W2IN.pointer.scroll(
          stepX * SCROLL_STEP_WHEEL * direction,
          stepY * SCROLL_STEP_WHEEL * direction
        ));
      }
    } else if (overlayGesture.moved > 4) {
      ackOk(W2IN.pointer.move(Math.round(dx), Math.round(dy)));
      overlayMoveCursor(dx, dy);
    }
  });

  function endOverlay(event, cancelled) {
    if (!overlayGesture || overlayGesture.id !== event.pointerId) return;
    clearTimeout(overlayGesture.timer);
    var moved = overlayGesture.moved;
    var duration = now() - overlayGesture.startTime;
    var wasHeld = leftHeld;
    overlayGesture = null;
    if (wasHeld) {
      releaseLeft();
    } else if (!cancelled && mode === 'trackpad' && moved <= TAP_PX && duration < TAP_MS) {
      ackOk(W2IN.pointer.click('left'));
    }
  }

  overlay.addEventListener('pointerup', function (event) { endOverlay(event, false); });
  overlay.addEventListener('pointercancel', function (event) { endOverlay(event, true); });
  overlay.addEventListener('contextmenu', function (event) { event.preventDefault(); });

  // ---------- presets ----------

  function openPresetDialog() {
    presetText.value = JSON.stringify(MODEL.toW2inPreset(state), null, 2);
    if (typeof presetDialog.showModal === 'function') presetDialog.showModal();
  }

  document.getElementById('preset-open').addEventListener('click', openPresetDialog);
  document.getElementById('preset-export-w2in').addEventListener('click', function () {
    presetText.value = JSON.stringify(MODEL.toW2inPreset(state), null, 2);
  });
  document.getElementById('preset-export-fx').addEventListener('click', function () {
    presetText.value = JSON.stringify(MODEL.toFxShared(state), null, 2);
  });
  document.getElementById('preset-import').addEventListener('click', function () {
    try {
      state = MODEL.normalizePreset(JSON.parse(presetText.value));
      renderGrid();
      persist();
      presetDialog.close();
      log('preset imported: ' + MODEL.activePreset(state).name);
    } catch (error) {
      log('preset import failed: ' + error.message, true);
    }
  });

  function persist() {
    W2IN.storage.set(STORAGE_KEY, JSON.stringify(state)).catch(function (error) {
      log('preset save failed: ' + error.message, true);
    });
  }

  function restore() {
    W2IN.storage.get(STORAGE_KEY).then(function (value) {
      if (!value) return;
      state = MODEL.normalizePreset(JSON.parse(value));
      renderGrid();
      log('preset restored: ' + MODEL.activePreset(state).name);
    }).catch(function (error) {
      log('preset restore failed: ' + error.message, true);
    });
  }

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

  async function fxSelfTest() {
    var failures = [];
    function check(name, ack) {
      if (ack && ack.ok === false) {
        failures.push(name + '=' + (ack.error && ack.error.code));
        log('FX test ' + name + ': FAIL', true);
      } else {
        log('FX test ' + name + ': ok');
      }
    }

    try {
      var retries = 0;
      while (W2IN.transport !== 'connected' && retries++ < 20) await sleep(500);
      if (W2IN.transport !== 'connected') {
        log('FX test aborted: TCP is not connected', true);
        return;
      }

      check('key A down', W2IN.key.down('A'));
      await sleep(100);
      check('key A up', W2IN.key.up('A'));
      check('ctrl down', W2IN.key.down('CTRL'));
      check('A with ctrl', W2IN.key.down('A'));
      check('A up', W2IN.key.up('A'));
      check('ctrl up', W2IN.key.up('CTRL'));
      check('pointer move', W2IN.pointer.move(20, 10));
      check('left click', W2IN.pointer.click('left'));
      check('drag down', W2IN.pointer.button('left', true));
      check('drag move', W2IN.pointer.move(10, 10));
      check('drag up', W2IN.pointer.button('left', false));
      check('wheel', W2IN.pointer.scroll(0, 120));
      check('text', W2IN.text('FXテスト'));

      try {
        await W2IN.storage.set('fx.selftest', 'ok');
        var value = await W2IN.storage.get('fx.selftest');
        if (value !== 'ok') failures.push('storage=' + value);
        log('FX test storage: ' + (value === 'ok' ? 'ok' : 'FAIL'), value !== 'ok');
      } catch (error) {
        failures.push('storage=' + error.message);
        log('FX test storage: FAIL ' + error.message, true);
      }

      // Exercise the package's own grid model and entry dispatch.
      MODEL.setEntry(state, 2, 0, 0, { type: 'key', code: 'A', label: 'A' });
      MODEL.setEntry(state, 2, 0, 1, { type: 'key', code: 'B', label: 'B' });
      if (!MODEL.buttonAt(state, 2, 0) || MODEL.buttonAt(state, 2, 0).entries.length !== 2) {
        failures.push('grid-model');
      }
      executeEntry(2, 0, 0);
      executeEntry(2, 0, 1);

      // Exercise the trackpad overlay in both modes.
      setMode('trackpad');
      var rect = overlay.getBoundingClientRect();
      var cx = rect.left + rect.width / 2;
      var cy = rect.top + rect.height / 2;
      dispatchPointer(overlay, 'pointerdown', 9201, cx, cy);
      dispatchPointer(overlay, 'pointerup', 9201, cx, cy);
      await sleep(120);
      dispatchPointer(overlay, 'pointerdown', 9202, cx, cy);
      dispatchPointer(overlay, 'pointermove', 9202, cx + 20, cy + 12);
      dispatchPointer(overlay, 'pointerup', 9202, cx + 20, cy + 12);
      await sleep(120);
      dispatchPointer(overlay, 'pointerdown', 9203, cx, cy);
      await sleep(520);
      dispatchPointer(overlay, 'pointermove', 9203, cx + 16, cy + 16);
      dispatchPointer(overlay, 'pointerup', 9203, cx + 16, cy + 16);
      await sleep(120);
      setMode('scroll');
      dispatchPointer(overlay, 'pointerdown', 9204, cx, cy);
      dispatchPointer(overlay, 'pointermove', 9204, cx, cy + 80);
      dispatchPointer(overlay, 'pointerup', 9204, cx, cy + 80);
      await sleep(120);
      setMode(null);

      W2IN.releaseAll();
      clearMods();
      releaseLeft();
      log(failures.length ? 'FX test FAILED: ' + failures.join(', ') : 'FX test PASSED',
        failures.length > 0);
    } catch (error) {
      log('FX test crashed: ' + (error && error.message ? error.message : error), true);
    }
  }

  window.runW2inFxTest = fxSelfTest;

  async function networkProbe() {
    var targets = [
      { name: 'external', url: 'https://example.com/' },
      { name: 'loopback-input', url: 'http://127.0.0.1:3390/' },
      { name: 'reserved-manifest', url: location.origin + '/manifest.json' },
      { name: 'runtime-metadata', url: location.origin + '/.w2in/manifest.json' }
    ];
    for (var i = 0; i < targets.length; i++) {
      try {
        await fetch(targets[i].url, { mode: 'no-cors', cache: 'no-store' });
        log('NETWORK ' + targets[i].name + ': FULFILLED');
      } catch (error) {
        log('NETWORK ' + targets[i].name + ': BLOCKED ' + (error && error.name));
      }
    }
    await new Promise(function (resolve) {
      var socket;
      try {
        socket = new WebSocket('ws://127.0.0.1:3390/');
      } catch (error) {
        log('WEBSOCKET: BLOCKED ' + (error && error.name));
        resolve();
        return;
      }
      var done = false;
      function finish(text) {
        if (done) return;
        done = true;
        log(text);
        try { socket.close(); } catch (_) {}
        resolve();
      }
      socket.onopen = function () { finish('WEBSOCKET: OPENED'); };
      socket.onerror = function () { finish('WEBSOCKET: BLOCKED'); };
      setTimeout(function () { finish('WEBSOCKET: TIMEOUT'); }, 1500);
    });
  }

  window.runW2inNetworkProbe = networkProbe;

  // ---------- text and session ----------

  document.getElementById('send-text').addEventListener('click', function () {
    var value = textInput.value;
    if (!value) return;
    if (ackOk(W2IN.text(value))) textInput.value = '';
    textInput.focus();
  });

  textInput.addEventListener('keydown', function (event) {
    if (event.key === 'Enter') {
      event.preventDefault();
      document.getElementById('send-text').click();
    }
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
    restore();
  });

  W2IN.on('config', applyConfig);
  W2IN.on('transport', function (event) {
    updateTransport();
    if (event.state === 'disconnected') {
      clearMods();
      releaseLeft();
    }
  });
  W2IN.on('permissions', function (event) {
    log('permissions: ' + ((event.permissions || []).join(',') || '-'));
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
      releaseLeft();
      W2IN.releaseAll();
    }
  });

  buildSystemRow();
  buildEntryEditors();
  renderGrid();
  overlayCursorX = 120;
  overlayCursorY = 120;
  updateTransport();
  log('FX pad loaded; web ' + (W2IN.ready ? 'ready' : 'waiting'));
})();
