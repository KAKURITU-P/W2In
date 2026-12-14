/* W2IN FX Pad - functional parity port of WingRDPad-FX (Beta). */
(function () {
  'use strict';

  var W2IN = window.W2IN;
  var MODEL = window.W2IN_FX_MODEL;

  var STRINGS = {
    en: {
      preset: 'Preset', edit: 'Edit', help: 'Help', disc: 'Disc', send: 'Send',
      newPreset: 'New', rename: 'Rename', delete: 'Delete', close: 'Close',
      ok: 'OK', cancel: 'Cancel', save: 'Save',
      assignTitle: 'Edit component', label: 'Label', slot: 'Slot {0}',
      kindNone: 'None', kindText: 'Text', kindSystem: 'System key',
      textValue: 'A-Z / 0-9', systemValue: 'System key',
      exportBackup: 'Export backup', exportSelected: 'Export selected',
      importJson: 'Import', saveFile: 'Save file', openFile: 'Open file',
      presetTitle: 'FX preset JSON', nameTitle: 'Preset name', confirmTitle: 'Confirm',
      deletePreset: 'Delete preset "{0}"?', lastPreset: 'At least one preset is required.',
      nameRequired: 'A name is required.', nameExists: 'That name already exists.',
      saved: 'Saved', loaded: 'Loaded', imported: 'JSON imported',
      invalidJson: 'Invalid JSON: {0}', copied: 'Copied', copyFailed: 'Clipboard is not available',
      fileSaved: 'File saved', fileOpened: 'File opened', fileCancelled: 'File operation cancelled',
      docFailed: 'File operation failed: {0}', noConnection: 'WingRDP is not connected',
      palette: 'Parts', keyPart: 'Key {0}x{1}', trackpadPart: 'Trackpad',
      trackpadScrollPart: 'Trackpad + scroll', editHint: 'Edit mode: drag to move, tap to assign.',
      textPlaceholder: 'Text entry (BMP, 64 chars)'
    },
    ja: {
      preset: 'プリセット', edit: '編集', help: 'ヘルプ', disc: '切断', send: '送信',
      newPreset: '新規', rename: '名前変更', delete: '削除', close: '閉じる',
      ok: 'OK', cancel: 'キャンセル', save: '保存',
      assignTitle: '部品を編集', label: 'ラベル', slot: 'スロット {0}',
      kindNone: 'なし', kindText: 'テキスト', kindSystem: 'システムキー',
      textValue: 'A-Z / 0-9', systemValue: 'システムキー',
      exportBackup: 'バックアップ出力', exportSelected: '選択中を出力',
      importJson: '取込', saveFile: 'ファイル保存', openFile: 'ファイルを開く',
      presetTitle: 'FX プリセット JSON', nameTitle: 'プリセット名', confirmTitle: '確認',
      deletePreset: 'プリセット「{0}」を削除しますか？', lastPreset: 'プリセットは最低1つ必要です。',
      nameRequired: '名前を入力してください。', nameExists: '同じ名前が既にあります。',
      saved: '保存しました', loaded: '読み込みました', imported: 'JSON を取り込みました',
      invalidJson: 'JSON が不正です: {0}', copied: 'コピーしました', copyFailed: 'クリップボードを利用できません',
      fileSaved: 'ファイルを保存しました', fileOpened: 'ファイルを開きました', fileCancelled: 'ファイル操作をキャンセルしました',
      docFailed: 'ファイル操作に失敗しました: {0}', noConnection: 'WingRDP に接続されていません',
      palette: '部品', keyPart: 'キー {0}x{1}', trackpadPart: 'トラックパッド',
      trackpadScrollPart: 'トラックパッド + スクロール', editHint: '編集モード: ドラッグで移動、タップで割当。',
      textPlaceholder: 'テキスト入力（BMP・64文字）'
    }
  };

  var SYSTEM_LABELS = {
    en: {
      enter: 'Enter', space: 'Space', esc: 'Esc', tab: 'Tab', backspace: 'Backspace',
      delete: 'Delete', f1: 'F1', f2: 'F2', f3: 'F3', f4: 'F4', f5: 'F5', f6: 'F6',
      f7: 'F7', f8: 'F8', f9: 'F9', f10: 'F10', f11: 'F11', f12: 'F12',
      arrow_up: '↑', arrow_down: '↓', arrow_left: '←', arrow_right: '→',
      page_up: 'PageUp', page_down: 'PageDown', home: 'Home', end: 'End',
      ctrl: 'Ctrl', shift: 'Shift', alt: 'Alt', left_click: 'Left click',
      right_click: 'Right click', wheel_up: 'Wheel up', wheel_down: 'Wheel down'
    },
    ja: {
      enter: 'Enter', space: 'Space', esc: 'Esc', tab: 'Tab', backspace: 'Backspace',
      delete: 'Delete', f1: 'F1', f2: 'F2', f3: 'F3', f4: 'F4', f5: 'F5', f6: 'F6',
      f7: 'F7', f8: 'F8', f9: 'F9', f10: 'F10', f11: 'F11', f12: 'F12',
      arrow_up: '↑', arrow_down: '↓', arrow_left: '←', arrow_right: '→',
      page_up: 'PageUp', page_down: 'PageDown', home: 'Home', end: 'End',
      ctrl: 'Ctrl', shift: 'Shift', alt: 'Alt', left_click: '左クリック',
      right_click: '右クリック', wheel_up: 'ホイール上', wheel_down: 'ホイール下'
    }
  };

  var SYSTEM_ROW = [
    'esc', 'tab', 'enter', 'space', 'backspace', 'delete', 'page_up', 'page_down',
    'home', 'end', 'ctrl', 'shift', 'alt', 'arrow_left', 'arrow_up', 'arrow_down',
    'arrow_right', 'f1', 'f2', 'f3'
  ];

  var lang = detectLanguage();
  var state = MODEL.defaultState();
  var editMode = false;
  var selectedIndex = -1;
  var connection = 'disconnected';
  var naturalScroll = false;
  var scrollInertia = false;
  var cursorSensitivity = 1.0;
  var scrollFactor = 1.5;
  var flingToken = 0;
  var modState = Object.create(null);
  var logLines = [];
  var nameCallback = null;
  var confirmCallback = null;
  var gridMetrics = { cellW: 1, cellH: 1 };

  var el = {
    dot: null,
    transport: document.getElementById('transport'),
    web: document.getElementById('web'),
    systemRow: document.getElementById('system-row'),
    grid: document.getElementById('grid'),
    gridWrap: document.getElementById('grid-wrap'),
    palette: document.getElementById('palette'),
    toolbar: document.getElementById('edit-toolbar'),
    presetSelect: document.getElementById('preset-select'),
    presetNew: document.getElementById('preset-new'),
    presetRename: document.getElementById('preset-rename'),
    presetDelete: document.getElementById('preset-delete'),
    editToggle: document.getElementById('edit-toggle'),
    presetOpen: document.getElementById('preset-open'),
    help: document.getElementById('help'),
    disconnect: document.getElementById('disconnect'),
    text: document.getElementById('text'),
    sendText: document.getElementById('send-text'),
    log: document.getElementById('log'),
    assignDialog: document.getElementById('assign-dialog'),
    assignTitle: document.getElementById('assign-title'),
    assignLabel: document.getElementById('assign-label'),
    assignEntries: document.getElementById('assign-entries'),
    assignSave: document.getElementById('assign-save'),
    assignDelete: document.getElementById('assign-delete'),
    presetDialog: document.getElementById('preset-dialog'),
    presetText: document.getElementById('preset-text'),
    presetExportBackup: document.getElementById('preset-export-backup'),
    presetExportSelected: document.getElementById('preset-export-selected'),
    presetImport: document.getElementById('preset-import'),
    presetCopy: document.getElementById('preset-copy'),
    presetSaveFile: document.getElementById('preset-save-file'),
    presetOpenFile: document.getElementById('preset-open-file'),
    nameDialog: document.getElementById('name-dialog'),
    nameTitle: document.getElementById('name-title'),
    nameInput: document.getElementById('name-input'),
    nameOk: document.getElementById('name-ok'),
    nameCancel: document.getElementById('name-cancel'),
    confirmDialog: document.getElementById('confirm-dialog'),
    confirmTitle: document.getElementById('confirm-title'),
    confirmMessage: document.getElementById('confirm-message'),
    confirmYes: document.getElementById('confirm-yes'),
    confirmNo: document.getElementById('confirm-no'),
    disconnectDialog: document.getElementById('disconnect-dialog'),
    helpDialog: document.getElementById('help-dialog')
  };

  function sleep(ms) {
    return new Promise(function (resolve) { setTimeout(resolve, ms); });
  }

  function detectLanguage() {
    return String(navigator.language || '').toLowerCase().indexOf('ja') === 0 ? 'ja' : 'en';
  }

  function t(key) {
    return (STRINGS[lang] && STRINGS[lang][key]) || STRINGS.en[key] || key;
  }

  function fmt(template, values) {
    return String(template).replace(/\{(\d+)\}/g, function (_, index) {
      return values[Number(index)] == null ? '' : String(values[Number(index)]);
    });
  }

  function systemLabel(id) {
    return (SYSTEM_LABELS[lang] && SYSTEM_LABELS[lang][id]) || SYSTEM_LABELS.en[id] || id;
  }

  function log(line, isError) {
    var text = String(line);
    logLines.push(text);
    while (logLines.length > 4) logLines.shift();
    el.log.textContent = logLines.join('\n');
    el.log.className = 'log' + (isError ? ' err' : '');
    try {
      if (window.W2INNative && window.W2INNative.log) window.W2INNative.log(text);
    } catch (_) {
    }
  }

  function ackOk(ack, quiet) {
    if (!ack || ack.ok !== false) return true;
    var code = ack.error && ack.error.code ? ack.error.code : 'error';
    if (!quiet && code !== 'NOT_CONNECTED') log('input rejected: ' + code, true);
    return false;
  }

  function haptic(effect, quiet) {
    ackOk(W2IN.haptic.play(effect), quiet);
  }

  function setPill(node, text, stateName) {
    node.textContent = text;
    node.className = 'pill' + (stateName ? ' ' + stateName : '');
  }

  function updateTransport() {
    var value = W2IN.transport || 'disconnected';
    setPill(el.transport, 'TCP: ' + value,
      value === 'connected' ? 'ok' : (value === 'connecting' ? '' : 'bad'));
    el.web.textContent = 'web: ' + (W2IN.ready ? 'ready' : 'waiting');
    el.web.className = 'pill' + (W2IN.ready ? ' ok' : '');
  }

  function applyConfig(config) {
    if (!config) return;
    naturalScroll = !!config.naturalScroll;
    scrollInertia = !!config.scrollInertia;
    if (typeof config.cursorSpeed === 'number') {
      cursorSensitivity = Math.max(0.5, Math.min(3, config.cursorSpeed));
    }
    if (typeof config.scrollSpeed === 'number') {
      scrollFactor = 1.5 * Math.max(0.5, Math.min(3, config.scrollSpeed));
    }
    // WingRDPad-FX 1.0.1 has no night resources; keep its light Canvas palette.
    if (config.uiLanguage) {
      var next = String(config.uiLanguage).toLowerCase().indexOf('ja') === 0 ? 'ja' : 'en';
      if (next !== lang) {
        lang = next;
        renderAll();
      }
    }
    log('config: layout=' + (config.keyboardLayout || 'auto') +
      ' theme=' + (config.theme || 'auto') + ' naturalScroll=' + naturalScroll);
  }

  // ---------- entries and sending ----------

  function entriesSummary(comp) {
    if (!comp || !comp.entries.length) return '';
    return comp.entries.map(function (entry) {
      return entry.kind === 'text' ? entry.value : systemLabel(entry.value);
    }).join('+');
  }

  function resolveEntries(entries) {
    var resolved = [];
    entries.forEach(function (entry) {
      if (entry.kind === 'text') {
        var ch = String(entry.value || '').charAt(0).toUpperCase();
        var sc = MODEL.TEXT_SCANCODES[ch];
        if (sc) resolved.push({ sc: sc, ext: false, mouse: null });
      } else if (entry.kind === 'system') {
        var key = MODEL.SYSTEM_SCANCODES[entry.value];
        if (!key) return;
        resolved.push({
          sc: key.code || 0,
          ext: !!key.extended,
          mouse: key.mouse || (key.wheel ? (key.wheel > 0 ? 'wheel_up' : 'wheel_down') : null)
        });
      }
    });
    return resolved;
  }

  function sendEntries(entries) {
    var resolved = resolveEntries(entries || []);
    if (!resolved.length) return;
    var modifierCodes = [0x1D, 0x2A, 0x38];
    var modifiers = resolved.filter(function (item) {
      return item.mouse == null && modifierCodes.indexOf(item.sc) >= 0;
    });
    var ordinary = resolved.filter(function (item) { return modifiers.indexOf(item) < 0; });

    modifiers.forEach(function (item) { W2IN.key.down(item.sc); });
    ordinary.forEach(function (item) {
      if (item.mouse === 'left' || item.mouse === 'right') {
        W2IN.pointer.click(item.mouse);
      } else if (item.mouse === 'wheel_up') {
        W2IN.pointer.scroll(0, 120);
      } else if (item.mouse === 'wheel_down') {
        W2IN.pointer.scroll(0, -120);
      } else if (item.sc > 0) {
        W2IN.key.down(item.sc);
        W2IN.key.up(item.sc);
      }
    });
    modifiers.slice().reverse().forEach(function (item) { W2IN.key.up(item.sc); });
  }

  // ---------- system row ----------

  function buildSystemRow() {
    SYSTEM_ROW.forEach(function (id) {
      var button = document.createElement('button');
      button.type = 'button';
      button.textContent = systemLabel(id);
      button.setAttribute('data-system', id);
      if (['ctrl', 'shift', 'alt'].indexOf(id) >= 0) {
        var timer = 0;
        var longFired = false;
        button.addEventListener('pointerdown', function (event) {
          event.preventDefault();
          longFired = false;
          timer = setTimeout(function () {
            longFired = true;
            setMod(id, modState[id] === 'locked' ? 'off' : 'locked');
          }, 500);
        });
        button.addEventListener('pointerup', function () {
          clearTimeout(timer);
          if (!longFired) setMod(id, modState[id] ? 'off' : 'oneshot');
        });
        button.addEventListener('pointercancel', function () { clearTimeout(timer); });
      } else {
        var key = MODEL.SYSTEM_SCANCODES[id];
        if (key && key.code) {
          button.addEventListener('pointerdown', function (event) {
            event.preventDefault();
            W2IN.key.down(key.code);
            haptic('tap', true);
          });
          button.addEventListener('pointerup', function (event) {
            event.preventDefault();
            W2IN.key.up(key.code);
            releaseOneShotMods();
          });
          button.addEventListener('pointercancel', function () { W2IN.key.up(key.code); });
        }
      }
      el.systemRow.appendChild(button);
    });
    paintMods();
  }

  function setMod(id, next) {
    var code = MODEL.SYSTEM_SCANCODES[id].code;
    var current = modState[id];
    if (next === 'locked' && current !== 'locked') {
      if (!current) W2IN.key.down(code);
      modState[id] = 'locked';
    } else if (next === 'oneshot' && !current) {
      W2IN.key.down(code);
      modState[id] = 'oneshot';
    } else if (next === 'off' && current) {
      W2IN.key.up(code);
      delete modState[id];
    }
    paintMods();
  }

  function paintMods() {
    Array.prototype.slice.call(el.systemRow.querySelectorAll('[data-system]')).forEach(function (button) {
      var id = button.getAttribute('data-system');
      button.classList.toggle('active', !!modState[id]);
    });
  }

  function releaseOneShotMods() {
    Object.keys(modState).forEach(function (id) {
      if (modState[id] === 'oneshot') {
        W2IN.key.up(MODEL.SYSTEM_SCANCODES[id].code);
        delete modState[id];
      }
    });
    paintMods();
  }

  function clearMods() {
    Object.keys(modState).forEach(function (id) {
      W2IN.key.up(MODEL.SYSTEM_SCANCODES[id].code);
      delete modState[id];
    });
    paintMods();
  }

  // ---------- grid rendering ----------

  function updateGridMetrics() {
    var rect = el.grid.getBoundingClientRect();
    gridMetrics.cellW = rect.width / MODEL.COLUMNS;
    gridMetrics.cellH = rect.height / (MODEL.ROWS - MODEL.SYSTEM_ROWS);
  }

  function renderGrid() {
    updateGridMetrics();
    el.grid.textContent = '';
    var comps = MODEL.activeComps(state);
    comps.forEach(function (comp, index) {
      var node;
      if (comp.type === 'key') {
        node = document.createElement('button');
        node.type = 'button';
        node.textContent = comp.label || entriesSummary(comp) || 'Key';
        if (comp.entries.length > 1) {
          var count = document.createElement('span');
          count.className = 'count';
          count.textContent = String(comp.entries.length);
          node.appendChild(count);
        }
        node.addEventListener('click', function (event) {
          if (editMode) return;
          event.preventDefault();
          sendEntries(comp.entries);
          releaseOneShotMods();
          haptic('tap', true);
        });
      } else {
        node = document.createElement('div');
        node.className = 'comp trackpad';
        node.textContent = comp.type === 'trackpad-scroll' ? 'TRACKPAD + SCROLL' : 'TRACKPAD';
        var taps = document.createElement('div');
        taps.className = 'tap-strip';
        taps.innerHTML = '<span>L</span><span>R</span>';
        node.appendChild(taps);
        if (comp.type === 'trackpad-scroll') {
          var strip = document.createElement('div');
          strip.className = 'scroll-strip';
          node.appendChild(strip);
        }
        if (!editMode) attachTrackpad(node, comp);
      }
      node.classList.add('comp');
      if (comp.type === 'key') node.classList.add('key');
      node.style.gridColumn = (comp.x + 1) + ' / span ' + comp.w;
      node.style.gridRow = (comp.y - MODEL.SYSTEM_ROWS + 1) + ' / span ' + comp.h;
      if (editMode) {
        node.classList.add('editing');
        attachEditDrag(node, index);
      }
      el.grid.appendChild(node);
    });
  }

  // ---------- trackpad ----------

  function attachTrackpad(node, comp) {
    var pointers = Object.create(null);
    var gesture = null;
    var tapHeld = null;
    var leftHeld = false;

    function releaseLeft() {
      if (!leftHeld) return;
      leftHeld = false;
      W2IN.pointer.button('left', false);
    }

    function startFling(initial) {
      var velocity = initial;
      var token = ++flingToken;
      function step() {
        if (token !== flingToken) return;
        velocity *= 0.92;
        if (Math.abs(velocity) < 1) return;
        W2IN.pointer.scroll(0, Math.round(velocity));
        requestAnimationFrame(step);
      }
      requestAnimationFrame(step);
    }

    function rect() { return node.getBoundingClientRect(); }

    function local(event) {
      var r = rect();
      return { x: event.clientX - r.left, y: event.clientY - r.top, w: r.width, h: r.height };
    }

    function stripTop() { return rect().height * 0.82; }

    function startMove(id, x, y) {
      gesture = {
        mode: 'move', id: id, lastX: x, lastY: y,
        startTime: performance.now(), totalDist: 0, longFired: false,
        longTimer: setTimeout(function () {
          if (!gesture || gesture.id !== id || gesture.mode !== 'move') return;
          if (gesture.totalDist >= 24) return;
          gesture.longFired = true;
          leftHeld = true;
          W2IN.pointer.button('left', true);
          haptic('long-press');
        }, 500)
      };
    }

    node.addEventListener('pointerdown', function (event) {
      event.preventDefault();
      event.stopPropagation();
      flingToken++;
      try { node.setPointerCapture(event.pointerId); } catch (_) {}
      var p = local(event);
      pointers[event.pointerId] = { x: p.x, y: p.y };
      var ids = Object.keys(pointers).map(Number);

      if (p.y >= stripTop()) {
        tapHeld = p.x < rect().width / 2 ? 'left' : 'right';
        W2IN.pointer.button(tapHeld, true);
        var spans = node.querySelectorAll('.tap-strip span');
        if (spans.length === 2) spans[tapHeld === 'left' ? 0 : 1].classList.add('pressed');
        return;
      }

      if (comp.type === 'trackpad-scroll' && p.x >= rect().width * 0.82) {
        gesture = { mode: 'strip', id: event.pointerId, lastY: p.y };
        return;
      }

      if (ids.length === 1) {
        startMove(event.pointerId, p.x, p.y);
      } else if (ids.length === 2) {
        if (gesture && gesture.longTimer) clearTimeout(gesture.longTimer);
        var a = ids[0];
        var b = ids[1];
        gesture = {
          mode: 'scroll', a: a, b: b,
          lastAX: pointers[a].x, lastAY: pointers[a].y,
          lastBX: pointers[b].x, lastBY: pointers[b].y,
          startTime: performance.now(), totalDist: 0, sent: false
        };
      }
    });

    node.addEventListener('pointermove', function (event) {
      var pointer = pointers[event.pointerId];
      if (!pointer || !gesture) return;
      event.preventDefault();
      event.stopPropagation();
      var p = local(event);
      var dx = p.x - pointer.x;
      var dy = p.y - pointer.y;
      pointer.x = p.x;
      pointer.y = p.y;

      if (gesture.mode === 'strip') {
        if (gesture.id !== event.pointerId) return;
        var raw = p.y - gesture.lastY;
        gesture.lastY = p.y;
        var direction = naturalScroll ? -1 : 1;
        var wheel = Math.trunc(raw * scrollFactor * direction);
        if (wheel) W2IN.pointer.scroll(0, wheel);
        return;
      }

      if (gesture.mode === 'scroll') {
        var a = pointers[gesture.a];
        var b = pointers[gesture.b];
        if (!a || !b) return;
        var midX = (a.x + b.x) / 2;
        var midY = (a.y + b.y) / 2;
        var prevX = (gesture.lastAX + gesture.lastBX) / 2;
        var prevY = (gesture.lastAY + gesture.lastBY) / 2;
        gesture.lastAX = a.x; gesture.lastAY = a.y;
        gesture.lastBX = b.x; gesture.lastBY = b.y;
        var direction = naturalScroll ? -1 : 1;
        var sx = Math.trunc((midX - prevX) * scrollFactor * direction);
        var sy = Math.trunc((midY - prevY) * scrollFactor * direction);
        gesture.totalDist += Math.hypot(dx, dy);
        if (sx || sy) {
          gesture.sent = true;
          gesture.lastSy = sy;
          W2IN.pointer.scroll(sx, sy);
        }
        return;
      }

      if (gesture.id !== event.pointerId) return;
      gesture.totalDist += Math.hypot(dx, dy);
      W2IN.pointer.move(
        Math.round(dx * cursorSensitivity),
        Math.round(dy * cursorSensitivity)
      );
    });

    function finish(event, cancelled) {
      event.preventDefault();
      event.stopPropagation();
      if (tapHeld) {
        W2IN.pointer.button(tapHeld, false);
        var spans = node.querySelectorAll('.tap-strip span');
        if (spans.length === 2) {
          spans[0].classList.remove('pressed');
          spans[1].classList.remove('pressed');
        }
        tapHeld = null;
        delete pointers[event.pointerId];
        return;
      }
      delete pointers[event.pointerId];
      if (!gesture) return;

      if (gesture.mode === 'strip') {
        gesture = null;
        return;
      }

      if (gesture.mode === 'scroll') {
        var wasTap = !gesture.sent && gesture.totalDist < 24 &&
          performance.now() - gesture.startTime < 280;
        if (wasTap && !cancelled) {
          W2IN.pointer.click('right');
          haptic('tap');
        } else if (scrollInertia && gesture.sent && gesture.lastSy) {
          startFling(gesture.lastSy);
        }
        var remaining = Object.keys(pointers).map(Number)[0];
        if (remaining != null) {
          startMove(remaining, pointers[remaining].x, pointers[remaining].y);
        } else {
          gesture = null;
        }
        return;
      }

      if (gesture.id !== event.pointerId) return;
      clearTimeout(gesture.longTimer);
      var tapped = !cancelled && !gesture.longFired &&
        gesture.totalDist < 24 &&
        performance.now() - gesture.startTime < 280;
      releaseLeft();
      if (tapped) {
        W2IN.pointer.click('left');
        haptic('tap');
      }
      gesture = null;
    }

    node.addEventListener('pointerup', function (event) { finish(event, false); });
    node.addEventListener('pointercancel', function (event) { finish(event, true); });
    node.addEventListener('contextmenu', function (event) { event.preventDefault(); });
    void comp;
  }

  // ---------- edit drag ----------

  function attachEditDrag(node, index) {
    var info = null;
    node.addEventListener('pointerdown', function (event) {
      event.preventDefault();
      event.stopPropagation();
      try { node.setPointerCapture(event.pointerId); } catch (_) {}
      info = {
        index: index,
        id: event.pointerId,
        startX: event.clientX,
        startY: event.clientY,
        moved: false
      };
      node.classList.add('dragging');
    });
    node.addEventListener('pointermove', function (event) {
      if (!info || info.id !== event.pointerId) return;
      if (!info.moved && Math.hypot(event.clientX - info.startX, event.clientY - info.startY) < 10) return;
      info.moved = true;
      var dx = Math.round((event.clientX - info.startX) / Math.max(1, gridMetrics.cellW));
      var dy = Math.round((event.clientY - info.startY) / Math.max(1, gridMetrics.cellH));
      var comp = MODEL.activeComps(state)[info.index];
      if (!comp) return;
      var nextX = Math.max(0, Math.min(MODEL.COLUMNS - comp.w, comp.x + dx));
      var nextY = Math.max(MODEL.SYSTEM_ROWS, Math.min(MODEL.ROWS - comp.h, comp.y + dy));
      // Upstream snaps an overlapping drag to the nearest free cell while moving.
      var snapped = MODEL.nearestFreePosition(state, comp.w, comp.h, nextX, nextY, info.index);
      if (!snapped) snapped = { x: nextX, y: nextY };
      node.style.gridColumn = (snapped.x + 1) + ' / span ' + comp.w;
      node.style.gridRow = (snapped.y - MODEL.SYSTEM_ROWS + 1) + ' / span ' + comp.h;
      info.previewX = snapped.x;
      info.previewY = snapped.y;
    });
    node.addEventListener('pointerup', function (event) {
      if (!info || info.id !== event.pointerId) return;
      node.classList.remove('dragging');
      var current = info;
      info = null;
      if (current.moved && current.previewX != null) {
        if (!MODEL.moveComp(state, current.index, current.previewX, current.previewY)) {
          // Upstream snaps an overlapping drop to the nearest free position.
          var comp = MODEL.activeComps(state)[current.index];
          var snapped = comp && MODEL.nearestFreePosition(
            state,
            comp.w,
            comp.h,
            current.previewX,
            current.previewY,
            current.index,
          );
          if (snapped && MODEL.moveComp(state, current.index, snapped.x, snapped.y)) {
            log('snapped to nearest free position');
          } else {
            log('cannot move: no free position', true);
          }
        }
        renderGrid();
        persist();
      } else {
        openAssign(current.index);
      }
    });
    node.addEventListener('pointercancel', function () {
      node.classList.remove('dragging');
      info = null;
    });
  }

  // ---------- palette ----------

  function renderPalette() {
    el.palette.textContent = '';
    MODEL.PALETTE.forEach(function (item) {
      var button = document.createElement('button');
      button.type = 'button';
      button.textContent = item.type === 'key'
        ? fmt(t('keyPart'), [item.w, item.h])
        : (item.type === 'trackpad' ? t('trackpadPart') : t('trackpadScrollPart'));
      button.addEventListener('pointerdown', function (event) {
        event.preventDefault();
        var ghost = document.createElement('div');
        ghost.className = 'palette-ghost';
        ghost.textContent = button.textContent;
        document.body.appendChild(ghost);
        function move(e) {
          ghost.style.left = e.clientX + 'px';
          ghost.style.top = e.clientY + 'px';
        }
        function up(e) {
          document.removeEventListener('pointermove', move);
          document.removeEventListener('pointerup', up);
          document.removeEventListener('pointercancel', up);
          ghost.remove();
          var rect = el.grid.getBoundingClientRect();
          if (e.clientX < rect.left || e.clientX > rect.right ||
              e.clientY < rect.top || e.clientY > rect.bottom) return;
          var x = Math.floor((e.clientX - rect.left) / Math.max(1, gridMetrics.cellW));
          var y = MODEL.SYSTEM_ROWS +
            Math.floor((e.clientY - rect.top) / Math.max(1, gridMetrics.cellH));
          var comp = MODEL.normalizeComp({
            type: item.type,
            label: item.type === 'key' ? 'Key' : 'TRACKPAD',
            x: x, y: y, w: item.w, h: item.h,
            entries: []
          });
          if (!comp || !MODEL.addComp(state, comp)) {
            var position = MODEL.nextFreePosition(state, item.w, item.h);
            if (!position) {
              log('no free space for this part', true);
              return;
            }
            comp = MODEL.normalizeComp({
              type: item.type,
              label: item.type === 'key' ? 'Key' : 'TRACKPAD',
              x: position.x, y: position.y, w: item.w, h: item.h,
              entries: []
            });
            if (!MODEL.addComp(state, comp)) return;
          }
          persist();
          renderGrid();
          haptic('tap', true);
        }
        move(event);
        document.addEventListener('pointermove', move);
        document.addEventListener('pointerup', up);
        document.addEventListener('pointercancel', up);
      });
      el.palette.appendChild(button);
    });
  }

  // ---------- assign dialog ----------

  function buildAssignEditors() {
    for (var i = 0; i < MODEL.MAX_ENTRIES; i++) {
      var row = document.createElement('div');
      row.className = 'entry-editor';
      row.setAttribute('data-index', i);
      var kind = document.createElement('select');
      kind.className = 'entry-kind';
      kind.innerHTML = '<option value="">' + t('kindNone') + '</option>' +
        '<option value="text">' + t('kindText') + '</option>' +
        '<option value="system">' + t('kindSystem') + '</option>';
      var text = document.createElement('input');
      text.className = 'entry-text';
      text.maxLength = 3;
      text.placeholder = t('textValue');
      text.autocomplete = 'off';
      var system = document.createElement('select');
      system.className = 'entry-system';
      MODEL.SYSTEM_IDS.forEach(function (id) {
        var option = document.createElement('option');
        option.value = id;
        option.textContent = systemLabel(id);
        system.appendChild(option);
      });
      kind.addEventListener('change', function (event) {
        var parent = event.target.closest('.entry-editor');
        parent.querySelector('.entry-text').hidden = event.target.value !== 'text';
        parent.querySelector('.entry-system').hidden = event.target.value !== 'system';
      });
      row.appendChild(kind);
      row.appendChild(text);
      row.appendChild(system);
      el.assignEntries.appendChild(row);
    }
  }

  function openAssign(index) {
    var comps = MODEL.activeComps(state);
    var comp = comps[index];
    if (!comp) return;
    selectedIndex = index;
    el.assignTitle.textContent = t('assignTitle') + ' (' + comp.x + ',' + comp.y + ')';
    el.assignLabel.value = comp.label || '';
    el.assignEntries.hidden = comp.type !== 'key';
    var rows = el.assignEntries.querySelectorAll('.entry-editor');
    for (var i = 0; i < rows.length; i++) {
      var entry = comp.entries[i];
      var kind = rows[i].querySelector('.entry-kind');
      var text = rows[i].querySelector('.entry-text');
      var system = rows[i].querySelector('.entry-system');
      kind.value = entry ? entry.kind : '';
      text.value = entry && entry.kind === 'text' ? entry.value : '';
      system.value = entry && entry.kind === 'system' ? entry.value : MODEL.SYSTEM_IDS[0];
      text.hidden = kind.value !== 'text';
      system.hidden = kind.value !== 'system';
    }
    el.assignDialog.showModal();
  }

  el.assignSave.addEventListener('click', function () {
    var comps = MODEL.activeComps(state);
    var comp = comps[selectedIndex];
    if (!comp) return;
    if (comp.type === 'key') {
      var entries = [];
      el.assignEntries.querySelectorAll('.entry-editor').forEach(function (row) {
        var kind = row.querySelector('.entry-kind').value;
        if (kind === 'text') {
          var value = row.querySelector('.entry-text').value.trim();
          if (value) entries.push({ kind: 'text', value: value.slice(0, 3) });
        } else if (kind === 'system') {
          entries.push({ kind: 'system', value: row.querySelector('.entry-system').value });
        }
      });
      comp.entries = entries;
    }
    comp.label = el.assignLabel.value.trim() || entriesSummary(comp) || 'Key';
    persist();
    renderGrid();
    haptic('confirm', true);
    el.assignDialog.close();
  });

  el.assignDelete.addEventListener('click', function () {
    if (selectedIndex < 0) return;
    MODEL.removeComp(state, selectedIndex);
    persist();
    renderGrid();
    el.assignDialog.close();
  });

  // ---------- presets ----------

  function persist() {
    W2IN.storage.set('fx.state', JSON.stringify(state)).catch(function (error) {
      log('preset save failed: ' + error.message, true);
    });
  }

  function restore() {
    W2IN.storage.get('fx.state').then(function (value) {
      if (!value) return;
      state = MODEL.normalizeState(JSON.parse(value));
      renderAll();
      log('presets restored');
    }).catch(function (error) {
      log('preset restore failed: ' + error.message, true);
    });
  }

  function selectPreset(name) {
    if (!state.presets[name]) return;
    state.activePreset = name;
    persist();
    renderAll();
    log(t('loaded') + ': ' + name);
  }

  function renderPresetSelect() {
    el.presetSelect.textContent = '';
    Object.keys(state.presets).forEach(function (name) {
      var option = document.createElement('option');
      option.value = name;
      option.textContent = name;
      option.selected = name === state.activePreset;
      el.presetSelect.appendChild(option);
    });
  }

  function askName(title, initial, callback) {
    el.nameTitle.textContent = title;
    el.nameInput.value = initial || '';
    nameCallback = callback;
    el.nameDialog.showModal();
    el.nameInput.focus();
  }

  el.nameOk.addEventListener('click', function () {
    var value = el.nameInput.value.trim();
    if (!value) { log(t('nameRequired'), true); return; }
    if (nameCallback && nameCallback(value) !== false) el.nameDialog.close();
  });
  el.nameCancel.addEventListener('click', function () { el.nameDialog.close(); });

  function askConfirm(title, message, callback) {
    el.confirmTitle.textContent = title;
    el.confirmMessage.textContent = message;
    confirmCallback = callback;
    el.confirmDialog.showModal();
  }

  el.confirmYes.addEventListener('click', function () {
    if (confirmCallback) confirmCallback();
    el.confirmDialog.close();
  });
  el.confirmNo.addEventListener('click', function () { el.confirmDialog.close(); });

  el.presetSelect.addEventListener('change', function (event) { selectPreset(event.target.value); });

  el.presetNew.addEventListener('click', function () {
    askName(t('newPreset'), '', function (name) {
      if (state.presets[name]) { log(t('nameExists'), true); return false; }
      state.presets[name] = [];
      state.activePreset = name;
      persist();
      renderAll();
      return true;
    });
  });

  el.presetRename.addEventListener('click', function () {
    var oldName = state.activePreset;
    askName(t('rename'), oldName, function (name) {
      if (name === oldName) return true;
      if (state.presets[name]) { log(t('nameExists'), true); return false; }
      var rebuilt = {};
      Object.keys(state.presets).forEach(function (key) {
        rebuilt[key === oldName ? name : key] = state.presets[key];
      });
      state.presets = rebuilt;
      state.activePreset = name;
      persist();
      renderAll();
      return true;
    });
  });

  el.presetDelete.addEventListener('click', function () {
    if (Object.keys(state.presets).length <= 1) {
      log(t('lastPreset'), true);
      return;
    }
    var name = state.activePreset;
    askConfirm(t('confirmTitle'), fmt(t('deletePreset'), [name]), function () {
      delete state.presets[name];
      state.activePreset = Object.keys(state.presets)[0];
      persist();
      renderAll();
    });
  });

  // ---------- edit mode ----------

  el.editToggle.addEventListener('click', function () {
    editMode = !editMode;
    el.editToggle.classList.toggle('active', editMode);
    el.toolbar.hidden = !editMode;
    el.palette.hidden = !editMode;
    if (editMode) renderPalette();
    renderGrid();
    log(editMode ? t('editHint') : 'operation mode');
  });

  // ---------- JSON dialog ----------

  function openPresetDialog(text) {
    el.presetText.value = text || '';
    el.presetDialog.showModal();
  }

  el.presetOpen.addEventListener('click', function () {
    openPresetDialog(JSON.stringify(MODEL.exportBackup(state), null, 2));
  });
  el.presetExportBackup.addEventListener('click', function () {
    el.presetText.value = JSON.stringify(MODEL.exportBackup(state), null, 2);
  });
  el.presetExportSelected.addEventListener('click', function () {
    el.presetText.value = JSON.stringify(MODEL.exportSelected(state), null, 2);
  });
  el.presetImport.addEventListener('click', function () {
    try {
      state = MODEL.normalizeState(JSON.parse(el.presetText.value));
      persist();
      renderAll();
      el.presetDialog.close();
      log(t('imported'));
    } catch (error) {
      log(fmt(t('invalidJson'), [error.message]), true);
    }
  });
  el.presetCopy.addEventListener('click', function () {
    if (ackOk(W2IN.clipboard.write(el.presetText.value))) log(t('copied'));
    else log(t('copyFailed'), true);
  });

  el.presetSaveFile.addEventListener('click', function () {
    W2IN.document.save(el.presetText.value, {
      suggestedName: 'wingrdpad-fx-presets.json',
      mimeType: 'application/json'
    }).then(function (result) {
      if (result.cancelled) log(t('fileCancelled'));
      else log(t('fileSaved') + (result.name ? ': ' + result.name : ''));
    }).catch(function (error) {
      log(fmt(t('docFailed'), [error.message]), true);
    });
  });
  el.presetOpenFile.addEventListener('click', function () {
    W2IN.document.open({ mimeTypes: ['application/json', 'text/plain'] }).then(function (result) {
      if (result.cancelled) { log(t('fileCancelled')); return; }
      el.presetText.value = result.text || '';
      log(t('fileOpened') + (result.name ? ': ' + result.name : ''));
    }).catch(function (error) {
      log(fmt(t('docFailed'), [error.message]), true);
    });
  });

  // ---------- text / disconnect ----------

  el.sendText.addEventListener('click', function () {
    var value = el.text.value;
    if (!value) return;
    if (ackOk(W2IN.text(value))) el.text.value = '';
    el.text.focus();
  });
  el.text.addEventListener('keydown', function (event) {
    if (event.key === 'Enter') { event.preventDefault(); el.sendText.click(); }
  });

  el.disconnect.addEventListener('click', function () {
    el.disconnectDialog.showModal();
  });
  el.disconnectDialog.addEventListener('close', function () {
    if (el.disconnectDialog.returnValue !== 'confirm') return;
    clearMods();
    ackOk(W2IN.disconnect());
    log('input session disconnect requested');
  });

  el.help.addEventListener('click', function () { el.helpDialog.showModal(); });

  // ---------- rendering ----------

  function renderLanguage() {
    document.documentElement.lang = lang;
    el.editToggle.textContent = t('edit');
    el.presetOpen.textContent = t('preset');
    el.help.textContent = t('help');
    el.disconnect.textContent = t('disc');
    el.presetNew.textContent = t('newPreset');
    el.presetRename.textContent = t('rename');
    el.presetDelete.textContent = t('delete');
    el.sendText.textContent = t('send');
    el.text.placeholder = t('textPlaceholder');
    el.nameOk.textContent = t('ok');
    el.nameCancel.textContent = t('cancel');
    el.confirmYes.textContent = t('ok');
    el.confirmNo.textContent = t('cancel');
    el.assignSave.textContent = t('save');
    el.assignDelete.textContent = t('delete');
    Array.prototype.slice.call(el.systemRow.querySelectorAll('[data-system]')).forEach(function (button) {
      button.textContent = systemLabel(button.getAttribute('data-system'));
    });
  }

  function renderAll() {
    renderLanguage();
    renderPresetSelect();
    renderGrid();
    if (editMode) renderPalette();
    updateTransport();
  }

  // ---------- SDK events ----------

  W2IN.on('ready', function (session) {
    connection = session.transport ? session.transport.state : connection;
    log('session ready: permissions=' + (session.permissions || []).join(','));
    if (session.display) applyConfig(session.display);
    restore();
  });
  W2IN.on('config', applyConfig);
  W2IN.on('transport', function (event) {
    connection = event.state;
    updateTransport();
    if (event.state === 'disconnected') {
      clearMods();
      W2IN.releaseAll();
    }
  });
  W2IN.on('permissions', function (event) {
    log('permissions: ' + ((event.permissions || []).join(',') || '-'));
  });
  W2IN.on('released', function (event) {
    clearMods();
    log('native released ' + event.count + ' input(s): ' + event.reason);
  });
  W2IN.on('error', function (error) {
    if (error.code === 'NOT_CONNECTED') return;
    log('error ' + error.code + ': ' + error.message, true);
  });

  document.addEventListener('visibilitychange', function () {
    if (document.hidden) {
      clearMods();
      W2IN.releaseAll();
    }
  });

  // ---------- reference self-test ----------

  function dispatchPointer(target, type, id, x, y) {
    target.dispatchEvent(new PointerEvent(type, {
      bubbles: true,
      cancelable: true,
      pointerId: id,
      pointerType: 'touch',
      isPrimary: id === 1,
      buttons: type === 'pointerup' || type === 'pointercancel' ? 0 : 1,
      clientX: x,
      clientY: y
    }));
  }

  async function fxSelfTest() {
    var failures = [];
    function check(name, condition) {
      if (condition) log('FX test ' + name + ': ok');
      else { failures.push(name); log('FX test ' + name + ': FAIL', true); }
    }

    try {
      var retries = 0;
      while (W2IN.transport !== 'connected' && retries++ < 20) await sleep(500);
      if (W2IN.transport !== 'connected') {
        log('FX test aborted: TCP is not connected', true);
        return;
      }

      var backup = MODEL.exportBackup(state);
      check('backup header', backup.app === 'WingRDPad-FX' && backup.version === 1);
      check('backup roundtrip', !!MODEL.normalizeState(JSON.parse(JSON.stringify(backup))));
      var selected = MODEL.exportSelected(state);
      check('shared roundtrip', !!MODEL.normalizeState(JSON.parse(JSON.stringify(selected))));

      var keyNode = el.grid.querySelector('.comp.key');
      if (keyNode) keyNode.click();
      await sleep(120);
      check('text send', ackOk(W2IN.text('FXテスト')));

      try {
        await W2IN.storage.set('fx.selftest', 'ok');
        var stored = await W2IN.storage.get('fx.selftest');
        check('storage', stored === 'ok');
      } catch (error) {
        failures.push('storage');
      }

      var trackpad = el.grid.querySelector('.comp.trackpad');
      if (trackpad) {
        var rect = trackpad.getBoundingClientRect();
        var cx = rect.left + rect.width / 2;
        var cy = rect.top + rect.height / 3;
        dispatchPointer(trackpad, 'pointerdown', 1, cx, cy);
        dispatchPointer(trackpad, 'pointerup', 1, cx, cy);
        await sleep(80);
        dispatchPointer(trackpad, 'pointerdown', 2, cx, cy);
        dispatchPointer(trackpad, 'pointermove', 2, cx + 20, cy + 10);
        dispatchPointer(trackpad, 'pointerup', 2, cx + 20, cy + 10);
        await sleep(80);
        dispatchPointer(trackpad, 'pointerdown', 3, cx, cy);
        dispatchPointer(trackpad, 'pointerdown', 4, cx + 30, cy + 20);
        dispatchPointer(trackpad, 'pointermove', 3, cx, cy + 30);
        dispatchPointer(trackpad, 'pointermove', 4, cx + 30, cy + 50);
        dispatchPointer(trackpad, 'pointerup', 3, cx, cy + 30);
        dispatchPointer(trackpad, 'pointerup', 4, cx + 30, cy + 50);
        await sleep(80);
      }

      W2IN.releaseAll();
      clearMods();
      log(failures.length ? 'FX test FAILED: ' + failures.join(', ') : 'FX test PASSED',
        failures.length > 0);
    } catch (error) {
      log('FX test crashed: ' + (error && error.message ? error.message : error), true);
    }
  }

  window.runW2inFxTest = fxSelfTest;

  // ---------- boot ----------

  buildSystemRow();
  buildAssignEditors();
  renderAll();
  log('FX pad loaded; web ' + (W2IN.ready ? 'ready' : 'waiting'));
})();
