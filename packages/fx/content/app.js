/*
 * W2IN FX Pad - faithful Canvas port of WingRDPad-FX 1.0.1
 * (Apache License 2.0, Copyright 2026 kakuritu).
 *
 * GridPadView.kt is the reference for geometry, colours, gestures and state
 * transitions. Pointer deltas are halved before pointer.move because the
 * legacy transport doubles them and Display applies its own x2 sensitivity.
 */
(function () {
  'use strict';

  var M = window.W2IN_FX_MODEL;
  var W = window.W2IN || null;
  var COLS = M.COLUMNS;
  var ROWS = M.ROWS;

  var dpr = window.devicePixelRatio || 1;
  var TAP_MAX_DIST = 24 / dpr; // GridPadView uses raw pixels for these checks

  // ---------- i18n ----------

  var I18N = {
    ja: {
      topPreset: 'プリセット: %s', topEdit: '編集', topAdd: '追加', topDelete: '削除', topSettings: '設定',
      paletteTitle: '部品LIST（ドラッグで配置）', paletteTrackpad: 'トラックパッド',
      paletteTrackpadScroll: 'トラックパッド＋スクロール', paletteKey: 'キー', paletteSize: '縦%1 × 横%2',
      presetEditTitle: 'プリセット編集', layoutNameHint: '配置名（例: 片手用）',
      saveLayout: '現在の配置を保存', deleteLayout: '選択中を削除', layoutList: '配置一覧',
      close: '閉じる', layoutRequired: '配置は最低1つ必要です',
      assignTitle: 'キー割り当て', assignSlot: 'キー%', assignNone: 'なし', assignSystem: '特殊キー',
      assignText: 'アルファベット・数字', assignTextHint: 'A-Z / 0-9',
      assignHint: '最大3つまで組み合わせて送ります。修飾キーは「修飾down → 通常キーdown/up → 修飾up」の順で送ります。',
      jsonSection: 'JSONバックアップ / 共有', jsonBackupExport: '全プリセットを保存',
      jsonBackupImport: '全プリセットを復元', jsonShareImport: '共有用JSONを取り込み',
      jsonShareExport: '選択中を共有用JSON出力', jsonShareTitle: '共有用プリセットJSON',
      jsonCopy: 'コピー', jsonSaveFile: 'ファイル保存', jsonCopied: 'JSONをコピーしました',
      jsonSaveDone: 'JSONを保存しました', jsonImportDone: 'JSONを読み込みました',
      jsonInvalid: 'JSONの形式が不正です。現在の設定は変更されていません',
      jsonReadFailed: 'JSONファイルを読み込めませんでした', jsonWriteFailed: 'JSONファイルを保存できませんでした',
      cancel: 'キャンセル', ok: 'OK', presetDefaultLabel: '既定',
      sysEnter: 'Enter', sysSpace: 'Space', sysEsc: 'Esc', sysTab: 'Tab', sysBackspace: 'Backspace',
      sysDelete: 'Delete', sysF1: 'F1', sysF2: 'F2', sysF3: 'F3', sysF4: 'F4', sysF5: 'F5',
      sysF6: 'F6', sysF7: 'F7', sysF8: 'F8', sysF9: 'F9', sysF10: 'F10', sysF11: 'F11', sysF12: 'F12',
      sysArrowUp: '↑', sysArrowDown: '↓', sysArrowLeft: '←', sysArrowRight: '→',
      sysPageUp: 'PageUp', sysPageDown: 'PageDown', sysHome: 'Home', sysEnd: 'End',
      sysCtrl: 'Ctrl', sysShift: 'Shift', sysAlt: 'Alt', sysLeftClick: '左クリック',
      sysRightClick: '右クリック', sysWheelUp: 'ホイール上', sysWheelDown: 'ホイール下'
    },
    en: {
      topPreset: 'Preset: %s', topEdit: 'Edit', topAdd: 'Add', topDelete: 'Delete', topSettings: 'Settings',
      paletteTitle: 'Parts (drag to place)', paletteTrackpad: 'Trackpad',
      paletteTrackpadScroll: 'Trackpad + Scroll', paletteKey: 'Key', paletteSize: 'H%1 × W%2',
      presetEditTitle: 'Edit presets', layoutNameHint: 'Layout name (e.g. One-handed)',
      saveLayout: 'Save current layout', deleteLayout: 'Delete selected', layoutList: 'Layouts',
      close: 'Close', layoutRequired: 'At least one layout is required',
      assignTitle: 'Key assignment', assignSlot: 'Key %', assignNone: 'None', assignSystem: 'System key',
      assignText: 'Letters / Numbers', assignTextHint: 'A-Z / 0-9',
      assignHint: 'Up to 3 keys can be combined. Modifiers are sent as down → normal keys → up.',
      jsonSection: 'JSON backup / sharing', jsonBackupExport: 'Backup all presets',
      jsonBackupImport: 'Restore all presets', jsonShareImport: 'Import shared preset',
      jsonShareExport: 'Share selected preset', jsonShareTitle: 'Shared preset JSON',
      jsonCopy: 'Copy', jsonSaveFile: 'Save file', jsonCopied: 'JSON copied',
      jsonSaveDone: 'JSON saved', jsonImportDone: 'JSON loaded',
      jsonInvalid: 'Invalid JSON format; current presets were not changed',
      jsonReadFailed: 'Could not read JSON file', jsonWriteFailed: 'Could not save JSON file',
      cancel: 'Cancel', ok: 'OK', presetDefaultLabel: 'Default',
      sysEnter: 'Enter', sysSpace: 'Space', sysEsc: 'Esc', sysTab: 'Tab', sysBackspace: 'Backspace',
      sysDelete: 'Delete', sysF1: 'F1', sysF2: 'F2', sysF3: 'F3', sysF4: 'F4', sysF5: 'F5',
      sysF6: 'F6', sysF7: 'F7', sysF8: 'F8', sysF9: 'F9', sysF10: 'F10', sysF11: 'F11', sysF12: 'F12',
      sysArrowUp: '↑', sysArrowDown: '↓', sysArrowLeft: '←', sysArrowRight: '→',
      sysPageUp: 'PageUp', sysPageDown: 'PageDown', sysHome: 'Home', sysEnd: 'End',
      sysCtrl: 'Ctrl', sysShift: 'Shift', sysAlt: 'Alt', sysLeftClick: 'Left click',
      sysRightClick: 'Right click', sysWheelUp: 'Wheel up', sysWheelDown: 'Wheel down'
    }
  };

  var SYSTEM_LABEL_KEYS = {
    enter: 'sysEnter', space: 'sysSpace', esc: 'sysEsc', tab: 'sysTab', backspace: 'sysBackspace',
    delete: 'sysDelete', f1: 'sysF1', f2: 'sysF2', f3: 'sysF3', f4: 'sysF4', f5: 'sysF5',
    f6: 'sysF6', f7: 'sysF7', f8: 'sysF8', f9: 'sysF9', f10: 'sysF10', f11: 'sysF11', f12: 'sysF12',
    arrow_up: 'sysArrowUp', arrow_down: 'sysArrowDown', arrow_left: 'sysArrowLeft', arrow_right: 'sysArrowRight',
    page_up: 'sysPageUp', page_down: 'sysPageDown', home: 'sysHome', end: 'sysEnd',
    ctrl: 'sysCtrl', shift: 'sysShift', alt: 'sysAlt', left_click: 'sysLeftClick',
    right_click: 'sysRightClick', wheel_up: 'sysWheelUp', wheel_down: 'sysWheelDown'
  };

  var lang = 'ja';
  function t(key) { return (I18N[lang] && I18N[lang][key]) || I18N.en[key] || key; }
  function fmt1(key, value) { return t(key).replace('%s', value).replace('%', value); }
  function fmt2(key, a, b) {
    return t(key).replace('%1', a).replace('%2', b);
  }
  function systemLabel(id) { return t(SYSTEM_LABEL_KEYS[id] || 'assignSystem'); }
  function normalizeLanguage(value) {
    var tag = String(value || '').trim().toLowerCase();
    if (tag.indexOf('ja') === 0) return 'ja';
    if (tag.indexOf('en') === 0) return 'en';
    return String(navigator.language || 'en').toLowerCase().indexOf('ja') === 0 ? 'ja' : 'en';
  }

  // ---------- W2IN bridge ----------

  function ackOk(ack) { return ack && ack.ok !== false; }
  function haptic(effect) { if (W && W.haptic) W.haptic.play(effect); }
  function keyDown(sc) { if (W && W.key) W.key.down(sc); }
  function keyUp(sc) { if (W && W.key) W.key.up(sc); }
  function mouseMove(dx, dy) {
    while (dx || dy) {
      var stepX = Math.max(-2048, Math.min(2048, dx));
      var stepY = Math.max(-2048, Math.min(2048, dy));
      if (W && W.pointer) W.pointer.move(stepX, stepY);
      dx -= stepX;
      dy -= stepY;
      if (!stepX && !stepY) break;
    }
  }
  function mouseScroll(dx, dy) {
    while (dx || dy) {
      var stepX = Math.max(-1200, Math.min(1200, dx));
      var stepY = Math.max(-1200, Math.min(1200, dy));
      if (W && W.pointer) W.pointer.scroll(stepX, stepY);
      dx -= stepX;
      dy -= stepY;
      if (!stepX && !stepY) break;
    }
  }
  function mouseClick(button) { if (W && W.pointer) W.pointer.click(button); }
  function mouseButton(button, down) { if (W && W.pointer) W.pointer.button(button, down); }

  function storageGet(key) {
    if (W && W.storage) return W.storage.get(key);
    try { return Promise.resolve(window.localStorage.getItem(key)); } catch (e) { return Promise.resolve(null); }
  }
  function storageSet(key, value) {
    if (W && W.storage) return W.storage.set(key, value);
    try { window.localStorage.setItem(key, value); } catch (e) { /* ignore */ }
    return Promise.resolve(true);
  }

  // ---------- app state ----------

  var state = null;
  var components = [];
  var settingsMode = false;
  var paletteOpen = false;
  var paletteScroll = 0;

  var trackpadSensitivity = 1.0;
  var scrollFactor = 1.5;
  var naturalScroll = false;
  var scrollInertia = false;
  var connectionState = 0;

  var canvas, ctx, toastNode;
  var width = 0, height = 0;

  function refreshCompLabels(list) {
    (list || []).forEach(function (comp) {
      if (!comp.entries || !comp.entries.length) return;
      comp.label = M.summaryForEntries(comp.entries, systemLabel);
    });
  }

  function persist() {
    var presets = {};
    M.orderOf(state).forEach(function (name) {
      presets[name] = state.presets[name];
    });
    storageSet('fx.state', JSON.stringify({ presets: presets, activePreset: state.activePreset }))
      .catch(function () { /* storage errors do not stop the pad */ });
  }

  function parsePortableState(raw) {
    if (!raw || typeof raw !== 'object') return null;
    if (raw.layouts && typeof raw.layouts === 'object') {
      return M.parseStateJson(raw, t('paletteKey'));
    }
    var source = raw.presets || raw.layouts;
    if (!source || typeof source !== 'object' || Array.isArray(source)) return null;
    var presets = {};
    var order = [];
    Object.keys(source).forEach(function (name) {
      var arr = source[name];
      if (!Array.isArray(arr)) return;
      var list = [];
      arr.forEach(function (item) {
        var comp = M.compFromJson(item, t('paletteKey'));
        if (comp) list.push(comp);
      });
      presets[name] = list;
      order.push(name);
    });
    if (!order.length) return null;
    var requested = String(raw.activePreset || raw.active || '');
    return { presets: presets, presetOrder: order, activePreset: presets[requested] ? requested : order[0] };
  }

  function loadState() {
    return storageGet('fx.state').then(function (raw) {
      if (raw) {
        try { state = parsePortableState(JSON.parse(raw)); } catch (e) { state = null; }
      }
      if (!state) state = M.defaultState(t('presetDefaultLabel'));
      if (!state.presets[state.activePreset]) state.activePreset = M.orderOf(state)[0];
      components = state.presets[state.activePreset] || [];
      refreshCompLabels(components);
      persist();
    });
  }

  function activeComps() { return components; }
  function syncActive() { state.presets[state.activePreset] = components; }

  // ---------- geometry helpers ----------

  function cellW() { return width / COLS; }
  function cellH() { return height / ROWS; }
  function topBarHeight() { return cellH() * 2; }
  function presetRect() { return { left: cellW(), top: 0, right: 9 * cellW(), bottom: topBarHeight() }; }
  function editRect() { return { left: 9 * cellW(), top: 0, right: 12 * cellW(), bottom: topBarHeight() }; }
  function addRect() { return { left: 12 * cellW(), top: 0, right: 15 * cellW(), bottom: topBarHeight() }; }
  function settingsRect() { return { left: 15 * cellW(), top: 0, right: width, bottom: topBarHeight() }; }
  function paletteRect() { return { left: width * 0.54, top: cellH(), right: width, bottom: height }; }
  function contains(rect, px, py) {
    return px >= rect.left && px <= rect.right && py >= rect.top && py <= rect.bottom;
  }
  function cellX(px) { return M.clamp(Math.floor(px / cellW()), 0, COLS - 1); }
  function cellY(py) { return M.clamp(Math.floor(py / cellH()), 0, ROWS - 1); }

  // ---------- palette ----------

  function paletteDefs() {
    return M.PALETTE.map(function (def) {
      var label = def.type === 'trackpad' ? t('paletteTrackpad')
        : def.type === 'trackpad-scroll' ? t('paletteTrackpadScroll') : t('paletteKey');
      return {
        type: def.type, label: label,
        sub: fmt2('paletteSize', def.sub[0], def.sub[1]),
        w: def.w, h: def.h
      };
    });
  }

  function paletteItemAt(px, py) {
    if (!paletteOpen || !settingsMode) return null;
    var pr = paletteRect();
    if (px < pr.left || px > pr.right || py < pr.top || py > pr.bottom) return null;
    var headerH = 36;
    var itemH = 46;
    var gap = 8;
    var contentY = py - pr.top - headerH + paletteScroll;
    if (contentY < 0) return null;
    var index = Math.floor(contentY / (itemH + gap));
    var within = contentY - index * (itemH + gap);
    if (within > itemH) return null;
    return paletteDefs()[index] || null;
  }

  function maxPaletteScroll() {
    var pr = paletteRect();
    var headerH = 36;
    var itemH = 46;
    var gap = 8;
    var contentH = headerH + paletteDefs().length * (itemH + gap);
    return Math.max(0, contentH - (pr.bottom - pr.top));
  }

  // ---------- interaction state ----------

  var pressedComp = null;
  var dragComp = null;
  var dragOrigX = 0, dragOrigY = 0;
  var dragCellDx = 0, dragCellDy = 0;
  var dragGrabPxX = 0, dragGrabPxY = 0;
  var dragVisualX = 0, dragVisualY = 0;
  var dragOverAdd = false;

  var addDef = null;
  var addPointerX = 0, addPointerY = 0;
  var paletteScrollDrag = false;
  var paletteLastY = 0;
  var paletteCandidate = null;
  var paletteDeciding = false;
  var paletteStartX = 0, paletteStartY = 0, paletteStartScroll = 0;

  // ---------- trackpad state (GridPadView.kt port) ----------

  var TpGesture = { NONE: 0, MOVE: 1, STRIP_SCROLL: 2, TWO_SCROLL: 3, CLICK: 4 };
  var tpGesture = TpGesture.NONE;
  var tpComp = null;
  var tpActiveId = -1;
  var tpMovePointerId = -1;
  var tpScrollA = -1;
  var tpScrollB = -1;
  var tpLastX = 0, tpLastY = 0;
  var tpLastAX = 0, tpLastAY = 0, tpLastBX = 0, tpLastBY = 0;
  var tpDownTime = 0;
  var tpTotalDist = 0;
  var tpLeftHeld = false;
  var tpClickSide = 0;
  var tpRemX = 0, tpRemY = 0;
  var tpScrollRemX = 0, tpScrollRemY = 0;
  var tpScrollSent = false;
  var tpVelX = 0, tpVelY = 0;
  var tpLastScrollTime = 0;
  var flingVelX = 0, flingVelY = 0;
  var flingRemX = 0, flingRemY = 0;
  var lastFlingMs = 0;
  var flinging = false;
  var flingTimer = 0;
  var tpLongPressTimer = 0;
  var pointerHalfX = 0, pointerHalfY = 0;

  function now() { return window.performance.now(); }

  function scheduleTpLongPress() {
    window.clearTimeout(tpLongPressTimer);
    tpLongPressTimer = window.setTimeout(function () {
      if (tpGesture === TpGesture.MOVE && tpActiveId !== -1 && tpTotalDist < TAP_MAX_DIST) {
        tpLeftHeld = true;
        haptic('long-press');
        mouseButton('left', true);
      }
    }, 420);
  }

  function stopScrollFling() {
    window.clearTimeout(flingTimer);
    flinging = false;
    flingVelX = 0;
    flingVelY = 0;
    flingRemX = 0;
    flingRemY = 0;
  }

  function flingStep() {
    if (!flinging) return;
    var current = now();
    var dtMs = M.clamp(current - lastFlingMs, 1, 100);
    lastFlingMs = current;
    var dt = dtMs / 1000;
    var scaledX = flingVelX * dt + flingRemX;
    var scaledY = flingVelY * dt + flingRemY;
    var sx = Math.trunc(scaledX);
    var sy = Math.trunc(scaledY);
    flingRemX = scaledX - sx;
    flingRemY = scaledY - sy;
    if (sx || sy) mouseScroll(sx, sy);
    var friction = Math.exp(-4.0 * dt);
    flingVelX *= friction;
    flingVelY *= friction;
    if (Math.hypot(flingVelX, flingVelY) >= 80.0) {
      flingTimer = window.setTimeout(flingStep, 16);
    } else {
      flinging = false;
      flingVelX = 0;
      flingVelY = 0;
    }
  }

  function startScrollFling(vx, vy) {
    if (!scrollInertia) return;
    if (Math.hypot(vx, vy) < 80.0) return;
    window.clearTimeout(flingTimer);
    flingVelX = vx;
    flingVelY = vy;
    flingRemX = 0;
    flingRemY = 0;
    lastFlingMs = now();
    flinging = true;
    flingTimer = window.setTimeout(flingStep, 0);
  }

  function resetTpVelocity(eventTime) {
    tpVelX = 0;
    tpVelY = 0;
    tpLastScrollTime = eventTime || 0;
  }

  function recordTpVelocity(dx, dy, eventTime) {
    var dtMs = tpLastScrollTime === 0 ? 16 : M.clamp(eventTime - tpLastScrollTime, 1, 100);
    tpLastScrollTime = eventTime;
    var dt = dtMs / 1000;
    tpVelX = tpVelX * 0.65 + (dx / dt) * 0.35;
    tpVelY = tpVelY * 0.65 + (dy / dt) * 0.35;
  }

  function resetTpState() {
    tpGesture = TpGesture.NONE;
    tpComp = null;
    tpActiveId = -1;
    tpMovePointerId = -1;
    tpScrollA = -1;
    tpScrollB = -1;
    tpLeftHeld = false;
    tpClickSide = 0;
    tpTotalDist = 0;
    tpScrollSent = false;
    tpRemX = 0;
    tpRemY = 0;
    tpScrollRemX = 0;
    tpScrollRemY = 0;
    pointerHalfX = 0;
    pointerHalfY = 0;
    resetTpVelocity();
    window.clearTimeout(tpLongPressTimer);
  }

  function emitPointerHalf(ux, uy) {
    if (!ux && !uy) return;
    var ax = pointerHalfX + ux;
    var ay = pointerHalfY + uy;
    var sx = Math.round(ax / 2);
    var sy = Math.round(ay / 2);
    pointerHalfX = ax - sx * 2;
    pointerHalfY = ay - sy * 2;
    mouseMove(sx, sy);
  }

  function emitTpMove(dx, dy) {
    var scaledX = dx * trackpadSensitivity + tpRemX;
    var scaledY = dy * trackpadSensitivity + tpRemY;
    var ix = Math.trunc(scaledX);
    var iy = Math.trunc(scaledY);
    tpRemX = scaledX - ix;
    tpRemY = scaledY - iy;
    emitPointerHalf(ix, iy);
  }

  function tpZone(comp, px, py) {
    var left = comp.x * cellW();
    var top = comp.y * cellH();
    var wPx = comp.w * cellW();
    var hPx = comp.h * cellH();
    var stripW = comp.type === 'trackpad-scroll' ? wPx * 0.2 : 0;
    var mainW = wPx - stripW;
    var clickH = hPx / 6;
    if (stripW > 0 && px >= left + mainW) return 'STRIP';
    if (py >= top + hPx - clickH) return px < left + mainW / 2 ? 'CLICK_L' : 'CLICK_R';
    return 'MOVE';
  }

  function startTrackpadGesture(pointerId, comp, px, py) {
    stopScrollFling();
    window.clearTimeout(tpLongPressTimer);
    tpComp = comp;
    tpActiveId = pointerId;
    tpMovePointerId = -1;
    tpScrollA = -1;
    tpScrollB = -1;
    tpLastX = px;
    tpLastY = py;
    tpDownTime = now();
    tpTotalDist = 0;
    tpLeftHeld = false;
    tpClickSide = 0;
    tpRemX = 0;
    tpRemY = 0;
    tpScrollRemX = 0;
    tpScrollRemY = 0;
    tpScrollSent = false;
    pointerHalfX = 0;
    pointerHalfY = 0;
    resetTpVelocity(0);
    var zone = tpZone(comp, px, py);
    if (zone === 'STRIP') {
      tpGesture = TpGesture.STRIP_SCROLL;
    } else if (zone === 'CLICK_L') {
      tpGesture = TpGesture.CLICK;
      tpClickSide = 1;
      mouseButton('left', true);
    } else if (zone === 'CLICK_R') {
      tpGesture = TpGesture.CLICK;
      tpClickSide = 2;
      mouseButton('right', true);
    } else {
      tpGesture = TpGesture.MOVE;
      scheduleTpLongPress();
    }
    draw();
  }

  function trackpadMove() {
    if (tpGesture === TpGesture.MOVE) {
      var p = pointers[tpActiveId];
      if (!p) return;
      var dx = p.x - tpLastX;
      var dy = p.y - tpLastY;
      tpTotalDist += Math.hypot(dx, dy);
      if (tpTotalDist >= TAP_MAX_DIST && !tpLeftHeld) window.clearTimeout(tpLongPressTimer);
      emitTpMove(dx, dy);
      tpLastX = p.x;
      tpLastY = p.y;
    } else if (tpGesture === TpGesture.STRIP_SCROLL) {
      var s = pointers[tpActiveId];
      if (!s) return;
      var dir = naturalScroll ? -1 : 1;
      var rawDy = (s.y - tpLastY) * scrollFactor * dir;
      var scaledY = rawDy + tpScrollRemY;
      var iy = Math.trunc(scaledY);
      tpScrollRemY = scaledY - iy;
      recordTpVelocity(0, rawDy, eventTime);
      if (iy) {
        tpScrollSent = true;
        mouseScroll(0, iy);
      }
      tpLastX = s.x;
      tpLastY = s.y;
    } else if (tpGesture === TpGesture.TWO_SCROLL) {
      var a = pointers[tpScrollA];
      var b = pointers[tpScrollB];
      if (!a || !b) return;
      var midDx = (a.x + b.x - tpLastAX - tpLastBX) / 2;
      var midDy = (a.y + b.y - tpLastAY - tpLastBY) / 2;
      tpTotalDist += Math.hypot(midDx, midDy);
      var direction = naturalScroll ? -1 : 1;
      var rawDx = midDx * scrollFactor * direction;
      var rawDy2 = midDy * scrollFactor * direction;
      var scaledX = rawDx + tpScrollRemX;
      var scaledY2 = rawDy2 + tpScrollRemY;
      var ix = Math.trunc(scaledX);
      var iy2 = Math.trunc(scaledY2);
      tpScrollRemX = scaledX - ix;
      tpScrollRemY = scaledY2 - iy2;
      recordTpVelocity(rawDx, rawDy2, eventTime);
      if (ix || iy2) {
        tpScrollSent = true;
        mouseScroll(ix, iy2);
      }
      tpLastAX = a.x;
      tpLastAY = a.y;
      tpLastBX = b.x;
      tpLastBY = b.y;
    } else if (tpGesture === TpGesture.CLICK) {
      if (tpMovePointerId === -1) return;
      var mp = pointers[tpMovePointerId];
      if (!mp) return;
      emitTpMove(mp.x - tpLastX, mp.y - tpLastY);
      tpLastX = mp.x;
      tpLastY = mp.y;
    }
    draw();
  }

  function handleTrackpadPointerDown(pointerId, x, y) {
    if (tpGesture === TpGesture.MOVE || tpGesture === TpGesture.STRIP_SCROLL) {
      window.clearTimeout(tpLongPressTimer);
      if (tpLeftHeld) return;
      var firstId = tpActiveId;
      if (!pointers[firstId]) return;
      tpGesture = TpGesture.TWO_SCROLL;
      tpScrollA = firstId;
      tpScrollB = pointerId;
      tpLastAX = pointers[firstId].x;
      tpLastAY = pointers[firstId].y;
      tpLastBX = x;
      tpLastBY = y;
      tpScrollRemX = 0;
      tpScrollRemY = 0;
      tpScrollSent = false;
      tpTotalDist = 0;
      tpDownTime = now();
      resetTpVelocity(now());
      tpActiveId = -1;
    } else if (tpGesture === TpGesture.CLICK) {
      if (tpMovePointerId === -1 && tpComp && tpZone(tpComp, x, y) === 'MOVE') {
        tpMovePointerId = pointerId;
        tpLastX = x;
        tpLastY = y;
      }
    }
  }

  function remainingPointerId(excludedId) {
    for (var i = 0; i < activeIds.length; i++) {
      if (activeIds[i] !== excludedId) return activeIds[i];
    }
    return -1;
  }

  function handleTrackpadPointerUp(pointerId, x, y) {
    if (tpGesture === TpGesture.TWO_SCROLL) {
      if (activeIds.length === 2) {
        if (!tpScrollSent && tpTotalDist < TAP_MAX_DIST && now() - tpDownTime < 250) {
          haptic('tap');
          mouseClick('right');
          tpScrollSent = true;
        }
        var remainingId = remainingPointerId(pointerId);
        tpScrollA = -1;
        tpScrollB = -1;
        if (remainingId === -1) { tpGesture = TpGesture.NONE; return; }
        var rp = pointers[remainingId];
        if (!rp) return;
        tpActiveId = remainingId;
        tpLastX = rp.x;
        tpLastY = rp.y;
        tpDownTime = now();
        tpTotalDist = 0;
        var comp = tpComp;
        if (comp) {
          var zone = tpZone(comp, rp.x, rp.y);
          if (zone === 'STRIP') {
            tpGesture = TpGesture.STRIP_SCROLL;
          } else if (zone === 'CLICK_L') {
            tpGesture = TpGesture.CLICK; tpClickSide = 1; mouseButton('left', true);
          } else if (zone === 'CLICK_R') {
            tpGesture = TpGesture.CLICK; tpClickSide = 2; mouseButton('right', true);
          } else {
            tpGesture = TpGesture.MOVE;
          }
        } else {
          tpGesture = TpGesture.MOVE;
        }
        draw();
        return;
      }
      if (pointerId === tpScrollA || pointerId === tpScrollB) {
        var other = pointerId === tpScrollA ? tpScrollB : tpScrollA;
        var replacement = -1;
        for (var i = 0; i < activeIds.length; i++) {
          var id = activeIds[i];
          if (id !== pointerId && id !== other) { replacement = id; break; }
        }
        if (replacement === -1) {
          tpGesture = TpGesture.NONE; tpScrollA = -1; tpScrollB = -1;
        } else if (pointerId === tpScrollA) {
          tpScrollA = replacement;
        } else {
          tpScrollB = replacement;
        }
      }
    } else if (tpGesture === TpGesture.CLICK) {
      if (pointerId === tpMovePointerId) tpMovePointerId = -1;
      if (pointerId === tpActiveId) {
        if (tpClickSide === 1) mouseButton('left', false);
        if (tpClickSide === 2) mouseButton('right', false);
        tpClickSide = 0;
        var remaining = remainingPointerId(pointerId);
        if (remaining === -1) {
          tpGesture = TpGesture.NONE;
        } else {
          var rp2 = pointers[remaining];
          if (rp2) {
            tpActiveId = remaining;
            tpLastX = rp2.x;
            tpLastY = rp2.y;
            tpDownTime = now();
            tpTotalDist = 0;
            tpGesture = TpGesture.MOVE;
          }
        }
        draw();
      }
    }
  }

  function finishTrackpad(cancelled) {
    window.clearTimeout(tpLongPressTimer);
    var wasScroll = tpGesture === TpGesture.STRIP_SCROLL ||
      tpGesture === TpGesture.TWO_SCROLL || tpScrollSent;
    var vx = tpVelX;
    var vy = tpVelY;
    var recent = tpLastScrollTime !== 0 && now() - tpLastScrollTime <= 150;
    if (tpGesture === TpGesture.MOVE) {
      if (tpLeftHeld) {
        mouseButton('left', false);
      } else if (!cancelled && !tpScrollSent && tpTotalDist < TAP_MAX_DIST &&
          now() - tpDownTime < 250) {
        haptic('tap');
        mouseClick('left');
      }
    } else if (tpGesture === TpGesture.CLICK) {
      if (tpClickSide === 1) mouseButton('left', false);
      if (tpClickSide === 2) mouseButton('right', false);
    }
    resetTpState();
    if (!cancelled && wasScroll && recent) startScrollFling(vx, vy);
  }

  // ---------- drawing ----------

  var COLORS = {
    bg: '#EDF2F7',
    grid: 'rgba(27,42,58,0.102)',
    topBar: '#D9E4EE',
    separator: '#8A97A5',
    border: '#8A97A5',
    key: '#FFFFFF',
    keyPressed: '#C9D6E3',
    text: '#1A2027',
    muted: '#5A6B7A',
    hint: '#5A6B7A',
    trackpad: '#E2E8F0',
    trackpadText: '#8EA0B3',
    strip: '#D3DBE6',
    stripText: '#6B7C8D',
    accent: '#03A1FC',
    accentDark: '#075A8A',
    danger: '#D23B3B',
    dangerFill: '#F7D7D7',
    dangerText: '#8A1F1F',
    ok: '#22A565',
    grey: '#8494A3'
  };

  function dp(value) { return value; }

  function font(size, bold) {
    return (bold ? 'bold ' : '') + size + 'px system-ui, -apple-system, "Roboto", "Noto Sans JP", sans-serif';
  }

  function drawCentered(text, cx, cy, size, color, bold, maxWidth) {
    if (!text) return;
    var current = size;
    ctx.font = font(current, bold);
    while (current > 8 && ctx.measureText(text).width > maxWidth) {
      current -= 1;
      ctx.font = font(current, bold);
    }
    ctx.fillStyle = color;
    ctx.textAlign = 'center';
    ctx.textBaseline = 'middle';
    ctx.fillText(text, cx, cy);
  }

  function draw() {
    if (!ctx || width <= 0 || height <= 0) return;
    var cw = cellW();
    var ch = cellH();
    ctx.fillStyle = COLORS.bg;
    ctx.fillRect(0, 0, width, height);

    ctx.strokeStyle = COLORS.grid;
    ctx.lineWidth = 1;
    for (var x = cw; x < width; x += cw) {
      ctx.beginPath(); ctx.moveTo(x, 0); ctx.lineTo(x, height); ctx.stroke();
    }
    for (var y = ch; y < height; y += ch) {
      ctx.beginPath(); ctx.moveTo(0, y); ctx.lineTo(width, y); ctx.stroke();
    }

    components.forEach(function (comp) {
      if (comp === dragComp) return;
      drawComp(comp, comp.x * cw, comp.y * ch, comp.w * cw, comp.h * ch, false);
    });
    drawPalette();
    if (dragComp) {
      drawComp(dragComp, dragVisualX, dragVisualY, dragComp.w * cw, dragComp.h * ch, true);
      if (!M.isValidPlacement(components, dragComp.x, dragComp.y, dragComp.w, dragComp.h,
        components.indexOf(dragComp))) {
        ctx.strokeStyle = COLORS.danger;
        ctx.lineWidth = dp(2);
        roundRect(dragComp.x * cw, dragComp.y * ch, dragComp.w * cw, dragComp.h * ch, dp(6));
        ctx.stroke();
      }
    }
    drawTopBar();
    if (addDef) {
      var wPx = addDef.w * cw;
      var hPx = addDef.h * ch;
      var left = addPointerX - wPx / 2;
      var top = addPointerY - hPx - dp(28);
      ctx.fillStyle = 'rgba(3,161,252,0.18)';
      roundRect(left, top, wPx, hPx, dp(8)); ctx.fill();
      ctx.strokeStyle = COLORS.accent;
      ctx.lineWidth = dp(2);
      ctx.setLineDash([dp(8), dp(6)]);
      roundRect(left, top, wPx, hPx, dp(8)); ctx.stroke();
      ctx.setLineDash([]);
      drawCentered(addDef.label, left + wPx / 2, top + hPx / 2, dp(13), COLORS.accentDark, true, wPx - dp(8));
    }
  }

  function roundRect(x, y, w, h, r) {
    var radius = Math.min(r, Math.min(w, h) / 2);
    ctx.beginPath();
    ctx.moveTo(x + radius, y);
    ctx.arcTo(x + w, y, x + w, y + h, radius);
    ctx.arcTo(x + w, y + h, x, y + h, radius);
    ctx.arcTo(x, y + h, x, y, radius);
    ctx.arcTo(x, y, x + w, y, radius);
    ctx.closePath();
  }

  function drawTopBar() {
    var cw = cellW();
    var ch = cellH();
    var th = topBarHeight();
    ctx.fillStyle = COLORS.topBar;
    ctx.fillRect(0, 0, width, th);

    var lampColor = connectionState === 1 ? COLORS.ok : connectionState === 2 ? COLORS.danger : COLORS.grey;
    ctx.fillStyle = lampColor;
    ctx.beginPath();
    ctx.arc(cw / 2, th / 2, Math.min(cw, th) * 0.18, 0, Math.PI * 2);
    ctx.fill();
    ctx.fillStyle = hexToRgba(lampColor, 0.18);
    ctx.beginPath();
    ctx.arc(cw / 2, th / 2, Math.min(cw, th) * 0.18 * 2.1, 0, Math.PI * 2);
    ctx.fill();

    var preset = presetRect();
    var activeName = state ? state.activePreset : '';
    ctx.fillStyle = '#FFFFFF';
    ctx.fillRect(preset.left, preset.top, preset.right - preset.left, preset.bottom - preset.top);
    drawCentered(fmt1('topPreset', activeName), (preset.left + preset.right) / 2,
      (preset.top + preset.bottom) / 2, dp(13), COLORS.text, true, preset.right - preset.left - dp(8));

    if (settingsMode) {
      var edit = editRect();
      ctx.fillStyle = '#FFFFFF';
      ctx.fillRect(edit.left, edit.top, edit.right - edit.left, edit.bottom - edit.top);
      drawCentered(t('topEdit'), (edit.left + edit.right) / 2, (edit.top + edit.bottom) / 2,
        dp(12), COLORS.text, true, edit.right - edit.left - dp(4));

      var add = addRect();
      var isMoveDrag = dragComp != null;
      ctx.fillStyle = isMoveDrag && dragOverAdd ? COLORS.danger : isMoveDrag ? COLORS.dangerFill : '#FFFFFF';
      ctx.fillRect(add.left, add.top, add.right - add.left, add.bottom - add.top);
      drawCentered(t(isMoveDrag ? 'topDelete' : 'topAdd'), (add.left + add.right) / 2,
        (add.top + add.bottom) / 2, dp(12),
        isMoveDrag && dragOverAdd ? '#FFFFFF' : isMoveDrag ? COLORS.dangerText : COLORS.text,
        true, add.right - add.left - dp(4));
    }

    var settings = settingsRect();
    ctx.fillStyle = settingsMode ? COLORS.accent : '#FFFFFF';
    ctx.fillRect(settings.left, settings.top, settings.right - settings.left, settings.bottom - settings.top);
    drawCentered(t('topSettings'), (settings.left + settings.right) / 2,
      (settings.top + settings.bottom) / 2, dp(13), settingsMode ? '#FFFFFF' : COLORS.text,
      true, settings.right - settings.left - dp(8));

    ctx.strokeStyle = COLORS.separator;
    ctx.lineWidth = dp(1.5);
    var separators = settingsMode ? [1, 9, 12, 15] : [1, 9, 15];
    separators.forEach(function (i) {
      ctx.beginPath();
      ctx.moveTo(i * cw, 0);
      ctx.lineTo(i * cw, th);
      ctx.stroke();
    });
  }

  function drawComp(comp, leftPx, topPx, wPx, hPx, dragging) {
    if (comp.type === 'key') {
      ctx.fillStyle = comp === pressedComp ? COLORS.keyPressed : COLORS.key;
      roundRect(leftPx, topPx, wPx, hPx, dp(4)); ctx.fill();
      ctx.strokeStyle = COLORS.border;
      ctx.lineWidth = dp(2);
      roundRect(leftPx, topPx, wPx, hPx, dp(4)); ctx.stroke();
      var fit = Math.min(wPx / Math.max(1, comp.label.length) / 0.72, hPx * 0.42);
      drawCentered(comp.label, leftPx + wPx / 2, topPx + hPx / 2,
        M.clamp(fit, dp(9), dp(24)), COLORS.text, true, wPx - dp(8));
      if (settingsMode && !dragging) drawBadge(leftPx, topPx);
      return;
    }

    var hasStrip = comp.type === 'trackpad-scroll';
    var stripW = hasStrip ? wPx * 0.2 : 0;
    var mainW = wPx - stripW;
    var clickH = hPx / 6;

    ctx.fillStyle = COLORS.trackpad;
    ctx.fillRect(leftPx, topPx, mainW, hPx - clickH);
    drawCentered('TRACKPAD', leftPx + mainW / 2, topPx + (hPx - clickH) / 2,
      Math.max(dp(9), Math.min(dp(22), hPx * 0.16)), COLORS.trackpadText, true, mainW - dp(10));

    var clickTop = topPx + hPx - clickH;
    ctx.fillStyle = comp === tpComp && tpClickSide === 1 ? COLORS.keyPressed : COLORS.key;
    ctx.fillRect(leftPx, clickTop, mainW / 2, clickH);
    ctx.fillStyle = comp === tpComp && tpClickSide === 2 ? COLORS.keyPressed : COLORS.key;
    ctx.fillRect(leftPx + mainW / 2, clickTop, mainW / 2, clickH);

    ctx.strokeStyle = COLORS.border;
    ctx.lineWidth = dp(2);
    ctx.beginPath();
    ctx.moveTo(leftPx + mainW / 2, clickTop);
    ctx.lineTo(leftPx + mainW / 2, topPx + hPx);
    ctx.stroke();

    if (hasStrip) {
      ctx.fillStyle = COLORS.strip;
      ctx.fillRect(leftPx + mainW, topPx, stripW, hPx);
      drawCentered('SCROLL', leftPx + mainW + stripW / 2, topPx + hPx / 2,
        dp(10), COLORS.stripText, false, stripW * 1.6);
    }

    ctx.strokeStyle = COLORS.border;
    ctx.lineWidth = dp(2);
    roundRect(leftPx, topPx, wPx, hPx, dp(4)); ctx.stroke();
  }

  function badgeRect(comp, leftPx, topPx) {
    var size = dp(14);
    var inset = dp(2);
    return { left: leftPx + inset, top: topPx + inset, right: leftPx + inset + size, bottom: topPx + inset + size };
  }

  function drawBadge(leftPx, topPx) {
    var r = badgeRect(null, leftPx, topPx);
    var cx = (r.left + r.right) / 2;
    var cy = (r.top + r.bottom) / 2;
    ctx.fillStyle = 'rgba(255,255,255,0.92)';
    ctx.beginPath();
    ctx.arc(cx, cy, (r.right - r.left) / 2, 0, Math.PI * 2);
    ctx.fill();
    ctx.strokeStyle = COLORS.border;
    ctx.lineWidth = dp(1);
    ctx.beginPath();
    ctx.arc(cx, cy, (r.right - r.left) / 2, 0, Math.PI * 2);
    ctx.stroke();
    ctx.fillStyle = COLORS.text;
    var dotR = Math.max(1, dp(1.6));
    var gap = dp(4);
    [-gap, 0, gap].forEach(function (offset) {
      ctx.beginPath();
      ctx.arc(cx, cy + offset, dotR, 0, Math.PI * 2);
      ctx.fill();
    });
  }

  function drawPalette() {
    if (!settingsMode || !paletteOpen) return;
    if (addDef || dragComp) return;
    var pr = paletteRect();
    var alpha = paletteDeciding ? 115 / 255 : 1;
    ctx.save();
    ctx.globalAlpha = alpha;
    ctx.fillStyle = '#FFFFFF';
    ctx.fillRect(pr.left, pr.top, pr.right - pr.left, pr.bottom - pr.top);
    ctx.strokeStyle = COLORS.border;
    ctx.lineWidth = dp(2);
    ctx.strokeRect(pr.left, pr.top, pr.right - pr.left, pr.bottom - pr.top);

    ctx.fillStyle = COLORS.text;
    ctx.font = font(dp(13), true);
    ctx.textAlign = 'left';
    ctx.textBaseline = 'middle';
    ctx.fillText(t('paletteTitle'), pr.left + dp(10), pr.top + dp(24));

    var headerH = dp(36);
    var itemH = dp(46);
    var gap = dp(8);
    paletteDefs().forEach(function (def, index) {
      var itemTop = pr.top + headerH + index * (itemH + gap) - paletteScroll;
      var itemBottom = itemTop + itemH;
      if (itemBottom < pr.top || itemTop > pr.bottom) return;
      var itemLeft = pr.left + dp(8);
      var itemRight = pr.right - dp(8);
      ctx.fillStyle = '#FFFFFF';
      roundRect(itemLeft, itemTop, itemRight - itemLeft, itemH, dp(8)); ctx.fill();
      ctx.strokeStyle = COLORS.border;
      ctx.lineWidth = dp(1.5);
      roundRect(itemLeft, itemTop, itemRight - itemLeft, itemH, dp(8)); ctx.stroke();
      drawCentered(def.label, (itemLeft + itemRight) / 2, itemTop + dp(19), dp(13), COLORS.text, true,
        itemRight - itemLeft - dp(8));
      drawCentered(def.sub, (itemLeft + itemRight) / 2, itemTop + dp(36), dp(11), COLORS.muted, false,
        itemRight - itemLeft - dp(8));
    });
    ctx.restore();
  }

  function hexToRgba(hex, alpha) {
    var value = String(hex || '#8494A3').replace('#', '');
    var num = parseInt(value, 16);
    return 'rgba(' + ((num >> 16) & 255) + ',' + ((num >> 8) & 255) + ',' + (num & 255) + ',' + alpha + ')';
  }

  // ---------- pointer plumbing ----------

  var pointers = {};
  var activeIds = [];
  var moveFrame = 0;
  var pendingMovePointer = null;
  var pendingMoveTime = 0;

  function localPoint(event) {
    var rect = canvas.getBoundingClientRect();
    return { x: event.clientX - rect.left, y: event.clientY - rect.top };
  }

  function flushPendingMove() {
    if (pendingMovePointer == null) return;
    if (moveFrame) window.cancelAnimationFrame(moveFrame);
    moveFrame = 0;
    var id = pendingMovePointer;
    pendingMovePointer = null;
    handleMove({ pointerId: id, timeStamp: pendingMoveTime });
  }

  function onPointerDown(event) {
    event.preventDefault();
    flushPendingMove();
    if (pointers[event.pointerId]) return;
    var p = localPoint(event);
    pointers[event.pointerId] = p;
    activeIds.push(event.pointerId);
    if (canvas.setPointerCapture) {
      try { canvas.setPointerCapture(event.pointerId); } catch (e) { /* ignore */ }
    }
    if (activeIds.length === 1) handleDown(event, p.x, p.y);
    else if (!settingsMode && tpGesture !== TpGesture.NONE) handleTrackpadPointerDown(event.pointerId, p.x, p.y);
  }

  function onPointerMove(event) {
    if (!pointers[event.pointerId]) return;
    pointers[event.pointerId] = localPoint(event);
    pendingMovePointer = event.pointerId;
    pendingMoveTime = event.timeStamp || now();
    // Android delivers one MotionEvent per frame; batch the same way.
    if (!moveFrame) {
      moveFrame = window.requestAnimationFrame(function () {
        moveFrame = 0;
        if (pendingMovePointer == null) return;
        var id = pendingMovePointer;
        pendingMovePointer = null;
        handleMove({ pointerId: id, timeStamp: pendingMoveTime });
      });
    }
  }

  function onPointerUp(event) {
    flushPendingMove();
    var p = localPoint(event);
    if (pointers[event.pointerId]) pointers[event.pointerId] = p;
    if (activeIds.length === 1) {
      handleUp(event, p.x, p.y, false);
    } else if (!settingsMode && tpGesture !== TpGesture.NONE) {
      handleTrackpadPointerUp(event.pointerId, p.x, p.y);
    }
    delete pointers[event.pointerId];
    activeIds = activeIds.filter(function (id) { return id !== event.pointerId; });
  }

  function onPointerCancel(event) {
    flushPendingMove();
    if (tpGesture !== TpGesture.NONE) finishTrackpad(true);
    if (dragComp) {
      dragComp.x = dragOrigX;
      dragComp.y = dragOrigY;
      dragComp = null;
    }
    addDef = null;
    paletteDeciding = false;
    paletteCandidate = null;
    paletteScrollDrag = false;
    pressedComp = null;
    pointers = {};
    activeIds = [];
    draw();
  }

  // ---------- main touch handling ----------

  function handleDown(event, px, py) {
    if (py < topBarHeight()) {
      if (contains(presetRect(), px, py)) cycleLayout();
      else if (contains(settingsRect(), px, py)) toggleSettingsMode();
      else if (settingsMode && contains(editRect(), px, py)) showPresetEditDialog();
      else if (settingsMode && contains(addRect(), px, py)) {
        paletteOpen = !paletteOpen;
        draw();
      }
      return true;
    }

    if (settingsMode && paletteOpen) {
      var pr = paletteRect();
      if (px >= pr.left && px <= pr.right && py >= pr.top && py <= pr.bottom) {
        paletteCandidate = paletteItemAt(px, py);
        paletteDeciding = true;
        paletteStartX = px;
        paletteStartY = py;
        paletteStartScroll = paletteScroll;
        paletteLastY = py;
        return true;
      }
    }

    var index = M.findCompAt(components, px, py, cellW(), cellH());
    if (index < 0) return true;
    var comp = components[index];

    if (settingsMode) {
      if (comp.type === 'key') {
        var leftPx = comp.x * cellW();
        var topPx = comp.y * cellH();
        if (contains(badgeRect(comp, leftPx, topPx), px, py)) {
          showAssignDialog(comp);
          return true;
        }
      }
      dragComp = comp;
      dragOrigX = comp.x;
      dragOrigY = comp.y;
      dragCellDx = cellX(px) - comp.x;
      dragCellDy = cellY(py) - comp.y;
      dragGrabPxX = px - comp.x * cellW();
      dragGrabPxY = py - comp.y * cellH();
      dragVisualX = comp.x * cellW();
      dragVisualY = comp.y * cellH();
      dragOverAdd = false;
      haptic('long-press');
      draw();
      return true;
    }

    if (comp.type === 'key') {
      stopScrollFling();
      pressedComp = comp;
      haptic('tap');
      draw();
      return true;
    }

    startTrackpadGesture(event.pointerId, comp, px, py);
    return true;
  }

  var eventTime = 0;

  function handleMove(event) {
    eventTime = event.timeStamp || now();
    var p = pointers[event.pointerId];
    var px = p ? p.x : 0;
    var py = p ? p.y : 0;

    if (addDef) {
      addPointerX = px;
      addPointerY = py;
      draw();
      return;
    }
    if (paletteScrollDrag) {
      var dy = py - paletteLastY;
      paletteLastY = py;
      paletteScroll = M.clamp(paletteScroll - dy, 0, maxPaletteScroll());
      draw();
      return;
    }
    if (paletteDeciding) {
      var dx = px - paletteStartX;
      var dy2 = py - paletteStartY;
      var pr = paletteRect();
      var outToLeft = px < pr.left;
      if (outToLeft || (Math.abs(dx) > dp(24) && Math.abs(dx) > Math.abs(dy2))) {
        var def = paletteCandidate;
        if (def) {
          paletteDeciding = false;
          paletteCandidate = null;
          addDef = def;
          addPointerX = px;
          addPointerY = py;
          draw();
          return;
        }
      }
      if (Math.abs(dy2) > dp(18) && Math.abs(dy2) > Math.abs(dx) * 1.2) {
        paletteDeciding = false;
        paletteCandidate = null;
        paletteScrollDrag = true;
        paletteLastY = py;
        paletteScroll = M.clamp(paletteStartScroll - dy2, 0, maxPaletteScroll());
        draw();
      }
      return;
    }
    if (!settingsMode && tpGesture !== TpGesture.NONE) {
      trackpadMove();
      return;
    }
    if (!dragComp) return;
    dragOverAdd = contains(addRect(), px, py);
    dragComp.x = M.clamp(cellX(px) - dragCellDx, 0, COLS - dragComp.w);
    dragComp.y = M.clamp(cellY(py) - dragCellDy, 2, ROWS - dragComp.h);
    dragVisualX = px - dragGrabPxX;
    dragVisualY = py - dragGrabPxY;
    draw();
  }

  function handleUp(event, px, py, cancelled) {
    if (paletteDeciding) {
      paletteDeciding = false;
      paletteCandidate = null;
      draw();
      return;
    }
    if (addDef) {
      var def = addDef;
      var overAdd = contains(addRect(), px, py);
      if (!cancelled && !overAdd) {
        var targetX = M.clamp(cellX(px) - Math.floor(def.w / 2), 0, COLS - def.w);
        var targetY = M.clamp(cellY(py) - Math.floor(def.h / 2), 2, ROWS - def.h);
        var label = def.type === 'key' ? t('paletteKey') : 'TRACKPAD';
        if (M.isValidPlacement(components, targetX, targetY, def.w, def.h, -1)) {
          components.push({ type: def.type, label: label, x: targetX, y: targetY, w: def.w, h: def.h, entries: [] });
        } else {
          var near = M.nearestFreePosition(components, def.w, def.h, targetX, targetY, -1);
          if (near) {
            components.push({ type: def.type, label: label, x: near.x, y: near.y, w: def.w, h: def.h, entries: [] });
          }
        }
        persist();
      }
      addDef = null;
      draw();
      return;
    }
    if (paletteScrollDrag) {
      paletteScrollDrag = false;
      draw();
      return;
    }
    if (dragComp) {
      var comp = dragComp;
      var overAdd2 = contains(addRect(), px, py) || dragOverAdd;
      if (!cancelled && overAdd2) {
        var idx = components.indexOf(comp);
        if (idx >= 0) components.splice(idx, 1);
        haptic('long-press');
      } else if (cancelled) {
        comp.x = dragOrigX;
        comp.y = dragOrigY;
      } else if (!M.isValidPlacement(components, comp.x, comp.y, comp.w, comp.h, components.indexOf(comp))) {
        var nearest = M.nearestFreePosition(components, comp.w, comp.h, comp.x, comp.y, components.indexOf(comp));
        if (nearest) {
          comp.x = nearest.x;
          comp.y = nearest.y;
        } else {
          comp.x = dragOrigX;
          comp.y = dragOrigY;
        }
      }
      dragComp = null;
      dragOverAdd = false;
      persist();
      draw();
      return;
    }
    if (tpGesture !== TpGesture.NONE) {
      finishTrackpad(cancelled);
      pressedComp = null;
      draw();
      return;
    }
    if (pressedComp) {
      var pc = pressedComp;
      pressedComp = null;
      if (!cancelled) sendCompEntries(pc);
      draw();
    }
  }

  function sendCompEntries(comp) {
    var entries = comp.entries && comp.entries.length ? comp.entries : M.initialEntries(comp);
    var actions = M.buildKeySequence(entries);
    actions.forEach(function (action) {
      if (action.op === 'down') keyDown(action.sc);
      else if (action.op === 'up') keyUp(action.sc);
      else if (action.op === 'click') mouseClick(action.button);
      else if (action.op === 'scroll') mouseScroll(action.dx, action.dy);
    });
  }

  // ---------- modes ----------

  function toggleSettingsMode() {
    settingsMode = !settingsMode;
    if (!settingsMode) {
      paletteOpen = false;
      dragComp = null;
      addDef = null;
      paletteDeciding = false;
      paletteCandidate = null;
      stopScrollFling();
      resetTpState();
    }
    draw();
  }

  function cycleLayout() {
    syncActive();
    var order = M.orderOf(state);
    if (!order.length) return;
    var index = order.indexOf(state.activePreset);
    if (index < 0) index = 0;
    var next = order[(index + 1) % order.length];
    state.activePreset = next;
    components = state.presets[next];
    refreshCompLabels(components);
    persist();
    draw();
  }

  // ---------- resize ----------

  function resize() {
    width = window.innerWidth;
    height = window.innerHeight;
    dpr = window.devicePixelRatio || 1;
    TAP_MAX_DIST = 24 / dpr;
    canvas.width = Math.max(1, Math.round(width * dpr));
    canvas.height = Math.max(1, Math.round(height * dpr));
    canvas.style.width = width + 'px';
    canvas.style.height = height + 'px';
    ctx.setTransform(dpr, 0, 0, dpr, 0, 0);
    draw();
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

  var toastTimer = 0;
  function toast(message) {
    toastNode.textContent = message;
    toastNode.classList.add('visible');
    window.clearTimeout(toastTimer);
    toastTimer = window.setTimeout(function () { toastNode.classList.remove('visible'); }, 2200);
  }

  function buildOption(value, label) {
    var option = document.createElement('option');
    option.value = value;
    option.textContent = label;
    return option;
  }

  function showAssignDialog(comp) {
    var dialog = document.getElementById('assign-dialog');
    document.getElementById('assign-title').textContent = t('assignTitle');
    document.getElementById('assign-hint').textContent = t('assignHint');
    document.getElementById('assign-cancel').textContent = t('cancel');
    document.getElementById('assign-ok').textContent = t('ok');
    var container = document.getElementById('assign-slots');
    container.textContent = '';
    var rows = [];
    var initial = M.initialEntries(comp);

    for (var i = 0; i < 3; i++) {
      var block = document.createElement('div');
      block.className = 'assign-slot';
      var title = document.createElement('div');
      title.className = 'assign-slot-title';
      title.textContent = fmt1('assignSlot', i + 1);
      block.appendChild(title);

      var typeSelect = document.createElement('select');
      typeSelect.appendChild(buildOption('0', t('assignNone')));
      typeSelect.appendChild(buildOption('1', t('assignSystem')));
      typeSelect.appendChild(buildOption('2', t('assignText')));
      block.appendChild(typeSelect);

      var row = document.createElement('div');
      row.className = 'assign-row';
      var systemSelect = document.createElement('select');
      M.SYSTEM_IDS.forEach(function (id) { systemSelect.appendChild(buildOption(id, systemLabel(id))); });
      var textInput = document.createElement('input');
      textInput.type = 'text';
      textInput.maxLength = 1;
      textInput.placeholder = t('assignTextHint');
      textInput.addEventListener('input', function () {
        var filtered = String(textInput.value || '').toUpperCase().replace(/[^A-Z0-9]/g, '').slice(0, 1);
        if (textInput.value !== filtered) textInput.value = filtered;
      });
      row.appendChild(systemSelect);
      row.appendChild(textInput);
      block.appendChild(row);
      container.appendChild(block);

      var entry = initial[i];
      if (entry && entry.kind === 'system') {
        typeSelect.value = '1';
        if (M.SYSTEM_IDS.indexOf(entry.value) >= 0) systemSelect.value = entry.value;
      } else if (entry && entry.kind === 'text') {
        typeSelect.value = '2';
        textInput.value = entry.value;
      }
      rows.push({ type: typeSelect, system: systemSelect, text: textInput });

      (function (typeSelect, systemSelect, textInput) {
        function sync() {
          var type = typeSelect.value;
          systemSelect.style.display = type === '1' ? '' : 'none';
          textInput.style.display = type === '2' ? '' : 'none';
        }
        typeSelect.addEventListener('change', sync);
        sync();
      })(typeSelect, systemSelect, textInput);
    }

    document.getElementById('assign-ok').onclick = function () {
      var entries = [];
      rows.forEach(function (row) {
        if (row.type.value === '1') entries.push({ kind: 'system', value: row.system.value });
        else if (row.type.value === '2') {
          var value = String(row.text.value || '').toUpperCase().replace(/[^A-Z0-9]/g, '').slice(0, 1);
          if (value) entries.push({ kind: 'text', value: value });
        }
      });
      comp.entries = entries.slice(0, 3);
      comp.label = entries.length
        ? M.summaryForEntries(entries, systemLabel)
        : t('paletteKey');
      persist();
      draw();
      haptic('confirm');
      closeDialog(dialog);
    };
    document.getElementById('assign-cancel').onclick = function () { closeDialog(dialog); };
    openDialog(dialog);
  }

  function refreshLayoutList() {
    var list = document.getElementById('layout-list');
    list.textContent = '';
    M.orderOf(state).forEach(function (name) {
      var button = document.createElement('button');
      button.type = 'button';
      button.className = 'layout-item' + (name === state.activePreset ? ' current' : '');
      button.textContent = name;
      button.addEventListener('click', function () {
        syncActive();
        state.activePreset = name;
        components = state.presets[name];
        refreshCompLabels(components);
        persist();
        refreshLayoutList();
        draw();
      });
      list.appendChild(button);
    });
  }

  function showPresetEditDialog() {
    var dialog = document.getElementById('preset-dialog');
    document.getElementById('preset-dialog-title').textContent = t('presetEditTitle');
    var nameInput = document.getElementById('layout-name');
    nameInput.value = '';
    nameInput.placeholder = t('layoutNameHint');
    document.getElementById('save-layout').textContent = t('saveLayout');
    document.getElementById('delete-layout').textContent = t('deleteLayout');
    document.getElementById('json-section-title').textContent = t('jsonSection');
    document.getElementById('json-backup-export').textContent = t('jsonBackupExport');
    document.getElementById('json-backup-import').textContent = t('jsonBackupImport');
    document.getElementById('json-share-import').textContent = t('jsonShareImport');
    document.getElementById('json-share-export').textContent = t('jsonShareExport');
    document.getElementById('layout-list-title').textContent = t('layoutList');
    document.getElementById('preset-close').textContent = t('close');

    document.getElementById('save-layout').onclick = function () {
      var name = nameInput.value.trim() || state.activePreset;
      syncActive();
      state.presets[name] = M.cloneList(components);
      if (name !== state.activePreset) {
        state.activePreset = name;
        components = state.presets[name];
      }
      persist();
      refreshLayoutList();
      draw();
    };
    document.getElementById('delete-layout').onclick = function () {
      if (M.orderOf(state).length <= 1) { toast(t('layoutRequired')); return; }
      var removed = state.activePreset;
      delete state.presets[removed];
      state.activePreset = M.orderOf(state)[0];
      components = state.presets[state.activePreset];
      refreshCompLabels(components);
      persist();
      refreshLayoutList();
      draw();
    };
    document.getElementById('json-backup-export').onclick = function () {
      syncActive();
      saveText(JSON.stringify(M.exportBackup(state), null, 2), 'wingrdpad-fx-backup.json');
    };
    document.getElementById('json-backup-import').onclick = requestImport;
    document.getElementById('json-share-import').onclick = requestImport;
    document.getElementById('json-share-export').onclick = function () {
      syncActive();
      showJsonOutput(JSON.stringify(M.exportSelected(state), null, 2),
        t('jsonShareTitle'), safeFileName(state.activePreset));
    };
    document.getElementById('preset-close').onclick = function () { closeDialog(dialog); };
    refreshLayoutList();
    openDialog(dialog);
  }

  var currentJson = '';
  var currentJsonName = '';

  function showJsonOutput(json, title, filename) {
    currentJson = json;
    currentJsonName = filename;
    var dialog = document.getElementById('json-output-dialog');
    document.getElementById('json-output-title').textContent = title;
    document.getElementById('json-output-text').textContent = json;
    document.getElementById('json-output-copy').textContent = t('jsonCopy');
    document.getElementById('json-output-save').textContent = t('jsonSaveFile');
    document.getElementById('json-output-close').textContent = t('close');
    document.getElementById('json-output-copy').onclick = function () { copyText(json); };
    document.getElementById('json-output-save').onclick = function () { saveText(json, filename); };
    document.getElementById('json-output-close').onclick = function () { closeDialog(dialog); };
    openDialog(dialog);
  }

  function safeFileName(name) {
    var cleaned = String(name || '').trim().replace(/[\\/:*?"<>|]/g, '_');
    return (cleaned || 'wingrdpad-fx-layout') + '.json';
  }

  // ---------- host I/O ----------

  function copyText(text) {
    if (W && W.clipboard) {
      var ack = W.clipboard.write(text);
      if (ackOk(ack)) toast(t('jsonCopied'));
      return;
    }
    if (navigator.clipboard && navigator.clipboard.writeText) {
      navigator.clipboard.writeText(text).then(function () { toast(t('jsonCopied')); });
    }
  }

  function saveText(text, filename) {
    if (W && W.document) {
      W.document.save(text, { suggestedName: filename, mimeType: 'application/json' })
        .then(function () { toast(t('jsonSaveDone')); })
        .catch(function (error) {
          if (String(error && error.message) === 'cancelled') return;
          toast(t('jsonWriteFailed'));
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
      toast(t('jsonSaveDone'));
    } catch (e) {
      toast(t('jsonWriteFailed'));
    }
  }

  function applyImportText(text) {
    var raw;
    try { raw = JSON.parse(text); } catch (e) { toast(t('jsonInvalid')); return; }
    var next = M.importJson(raw, state, t('paletteKey'));
    if (!next) { toast(t('jsonInvalid')); return; }
    state = next;
    components = state.presets[state.activePreset];
    refreshCompLabels(components);
    persist();
    refreshLayoutList();
    draw();
    toast(t('jsonImportDone'));
  }

  function requestImport() {
    if (W && W.document) {
      W.document.open({ mimeTypes: ['application/json', 'text/plain', 'application/octet-stream'] })
        .then(function (result) {
          if (!result || result.cancelled || !result.ok || typeof result.text !== 'string') return;
          applyImportText(result.text);
        })
        .catch(function (error) {
          var message = String(error && error.message || error);
          if (message === 'cancelled') return;
          toast(t('jsonReadFailed'));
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
      reader.onload = function () { applyImportText(String(reader.result || '')); };
      reader.onerror = function () { toast(t('jsonReadFailed')); };
      reader.readAsText(file);
    });
    input.click();
  }

  // ---------- configuration ----------

  function applyConfig(config) {
    if (!config) return;
    if (config.uiLanguage != null) {
      var next = normalizeLanguage(config.uiLanguage);
      if (next !== lang) {
        lang = next;
        document.documentElement.lang = lang;
        draw();
      }
    }
    if (typeof config.cursorSpeed === 'number') {
      trackpadSensitivity = M.clamp(config.cursorSpeed, 0.5, 3);
    }
    if (typeof config.scrollSpeed === 'number') {
      scrollFactor = 1.5 * M.clamp(config.scrollSpeed, 0.5, 3);
    }
    if (typeof config.naturalScroll === 'boolean') naturalScroll = config.naturalScroll;
    if (typeof config.scrollInertia === 'boolean') {
      scrollInertia = config.scrollInertia;
      if (!scrollInertia) stopScrollFling();
    }
  }

  function applySession(session) {
    if (!session) return;
    if (session.display) applyConfig(session.display);
    if (session.transport && session.transport.state) {
      connectionState = session.transport.state === 'connected' ? 1
        : session.transport.state === 'disconnected' ? 2 : 0;
      draw();
    }
  }

  // ---------- boot ----------

  function setupEvents() {
    canvas.addEventListener('pointerdown', onPointerDown);
    canvas.addEventListener('pointermove', onPointerMove);
    canvas.addEventListener('pointerup', onPointerUp);
    canvas.addEventListener('pointercancel', onPointerCancel);
    window.addEventListener('resize', resize);
    window.addEventListener('orientationchange', function () { window.setTimeout(resize, 50); });

    if (W && W.on) {
      W.on('ready', applySession);
      W.on('session', applySession);
      W.on('config', applyConfig);
      W.on('transport', function (event) {
        connectionState = event && event.state === 'connected' ? 1
          : event && event.state === 'disconnected' ? 2 : 0;
        draw();
      });
      W.on('viewport', resize);
      if (W.session) applySession(W.session);
      if (W.transport) {
        connectionState = W.transport === 'connected' ? 1 : W.transport === 'disconnected' ? 2 : 0;
      }
    }
  }

  function init() {
    lang = normalizeLanguage(navigator.language);
    document.documentElement.lang = lang;
    canvas = document.getElementById('pad');
    ctx = canvas.getContext('2d');
    toastNode = document.getElementById('toast');
    setupEvents();
    resize();
    loadState().then(function () {
      draw();
      if (W && W.whenReady) W.whenReady().then(applySession);
    });
  }

  if (document.readyState === 'loading') document.addEventListener('DOMContentLoaded', init);
  else init();
})();
