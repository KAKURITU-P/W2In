/* W2IN VN Pad - functional parity port of WingRDPad-VN (Beta). */
(function () {
  'use strict';

  var W2IN = window.W2IN;
  var MODEL = window.W2IN_VN_MODEL;

  var STRINGS = {
    en: {
      mouse: 'Mouse', settings: 'Settings', save: 'Save', load: 'Load',
      preset: 'Presets', forward: 'Forward', auto: 'Auto', backlog: 'Backlog',
      esc: 'ESC', newPreset: 'New', rename: 'Rename', delete: 'Delete',
      exportJson: 'Export JSON', importJson: 'Import JSON',
      saveFile: 'Save file', openFile: 'Open file', copy: 'Copy',
      importText: 'Import text', close: 'Close', ok: 'OK', cancel: 'Cancel',
      presetTitle: 'Presets', jsonTitle: 'Preset JSON', exportTitle: 'Export preset JSON',
      nameTitle: 'Preset name', confirmTitle: 'Confirm',
      settingsTitle: 'Key Assignment Settings',
      settingsHint: 'Select Letters / Numbers in a dropdown to show a text box. Blank becomes None.',
      deletePreset: 'Delete preset "{0}"?', lastPreset: 'At least one preset is required.',
      nameExists: 'That name already exists.', nameRequired: 'A name is required.',
      reset: 'Reset', license: 'License',
      resetConfirm: 'Reset all assignments to the defaults?',
      resetDone: 'Assignments reset',
      saved: 'Saved', loaded: 'Loaded', presetApplied: 'Preset: {0}',
      noConnection: 'WingRDP is not connected', noPermission: 'Permission is not granted',
      copied: 'Copied to clipboard', copyFailed: 'Clipboard is not available',
      fileSaved: 'File saved', fileOpened: 'File opened', fileCancelled: 'File operation cancelled',
      docFailed: 'File operation failed: {0}', jsonInvalid: 'Invalid JSON: {0}',
      importDone: 'JSON imported', exportDone: 'JSON exported',
      none: 'None', textGroup: 'Letter / number', systemGroup: 'System key / mouse',
      slot: 'Slot {0}', mouseHint: '1 finger: move / tap / hold. 2 fingers: right tap / scroll. Bottom: left / right hold.',
      actions: { save: 'Save', load: 'Load', auto: 'Auto', backlog: 'Backlog', forward: 'Forward' },
      sys: {
        none: 'None', enter: 'Enter', space: 'Space', ctrl: 'Ctrl', shift: 'Shift',
        alt: 'Alt', esc: 'Esc', tab: 'Tab', backspace: 'Backspace', delete: 'Delete',
        f1: 'F1', f2: 'F2', f3: 'F3', f4: 'F4', f5: 'F5', f6: 'F6', f7: 'F7',
        f8: 'F8', f9: 'F9', f10: 'F10', f11: 'F11', f12: 'F12', up: '↑', down: '↓',
        left: '←', right: '→', pageup: 'PageUp', pagedown: 'PageDown', home: 'Home',
        end: 'End', 'mouse-left': 'Left click', 'mouse-right': 'Right click',
        'wheel-up': 'Wheel up', 'wheel-down': 'Wheel down'
      }
    },
    ja: {
      mouse: 'マウス', settings: '設定', save: 'セーブ', load: 'ロード',
      preset: 'プリセット', forward: '送り', auto: 'オート', backlog: 'バックログ',
      esc: 'ESC', newPreset: '新規', rename: '名前変更', delete: '削除',
      exportJson: 'JSON 出力', importJson: 'JSON 取込',
      saveFile: 'ファイル保存', openFile: 'ファイルを開く', copy: 'コピー',
      importText: 'テキスト取込', close: '閉じる', ok: 'OK', cancel: 'キャンセル',
      presetTitle: 'プリセット', jsonTitle: 'プリセット JSON', exportTitle: 'プリセット JSON 出力',
      nameTitle: 'プリセット名', confirmTitle: '確認',
      settingsTitle: 'キー割り当て設定',
      settingsHint: 'プルダウンで「英数字」を選ぶと入力欄が出ます。空欄は「なし」になります。',
      deletePreset: 'プリセット「{0}」を削除しますか？', lastPreset: 'プリセットは最低1つ必要です。',
      nameExists: '同じ名前が既にあります。', nameRequired: '名前を入力してください。',
      reset: '初期化', license: 'ライセンス',
      resetConfirm: 'すべての割り当てを既定値に戻しますか？',
      resetDone: '割り当てを初期化しました',
      saved: '保存しました', loaded: '読み込みました', presetApplied: 'プリセット「{0}」を適用しました',
      noConnection: 'WingRDP に接続されていません', noPermission: '権限がありません',
      copied: 'クリップボードへコピーしました', copyFailed: 'クリップボードを利用できません',
      fileSaved: 'ファイルを保存しました', fileOpened: 'ファイルを開きました', fileCancelled: 'ファイル操作をキャンセルしました',
      docFailed: 'ファイル操作に失敗しました: {0}', jsonInvalid: 'JSON が不正です: {0}',
      importDone: 'JSON を取り込みました', exportDone: 'JSON を出力しました',
      none: 'なし', textGroup: '英数字', systemGroup: 'システムキー / マウス',
      slot: 'スロット {0}', mouseHint: '1本指: 移動 / タップ / 長押し。2本指: 右タップ / スクロール。下部: 左 / 右ボタン保持。',
      actions: { save: 'セーブ', load: 'ロード', auto: 'オート', backlog: 'バックログ', forward: '送り' },
      sys: {
        none: 'なし', enter: 'Enter', space: 'Space', ctrl: 'Ctrl', shift: 'Shift',
        alt: 'Alt', esc: 'Esc', tab: 'Tab', backspace: 'Backspace', delete: 'Delete',
        f1: 'F1', f2: 'F2', f3: 'F3', f4: 'F4', f5: 'F5', f6: 'F6', f7: 'F7',
        f8: 'F8', f9: 'F9', f10: 'F10', f11: 'F11', f12: 'F12', up: '↑', down: '↓',
        left: '←', right: '→', pageup: 'PageUp', pagedown: 'PageDown', home: 'Home',
        end: 'End', 'mouse-left': '左クリック', 'mouse-right': '右クリック',
        'wheel-up': 'ホイール上', 'wheel-down': 'ホイール下'
      }
    }
  };

  var LICENSE_TEXT =
    'W2IN VN Pad - a W2IN reference port of WingRDPad-VN\n\n' +
    'WingRDPad-VN: Copyright 2026 かくりつ（確率P）\n' +
    'Licensed under the Apache License, Version 2.0.\n' +
    'You may obtain a copy at http://www.apache.org/licenses/LICENSE-2.0\n\n' +
    'W2IN reference implementation: Apache License 2.0.\n' +
    'WingRDP is an independent project and is not modified by this package.';

  var ACTIONS = MODEL.ACTIONS;
  var lang = detectLanguage();
  var state = MODEL.createState();
  var mapping = state.presets[state.activePreset];
  var slotState = {};
  var screen = 'vn';
  var naturalScroll = false;
  var cursorSensitivity = 1.5;
  var scrollFactor = 1.5;
  var connection = 'disconnected';
  var logLines = [];
  var nameCallback = null;
  var confirmCallback = null;

  var el = {
    dot: document.getElementById('connection-dot'),
    mouse: document.getElementById('btn-mouse'),
    settings: document.getElementById('btn-settings'),
    save: document.getElementById('btn-save'),
    load: document.getElementById('btn-load'),
    presetButton: document.getElementById('btn-preset'),
    screenVn: document.getElementById('screen-vn'),
    screenMouse: document.getElementById('screen-mouse'),
    screenSettings: document.getElementById('screen-settings'),
    vnEsc: document.getElementById('vn-esc'),
    backlog: document.getElementById('vn-backlog'),
    mousePad: document.getElementById('mouse-pad'),
    padLeft: document.getElementById('pad-left'),
    padRight: document.getElementById('pad-right'),
    settingsTitle: document.getElementById('settings-title'),
    settingsHint: document.getElementById('settings-hint'),
    settingsClose: document.getElementById('settings-close'),
    presetSelect: document.getElementById('preset-select'),
    presetNew: document.getElementById('preset-new'),
    presetRename: document.getElementById('preset-rename'),
    presetDelete: document.getElementById('preset-delete'),
    editors: document.getElementById('action-editors'),
    jsonExport: document.getElementById('json-export'),
    jsonImport: document.getElementById('json-import'),
    jsonSave: document.getElementById('json-save'),
    jsonOpen: document.getElementById('json-open'),
    settingsReset: document.getElementById('settings-reset'),
    settingsLicense: document.getElementById('settings-license'),
    licenseDialog: document.getElementById('license-dialog'),
    licenseText: document.getElementById('license-text'),
    licenseClose: document.getElementById('license-close'),
    presetDialog: document.getElementById('preset-dialog'),
    presetList: document.getElementById('preset-list'),
    presetClose: document.getElementById('preset-close'),
    jsonDialog: document.getElementById('json-dialog'),
    jsonTitle: document.getElementById('json-title'),
    jsonText: document.getElementById('json-text'),
    jsonCopy: document.getElementById('json-copy'),
    jsonSaveFile: document.getElementById('json-save-file'),
    jsonApply: document.getElementById('json-apply'),
    jsonClose: document.getElementById('json-close'),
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
    log: document.getElementById('log')
  };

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

  function actionLabel(action) {
    return ((STRINGS[lang] && STRINGS[lang].actions) || STRINGS.en.actions)[action] || action;
  }

  function systemLabel(id) {
    return ((STRINGS[lang] && STRINGS[lang].sys) || STRINGS.en.sys)[id] || id;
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

  function syncSlots() {
    ACTIONS.forEach(function (action) {
      var entries = mapping[action] ? mapping[action].entries : [];
      slotState[action] = [0, 1, 2].map(function (index) { return entries[index] || null; });
    });
  }

  function saveActivePreset() {
    state.presets[state.activePreset] = mapping;
  }

  function persist() {
    saveActivePreset();
    W2IN.storage.set('vn.settings', JSON.stringify({
      presets: state.presets,
      activePreset: state.activePreset
    })).catch(function (error) {
      log('settings save failed: ' + error.message, true);
    });
  }

  function restore() {
    W2IN.storage.get('vn.settings').then(function (value) {
      if (!value) return;
      var parsed = JSON.parse(value);
      if (!parsed || !parsed.presets || !parsed.presets[parsed.activePreset]) return;
      state.presets = parsed.presets;
      state.activePreset = parsed.activePreset;
      mapping = state.presets[state.activePreset];
      syncSlots();
      renderAll();
      log('settings restored');
    }).catch(function (error) {
      log('settings restore failed: ' + error.message, true);
    });
  }

  // ---------- rendering ----------

  function renderLanguage() {
    document.documentElement.lang = lang;
    el.mouse.textContent = t('mouse');
    el.settings.textContent = t('settings');
    el.save.querySelector('.hold-label').textContent = t('save');
    el.load.querySelector('.hold-label').textContent = t('load');
    el.vnEsc.textContent = t('esc');
    document.querySelectorAll('[data-action] .action-name').forEach(function (node) {
      var action = node.parentElement.getAttribute('data-action');
      node.textContent = actionLabel(action);
    });
    el.presetNew.textContent = t('newPreset');
    el.presetRename.textContent = t('rename');
    el.presetDelete.textContent = t('delete');
    el.jsonExport.textContent = t('exportJson');
    el.jsonImport.textContent = t('importJson');
    el.jsonSave.textContent = t('saveFile');
    el.jsonOpen.textContent = t('openFile');
    el.settingsReset.textContent = t('reset');
    el.settingsLicense.textContent = t('license');
    el.settingsTitle.textContent = t('settingsTitle');
    el.settingsHint.textContent = t('settingsHint');
    el.settingsClose.textContent = t('close');
    el.presetClose.textContent = t('close');
    el.jsonCopy.textContent = t('copy');
    el.jsonSaveFile.textContent = t('saveFile');
    el.jsonApply.textContent = t('importText');
    el.jsonClose.textContent = t('close');
    el.nameOk.textContent = t('ok');
    el.nameCancel.textContent = t('cancel');
    el.confirmYes.textContent = t('ok');
    el.confirmNo.textContent = t('cancel');
    el.nameTitle.textContent = t('nameTitle');
    el.confirmTitle.textContent = t('confirmTitle');
    el.presetDialog.querySelector('h2').textContent = t('presetTitle');
    el.jsonTitle.textContent = t('jsonTitle');
    el.mousePad.querySelector('.pad-guide').title = t('mouseHint');
  }

  function renderStatus() {
    el.dot.className = 'dot' + (connection === 'connected' ? ' ok' : (connection === 'disconnected' ? ' bad' : ''));
    el.save.disabled = false;
    el.load.disabled = false;
  }

  function renderPresetBar() {
    el.presetButton.textContent = t('preset') + ': ' + state.activePreset + ' ▾';
    el.presetButton.disabled = false;
  }

  function mappingSummary(action) {
    var entries = (mapping[action] && mapping[action].entries) || [];
    if (!entries.length) return '-';
    return entries.map(function (entry) {
      if (entry.text) return entry.text;
      if (entry.mouse && entry.mouse !== 'none') {
        return systemLabel(MODEL.optionForEntry(entry).id);
      }
      return systemLabel(MODEL.optionForEntry(entry).id);
    }).join(' + ');
  }

  function renderVn() {
    document.getElementById('mapping-auto').textContent = mappingSummary('auto');
    document.getElementById('mapping-backlog').textContent = mappingSummary('backlog');
    document.getElementById('mapping-forward').textContent = mappingSummary('forward');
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

  function renderPresetList() {
    el.presetList.textContent = '';
    Object.keys(state.presets).forEach(function (name) {
      var button = document.createElement('button');
      button.type = 'button';
      button.textContent = name;
      button.className = name === state.activePreset ? 'current' : '';
      button.addEventListener('click', function () {
        selectPreset(name);
        el.presetDialog.close();
      });
      el.presetList.appendChild(button);
    });
  }

  function optionValue(entry) {
    if (!entry) return 'none';
    if (entry.text) return 'text:' + entry.text;
    return 'sys:' + MODEL.entryToOption(entry);
  }

  function renderEditors() {
    el.editors.textContent = '';
    ACTIONS.forEach(function (action) {
      var box = document.createElement('div');
      box.className = 'action-editor';
      var title = document.createElement('h3');
      title.textContent = actionLabel(action);
      box.appendChild(title);

      for (var index = 0; index < MODEL.MAX_SLOTS; index++) {
        var row = document.createElement('div');
        row.className = 'slot-row';
        var label = document.createElement('label');
        label.textContent = fmt(t('slot'), [index + 1]);
        var select = document.createElement('select');
        select.setAttribute('data-action', action);
        select.setAttribute('data-slot', String(index));

        var none = document.createElement('option');
        none.value = 'none';
        none.textContent = t('none');
        select.appendChild(none);

        var textGroup = document.createElement('optgroup');
        textGroup.label = t('textGroup');
        'ABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789'.split('').forEach(function (ch) {
          var option = document.createElement('option');
          option.value = 'text:' + ch;
          option.textContent = ch;
          textGroup.appendChild(option);
        });
        select.appendChild(textGroup);

        var systemGroup = document.createElement('optgroup');
        systemGroup.label = t('systemGroup');
        MODEL.SYSTEM_OPTIONS.slice(1).forEach(function (item) {
          var option = document.createElement('option');
          option.value = 'sys:' + item.id;
          option.textContent = systemLabel(item.id);
          systemGroup.appendChild(option);
        });
        select.appendChild(systemGroup);
        select.value = optionValue(slotState[action][index]);

        select.addEventListener('change', function (event) {
          var target = event.currentTarget;
          var act = target.getAttribute('data-action');
          var slot = Number(target.getAttribute('data-slot'));
          var value = target.value;
          var entry = null;
          if (value.indexOf('text:') === 0) entry = { text: value.slice(5) };
          else if (value.indexOf('sys:') === 0) entry = MODEL.entryFromOption(value.slice(4));
          slotState[act][slot] = entry;
          mapping[act].entries = slotState[act].filter(Boolean);
          persist();
          renderVn();
        });

        row.appendChild(label);
        row.appendChild(select);
        box.appendChild(row);
      }
      el.editors.appendChild(box);
    });
  }

  function renderAll() {
    renderLanguage();
    renderStatus();
    renderPresetBar();
    renderVn();
    renderPresetSelect();
    renderPresetList();
    renderEditors();
  }

  function setScreen(next) {
    screen = next;
    el.screenVn.hidden = next !== 'vn';
    el.screenMouse.hidden = next !== 'mouse';
    el.screenSettings.hidden = next !== 'settings';
    el.mouse.classList.toggle('active', next === 'mouse');
    el.settings.classList.toggle('active', next === 'settings');
  }

  // ---------- input sending ----------

  function sendKeySequence(action) {
    var source = mapping[action];
    if (!source) return;
    var entries = source.entries.filter(Boolean);
    if (!entries.length) return;

    var modifiers = entries.filter(function (entry) {
      return (!entry.mouse || entry.mouse === 'none') &&
        (entry.sc === 0x1D || entry.sc === 0x2A || entry.sc === 0x38);
    });
    var ordinary = entries.filter(function (entry) { return modifiers.indexOf(entry) < 0; });

    modifiers.forEach(function (entry) { W2IN.key.down(entry.sc); });
    if (!ordinary.length) {
      modifiers.slice().reverse().forEach(function (entry) { W2IN.key.up(entry.sc); });
      return;
    }
    ordinary.forEach(function (entry) {
      if (entry.text) {
        var sc = MODEL.TEXT_SCANCODES[entry.text];
        if (sc) W2IN.key.tap(sc);
      } else if (entry.mouse && entry.mouse !== 'none') {
        sendMouseAction(entry.mouse);
      } else if (entry.sc > 0) {
        W2IN.key.down(entry.sc);
        W2IN.key.up(entry.sc);
      }
    });
    modifiers.slice().reverse().forEach(function (entry) { W2IN.key.up(entry.sc); });
  }

  function sendMouseAction(action) {
    if (action === 'left') W2IN.pointer.click('left');
    else if (action === 'right') W2IN.pointer.click('right');
    else if (action === 'wheel_up') W2IN.pointer.scroll(0, 120);
    else if (action === 'wheel_down') W2IN.pointer.scroll(0, -120);
  }

  // ---------- hold buttons ----------

  function setupHold(button, action) {
    var timer = 0;
    var holding = false;
    function cancel() {
      if (!holding) return;
      holding = false;
      clearTimeout(timer);
      button.classList.remove('holding');
    }
    button.addEventListener('pointerdown', function (event) {
      event.preventDefault();
      if (holding) return;
      holding = true;
      button.classList.add('holding');
      haptic('tick', true);
      timer = setTimeout(function () {
        holding = false;
        button.classList.remove('holding');
        sendKeySequence(action);
        haptic('confirm');
        log(actionLabel(action) + ' sent');
      }, 550);
    });
    button.addEventListener('pointerup', cancel);
    button.addEventListener('pointercancel', cancel);
  }

  setupHold(el.save, 'save');
  setupHold(el.load, 'load');

  // ---------- main buttons ----------

  el.mouse.addEventListener('click', function () { setScreen(screen === 'mouse' ? 'vn' : 'mouse'); });
  el.settings.addEventListener('click', function () { setScreen(screen === 'settings' ? 'vn' : 'settings'); });
  el.vnEsc.addEventListener('click', function () {
    W2IN.key.down('ESC'); W2IN.key.up('ESC'); haptic('tap');
  });

  document.querySelectorAll('[data-action]').forEach(function (button) {
    if (button === el.backlog) return;
    button.addEventListener('click', function () {
      sendKeySequence(button.getAttribute('data-action'));
      haptic('tap');
    });
  });

  // Backlog: tap sends its mapping, a vertical flick sends PageUp/PageDown.
  (function setupBacklog() {
    // Matches BacklogButton.kt 1.0.0: 34 dp wheel step, 18 dp tap slop.
    var WHEEL_STEP = 34;
    var TAP_SLOP = 18;
    var startY = 0;
    var accumulated = 0;
    var totalMoved = 0;
    var scrolled = false;
    el.backlog.addEventListener('pointerdown', function (event) {
      event.preventDefault();
      try { el.backlog.setPointerCapture(event.pointerId); } catch (_) {}
      startY = event.clientY;
      accumulated = 0;
      totalMoved = 0;
      scrolled = false;
    });
    el.backlog.addEventListener('pointermove', function (event) {
      if (event.buttons === 0) return;
      var delta = event.clientY - startY;
      startY = event.clientY;
      accumulated += delta;
      totalMoved += Math.abs(delta);
      while (Math.abs(accumulated) >= WHEEL_STEP) {
        var up = accumulated < 0;
        W2IN.pointer.scroll(0, up ? 120 : -120);
        accumulated += up ? WHEEL_STEP : -WHEEL_STEP;
        scrolled = true;
      }
      if (scrolled) haptic('tick', true);
    });
    el.backlog.addEventListener('pointerup', function () {
      if (!scrolled && totalMoved < TAP_SLOP) sendKeySequence('backlog');
      haptic('tap');
    });
  })();

  // ---------- trackpad ----------

  var padPointers = Object.create(null);
  var padGesture = null;
  var stripPointer = null;
  var stripButton = null;
  var padLeftHeld = false;

  function padRect() { return el.mousePad.getBoundingClientRect(); }

  function stripTop() {
    var rect = padRect();
    var strip = el.mousePad.querySelector('.pad-strip');
    return rect.height - (strip ? strip.getBoundingClientRect().height : 54);
  }

  function point(event) {
    var rect = padRect();
    return { x: event.clientX - rect.left, y: event.clientY - rect.top };
  }

  function releasePadLeft() {
    if (!padLeftHeld) return;
    padLeftHeld = false;
    W2IN.pointer.button('left', false);
  }

  function startMoveGesture(event, id, x, y) {
    padGesture = {
      id: id, mode: 'move', lastX: x, lastY: y,
      startTime: performance.now(), totalDist: 0,
      longFired: false,
      longTimer: setTimeout(function () {
        if (!padGesture || padGesture.id !== id || padGesture.mode !== 'move') return;
        if (padGesture.totalDist >= 24) return;
        padGesture.longFired = true;
        padLeftHeld = true;
        W2IN.pointer.button('left', true);
        haptic('long-press');
      }, 420)
    };
  }

  function cancelLongTimer() {
    if (padGesture && padGesture.longTimer) clearTimeout(padGesture.longTimer);
    if (padGesture) padGesture.longTimer = 0;
  }

  el.mousePad.addEventListener('pointerdown', function (event) {
    event.preventDefault();
    try { el.mousePad.setPointerCapture(event.pointerId); } catch (_) {}
    var p = point(event);
    padPointers[event.pointerId] = { x: p.x, y: p.y };
    var ids = Object.keys(padPointers).map(Number);

    if (p.y >= stripTop()) {
      stripPointer = event.pointerId;
      stripButton = p.x < padRect().width / 2 ? 'left' : 'right';
      W2IN.pointer.button(stripButton, true);
      (stripButton === 'left' ? el.padLeft : el.padRight).classList.add('pressed');
      haptic('tap', true);
      return;
    }

    if (ids.length === 1) {
      startMoveGesture(event, event.pointerId, p.x, p.y);
    } else if (ids.length === 2) {
      if (padGesture) cancelLongTimer();
      var a = ids[0];
      var b = ids[1];
      padGesture = {
        mode: 'scroll', a: a, b: b,
        lastAX: padPointers[a].x, lastAY: padPointers[a].y,
        lastBX: padPointers[b].x, lastBY: padPointers[b].y,
        startTime: performance.now(), totalDist: 0, sent: false
      };
    }
  });

  el.mousePad.addEventListener('pointermove', function (event) {
    var pointer = padPointers[event.pointerId];
    if (!pointer || !padGesture) return;
    event.preventDefault();
    var p = point(event);
    var dx = p.x - pointer.x;
    var dy = p.y - pointer.y;
    pointer.x = p.x;
    pointer.y = p.y;

    if (padGesture.mode === 'scroll') {
      if (event.pointerId !== padGesture.a && event.pointerId !== padGesture.b) return;
      var a = padPointers[padGesture.a];
      var b = padPointers[padGesture.b];
      if (!a || !b) return;
      var midX = (a.x + b.x) / 2;
      var midY = (a.y + b.y) / 2;
      var prevMidX = (padGesture.lastAX + padGesture.lastBX) / 2;
      var prevMidY = (padGesture.lastAY + padGesture.lastBY) / 2;
      padGesture.lastAX = a.x;
      padGesture.lastAY = a.y;
      padGesture.lastBX = b.x;
      padGesture.lastBY = b.y;
      var direction = naturalScroll ? -1 : 1;
      var scrollX = Math.trunc((midX - prevMidX) * scrollFactor * direction);
      var scrollY = Math.trunc((midY - prevMidY) * scrollFactor * direction);
      padGesture.totalDist += Math.hypot(dx, dy);
      if (scrollX || scrollY) {
        padGesture.sent = true;
        W2IN.pointer.scroll(scrollX, scrollY);
      }
      return;
    }

    if (padGesture.id !== event.pointerId) return;
    padGesture.totalDist += Math.hypot(dx, dy);
    W2IN.pointer.move(
      Math.round(dx * cursorSensitivity),
      Math.round(dy * cursorSensitivity)
    );
  });

  function finishPadPointer(event, cancelled) {
    delete padPointers[event.pointerId];

    if (stripPointer === event.pointerId) {
      W2IN.pointer.button(stripButton, false);
      (stripButton === 'left' ? el.padLeft : el.padRight).classList.remove('pressed');
      stripPointer = null;
      stripButton = null;
      return;
    }
    if (!padGesture) return;

    if (padGesture.mode === 'scroll') {
      if (event.pointerId !== padGesture.a && event.pointerId !== padGesture.b) return;
      var wasTap = !padGesture.sent &&
        padGesture.totalDist < 24 &&
        performance.now() - padGesture.startTime < 280;
      var remaining = Object.keys(padPointers).map(Number)[0];
      if (remaining != null) {
        startMoveGesture(event, remaining, padPointers[remaining].x, padPointers[remaining].y);
      } else {
        padGesture = null;
      }
      if (wasTap && !cancelled) {
        W2IN.pointer.click('right');
        haptic('tap');
      }
      return;
    }

    if (padGesture.id !== event.pointerId) return;
    clearTimeout(padGesture.longTimer);
    var tapped = !cancelled && !padGesture.longFired &&
      padGesture.totalDist < 24 &&
      performance.now() - padGesture.startTime < 280;
    if (padLeftHeld) releasePadLeft();
    if (tapped) {
      W2IN.pointer.click('left');
      haptic('tap');
    }
    padGesture = null;
  }

  el.mousePad.addEventListener('pointerup', function (event) { finishPadPointer(event, false); });
  el.mousePad.addEventListener('pointercancel', function (event) { finishPadPointer(event, true); });
  el.mousePad.addEventListener('contextmenu', function (event) { event.preventDefault(); });

  // ---------- presets ----------

  function selectPreset(name) {
    if (!state.presets[name]) return;
    saveActivePreset();
    state.activePreset = name;
    mapping = state.presets[name];
    syncSlots();
    persist();
    renderAll();
    log(fmt(t('presetApplied'), [name]));
  }

  el.presetButton.addEventListener('click', function () {
    renderPresetList();
    el.presetDialog.showModal();
  });

  el.presetSelect.addEventListener('change', function (event) {
    selectPreset(event.target.value);
  });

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

  el.presetNew.addEventListener('click', function () {
    askName(t('newPreset'), '', function (name) {
      if (state.presets[name]) { log(t('nameExists'), true); return false; }
      state.presets[name] = MODEL.cloneMappings(mapping);
      state.activePreset = name;
      mapping = state.presets[name];
      syncSlots();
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
      mapping = state.presets[name];
      persist();
      renderAll();
      return true;
    });
  });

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

  el.presetDelete.addEventListener('click', function () {
    if (Object.keys(state.presets).length <= 1) {
      log(t('lastPreset'), true);
      return;
    }
    var name = state.activePreset;
    askConfirm(t('confirmTitle'), fmt(t('deletePreset'), [name]), function () {
      delete state.presets[name];
      state.activePreset = Object.keys(state.presets)[0];
      mapping = state.presets[state.activePreset];
      syncSlots();
      persist();
      renderAll();
    });
  });

  // ---------- JSON ----------

  function exportJson() {
    saveActivePreset();
    return JSON.stringify(MODEL.exportJson(state), null, 2);
  }

  function openJsonDialog(title, text) {
    el.jsonTitle.textContent = title || t('jsonTitle');
    el.jsonText.value = text || '';
    el.jsonDialog.showModal();
  }

  el.jsonExport.addEventListener('click', function () {
    openJsonDialog(t('exportTitle'), exportJson());
  });

  el.jsonImport.addEventListener('click', function () {
    openJsonDialog(t('jsonTitle'), '');
  });

  el.jsonSave.addEventListener('click', function () {
    var json = exportJson();
    W2IN.document.save(json, {
      suggestedName: 'WingRDPad-VN-presets.json',
      mimeType: 'application/json'
    }).then(function (result) {
      if (result.cancelled) log(t('fileCancelled'));
      else log(t('fileSaved') + (result.name ? ': ' + result.name : ''));
    }).catch(function (error) {
      log(fmt(t('docFailed'), [error.message]), true);
    });
  });

  el.jsonOpen.addEventListener('click', function () {
    W2IN.document.open({ mimeTypes: ['application/json', 'text/plain'] }).then(function (result) {
      if (result.cancelled) { log(t('fileCancelled')); return; }
      openJsonDialog(result.name || t('jsonTitle'), result.text || '');
      log(t('fileOpened') + (result.name ? ': ' + result.name : ''));
    }).catch(function (error) {
      log(fmt(t('docFailed'), [error.message]), true);
    });
  });

  el.settingsReset.addEventListener('click', function () {
    askConfirm(t('confirmTitle'), t('resetConfirm'), function () {
      var defaults = MODEL.createState().presets.Default;
      ACTIONS.forEach(function (action) {
        mapping[action] = JSON.parse(JSON.stringify(defaults[action]));
      });
      syncSlots();
      persist();
      renderAll();
      log(t('resetDone'));
    });
  });

  el.settingsLicense.addEventListener('click', function () {
    el.licenseText.textContent = LICENSE_TEXT;
    el.licenseDialog.showModal();
  });
  el.licenseClose.addEventListener('click', function () { el.licenseDialog.close(); });
  el.settingsClose.addEventListener('click', function () { setScreen('vn'); });

  el.jsonApply.addEventListener('click', function () {
    try {
      var next = MODEL.parseJson(el.jsonText.value, state);
      state.presets = next.presets;
      state.activePreset = next.activePreset;
      mapping = state.presets[state.activePreset];
      syncSlots();
      persist();
      renderAll();
      log(t('importDone'));
      el.jsonDialog.close();
    } catch (error) {
      log(fmt(t('jsonInvalid'), [error.message]), true);
    }
  });

  el.jsonCopy.addEventListener('click', function () {
    if (ackOk(W2IN.clipboard.write(el.jsonText.value))) log(t('copied'));
    else log(t('copyFailed'), true);
  });

  el.jsonSaveFile.addEventListener('click', function () {
    W2IN.document.save(el.jsonText.value, {
      suggestedName: 'WingRDPad-VN-presets.json',
      mimeType: 'application/json'
    }).then(function (result) {
      if (result.cancelled) log(t('fileCancelled'));
      else log(t('fileSaved') + (result.name ? ': ' + result.name : ''));
    }).catch(function (error) {
      log(fmt(t('docFailed'), [error.message]), true);
    });
  });

  el.jsonClose.addEventListener('click', function () { el.jsonDialog.close(); });

  // ---------- SDK events ----------

  function applyConfig(config) {
    if (!config) return;
    naturalScroll = !!config.naturalScroll;
    if (typeof config.cursorSpeed === 'number') {
      cursorSensitivity = Math.max(0.5, Math.min(3, config.cursorSpeed));
    }
    if (typeof config.scrollSpeed === 'number') {
      scrollFactor = 1.5 * Math.max(0.5, Math.min(3, config.scrollSpeed));
    }
    document.body.classList.toggle('light', config.theme === 'light');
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

  W2IN.on('ready', function (session) {
    connection = session.transport ? session.transport.state : connection;
    renderStatus();
    log('session ready: permissions=' + (session.permissions || []).join(','));
    if (session.display) applyConfig(session.display);
    restore();
  });

  W2IN.on('config', applyConfig);

  W2IN.on('transport', function (event) {
    connection = event.state;
    renderStatus();
    if (event.state === 'disconnected') {
      releasePadLeft();
      W2IN.releaseAll();
    }
  });

  W2IN.on('permissions', function (event) {
    log('permissions: ' + ((event.permissions || []).join(',') || '-'));
  });

  W2IN.on('released', function (event) {
    releasePadLeft();
    log('native released ' + event.count + ' input(s): ' + event.reason);
  });

  W2IN.on('error', function (error) {
    if (error.code === 'NOT_CONNECTED') return;
    log('error ' + error.code + ': ' + error.message, true);
  });

  document.addEventListener('visibilitychange', function () {
    if (document.hidden) {
      releasePadLeft();
      W2IN.releaseAll();
    }
  });

  // ---------- reference self-test ----------

  function sleep(ms) {
    return new Promise(function (resolve) { setTimeout(resolve, ms); });
  }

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

  async function vnSelfTest() {
    var failures = [];
    function check(name, condition) {
      if (condition) log('VN test ' + name + ': ok');
      else { failures.push(name); log('VN test ' + name + ': FAIL', true); }
    }

    try {
      var retries = 0;
      while (W2IN.transport !== 'connected' && retries++ < 20) await sleep(500);
      if (W2IN.transport !== 'connected') {
        log('VN test aborted: TCP is not connected', true);
        return;
      }

      ACTIONS.forEach(function (action) { sendKeySequence(action); });
      await sleep(200);

      var roundtrip = MODEL.importJson(JSON.parse(exportJson()), state);
      check('preset roundtrip', !!roundtrip.presets[roundtrip.activePreset]);

      setScreen('mouse');
      var rect = el.mousePad.getBoundingClientRect();
      var cx = rect.left + rect.width / 2;
      var cy = rect.top + rect.height / 3;
      dispatchPointer(el.mousePad, 'pointerdown', 1, cx, cy);
      dispatchPointer(el.mousePad, 'pointerup', 1, cx, cy);
      await sleep(80);
      dispatchPointer(el.mousePad, 'pointerdown', 2, cx, cy);
      dispatchPointer(el.mousePad, 'pointermove', 2, cx + 20, cy + 10);
      dispatchPointer(el.mousePad, 'pointerup', 2, cx + 20, cy + 10);
      await sleep(80);
      // Two-finger scroll.
      dispatchPointer(el.mousePad, 'pointerdown', 3, cx, cy);
      dispatchPointer(el.mousePad, 'pointerdown', 4, cx + 30, cy + 20);
      dispatchPointer(el.mousePad, 'pointermove', 3, cx, cy + 30);
      dispatchPointer(el.mousePad, 'pointermove', 4, cx + 30, cy + 50);
      dispatchPointer(el.mousePad, 'pointerup', 3, cx, cy + 30);
      dispatchPointer(el.mousePad, 'pointerup', 4, cx + 30, cy + 50);
      await sleep(80);
      setScreen('vn');

      var backlogRect = el.backlog.getBoundingClientRect();
      dispatchPointer(el.backlog, 'pointerdown', 5,
        backlogRect.left + 20, backlogRect.top + backlogRect.height / 2);
      dispatchPointer(el.backlog, 'pointermove', 5,
        backlogRect.left + 20, backlogRect.top + backlogRect.height / 2 - 50);
      dispatchPointer(el.backlog, 'pointerup', 5,
        backlogRect.left + 20, backlogRect.top + backlogRect.height / 2 - 50);
      await sleep(80);

      W2IN.releaseAll();
      releasePadLeft();
      log(failures.length ? 'VN test FAILED: ' + failures.join(', ') : 'VN test PASSED',
        failures.length > 0);
    } catch (error) {
      log('VN test crashed: ' + (error && error.message ? error.message : error), true);
    }
  }

  window.runW2inVnTest = vnSelfTest;

  // ---------- boot ----------

  syncSlots();
  renderAll();
  setScreen('vn');
  log('VN pad loaded; web ' + (W2IN.ready ? 'ready' : 'waiting'));
})();
