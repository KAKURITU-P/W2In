/*
 * W2IN VN Pad - faithful port of WingRDPad-VN 1.0.0 (Apache License 2.0).
 * Layout, thresholds and state transitions are derived from:
 *   MainActivity.kt, SettingsScreen.kt, MousePadView.kt, BacklogButton.kt,
 *   HoldProgressButton.kt, VnActionButton.kt, ConnectionDot.kt, KeyCatalog.kt
 *
 * W2IN has no Android MotionEvent; Pointer Events are mapped one-to-one onto
 * the upstream gesture state machine. Pointer deltas are divided by two
 * because the legacy transport doubles pointer.move before Display applies
 * its own x2 sensitivity, keeping the end-to-end cursor speed identical.
 */
(function () {
  'use strict';

  var M = window.W2IN_VN_MODEL;
  var W = window.W2IN || null;

  var HOLD_MS = 550;
  var TAP_MAX_DIST_RAW = 24;       // MousePadView.kt: raw pixels
  var TAP_MAX_TIME = 280;
  var LONG_PRESS_TIME = 420;
  var BUTTON_STRIP_DP = 54;
  var VN_SLOP_DP = 18;
  var BACKLOG_WHEEL_STEP_DP = 34;
  var BACKLOG_FLICK_THRESHOLD_DP = 36;
  var BACKLOG_FLICK_MAX_TIME = 1000;
  var BACKLOG_TAP_MAX_TIME = 500;

  var dpr = window.devicePixelRatio || 1;
  var TAP_MAX_DIST = TAP_MAX_DIST_RAW / dpr; // raw Android px -> CSS px

  var I18N = {
    ja: {
      settings: '設定', save: 'セーブ', load: 'ロード', mouse: 'マウス',
      auto: 'オート', backlog: 'バックログ', forward: '送り', esc: 'ESC',
      connecting: '接続中…', connected: '接続完了', reconnecting: '再接続中…',
      presets: 'プリセット', presetButton: 'プリセット: %s ▾',
      settingsTitle: 'キー割り当て設定', close: '閉じる',
      settingsHint: 'プルダウンで「アルファベット・数字」を選ぶと入力BOXが出ます。空欄は「なし」になります。',
      export: 'エクスポート', import: 'インポート', reset: '初期化', license: 'ライセンス',
      resetConfirm: 'すべての割り当てを既定値に戻しますか？',
      presetNew: '新規', presetRename: '名前変更', presetDelete: '削除',
      presetHint: '選択中のプリセットへ自動保存されます。「新規」は現在の割り当てを複製して作成します。',
      presetNewTitle: 'プリセットを新規作成', presetRenameTitle: 'プリセット名を変更',
      presetDeleteTitle: 'プリセットを削除', presetDeleteConfirm: '「%s」を削除しますか？',
      presetNameHint: 'プリセット名', presetNameRequired: '名前を入力してください',
      presetNameExists: '同じ名前のプリセットがあります', presetLast: 'プリセットは最低1つ必要です',
      presetCreated: 'プリセット「%s」を作成しました', presetRenamed: 'プリセット名を変更しました',
      presetDeleted: 'プリセットを削除しました', presetDefaultName: 'プリセット %d',
      presetApplied: 'プリセット「%s」を適用しました', presetDefaultLabel: '既定',
      textHint: 'A-Z / 0-9', slotNone: 'なし', slotLabel: 'S%d',
      keyTypeText: 'アルファベット・数字',
      actionSave: 'セーブ', actionLoad: 'ロード', actionAuto: 'オート',
      actionBacklog: 'バックログ', actionForward: '送り',
      backlogSwipeHint: 'スワイプでスクロール',
      exportTitle: 'JSONエクスポート', exportCopyAll: 'すべてコピー',
      exportSave: 'ファイル保存', exportCopied: 'クリップボードにコピーしました',
      importLoaded: 'JSONを読み込みました', importInvalid: 'JSONの形式が不正です',
      importReadFailed: 'ファイル読み込み失敗: %s', exportSaved: 'JSONを保存しました',
      exportSaveFailed: 'ファイル保存失敗: %s', cancel: 'キャンセル', ok: 'OK',
      licenseTitle: 'ライセンス',
      licenseNotice: 'WingRDPad VN\n\nCopyright 2026 かくりつ（確率P）\n\nApache License, Version 2.0 でライセンスされています。\nライセンスの全文は http://www.apache.org/licenses/LICENSE-2.0 にあります。\n\nサードパーティライセンス\nWingRDP（Apache License 2.0）\n\nこのW2IN移植版はWingRDPad-VNのUI・操作体系を忠実に再現することを目的としています。\nCopyright 2026 かくりつ（確率P）',
      sysNone: 'なし（未設定）', sysEnter: 'Enter', sysSpace: 'Space', sysCtrl: 'Ctrl',
      sysShift: 'Shift', sysAlt: 'Alt', sysEsc: 'Esc', sysTab: 'Tab',
      sysBackspace: 'Backspace', sysDelete: 'Delete', sysUp: '上矢印', sysDown: '下矢印',
      sysF1: 'F1', sysF2: 'F2', sysF3: 'F3', sysF4: 'F4', sysF5: 'F5', sysF6: 'F6',
      sysF7: 'F7', sysF8: 'F8', sysF9: 'F9', sysF10: 'F10', sysF11: 'F11', sysF12: 'F12',
      sysLeft: '左矢印', sysRight: '右矢印', sysPageup: 'PageUp', sysPagedown: 'PageDown',
      sysHome: 'Home', sysEnd: 'End', sysLeftClick: '左クリック', sysRightClick: '右クリック',
      sysWheelUp: 'ホイール上', sysWheelDown: 'ホイール下'
    },
    en: {
      settings: 'Settings', save: 'Save', load: 'Load', mouse: 'Mouse',
      auto: 'Auto', backlog: 'Backlog', forward: 'Forward', esc: 'ESC',
      connecting: 'Connecting…', connected: 'Connected', reconnecting: 'Reconnecting…',
      presets: 'Presets', presetButton: 'Presets: %s ▾',
      settingsTitle: 'Key Assignment Settings', close: 'Close',
      settingsHint: 'Select Letters / Numbers in a dropdown to show a text box. Blank becomes None.',
      export: 'Export', import: 'Import', reset: 'Reset', license: 'License',
      resetConfirm: 'Reset all assignments to the defaults?',
      presetNew: 'New', presetRename: 'Rename', presetDelete: 'Delete',
      presetHint: 'Changes are saved automatically to the selected preset. New duplicates the current assignments.',
      presetNewTitle: 'Create a new preset', presetRenameTitle: 'Rename preset',
      presetDeleteTitle: 'Delete preset', presetDeleteConfirm: 'Delete %s?',
      presetNameHint: 'Preset name', presetNameRequired: 'Enter a name',
      presetNameExists: 'A preset with that name already exists', presetLast: 'At least one preset is required',
      presetCreated: 'Preset %s created', presetRenamed: 'Preset renamed',
      presetDeleted: 'Preset deleted', presetDefaultName: 'Preset %d',
      presetApplied: 'Preset %s applied', presetDefaultLabel: 'Default',
      textHint: 'A-Z / 0-9', slotNone: 'None', slotLabel: 'S%d',
      keyTypeText: 'Letters / Numbers',
      actionSave: 'Save', actionLoad: 'Load', actionAuto: 'Auto',
      actionBacklog: 'Backlog', actionForward: 'Forward',
      backlogSwipeHint: 'Swipe to scroll',
      exportTitle: 'JSON Export', exportCopyAll: 'Copy all',
      exportSave: 'Save file', exportCopied: 'Copied to clipboard',
      importLoaded: 'JSON loaded', importInvalid: 'Invalid JSON format',
      importReadFailed: 'Failed to read file: %s', exportSaved: 'JSON saved',
      exportSaveFailed: 'Failed to save file: %s', cancel: 'Cancel', ok: 'OK',
      licenseTitle: 'License',
      licenseNotice: 'WingRDPad VN\n\nCopyright 2026 kakuritu (Kakuritsu P)\n\nLicensed under the Apache License, Version 2.0.\nYou may obtain a copy of the License at http://www.apache.org/licenses/LICENSE-2.0\n\nThird-party licenses\nWingRDP (Apache License 2.0)\n\nThis W2IN port aims to faithfully reproduce the WingRDPad-VN UI and interaction model.\nCopyright 2026 kakuritu (Kakuritsu P)',
      sysNone: 'None (not set)', sysEnter: 'Enter', sysSpace: 'Space', sysCtrl: 'Ctrl',
      sysShift: 'Shift', sysAlt: 'Alt', sysEsc: 'Esc', sysTab: 'Tab',
      sysBackspace: 'Backspace', sysDelete: 'Delete', sysUp: 'Up arrow', sysDown: 'Down arrow',
      sysF1: 'F1', sysF2: 'F2', sysF3: 'F3', sysF4: 'F4', sysF5: 'F5', sysF6: 'F6',
      sysF7: 'F7', sysF8: 'F8', sysF9: 'F9', sysF10: 'F10', sysF11: 'F11', sysF12: 'F12',
      sysLeft: 'Left arrow', sysRight: 'Right arrow', sysPageup: 'PageUp', sysPagedown: 'PageDown',
      sysHome: 'Home', sysEnd: 'End', sysLeftClick: 'Left click', sysRightClick: 'Right click',
      sysWheelUp: 'Wheel up', sysWheelDown: 'Wheel down'
    }
  };

  var lang = 'en';
  var explicitTheme = '';
  var state = { presets: {}, presetOrder: [], activePreset: '' };
  var mapping = {};
  var mouseMode = false;
  var settingsVisible = false;
  var sensitivity = 1.5;
  var scrollFactor = 1.5;
  var naturalScroll = false;

  var el = {};
  var slotViews = {};
  var settingsBuilt = false;
  var dialogCallback = null;

  function $(id) { return document.getElementById(id); }
  function t(key) { return (I18N[lang] && I18N[lang][key]) || I18N.en[key] || key; }
  function fmt(key, value) {
    return t(key).replace('%s', value).replace('%d', value);
  }
  function pad2(n) { return n < 10 ? '0' + n : String(n); }

  // ---------- W2IN bridge ----------

  function ackOk(ack, quiet) {
    if (!ack || ack.ok !== false) return true;
    if (!quiet) toast(String(ack.error && ack.error.code ? ack.error.code : 'error'));
    return false;
  }
  function haptic(effect) {
    if (W && W.haptic) ackOk(W.haptic.play(effect), true);
  }
  function pointerMove(dx, dy) {
    while (dx || dy) {
      var stepX = Math.max(-2048, Math.min(2048, dx));
      var stepY = Math.max(-2048, Math.min(2048, dy));
      if (W && W.pointer) ackOk(W.pointer.move(stepX, stepY), true);
      dx -= stepX;
      dy -= stepY;
      if (!stepX && !stepY) break;
    }
  }
  function pointerScroll(dx, dy) {
    while (dx || dy) {
      var stepX = Math.max(-1200, Math.min(1200, dx));
      var stepY = Math.max(-1200, Math.min(1200, dy));
      if (W && W.pointer) ackOk(W.pointer.scroll(stepX, stepY), true);
      dx -= stepX;
      dy -= stepY;
      if (!stepX && !stepY) break;
    }
  }
  function pointerClick(button) {
    if (W && W.pointer) ackOk(W.pointer.click(button), true);
  }
  function pointerButton(button, down) {
    if (W && W.pointer) ackOk(W.pointer.button(button, down), true);
  }
  function keyDown(code) { if (W && W.key) ackOk(W.key.down(code), true); }
  function keyUp(code) { if (W && W.key) ackOk(W.key.up(code), true); }
  function keyTap(code) { if (W && W.key) ackOk(W.key.tap(code), true); }

  function storageGet(key) {
    if (W && W.storage) {
      return W.storage.get(key).catch(function () { return null; });
    }
    try { return Promise.resolve(window.localStorage.getItem(key)); } catch (e) { return Promise.resolve(null); }
  }
  function storageSet(key, value) {
    if (W && W.storage) {
      return W.storage.set(key, value).catch(function () { return false; });
    }
    try { window.localStorage.setItem(key, value); } catch (e) { /* ignore */ }
    return Promise.resolve(true);
  }

  // ---------- language and theme ----------

  function normalizeLanguage(value) {
    var tag = String(value || '').trim().toLowerCase();
    if (tag.indexOf('ja') === 0) return 'ja';
    if (tag.indexOf('en') === 0) return 'en';
    var nav = String(navigator.language || 'en').toLowerCase();
    return nav.indexOf('ja') === 0 ? 'ja' : 'en';
  }

  function systemPrefersDark() {
    return !!(window.matchMedia && window.matchMedia('(prefers-color-scheme: dark)').matches);
  }

  function applyTheme(theme) {
    explicitTheme = theme === 'dark' || theme === 'light' ? theme : '';
    var dark = explicitTheme ? explicitTheme === 'dark' : systemPrefersDark();
    document.body.classList.toggle('dark', dark);
  }

  function setLanguage(next) {
    var value = normalizeLanguage(next);
    if (value === lang) return;
    lang = value;
    document.documentElement.lang = lang;
    renderAll();
  }

  // ---------- state persistence ----------

  function presetsToObject() {
    var obj = {};
    state.presetOrder.forEach(function (name) {
      if (state.presets[name]) obj[name] = M.mappingsToJson(state.presets[name]);
    });
    Object.keys(state.presets).forEach(function (name) {
      if (!Object.prototype.hasOwnProperty.call(obj, name)) obj[name] = M.mappingsToJson(state.presets[name]);
    });
    return obj;
  }

  var saveChain = Promise.resolve();
  function enqueueSave(fn) {
    saveChain = saveChain.then(fn, fn);
  }

  function persistPresets() {
    var payload = JSON.stringify(presetsToObject());
    var active = state.activePreset;
    enqueueSave(function () {
      return storageSet('key_presets', payload).then(function () {
        return storageSet('active_preset', active);
      });
    });
  }

  function persistMappings() {
    var payload = JSON.stringify(M.mappingsToJson(mapping));
    enqueueSave(function () { return storageSet('key_mappings', payload); });
  }

  function persistAll() {
    state.presets[state.activePreset] = M.cloneMappings(mapping);
    persistPresets();
    persistMappings();
  }

  function sanitizePresetsObject(obj) {
    var presets = {};
    var order = [];
    Object.keys(obj || {}).forEach(function (name) {
      var source = obj[name];
      if (!source || typeof source !== 'object') return;
      try {
        presets[name] = M.parseMappings(source);
        order.push(name);
      } catch (e) { /* skip an unreadable preset, keep the rest */ }
    });
    return { presets: presets, order: order };
  }

  function ensureDefaultPreset() {
    var localized = t('presetDefaultLabel');
    if (!state.presets[localized]) {
      var oldName = ['既定', 'Default'].filter(function (n) { return n !== localized && state.presets[n]; })[0];
      if (oldName) {
        var rebuilt = {};
        var order = [];
        state.presetOrder.forEach(function (name) {
          var target = name === oldName ? localized : name;
          rebuilt[target] = state.presets[name];
          order.push(target);
        });
        Object.keys(state.presets).forEach(function (name) {
          if (!rebuilt[name] && name !== oldName) { rebuilt[name] = state.presets[name]; order.push(name); }
        });
        if (state.activePreset === oldName) state.activePreset = localized;
        state.presets = rebuilt;
        state.presetOrder = order;
      }
    }
    if (!state.presetOrder.length) {
      var initial = M.createInitialState(localized);
      state.presets = initial.presets;
      state.presetOrder = [localized];
      state.activePreset = localized;
    }
    if (!state.presets[state.activePreset]) state.activePreset = state.presetOrder[0];
  }

  function loadState() {
    return Promise.all([
      storageGet('key_presets'),
      storageGet('active_preset'),
      storageGet('key_mappings'),
      storageGet('vn.settings')
    ]).then(function (values) {
      var rawPresets = values[0];
      var rawActive = values[1];
      var rawMappings = values[2];
      var legacy = values[3];
      var loaded = { presets: {}, order: [] };

      if (rawPresets) {
        try {
          loaded = sanitizePresetsObject(JSON.parse(rawPresets));
        } catch (e) { loaded = { presets: {}, order: [] }; }
      }
      if (!loaded.order.length && legacy) {
        // Existing W2IN VN package storage: { presets, activePreset }.
        try {
          var parsedLegacy = JSON.parse(legacy);
          loaded = sanitizePresetsObject(parsedLegacy.presets || {});
          if (!rawActive && parsedLegacy.activePreset) rawActive = parsedLegacy.activePreset;
        } catch (e) { /* ignore */ }
      }

      state.presets = loaded.presets;
      state.presetOrder = loaded.order;
      state.activePreset = rawActive && state.presets[rawActive] ? rawActive : (loaded.order[0] || '');
      ensureDefaultPreset();

      if (rawMappings && state.activePreset) {
        try {
          var parsed = JSON.parse(rawMappings);
          if (parsed && typeof parsed === 'object') state.presets[state.activePreset] = M.parseMappings(parsed);
        } catch (e) { /* keep preset value */ }
      }
      mapping = M.cloneMappings(state.presets[state.activePreset]);
      persistAll();
    });
  }

  // ---------- labels ----------

  function optionLabel(option) {
    var parts = String(option.labelKey).split('.');
    var key = 'sys' + (parts[1] ? parts[1].charAt(0).toUpperCase() + parts[1].slice(1) : '');
    return t(key);
  }

  function labelForEntry(entry) {
    if (entry.text != null) return entry.text;
    if (entry.mouse !== 'none') {
      for (var i = 0; i < M.SYSTEM_OPTIONS.length; i++) {
        if (M.SYSTEM_OPTIONS[i].mouse === entry.mouse) return optionLabel(M.SYSTEM_OPTIONS[i]);
      }
    }
    for (var j = 0; j < M.SYSTEM_OPTIONS.length; j++) {
      var o = M.SYSTEM_OPTIONS[j];
      if (o.mouse === 'none' && o.sc === entry.sc && o.ext === !!entry.ext) return optionLabel(o);
    }
    return t('slotNone');
  }

  function mappingSummary(target) {
    var entries = ((target && target.entries) || []).filter(function (e) { return !M.isNone(e); });
    if (!entries.length) return t('slotNone');
    return entries.map(labelForEntry).join(' + ');
  }

  function actionLabel(action) {
    return t('action' + action.charAt(0).toUpperCase() + action.slice(1));
  }

  function renderMappings() {
    $('mapping-auto').textContent = mappingSummary(mapping.auto);
    $('mapping-backlog').textContent = mappingSummary(mapping.backlog);
    $('mapping-forward').textContent = mappingSummary(mapping.forward);
  }

  function renderPresetButton() {
    var label = fmt('presetButton', state.activePreset);
    el.presetButton.textContent = label;
    el.presetButton.setAttribute('aria-label', label.replace(' ▾', ''));
  }

  function renderStatic() {
    el.settings.textContent = t('settings');
    el.saveLabel.textContent = t('save');
    el.loadLabel.textContent = t('load');
    el.mouse.textContent = t('mouse');
    el.escLabel.textContent = t('esc');
    el.autoLabel.textContent = t('auto');
    el.backlogLabel.textContent = t('backlog');
    el.forwardLabel.textContent = t('forward');
    $('backlog-hint').textContent = t('backlogSwipeHint');
    renderPresetButton();
    renderConnection();
  }

  function renderAll() {
    renderStatic();
    renderMappings();
    renderMode();
    if (settingsBuilt) {
      renderSettingsLabels();
      renderPresetSelect();
      refreshAllSlots();
    }
  }

  // ---------- connection indicator ----------

  var connectionState = 'connecting';

  function hexToRgba(hex, alpha) {
    var value = String(hex || '#8494a3').trim().replace('#', '');
    if (value.length === 3) value = value.split('').map(function (c) { return c + c; }).join('');
    var num = parseInt(value, 16);
    return 'rgba(' + ((num >> 16) & 255) + ',' + ((num >> 8) & 255) + ',' + (num & 255) + ',' + alpha + ')';
  }

  function renderConnection() {
    var styles = getComputedStyle(document.body);
    var color;
    var text;
    if (connectionState === 'connected') {
      color = styles.getPropertyValue('--success').trim();
      text = t('connected');
    } else if (connectionState === 'disconnected') {
      color = styles.getPropertyValue('--error').trim();
      text = t('reconnecting');
    } else {
      color = styles.getPropertyValue('--text-hint').trim();
      text = t('connecting');
    }
    var dot = $('connection-dot');
    dot.style.setProperty('--dot-color', color);
    dot.style.setProperty('--dot-halo', hexToRgba(color, 0.15));
    dot.setAttribute('aria-label', text);
    dot.title = text;
  }

  // ---------- key sending (MainActivity.sendKeySequence) ----------

  function sendMouseAction(action) {
    if (action === 'left') pointerClick('left');
    else if (action === 'right') pointerClick('right');
    else if (action === 'wheel_up') pointerScroll(0, 120);
    else if (action === 'wheel_down') pointerScroll(0, -120);
  }

  function sendKeySequence(action) {
    var target = mapping[action];
    if (!target) return;
    var entries = target.entries.filter(function (e) { return !M.isNone(e); });
    if (action === 'backlog') {
      entries = entries.filter(function (e) {
        return !(e.ext && (e.sc === 0x49 || e.sc === 0x51));
      });
    }
    if (!entries.length) return;
    var modifiers = entries.filter(M.isModifier);
    var ordinary = entries.filter(function (e) { return !M.isModifier(e); });

    modifiers.forEach(function (e) { keyDown(e.sc); });
    if (!ordinary.length) {
      modifiers.slice().reverse().forEach(function (e) { keyUp(e.sc); });
      return;
    }
    ordinary.forEach(function (e) {
      if (e.text != null) {
        var sc = M.scanCodeForChar(e.text.charAt(0));
        if (sc > 0) keyTap(sc);
      } else if (e.mouse !== 'none') {
        sendMouseAction(e.mouse);
      } else if (e.sc > 0) {
        keyDown(e.sc);
        keyUp(e.sc);
      }
    });
    modifiers.slice().reverse().forEach(function (e) { keyUp(e.sc); });
  }

  function sendEsc() { keyTap(0x01); }

  function sendBacklogPageKey(up) {
    var sc = up ? 0x49 : 0x51;
    keyDown(sc);
    keyUp(sc);
  }

  // ---------- hold buttons ----------

  function blend(start, end, fraction) {
    function channel(hex, shift) { return (parseInt(hex.replace('#', ''), 16) >> shift) & 255; }
    var f = Math.max(0, Math.min(1, fraction));
    var r = Math.round(channel(start, 16) + (channel(end, 16) - channel(start, 16)) * f);
    var g = Math.round(channel(start, 8) + (channel(end, 8) - channel(start, 8)) * f);
    var b = Math.round(channel(start, 0) + (channel(end, 0) - channel(start, 0)) * f);
    return 'rgb(' + r + ',' + g + ',' + b + ')';
  }

  function setupHold(button, action, startVar, endVar) {
    var fill = button.querySelector('.hold-fill');
    var label = button.querySelector('.hold-label');
    var raf = 0;
    var startedAt = 0;
    var holding = false;
    var fired = false;
    var startColor = '#21825b';
    var endColor = '#2fa36f';

    function progress(value) {
      fill.style.width = (value * 100) + '%';
      fill.style.background = blend(startColor, endColor, value);
      label.style.color = value > 0.42 ? '#ffffff' : 'var(--key-text)';
    }

    function frame(now) {
      var value = Math.min(1, (now - startedAt) / HOLD_MS);
      progress(value);
      if (value < 1) {
        raf = window.requestAnimationFrame(frame);
      } else if (holding && !fired) {
        fired = true;
        haptic('confirm');
        sendKeySequence(action);
      }
    }

    function down(event) {
      if (holding) return;
      event.preventDefault();
      if (button.setPointerCapture && event.pointerId != null) {
        try { button.setPointerCapture(event.pointerId); } catch (e) { /* ignore */ }
      }
      var styles = getComputedStyle(document.body);
      startColor = styles.getPropertyValue(startVar).trim() || startColor;
      endColor = styles.getPropertyValue(endVar).trim() || endColor;
      holding = true;
      fired = false;
      startedAt = window.performance.now();
      progress(0);
      button.classList.add('pressed');
      raf = window.requestAnimationFrame(frame);
    }

    function up() {
      if (!holding) return;
      holding = false;
      window.cancelAnimationFrame(raf);
      progress(0);
      button.classList.remove('pressed');
    }

    button.addEventListener('pointerdown', down);
    button.addEventListener('pointerup', up);
    button.addEventListener('pointercancel', up);
    button.addEventListener('lostpointercapture', up);
  }

  // ---------- VN action buttons ----------

  function setupVnAction(button, onTrigger) {
    var downX = 0;
    var downY = 0;
    var pressed = false;
    var moved = false;

    function down(event) {
      if (pressed) return;
      event.preventDefault();
      if (button.setPointerCapture && event.pointerId != null) {
        try { button.setPointerCapture(event.pointerId); } catch (e) { /* ignore */ }
      }
      pressed = true;
      moved = false;
      downX = event.clientX;
      downY = event.clientY;
      button.classList.add('pressed');
    }
    function move(event) {
      if (!pressed) return;
      if (Math.abs(event.clientX - downX) > VN_SLOP_DP || Math.abs(event.clientY - downY) > VN_SLOP_DP) moved = true;
    }
    function up(event) {
      if (!pressed) return;
      var wasPressed = pressed;
      pressed = false;
      button.classList.remove('pressed');
      if (wasPressed && !moved && event.type !== 'pointercancel') {
        haptic('tap');
        onTrigger();
      }
    }
    button.addEventListener('pointerdown', down);
    button.addEventListener('pointermove', move);
    button.addEventListener('pointerup', up);
    button.addEventListener('pointercancel', up);
  }

  // ---------- backlog button ----------

  function setupBacklog(button) {
    var pressed = false;
    var moved = false;
    var downY = 0;
    var lastY = 0;
    var downTime = 0;
    var accumulated = 0;

    function flickMode() {
      if (state.activePreset === 'サノバウィッチ' || state.activePreset === '天神乱漫') return true;
      var entries = (mapping.backlog && mapping.backlog.entries) || [];
      for (var i = 0; i < entries.length; i++) {
        if (entries[i].ext && (entries[i].sc === 0x49 || entries[i].sc === 0x51)) return true;
      }
      return M.mappingsEqual(mapping, M.sanobaMappings());
    }

    function down(event) {
      if (pressed) return;
      event.preventDefault();
      if (button.setPointerCapture && event.pointerId != null) {
        try { button.setPointerCapture(event.pointerId); } catch (e) { /* ignore */ }
      }
      pressed = true;
      moved = false;
      downY = event.clientY;
      lastY = event.clientY;
      downTime = performance.now();
      accumulated = 0;
      button.classList.add('pressed');
    }

    function move(event) {
      if (!pressed) return;
      var dy = event.clientY - lastY;
      lastY = event.clientY;
      if (!moved && Math.abs(event.clientY - downY) > VN_SLOP_DP) moved = true;
      if (moved && !flickMode()) {
        accumulated += dy;
        while (Math.abs(accumulated) >= BACKLOG_WHEEL_STEP_DP) {
          var scrollUp = accumulated < 0;
          pointerScroll(0, scrollUp ? 120 : -120);
          accumulated += scrollUp ? BACKLOG_WHEEL_STEP_DP : -BACKLOG_WHEEL_STEP_DP;
        }
      }
    }

    function up(event) {
      if (!pressed) return;
      var wasPressed = pressed;
      var elapsed = performance.now() - downTime;
      pressed = false;
      button.classList.remove('pressed');
      if (wasPressed && flickMode() && moved && elapsed <= BACKLOG_FLICK_MAX_TIME) {
        var totalDy = event.clientY - downY;
        if (Math.abs(totalDy) >= BACKLOG_FLICK_THRESHOLD_DP) {
          haptic('tap');
          sendBacklogPageKey(totalDy < 0);
        }
      } else if (wasPressed && !moved && elapsed <= BACKLOG_TAP_MAX_TIME) {
        haptic('tap');
        sendKeySequence('backlog');
      }
    }

    button.addEventListener('pointerdown', down);
    button.addEventListener('pointermove', move);
    button.addEventListener('pointerup', up);
    button.addEventListener('pointercancel', up);
  }

  // ---------- mouse pad (MousePadView.kt) ----------

  function setupMousePad() {
    var pad = $('mouse-pad');
    var strip = $('mouse-strip');
    var leftHalf = $('mouse-left');
    var rightHalf = $('mouse-right');
    var guide = $('mouse-guide');

    var IDLE = 0, MOVE = 1, TWO_SCROLL = 2, BUTTON_LEFT = 3, BUTTON_RIGHT = 4;
    var gesture = IDLE;
    var activeIds = [];
    var pointers = {};
    var activePointerId = -1;
    var movePointerId = -1;
    var scrollA = -1;
    var scrollB = -1;
    var longPressFired = false;
    var suppressTap = false;
    var leftButtonHeld = false;
    var lastX = 0, lastY = 0;
    var lastAX = 0, lastAY = 0, lastBX = 0, lastBY = 0;
    var downTime = 0;
    var totalDist = 0;
    var scrollRemainderX = 0, scrollRemainderY = 0;
    var twoFingerScrollSent = false;
    var longPressTimer = 0;
    var pendingX = 0, pendingY = 0;

    function now() { return window.performance.now(); }

    function moveAreaBottom() {
      var rect = pad.getBoundingClientRect();
      return Math.max(0, rect.height - BUTTON_STRIP_DP);
    }

    function relative(event) {
      var rect = pad.getBoundingClientRect();
      return { x: event.clientX - rect.left, y: event.clientY - rect.top };
    }

    function firstOther(excluded, preferred) {
      if (preferred != null && preferred !== excluded && pointers[preferred]) return preferred;
      for (var i = 0; i < activeIds.length; i++) {
        if (activeIds[i] !== excluded) return activeIds[i];
      }
      return -1;
    }

    function untracked(excludedA, excludedB) {
      for (var i = 0; i < activeIds.length; i++) {
        var id = activeIds[i];
        if (id !== excludedA && id !== excludedB) return id;
      }
      return -1;
    }

    function emitMove(dx, dy) {
      var ux = Math.trunc(dx * sensitivity);
      var uy = Math.trunc(dy * sensitivity);
      if (!ux && !uy) return;
      var ax = pendingX + ux;
      var ay = pendingY + uy;
      var sx = Math.round(ax / 2);
      var sy = Math.round(ay / 2);
      pendingX = ax - sx * 2;
      pendingY = ay - sy * 2;
      pointerMove(sx, sy);
    }

    function updateStrip() {
      leftHalf.classList.toggle('pressed', gesture === BUTTON_LEFT);
      rightHalf.classList.toggle('pressed', gesture === BUTTON_RIGHT);
    }

    function resetGestureState() {
      gesture = IDLE;
      activePointerId = -1;
      movePointerId = -1;
      scrollA = -1;
      scrollB = -1;
      longPressFired = false;
      suppressTap = false;
      leftButtonHeld = false;
      totalDist = 0;
      scrollRemainderX = 0;
      scrollRemainderY = 0;
      twoFingerScrollSent = false;
      pendingX = 0;
      pendingY = 0;
      window.clearTimeout(longPressTimer);
      updateStrip();
    }

    function scheduleLongPress() {
      window.clearTimeout(longPressTimer);
      longPressTimer = window.setTimeout(function () {
        if (gesture === MOVE && activePointerId !== -1 && totalDist < TAP_MAX_DIST) {
          longPressFired = true;
          leftButtonHeld = true;
          suppressTap = true;
          haptic('long-press');
          pointerButton('left', true);
        }
      }, LONG_PRESS_TIME);
    }

    function handleDown(id, x, y) {
      window.clearTimeout(longPressTimer);
      resetGestureState();
      activePointerId = id;
      downTime = now();
      lastX = x;
      lastY = y;
      totalDist = 0;
      if (y >= moveAreaBottom()) {
        haptic('tap');
        if (x < pad.getBoundingClientRect().width / 2) {
          gesture = BUTTON_LEFT;
          pointerButton('left', true);
        } else {
          gesture = BUTTON_RIGHT;
          pointerButton('right', true);
        }
        updateStrip();
        return;
      }
      gesture = MOVE;
      scheduleLongPress();
    }

    function handlePointerDown(id, x, y) {
      if (gesture === MOVE) {
        window.clearTimeout(longPressTimer);
        if (leftButtonHeld) return;
        var firstId = activePointerId;
        if (!pointers[firstId]) return;
        gesture = TWO_SCROLL;
        scrollA = firstId;
        scrollB = id;
        lastAX = pointers[firstId].x;
        lastAY = pointers[firstId].y;
        lastBX = x;
        lastBY = y;
        scrollRemainderX = 0;
        scrollRemainderY = 0;
        twoFingerScrollSent = false;
        totalDist = 0;
        downTime = now();
        activePointerId = -1;
      } else if (gesture === BUTTON_LEFT || gesture === BUTTON_RIGHT) {
        if (movePointerId === -1 && y < moveAreaBottom()) {
          movePointerId = id;
          lastX = x;
          lastY = y;
        }
      }
    }

    function handleMove() {
      if (gesture === MOVE) {
        var p = pointers[activePointerId];
        if (!p) return;
        var dx = p.x - lastX;
        var dy = p.y - lastY;
        totalDist += Math.hypot(dx, dy);
        if (totalDist >= TAP_MAX_DIST && !leftButtonHeld) window.clearTimeout(longPressTimer);
        emitMove(dx, dy);
        lastX = p.x;
        lastY = p.y;
      } else if (gesture === TWO_SCROLL) {
        var a = pointers[scrollA];
        var b = pointers[scrollB];
        if (!a || !b) return;
        var midDx = (a.x + b.x - lastAX - lastBX) / 2;
        var midDy = (a.y + b.y - lastAY - lastBY) / 2;
        totalDist += Math.hypot(midDx, midDy);
        var direction = naturalScroll ? -1 : 1;
        var scaledX = midDx * scrollFactor * direction + scrollRemainderX;
        var scaledY = midDy * scrollFactor * direction + scrollRemainderY;
        var scrollX = Math.trunc(scaledX);
        var scrollY = Math.trunc(scaledY);
        scrollRemainderX = scaledX - scrollX;
        scrollRemainderY = scaledY - scrollY;
        if (scrollX || scrollY) {
          twoFingerScrollSent = true;
          pointerScroll(scrollX, scrollY);
        }
        lastAX = a.x; lastAY = a.y; lastBX = b.x; lastBY = b.y;
      } else if (gesture === BUTTON_LEFT || gesture === BUTTON_RIGHT) {
        if (movePointerId === -1) return;
        var mp = pointers[movePointerId];
        if (!mp) return;
        emitMove(mp.x - lastX, mp.y - lastY);
        lastX = mp.x;
        lastY = mp.y;
      }
    }

    function handlePointerUp(id, x, y) {
      if (gesture === TWO_SCROLL) {
        if (activeIds.length === 2) {
          if (!twoFingerScrollSent && totalDist < TAP_MAX_DIST && now() - downTime < TAP_MAX_TIME) {
            haptic('tap');
            pointerClick('right');
          }
          var remaining = firstOther(id, -1);
          scrollA = -1;
          scrollB = -1;
          if (remaining === -1) { gesture = IDLE; return; }
          activePointerId = remaining;
          lastX = pointers[remaining] ? pointers[remaining].x : x;
          lastY = pointers[remaining] ? pointers[remaining].y : y;
          var inStrip = lastY >= moveAreaBottom();
          if (inStrip && lastX < pad.getBoundingClientRect().width / 2) {
            pointerButton('left', true); gesture = BUTTON_LEFT;
          } else if (inStrip) {
            pointerButton('right', true); gesture = BUTTON_RIGHT;
          } else {
            gesture = MOVE;
          }
          longPressFired = false;
          suppressTap = true;
          downTime = now();
          totalDist = 0;
          updateStrip();
          return;
        }
        if (id === scrollA || id === scrollB) {
          var previous = id === scrollA ? scrollB : scrollA;
          var replacement = untracked(id, previous);
          if (replacement === -1) {
            gesture = IDLE; scrollA = -1; scrollB = -1;
          } else if (id === scrollA) {
            scrollA = replacement;
            setLastScrollPositions();
          } else {
            scrollB = replacement;
            setLastScrollPositions();
          }
        }
      } else if (gesture === MOVE) {
        if (id === activePointerId) {
          var remainingMove = firstOther(id, -1);
          if (remainingMove === -1) {
            if (leftButtonHeld) { pointerButton('left', false); leftButtonHeld = false; }
            gesture = IDLE;
            activePointerId = -1;
          } else {
            activePointerId = remainingMove;
            lastX = pointers[remainingMove] ? pointers[remainingMove].x : x;
            lastY = pointers[remainingMove] ? pointers[remainingMove].y : y;
            suppressTap = true;
          }
        }
      } else if (gesture === BUTTON_LEFT || gesture === BUTTON_RIGHT) {
        if (id === movePointerId) movePointerId = -1;
        if (id === activePointerId) {
          pointerButton(gesture === BUTTON_LEFT ? 'left' : 'right', false);
          updateStrip();
          var remainingButton = firstOther(id, -1);
          if (remainingButton === -1) {
            gesture = IDLE;
            activePointerId = -1;
          } else {
            activePointerId = remainingButton;
            lastX = pointers[remainingButton] ? pointers[remainingButton].x : x;
            lastY = pointers[remainingButton] ? pointers[remainingButton].y : y;
            gesture = MOVE;
            suppressTap = true;
            downTime = now();
            totalDist = 0;
          }
        }
      }
    }

    function setLastScrollPositions() {
      var a = pointers[scrollA];
      var b = pointers[scrollB];
      if (!a || !b) return;
      lastAX = a.x; lastAY = a.y; lastBX = b.x; lastBY = b.y;
    }

    function finishGesture(cancelled) {
      window.clearTimeout(longPressTimer);
      if (gesture === MOVE) {
        if (leftButtonHeld) {
          pointerButton('left', false);
          leftButtonHeld = false;
        } else if (!cancelled && !suppressTap && !longPressFired &&
            totalDist < TAP_MAX_DIST && now() - downTime < TAP_MAX_TIME) {
          haptic('tap');
          pointerClick('left');
        }
      } else if (gesture === TWO_SCROLL) {
        if (!cancelled && !twoFingerScrollSent && totalDist < TAP_MAX_DIST && now() - downTime < TAP_MAX_TIME) {
          haptic('tap');
          pointerClick('right');
        }
      } else if (gesture === BUTTON_LEFT) {
        pointerButton('left', false);
      } else if (gesture === BUTTON_RIGHT) {
        pointerButton('right', false);
      }
      resetGestureState();
    }

    pad.addEventListener('pointerdown', function (event) {
      event.preventDefault();
      flushPendingMove();
      var p = relative(event);
      if (pad.setPointerCapture && event.pointerId != null) {
        try { pad.setPointerCapture(event.pointerId); } catch (e) { /* ignore */ }
      }
      pointers[event.pointerId] = p;
      activeIds.push(event.pointerId);
      if (activeIds.length === 1) handleDown(event.pointerId, p.x, p.y);
      else handlePointerDown(event.pointerId, p.x, p.y);
    });

    var moveFrame = 0;
    function flushPendingMove() {
      if (!moveFrame) return;
      window.cancelAnimationFrame(moveFrame);
      moveFrame = 0;
      handleMove();
    }

    pad.addEventListener('pointermove', function (event) {
      if (!pointers[event.pointerId]) return;
      pointers[event.pointerId] = relative(event);
      // Android delivers one MotionEvent per frame with every pointer's
      // position. Batch pointermove the same way so multi-finger deltas are
      // not split into one event per finger.
      if (!moveFrame) {
        moveFrame = window.requestAnimationFrame(function () {
          moveFrame = 0;
          handleMove();
        });
      }
    });

    pad.addEventListener('pointerup', function (event) {
      flushPendingMove();
      var p = relative(event);
      pointers[event.pointerId] = p;
      if (activeIds.length === 1) finishGesture(false);
      else handlePointerUp(event.pointerId, p.x, p.y);
      delete pointers[event.pointerId];
      activeIds = activeIds.filter(function (id) { return id !== event.pointerId; });
    });

    pad.addEventListener('pointercancel', function (event) {
      flushPendingMove();
      finishGesture(true);
      pointers = {};
      activeIds = [];
    });

    function layoutGuide() {
      var stripTop = moveAreaBottom();
      var size = Math.max(12, Math.min(26, stripTop * 0.09));
      guide.style.fontSize = size + 'px';
    }
    window.addEventListener('resize', layoutGuide);
    layoutGuide();
  }

  // ---------- settings screen ----------

  function card(title) {
    var div = document.createElement('div');
    div.className = 'card';
    if (title) {
      var heading = document.createElement('div');
      heading.className = 'card-title';
      heading.textContent = title;
      div.appendChild(heading);
    }
    return div;
  }

  function button(label, className, onClick) {
    var b = document.createElement('button');
    b.type = 'button';
    b.className = className;
    b.textContent = label;
    b.addEventListener('click', onClick);
    return b;
  }

  function buildSettings() {
    var screen = $('settings-screen');
    screen.textContent = '';

    var header = document.createElement('div');
    header.className = 'settings-header';
    var title = document.createElement('span');
    title.className = 'settings-title';
    title.id = 'settings-title';
    var close = button('Close', 'settings-close', function () { setSettingsVisible(false); });
    close.id = 'settings-close';
    header.appendChild(title);
    header.appendChild(close);
    screen.appendChild(header);

    var hint = document.createElement('p');
    hint.className = 'settings-hint';
    hint.id = 'settings-hint';
    screen.appendChild(hint);

    var scroll = document.createElement('div');
    scroll.className = 'settings-scroll';
    screen.appendChild(scroll);

    var presetCard = card('');
    presetCard.id = 'preset-card';
    var presetTitle = document.createElement('div');
    presetTitle.className = 'card-title';
    presetTitle.id = 'preset-card-title';
    presetCard.appendChild(presetTitle);

    var presetSelect = document.createElement('select');
    presetSelect.id = 'preset-select';
    presetSelect.addEventListener('change', function () {
      selectPreset(presetSelect.value);
    });
    presetCard.appendChild(presetSelect);

    var presetButtons = document.createElement('div');
    presetButtons.className = 'preset-buttons';
    presetButtons.appendChild(button('New', 'small-button', showCreatePresetDialog));
    presetButtons.appendChild(button('Rename', 'small-button', showRenamePresetDialog));
    presetButtons.appendChild(button('Delete', 'small-button', confirmDeletePreset));
    presetCard.appendChild(presetButtons);
    var presetHint = document.createElement('div');
    presetHint.className = 'hint-small';
    presetHint.id = 'preset-card-hint';
    presetCard.appendChild(presetHint);
    scroll.appendChild(presetCard);

    var row = document.createElement('div');
    row.className = 'button-row';
    row.appendChild(button('Export', 'small-button', function () {
      showExportDialog(JSON.stringify(M.exportPayload(state), null, 2));
    }));
    row.appendChild(button('Import', 'small-button', pickImportFile));
    row.appendChild(button('Reset', 'small-button', confirmReset));
    row.appendChild(button('License', 'small-button', showLicenseDialog));
    scroll.appendChild(row);

    M.ACTIONS.forEach(function (action) {
      var actionCard = card(actionLabel(action));
      actionCard.setAttribute('data-action', action);
      var slots = [];
      for (var index = 0; index < M.MAX_SLOTS; index++) {
        slots.push(buildSlot(actionCard, action, index));
      }
      slotViews[action] = slots;
      scroll.appendChild(actionCard);
    });

    settingsBuilt = true;
    renderSettingsLabels();
    renderPresetSelect();
    refreshAllSlots();
  }

  function buildSlot(parent, action, slotIndex) {
    var block = document.createElement('div');
    block.className = 'slot-block';

    var row = document.createElement('div');
    row.className = 'slot-row';
    var label = document.createElement('span');
    label.className = 'slot-label';
    label.textContent = 'S' + (slotIndex + 1);
    row.appendChild(label);

    var select = document.createElement('select');
    row.appendChild(select);
    block.appendChild(row);

    var input = document.createElement('input');
    input.type = 'text';
    input.className = 'slot-text';
    input.maxLength = 1;
    input.setAttribute('inputmode', 'text');
    input.setAttribute('autocomplete', 'off');
    input.setAttribute('autocapitalize', 'characters');
    block.appendChild(input);

    parent.appendChild(block);

    var slot = { select: select, input: input, updating: false, initialized: false };

    input.addEventListener('input', function () {
      if (slot.updating) return;
      var raw = input.value || '';
      if (!raw.length) {
        select.value = '1';
        setTextVisible(slot, true);
        applyEntry(action, slotIndex, M.entry(null));
        return;
      }
      var c = raw.charAt(0);
      if (!/[A-Za-z0-9]/.test(c)) {
        slot.updating = true;
        input.value = '';
        slot.updating = false;
        applyEntry(action, slotIndex, M.entry(null));
        return;
      }
      var upper = c.toUpperCase();
      if (raw !== upper) {
        slot.updating = true;
        input.value = upper;
        slot.updating = false;
      }
      select.value = '1';
      setTextVisible(slot, true);
      applyEntry(action, slotIndex, M.entry(upper));
    });

    select.addEventListener('change', function () {
      if (slot.updating) return;
      if (!slot.initialized) return;
      var position = select.selectedIndex;
      if (position === 1) {
        setTextVisible(slot, true);
        var current = currentEntry(action, slotIndex);
        if (current.text == null) {
          clearInput(slot);
          applyEntry(action, slotIndex, M.entry(null));
        }
      } else if (position <= 0) {
        clearInput(slot);
        setTextVisible(slot, false);
        applyEntry(action, slotIndex, M.entry(null));
      } else {
        clearInput(slot);
        setTextVisible(slot, false);
        var option = M.SYSTEM_OPTIONS[position - 1] || M.SYSTEM_OPTIONS[0];
        applyEntry(action, slotIndex, M.entry(null, option.sc, option.ext, option.mouse));
      }
    });

    return slot;
  }

  function setTextVisible(slot, visible) {
    slot.input.classList.toggle('visible', visible);
    if (!visible) slot.input.blur();
  }

  function clearInput(slot) {
    if (!slot.input.value) return;
    var was = slot.updating;
    slot.updating = true;
    slot.input.value = '';
    slot.updating = was;
  }

  function currentEntry(action, slotIndex) {
    return (mapping[action] && mapping[action].entries[slotIndex]) || M.entry(null);
  }

  function applyEntry(action, slotIndex, entry) {
    var current = mapping[action] || { entries: [] };
    var entries = current.entries.slice();
    while (entries.length <= slotIndex) entries.push(M.entry(null));
    var previous = entries[slotIndex] || M.entry(null);
    if (JSON.stringify(M.entryToJson(previous)) === JSON.stringify(M.entryToJson(entry))) return;
    entries[slotIndex] = entry;
    mapping[action] = { entries: entries.slice(0, M.MAX_SLOTS) };
    state.presets[state.activePreset] = M.cloneMappings(mapping);
    persistPresets();
    persistMappings();
    renderMappings();
  }

  function populateSlot(action, slotIndex, entry) {
    var slot = slotViews[action] && slotViews[action][slotIndex];
    if (!slot) return;
    slot.updating = true;
    try {
      slot.select.textContent = '';
      var options = [M.SYSTEM_OPTIONS[0]];
      var labels = [optionLabel(options[0]), t('keyTypeText')].concat(
        M.SYSTEM_OPTIONS.slice(1).map(optionLabel)
      );
      labels.forEach(function (label, index) {
        var option = document.createElement('option');
        option.value = String(index);
        option.textContent = label;
        slot.select.appendChild(option);
      });
      if (entry && entry.text != null) {
        setTextVisible(slot, true);
        slot.input.value = entry.text;
        slot.select.value = '1';
      } else {
        slot.input.value = '';
        setTextVisible(slot, false);
        var index = -1;
        if (entry) {
          for (var i = 0; i < M.SYSTEM_OPTIONS.length; i++) {
            var o = M.SYSTEM_OPTIONS[i];
            if (o.mouse === entry.mouse && o.sc === entry.sc && o.ext === !!entry.ext) { index = i; break; }
          }
        }
        slot.select.value = String(index > 0 ? index + 1 : 0);
      }
    } finally {
      slot.updating = false;
      slot.initialized = true;
    }
  }

  function refreshAllSlots() {
    M.ACTIONS.forEach(function (action) {
      for (var i = 0; i < M.MAX_SLOTS; i++) {
        populateSlot(action, i, (mapping[action] && mapping[action].entries[i]) || M.entry(null));
      }
    });
  }

  function renderSettingsLabels() {
    if (!settingsBuilt) return;
    $('settings-title').textContent = t('settingsTitle');
    $('settings-close').textContent = t('close');
    $('settings-hint').textContent = t('settingsHint');
    $('preset-card-title').textContent = t('presets');
    $('preset-card-hint').textContent = t('presetHint');
    var presetButtons = document.querySelectorAll('.preset-buttons .small-button');
    if (presetButtons.length === 3) {
      presetButtons[0].textContent = t('presetNew');
      presetButtons[1].textContent = t('presetRename');
      presetButtons[2].textContent = t('presetDelete');
    }
    var rowButtons = document.querySelectorAll('.button-row .small-button');
    if (rowButtons.length === 4) {
      rowButtons[0].textContent = t('export');
      rowButtons[1].textContent = t('import');
      rowButtons[2].textContent = t('reset');
      rowButtons[3].textContent = t('license');
    }
    M.ACTIONS.forEach(function (action) {
      var cardEl = document.querySelector('[data-action="' + action + '"] .card-title');
      if (cardEl) cardEl.textContent = actionLabel(action);
    });
    renderPresetSelect();
  }

  function renderPresetSelect() {
    if (!settingsBuilt) return;
    var select = $('preset-select');
    if (!select) return;
    select.textContent = '';
    state.presetOrder.forEach(function (name) {
      if (!state.presets[name]) return;
      var option = document.createElement('option');
      option.value = name;
      option.textContent = name;
      if (name === state.activePreset) option.selected = true;
      select.appendChild(option);
    });
  }

  function setSettingsVisible(visible) {
    settingsVisible = visible;
    $('settings-screen').hidden = !visible;
    el.settings.classList.toggle('toggle-active', visible);
    if (visible && !settingsBuilt) buildSettings();
    if (visible) {
      renderSettingsLabels();
      renderPresetSelect();
      refreshAllSlots();
    }
  }

  function renderMode() {
    $('vn-mode').hidden = mouseMode;
    $('mouse-mode').hidden = !mouseMode;
    el.mouse.classList.toggle('toggle-active', mouseMode);
  }

  // ---------- preset operations ----------

  function selectPreset(name) {
    if (!state.presets[name] || name === state.activePreset) return;
    state.presets[state.activePreset] = M.cloneMappings(mapping);
    state.activePreset = name;
    mapping = M.cloneMappings(state.presets[name]);
    persistPresets();
    persistMappings();
    renderMappings();
    renderPresetButton();
    renderPresetSelect();
    if (settingsBuilt) refreshAllSlots();
    toast(fmt('presetApplied', name));
  }

  function defaultPresetName() {
    var index = state.presetOrder.length + 1;
    var name;
    do {
      name = fmt('presetDefaultName', index);
      index++;
    } while (state.presets[name]);
    return name;
  }

  function showCreatePresetDialog() {
    showNameDialog(t('presetNewTitle'), defaultPresetName(), function (name) {
      if (!name.length) { toast(t('presetNameRequired')); return false; }
      if (state.presets[name]) { toast(t('presetNameExists')); return false; }
      state.presets[name] = M.cloneMappings(mapping);
      state.presetOrder.push(name);
      state.activePreset = name;
      persistPresets();
      persistMappings();
      renderPresetButton();
      renderPresetSelect();
      refreshAllSlots();
      toast(fmt('presetCreated', name));
      return true;
    });
  }

  function showRenamePresetDialog() {
    var current = state.activePreset;
    showNameDialog(t('presetRenameTitle'), current, function (name) {
      if (!name.length) { toast(t('presetNameRequired')); return false; }
      if (name === current) return true;
      if (state.presets[name]) { toast(t('presetNameExists')); return false; }
      var rebuilt = {};
      var order = [];
      state.presetOrder.forEach(function (key) {
        var target = key === current ? name : key;
        rebuilt[target] = state.presets[key];
        order.push(target);
      });
      Object.keys(state.presets).forEach(function (key) {
        if (!rebuilt[key] && key !== current) { rebuilt[key] = state.presets[key]; order.push(key); }
      });
      state.presets = rebuilt;
      state.presetOrder = order;
      state.activePreset = name;
      persistPresets();
      renderPresetButton();
      renderPresetSelect();
      toast(t('presetRenamed'));
      return true;
    });
  }

  function confirmDeletePreset() {
    if (state.presetOrder.length <= 1) { toast(t('presetLast')); return; }
    showConfirm(t('presetDeleteTitle'), fmt('presetDeleteConfirm', state.activePreset), function () {
      var removed = state.activePreset;
      delete state.presets[removed];
      state.presetOrder = state.presetOrder.filter(function (n) { return n !== removed; });
      state.activePreset = state.presetOrder[0];
      mapping = M.cloneMappings(state.presets[state.activePreset]);
      persistPresets();
      persistMappings();
      renderMappings();
      renderPresetButton();
      renderPresetSelect();
      refreshAllSlots();
      toast(t('presetDeleted'));
    }, t('presetDelete'));
  }

  function confirmReset() {
    showConfirm(t('reset'), t('resetConfirm'), function () {
      mapping = M.defaultMappings();
      state.presets[state.activePreset] = M.cloneMappings(mapping);
      persistPresets();
      persistMappings();
      renderMappings();
      refreshAllSlots();
    }, t('reset'));
  }

  // ---------- dialogs ----------

  function openDialog(dialog) {
    if (typeof dialog.showModal === 'function') dialog.showModal();
    else dialog.setAttribute('open', '');
  }
  function closeDialog(dialog) {
    if (typeof dialog.close === 'function') dialog.close();
    else dialog.removeAttribute('open');
  }

  function showNameDialog(title, initial, onOk) {
    var dialog = $('name-dialog');
    $('name-dialog-title').textContent = title;
    var input = $('name-dialog-input');
    input.value = initial || '';
    dialogCallback = function () {
      var name = input.value.trim();
      var done = onOk(name);
      if (done !== false) closeDialog(dialog);
    };
    openDialog(dialog);
    window.setTimeout(function () { input.focus(); input.setSelectionRange(input.value.length, input.value.length); }, 30);
  }

  function showConfirm(title, message, onOk, okLabel) {
    var dialog = $('confirm-dialog');
    $('confirm-dialog-title').textContent = title;
    $('confirm-dialog-message').textContent = message;
    $('confirm-dialog-ok').textContent = okLabel || t('ok');
    dialogCallback = function () { onOk(); closeDialog(dialog); };
    openDialog(dialog);
  }

  function showExportDialog(json) {
    var dialog = $('export-dialog');
    $('export-dialog-title').textContent = t('exportTitle');
    $('export-copy').textContent = t('exportCopyAll');
    $('export-save').textContent = t('exportSave');
    $('export-cancel').textContent = t('cancel');
    $('export-copy').onclick = function () {
      copyToClipboard(json);
      closeDialog(dialog);
    };
    $('export-save').onclick = function () {
      saveJsonFile(json, 'wingrdpad-vn-settings.json');
      closeDialog(dialog);
    };
    $('export-cancel').onclick = function () { closeDialog(dialog); };
    openDialog(dialog);
  }

  function showLicenseDialog() {
    var dialog = $('license-dialog');
    $('license-dialog-title').textContent = t('licenseTitle');
    $('license-dialog-text').textContent = t('licenseNotice');
    $('license-dialog-ok').textContent = t('ok');
    openDialog(dialog);
  }

  function showPresetPicker() {
    var dialog = $('preset-picker-dialog');
    $('preset-picker-title').textContent = t('presets');
    $('preset-picker-cancel').textContent = t('cancel');
    var list = $('preset-picker-list');
    list.textContent = '';
    state.presetOrder.forEach(function (name) {
      if (!state.presets[name]) return;
      var item = document.createElement('button');
      item.type = 'button';
      item.className = 'preset-picker-item' + (name === state.activePreset ? ' current' : '');
      item.textContent = name;
      item.addEventListener('click', function () {
        closeDialog(dialog);
        selectPreset(name);
      });
      list.appendChild(item);
    });
    openDialog(dialog);
  }

  // ---------- toast ----------

  var toastTimer = 0;
  function toast(message, long) {
    var node = $('toast');
    node.textContent = message;
    node.classList.add('visible');
    window.clearTimeout(toastTimer);
    toastTimer = window.setTimeout(function () {
      node.classList.remove('visible');
    }, long ? 3500 : 2000);
  }

  // ---------- JSON / clipboard / documents ----------

  function copyToClipboard(text) {
    if (W && W.clipboard) {
      var ack = W.clipboard.write(text);
      if (!ack || ack.ok !== false) toast(t('exportCopied'));
      else toast(t('importReadFailed').replace('%s', String(ack.error && ack.error.code || 'clipboard')));
      return;
    }
    if (navigator.clipboard && navigator.clipboard.writeText) {
      navigator.clipboard.writeText(text).then(function () { toast(t('exportCopied')); });
    }
  }

  function saveJsonFile(text, filename) {
    if (W && W.document) {
      W.document.save(text, { suggestedName: filename, mimeType: 'application/json' }).then(function () {
        toast(t('exportSaved'));
      }).catch(function (error) {
        if (String(error && error.message) === 'cancelled') return;
        toast(fmt('exportSaveFailed', String(error && error.message || error)));
      });
      return;
    }
    try {
      var blob = new Blob([text], { type: 'application/json' });
      var a = document.createElement('a');
      a.href = URL.createObjectURL(blob);
      a.download = filename;
      a.click();
      window.setTimeout(function () { URL.revokeObjectURL(a.href); }, 1000);
      toast(t('exportSaved'));
    } catch (e) {
      toast(fmt('exportSaveFailed', String(e.message || e)));
    }
  }

  function importText(text) {
    var next = M.parseJson(text, state);
    if (!next) { toast(t('importInvalid'), true); return; }
    state.presets = next.presets;
    state.presetOrder = next.presetOrder || Object.keys(next.presets);
    state.activePreset = next.activePreset;
    mapping = M.cloneMappings(state.presets[state.activePreset]);
    persistAll();
    renderMappings();
    renderPresetButton();
    renderPresetSelect();
    refreshAllSlots();
    toast(t('importLoaded'));
  }

  function pickImportFile() {
    if (W && W.document) {
      W.document.open({ mimeTypes: ['application/json', 'text/plain', 'application/octet-stream'] })
        .then(function (result) {
          if (!result || result.cancelled || !result.ok || typeof result.text !== 'string') return;
          importText(result.text);
        })
        .catch(function (error) {
          var message = String(error && error.message || error);
          if (message === 'cancelled') return;
          toast(fmt('importReadFailed', message), true);
        });
      return;
    }
    var input = document.createElement('input');
    input.type = 'file';
    input.accept = '.json,application/json,text/plain';
    input.addEventListener('change', function () {
      var file = input.files && input.files[0];
      if (!file) return;
      var reader = new FileReader();
      reader.onload = function () { importText(String(reader.result || '')); };
      reader.onerror = function () { toast(fmt('importReadFailed', file.name), true); };
      reader.readAsText(file);
    });
    input.click();
  }

  // ---------- boot ----------

  function cacheElements() {
    el.settings = $('btn-settings');
    el.save = $('btn-save');
    el.saveLabel = el.save.querySelector('.hold-label');
    el.load = $('btn-load');
    el.loadLabel = el.load.querySelector('.hold-label');
    el.mouse = $('btn-mouse');
    el.presetButton = $('preset-button');
    el.escLabel = $('btn-esc').querySelector('.vn-label');
    el.autoLabel = $('btn-auto').querySelector('.vn-label');
    el.backlogLabel = $('btn-backlog').querySelector('.vn-label');
    el.forwardLabel = $('btn-forward').querySelector('.vn-label');
  }

  function applyConfig(config) {
    if (!config) return;
    if (config.uiLanguage != null) setLanguage(config.uiLanguage);
    if (config.theme != null) { applyTheme(config.theme); renderConnection(); }
    if (typeof config.cursorSpeed === 'number') sensitivity = Math.max(0.5, Math.min(3, config.cursorSpeed));
    if (typeof config.scrollSpeed === 'number') scrollFactor = 1.5 * Math.max(0.5, Math.min(3, config.scrollSpeed));
    if (typeof config.naturalScroll === 'boolean') naturalScroll = config.naturalScroll;
  }

  function applySession(session) {
    if (!session) return;
    if (session.display) applyConfig(session.display);
    if (session.viewport && session.viewport.insetsCss) {
      var insets = session.viewport.insetsCss;
      document.documentElement.style.setProperty('--inset-top', (insets.top || 0) + 'px');
      document.documentElement.style.setProperty('--inset-bottom', (insets.bottom || 0) + 'px');
    }
  }

  function setupEvents() {
    el.settings.addEventListener('click', function () { setSettingsVisible(!settingsVisible); });
    el.mouse.addEventListener('click', function () { mouseMode = !mouseMode; renderMode(); });
    el.presetButton.addEventListener('click', showPresetPicker);

    setupHold(el.save, 'save', '--btn-save-progress', '--btn-save-progress-end');
    setupHold(el.load, 'load', '--btn-load-progress', '--btn-load-progress-end');

    setupVnAction($('btn-esc'), sendEsc);
    setupVnAction($('btn-auto'), function () { sendKeySequence('auto'); });
    setupVnAction($('btn-forward'), function () { sendKeySequence('forward'); });
    setupBacklog($('btn-backlog'));
    setupMousePad();

    $('name-dialog-ok').addEventListener('click', function () { if (dialogCallback) dialogCallback(); });
    $('name-dialog-cancel').addEventListener('click', function () { closeDialog($('name-dialog')); });
    $('confirm-dialog-ok').addEventListener('click', function () { if (dialogCallback) dialogCallback(); });
    $('confirm-dialog-cancel').addEventListener('click', function () { closeDialog($('confirm-dialog')); });
    $('license-dialog-ok').addEventListener('click', function () { closeDialog($('license-dialog')); });
    $('preset-picker-cancel').addEventListener('click', function () { closeDialog($('preset-picker-dialog')); });
    $('name-dialog-input').addEventListener('keydown', function (event) {
      if (event.key === 'Enter') { event.preventDefault(); if (dialogCallback) dialogCallback(); }
    });

    window.matchMedia('(prefers-color-scheme: dark)').addEventListener('change', function () {
      if (!explicitTheme) { applyTheme(''); renderConnection(); }
    });
    document.addEventListener('visibilitychange', function () {
      if (document.hidden) {
        if (W && W.releaseAll) W.releaseAll();
      }
    });
  }

  function setupW2inEvents() {
    if (!W || !W.on) return;
    W.on('ready', applySession);
    W.on('session', applySession);
    W.on('config', applyConfig);
    W.on('transport', function (event) {
      connectionState = event && event.state === 'connected' ? 'connected'
        : event && event.state === 'disconnected' ? 'disconnected' : 'connecting';
      renderConnection();
    });
    W.on('permissions', function () { /* permission changes do not stop the pad */ });
    W.on('error', function (event) {
      if (event && event.message) window.W2INNative && window.W2INNative.log && window.W2INNative.log(event.message);
    });
    if (W.transport === 'connected') {
      connectionState = 'connected';
    } else if (W.session && W.session.transport && W.session.transport.state) {
      connectionState = W.session.transport.state === 'connected' ? 'connected'
        : W.session.transport.state === 'disconnected' ? 'disconnected' : 'connecting';
    }
    if (W.session) applySession(W.session);
  }

  function init() {
    lang = normalizeLanguage(navigator.language);
    document.documentElement.lang = lang;
    applyTheme('');
    cacheElements();
    setupEvents();
    setupW2inEvents();
    renderStatic();
    renderMode();
    connectionState = 'connecting';
    renderConnection();
    loadState().then(function () {
      renderAll();
      if (W && W.whenReady) {
        W.whenReady().then(applySession);
      }
    });
  }

  if (document.readyState === 'loading') document.addEventListener('DOMContentLoaded', init);
  else init();
})();
