/*
 * W2IN FX grid model - DOM-free, reusable by W2IN Creator.
 *
 * Derived from WingRDPad-FX 1.0.1 (Apache License 2.0), Copyright 2026 kakuritu:
 *   GridPadView.kt, MainActivity.kt
 *
 * Runtime JSON compatibility:
 *   backup:   { app:"WingRDPad-FX", version:1, activePreset, presets:{ name: [comp] } }
 *   selected: { app:"WingRDPad-FX", version:1, name, preset:[comp] }
 *   comp:     { type:"key"|"trackpad"|"trackpad-scroll", label, x,y,w,h,
 *               entries:[{kind:"text"|"system", value}] }
 */
(function (global) {
  'use strict';

  var COLUMNS = 20;
  var ROWS = 24;
  var SYSTEM_ROWS = 2;
  var MAX_ENTRIES = 3;

  var SYSTEM_IDS = [
    'enter', 'space', 'esc', 'tab', 'backspace', 'delete',
    'f1', 'f2', 'f3', 'f4', 'f5', 'f6', 'f7', 'f8', 'f9', 'f10', 'f11', 'f12',
    'arrow_up', 'arrow_down', 'arrow_left', 'arrow_right',
    'page_up', 'page_down', 'home', 'end',
    'ctrl', 'shift', 'alt', 'left_click', 'right_click', 'wheel_up', 'wheel_down'
  ];

  var LEGACY_SYSTEM_LABELS = [
    'Enter', 'Space', 'Esc', 'Tab', 'Backspace', 'Delete',
    'F1', 'F2', 'F3', 'F4', 'F5', 'F6', 'F7', 'F8', 'F9', 'F10', 'F11', 'F12',
    '↑', '↓', '←', '→', 'PageUp', 'PageDown', 'Home', 'End',
    'Ctrl', 'Shift', 'Alt', '左クリック', '右クリック', 'ホイール上', 'ホイール下'
  ];

  var SYSTEM_SCANCODES = {
    enter: { sc: 0x1C, ext: false },
    space: { sc: 0x39, ext: false },
    esc: { sc: 0x01, ext: false },
    tab: { sc: 0x0F, ext: false },
    backspace: { sc: 0x0E, ext: false },
    delete: { sc: 0x53, ext: true },
    f1: { sc: 0x3B }, f2: { sc: 0x3C }, f3: { sc: 0x3D }, f4: { sc: 0x3E },
    f5: { sc: 0x3F }, f6: { sc: 0x40 }, f7: { sc: 0x41 }, f8: { sc: 0x42 },
    f9: { sc: 0x43 }, f10: { sc: 0x44 }, f11: { sc: 0x57 }, f12: { sc: 0x58 },
    arrow_up: { sc: 0x48, ext: true },
    arrow_down: { sc: 0x50, ext: true },
    arrow_left: { sc: 0x4B, ext: true },
    arrow_right: { sc: 0x4D, ext: true },
    page_up: { sc: 0x49, ext: true },
    page_down: { sc: 0x51, ext: true },
    home: { sc: 0x47, ext: true },
    end: { sc: 0x4F, ext: true },
    ctrl: { sc: 0x1D }, shift: { sc: 0x2A }, alt: { sc: 0x38 },
    left_click: { mouse: 'left' }, right_click: { mouse: 'right' },
    wheel_up: { wheel: 120 }, wheel_down: { wheel: -120 }
  };

  var TEXT_SCANCODES = {
    A: 0x1E, B: 0x30, C: 0x2E, D: 0x20, E: 0x12, F: 0x21, G: 0x22, H: 0x23,
    I: 0x17, J: 0x24, K: 0x25, L: 0x26, M: 0x32, N: 0x31, O: 0x18, P: 0x19,
    Q: 0x10, R: 0x13, S: 0x1F, T: 0x14, U: 0x16, V: 0x2F, W: 0x11, X: 0x2D,
    Y: 0x15, Z: 0x2C,
    '1': 0x02, '2': 0x03, '3': 0x04, '4': 0x05, '5': 0x06,
    '6': 0x07, '7': 0x08, '8': 0x09, '9': 0x0A, '0': 0x0B
  };

  var MODIFIER_CODES = [0x1D, 0x2A, 0x38];

  var PALETTE = (function () {
    var result = [
      { type: 'trackpad', w: 16, h: 12, sub: [12, 16] },
      { type: 'trackpad-scroll', w: 20, h: 12, sub: [12, 20] }
    ];
    var base = [
      [1, 1], [1, 2], [1, 4], [1, 5], [1, 10],
      [2, 1], [2, 2], [2, 4], [2, 5], [2, 10],
      [3, 1], [3, 2], [3, 4], [3, 5], [3, 10]
    ];
    base.forEach(function (pair) {
      result.push({ type: 'key', w: pair[1] * 2, h: pair[0] * 2, sub: [pair[0] * 2, pair[1] * 2] });
    });
    return result;
  })();

  function clamp(value, min, max) { return Math.max(min, Math.min(max, value)); }

  function normalizeSystemValue(value) {
    var text = String(value == null ? '' : value);
    if (SYSTEM_IDS.indexOf(text) >= 0) return text;
    var index = LEGACY_SYSTEM_LABELS.indexOf(text);
    return index >= 0 ? SYSTEM_IDS[index] : text;
  }

  function normalizeEntry(raw) {
    if (!raw || typeof raw !== 'object') return null;
    var kind = String(raw.kind || '');
    var value = String(raw.value == null ? '' : raw.value);
    if (kind !== 'text' && kind !== 'system') return null;
    if (!value) return null;
    if (kind === 'system') value = normalizeSystemValue(value);
    return { kind: kind, value: value };
  }

  /** GridPadView.compFromJson: no bounds check here, only positive w/h. */
  function compFromJson(raw, defaultKeyLabel) {
    if (!raw || typeof raw !== 'object' || Array.isArray(raw)) return null;
    var w = parseInt(raw.w, 10);
    var h = parseInt(raw.h, 10);
    if (isNaN(w)) w = 2;
    if (isNaN(h)) h = 2;
    if (w <= 0 || h <= 0) return null;
    var type = raw.type === 'trackpad' ? 'trackpad'
      : raw.type === 'trackpad-scroll' ? 'trackpad-scroll' : 'key';
    var comp = {
      type: type,
      label: String(raw.label == null ? (defaultKeyLabel || 'Key') : raw.label),
      x: parseInt(raw.x, 10) || 0,
      y: parseInt(raw.y, 10) || 0,
      w: w,
      h: h,
      entries: []
    };
    var entries = raw.entries;
    if (Array.isArray(entries)) {
      var count = Math.min(entries.length, MAX_ENTRIES);
      for (var i = 0; i < count; i++) {
        var e = entries[i];
        if (!e || typeof e !== 'object') continue;
        var kind = String(e.kind || '');
        if (kind !== 'text' && kind !== 'system') continue;
        var value = String(e.value == null ? '' : e.value);
        if (kind === 'system') value = normalizeSystemValue(value);
        comp.entries.push({ kind: kind, value: value });
      }
    }
    return comp;
  }

  function compToJson(comp) {
    return {
      type: comp.type,
      label: comp.label,
      x: comp.x,
      y: comp.y,
      w: comp.w,
      h: comp.h,
      entries: (comp.entries || []).slice(0, MAX_ENTRIES).map(function (entry) {
        return { kind: entry.kind, value: entry.value };
      })
    };
  }

  function overlaps(a, b) {
    return a.x < b.x + b.w && a.x + a.w > b.x && a.y < b.y + b.h && a.y + a.h > b.y;
  }

  function boundsValid(list) {
    for (var i = 0; i < list.length; i++) {
      var comp = list[i];
      if (comp.x < 0 || comp.y < SYSTEM_ROWS) return false;
      if (comp.x + comp.w > COLUMNS || comp.y + comp.h > ROWS) return false;
      for (var j = i + 1; j < list.length; j++) {
        if (overlaps(comp, list[j])) return false;
      }
    }
    return true;
  }

  function cloneComp(comp) {
    return {
      type: comp.type, label: comp.label,
      x: comp.x, y: comp.y, w: comp.w, h: comp.h,
      entries: (comp.entries || []).map(function (e) { return { kind: e.kind, value: e.value }; })
    };
  }
  function cloneList(list) { return (list || []).map(cloneComp); }

  function defaultComponents() {
    return [
      { type: 'key', label: 'ESC', x: 0, y: 2, w: 4, h: 2, entries: [] },
      { type: 'key', label: 'A', x: 4, y: 2, w: 4, h: 4, entries: [] },
      { type: 'key', label: 'B', x: 8, y: 2, w: 4, h: 4, entries: [] },
      { type: 'key', label: 'C', x: 12, y: 2, w: 4, h: 4, entries: [] },
      { type: 'key', label: 'D', x: 16, y: 2, w: 4, h: 4, entries: [] },
      { type: 'key', label: 'Enter', x: 0, y: 6, w: 20, h: 2, entries: [] },
      { type: 'key', label: 'Space', x: 0, y: 8, w: 20, h: 2, entries: [] },
      { type: 'trackpad-scroll', label: 'TRACKPAD', x: 0, y: 12, w: 20, h: 12, entries: [] }
    ];
  }

  function defaultState(defaultName) {
    var name = defaultName || 'Default';
    var presets = {};
    presets[name] = defaultComponents();
    return { presets: presets, presetOrder: [name], activePreset: name };
  }

  function activeComps(state) {
    return cloneList(state.presets[state.activePreset] || []);
  }
  function setActiveComps(state, comps) {
    state.presets[state.activePreset] = cloneList(comps);
  }

  /** Internal SharedPreferences JSON: { layouts: { name: [comp] }, active }. */
  function parseStateJson(raw, defaultKeyLabel) {
    if (!raw || typeof raw !== 'object') return null;
    var obj = raw.layouts;
    if (!obj || typeof obj !== 'object' || Array.isArray(obj)) return null;
    var presets = {};
    var order = [];
    Object.keys(obj).forEach(function (name) {
      var arr = obj[name];
      if (!Array.isArray(arr)) return;
      var list = [];
      arr.forEach(function (item) {
        var comp = compFromJson(item, defaultKeyLabel);
        if (comp) list.push(comp);
      });
      presets[name] = list;
      order.push(name);
    });
    if (!order.length) return null;
    var saved = String(raw.active || '');
    return {
      presets: presets,
      presetOrder: order,
      activePreset: presets[saved] ? saved : order[0]
    };
  }

  function exportBackup(state) {
    var presets = {};
    orderOf(state).forEach(function (name) {
      presets[name] = (state.presets[name] || []).map(compToJson);
    });
    return { app: 'WingRDPad-FX', version: 1, activePreset: state.activePreset, presets: presets };
  }

  function exportSelected(state) {
    return {
      app: 'WingRDPad-FX',
      version: 1,
      name: state.activePreset,
      preset: (state.presets[state.activePreset] || []).map(compToJson)
    };
  }

  function orderOf(state) {
    var order = (state.presetOrder || Object.keys(state.presets || {})).filter(function (name) {
      return state.presets && state.presets[name];
    });
    Object.keys(state.presets || {}).forEach(function (name) {
      if (order.indexOf(name) < 0) order.push(name);
    });
    return order;
  }

  function parseStrictComps(arr, defaultKeyLabel) {
    if (!Array.isArray(arr)) return null;
    var result = [];
    for (var i = 0; i < arr.length; i++) {
      var raw = arr[i];
      if (!raw || typeof raw !== 'object' || Array.isArray(raw)) return null;
      var comp = compFromJson(raw, defaultKeyLabel);
      if (!comp) return null;
      result.push(comp);
    }
    return result;
  }

  /**
   * GridPadView.importSettingsJson. Returns a new state, or null when the
   * document is invalid (the caller keeps the current state).
   */
  function importJson(raw, currentState, defaultKeyLabel) {
    if (!raw || typeof raw !== 'object' || Array.isArray(raw)) return null;
    if (Object.prototype.hasOwnProperty.call(raw, 'app') && raw.app !== 'WingRDPad-FX') return null;

    var presetsObj = raw.presets && typeof raw.presets === 'object' && !Array.isArray(raw.presets)
      ? raw.presets
      : (raw.layouts && typeof raw.layouts === 'object' && !Array.isArray(raw.layouts)
        ? raw.layouts : null);

    if (presetsObj) {
      var presets = {};
      var order = [];
      var names = Object.keys(presetsObj);
      for (var i = 0; i < names.length; i++) {
        var rawName = names[i];
        var name = String(rawName).trim();
        if (!name) return null;
        if (Object.prototype.hasOwnProperty.call(presets, name)) return null;
        var list = parseStrictComps(presetsObj[rawName], defaultKeyLabel);
        if (!list) return null;
        if (!boundsValid(list)) return null;
        presets[name] = list;
        order.push(name);
      }
      if (!order.length) return null;
      var requested = String(raw.activePreset != null ? raw.activePreset
        : (raw.active != null ? raw.active : ''));
      return {
        presets: presets,
        presetOrder: order,
        activePreset: presets[requested] ? requested : order[0]
      };
    }
    return importSharedPreset(raw, currentState, defaultKeyLabel);
  }

  function importSharedPreset(raw, currentState, defaultKeyLabel) {
    var state = currentState || defaultState();
    var name = String(raw.name == null ? '' : raw.name).trim() || state.activePreset;
    name = name.trim();
    if (!name) return null;
    if (!Array.isArray(raw.preset)) return null;
    var list = parseStrictComps(raw.preset, defaultKeyLabel);
    if (!list) return null;
    if (!boundsValid(list)) return null;

    var presets = {};
    var order = orderOf(state);
    order.forEach(function (key) { presets[key] = cloneList(state.presets[key]); });
    presets[name] = list;
    if (order.indexOf(name) < 0) order.push(name);
    return { presets: presets, presetOrder: order, activePreset: name };
  }

  // ---------- geometry ----------

  function isValidPlacement(comps, x, y, w, h, ignoreIndex) {
    if (x < 0 || y < SYSTEM_ROWS || x + w > COLUMNS || y + h > ROWS) return false;
    var probe = { x: x, y: y, w: w, h: h };
    for (var i = 0; i < comps.length; i++) {
      if (i === ignoreIndex) continue;
      if (overlaps(probe, comps[i])) return false;
    }
    return true;
  }

  /** GridPadView.findNearestValid: row-major search, Manhattan distance. */
  function nearestFreePosition(comps, w, h, preferredX, preferredY, ignoreIndex) {
    var best = null;
    var bestDistance = Infinity;
    for (var y = SYSTEM_ROWS; y <= ROWS - h; y++) {
      for (var x = 0; x <= COLUMNS - w; x++) {
        if (!isValidPlacement(comps, x, y, w, h, ignoreIndex)) continue;
        var distance = Math.abs(x - preferredX) + Math.abs(y - preferredY);
        if (distance < bestDistance) {
          bestDistance = distance;
          best = { x: x, y: y };
          if (distance === 0) return best;
        }
      }
    }
    return best;
  }

  function findCompAt(comps, px, py, cellW, cellH) {
    for (var i = comps.length - 1; i >= 0; i--) {
      var c = comps[i];
      if (px >= c.x * cellW && px < (c.x + c.w) * cellW &&
          py >= c.y * cellH && py < (c.y + c.h) * cellH) return i;
    }
    return -1;
  }

  // ---------- entries ----------

  function systemLabelPlaceholder(id) { return id; }

  function initialEntries(comp) {
    if (comp.entries && comp.entries.length) {
      return comp.entries.slice(0, MAX_ENTRIES).map(function (e) {
        return { kind: e.kind, value: e.kind === 'system' ? normalizeSystemValue(e.value) : e.value };
      });
    }
    var label = comp.label || '';
    if (/^[A-Z0-9]{1,3}$/.test(label)) {
      return label.split('').map(function (ch) { return { kind: 'text', value: ch }; });
    }
    var sid = normalizeSystemValue(label);
    if (SYSTEM_IDS.indexOf(sid) >= 0) return [{ kind: 'system', value: sid }];
    return [];
  }

  function summaryForEntries(entries, systemLabelFn) {
    if (!entries || !entries.length) return '';
    return entries.map(function (e) {
      return e.kind === 'text' ? e.value : systemLabelFn(e.value);
    }).join('+');
  }

  /**
   * MainActivity.sendEntries: modifier down, ordinary keys/mouse,
   * modifier up in reverse order. Returns abstract actions for the UI.
   */
  function buildKeySequence(entries) {
    var resolved = [];
    (entries || []).slice(0, MAX_ENTRIES).forEach(function (entry) {
      if (entry.kind === 'text') {
        var ch = String(entry.value || '').charAt(0).toUpperCase();
        var sc = TEXT_SCANCODES[ch];
        if (sc) resolved.push({ sc: sc, ext: false, mouse: null, wheel: 0 });
      } else if (entry.kind === 'system') {
        var def = SYSTEM_SCANCODES[normalizeSystemValue(entry.value)];
        if (!def) return;
        resolved.push({
          sc: def.sc || 0,
          ext: !!def.ext,
          mouse: def.mouse || null,
          wheel: def.wheel || 0
        });
      }
    });
    if (!resolved.length) return [];

    var modifiers = resolved.filter(function (r) {
      return !r.mouse && MODIFIER_CODES.indexOf(r.sc) >= 0;
    });
    var ordinary = resolved.filter(function (r) {
      return r.mouse || MODIFIER_CODES.indexOf(r.sc) < 0;
    });
    var actions = [];
    modifiers.forEach(function (m) { actions.push({ op: 'down', sc: m.sc, ext: m.ext }); });
    ordinary.forEach(function (item) {
      if (item.mouse === 'left' || item.mouse === 'right') {
        actions.push({ op: 'click', button: item.mouse });
      } else if (item.wheel) {
        actions.push({ op: 'scroll', dx: 0, dy: item.wheel });
      } else if (item.sc > 0) {
        actions.push({ op: 'down', sc: item.sc, ext: item.ext });
        actions.push({ op: 'up', sc: item.sc, ext: item.ext });
      }
    });
    modifiers.slice().reverse().forEach(function (m) {
      actions.push({ op: 'up', sc: m.sc, ext: m.ext });
    });
    return actions;
  }

  global.W2IN_FX_MODEL = {
    COLUMNS: COLUMNS,
    ROWS: ROWS,
    SYSTEM_ROWS: SYSTEM_ROWS,
    MAX_ENTRIES: MAX_ENTRIES,
    SYSTEM_IDS: SYSTEM_IDS,
    LEGACY_SYSTEM_LABELS: LEGACY_SYSTEM_LABELS,
    SYSTEM_SCANCODES: SYSTEM_SCANCODES,
    TEXT_SCANCODES: TEXT_SCANCODES,
    MODIFIER_CODES: MODIFIER_CODES,
    PALETTE: PALETTE,
    clamp: clamp,
    normalizeSystemValue: normalizeSystemValue,
    normalizeEntry: normalizeEntry,
    compFromJson: compFromJson,
    compToJson: compToJson,
    overlaps: overlaps,
    boundsValid: boundsValid,
    cloneComp: cloneComp,
    cloneList: cloneList,
    defaultComponents: defaultComponents,
    defaultState: defaultState,
    activeComps: activeComps,
    setActiveComps: setActiveComps,
    parseStateJson: parseStateJson,
    exportBackup: exportBackup,
    exportSelected: exportSelected,
    importJson: importJson,
    importSharedPreset: importSharedPreset,
    orderOf: orderOf,
    isValidPlacement: isValidPlacement,
    nearestFreePosition: nearestFreePosition,
    findCompAt: findCompAt,
    initialEntries: initialEntries,
    summaryForEntries: summaryForEntries,
    buildKeySequence: buildKeySequence,
    systemLabelPlaceholder: systemLabelPlaceholder
  };
})(typeof window !== 'undefined' ? window : globalThis);
