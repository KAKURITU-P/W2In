/*
 * W2IN FX grid model - DOM-free and reusable by W2IN Creator.
 *
 * Runtime JSON compatibility follows WingRDPad-FX GridPadView.kt:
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
  var MAX_PRESETS = 32;
  var MAX_COMPS = 512;

  var SYSTEM_IDS = [
    'enter', 'space', 'esc', 'tab', 'backspace', 'delete',
    'f1', 'f2', 'f3', 'f4', 'f5', 'f6', 'f7', 'f8', 'f9', 'f10', 'f11', 'f12',
    'arrow_up', 'arrow_down', 'arrow_left', 'arrow_right',
    'page_up', 'page_down', 'home', 'end',
    'ctrl', 'shift', 'alt', 'left_click', 'right_click', 'wheel_up', 'wheel_down'
  ];

  // Legacy labels used by older FX exports.
  var LEGACY_SYSTEM_LABELS = [
    'Enter', 'Space', 'Esc', 'Tab', 'Backspace', 'Delete',
    'F1', 'F2', 'F3', 'F4', 'F5', 'F6', 'F7', 'F8', 'F9', 'F10', 'F11', 'F12',
    '↑', '↓', '←', '→', 'PageUp', 'PageDown', 'Home', 'End',
    'Ctrl', 'Shift', 'Alt', '左クリック', '右クリック', 'ホイール上', 'ホイール下'
  ];

  var SYSTEM_SCANCODES = {
    enter: { code: 0x1C, extended: false },
    space: { code: 0x39, extended: false },
    esc: { code: 0x01, extended: false },
    tab: { code: 0x0F, extended: false },
    backspace: { code: 0x0E, extended: false },
    delete: { code: 0x53, extended: true },
    f1: { code: 0x3B }, f2: { code: 0x3C }, f3: { code: 0x3D }, f4: { code: 0x3E },
    f5: { code: 0x3F }, f6: { code: 0x40 }, f7: { code: 0x41 }, f8: { code: 0x42 },
    f9: { code: 0x43 }, f10: { code: 0x44 }, f11: { code: 0x57 }, f12: { code: 0x58 },
    arrow_up: { code: 0x48, extended: true },
    arrow_down: { code: 0x50, extended: true },
    arrow_left: { code: 0x4B, extended: true },
    arrow_right: { code: 0x4D, extended: true },
    page_up: { code: 0x49, extended: true },
    page_down: { code: 0x51, extended: true },
    home: { code: 0x47, extended: true },
    end: { code: 0x4F, extended: true },
    ctrl: { code: 0x1D }, shift: { code: 0x2A }, alt: { code: 0x38 },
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

  function clamp(value, min, max) {
    return Math.max(min, Math.min(max, value));
  }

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
    return { kind: kind, value: value.slice(0, 64) };
  }

  function normalizeComp(raw) {
    if (!raw || typeof raw !== 'object') return null;
    var type = String(raw.type || 'key');
    if (type !== 'key' && type !== 'trackpad' && type !== 'trackpad-scroll') type = 'key';
    var w = parseInt(raw.w, 10);
    var h = parseInt(raw.h, 10);
    var x = parseInt(raw.x, 10);
    var y = parseInt(raw.y, 10);
    if (isNaN(w) || w < 1 || w > COLUMNS) return null;
    if (isNaN(h) || h < 1 || h > ROWS - SYSTEM_ROWS) return null;
    if (isNaN(x) || x < 0 || x + w > COLUMNS) return null;
    if (isNaN(y) || y < SYSTEM_ROWS || y + h > ROWS) return null;
    var entries = [];
    if (Array.isArray(raw.entries)) {
      raw.entries.slice(0, MAX_ENTRIES).forEach(function (entry) {
        var normalized = normalizeEntry(entry);
        if (normalized) entries.push(normalized);
      });
    }
    return {
      type: type,
      label: String(raw.label == null ? '' : raw.label).slice(0, 24),
      x: x, y: y, w: w, h: h,
      entries: entries
    };
  }

  function compToJson(comp) {
    return {
      type: comp.type,
      label: comp.label,
      x: comp.x, y: comp.y, w: comp.w, h: comp.h,
      entries: comp.entries.slice(0, MAX_ENTRIES).map(function (entry) {
        return { kind: entry.kind, value: entry.value };
      })
    };
  }

  function compFromJson(raw) {
    return normalizeComp(raw);
  }

  function overlaps(a, b) {
    return a.x < b.x + b.w && b.x < a.x + a.w && a.y < b.y + b.h && b.y < a.y + a.h;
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
    return JSON.parse(JSON.stringify(comp));
  }

  function cloneList(list) {
    return (list || []).map(cloneComp);
  }

  function defaultComps() {
    return [
      { type: 'key', label: 'ESC', x: 0, y: 2, w: 4, h: 2, entries: [{ kind: 'system', value: 'esc' }] },
      { type: 'key', label: 'A', x: 4, y: 2, w: 4, h: 4, entries: [{ kind: 'text', value: 'A' }] },
      { type: 'key', label: 'B', x: 8, y: 2, w: 4, h: 4, entries: [{ kind: 'text', value: 'B' }] },
      { type: 'key', label: 'C', x: 12, y: 2, w: 4, h: 4, entries: [{ kind: 'text', value: 'C' }] },
      { type: 'key', label: 'D', x: 16, y: 2, w: 4, h: 4, entries: [{ kind: 'text', value: 'D' }] },
      { type: 'key', label: 'Enter', x: 0, y: 6, w: 20, h: 2, entries: [{ kind: 'system', value: 'enter' }] },
      { type: 'key', label: 'Space', x: 0, y: 8, w: 20, h: 2, entries: [{ kind: 'system', value: 'space' }] },
      { type: 'trackpad-scroll', label: 'TRACKPAD', x: 0, y: 12, w: 20, h: 12, entries: [] }
    ];
  }

  function defaultState() {
    var state = { presets: {}, activePreset: 'Default' };
    state.presets.Default = defaultComps();
    return state;
  }

  function activeComps(state) {
    return state.presets[state.activePreset] || [];
  }

  function setActiveComps(state, comps) {
    state.presets[state.activePreset] = cloneList(comps);
  }

  function parsePresetsObject(obj) {
    var presets = {};
    var names = Object.keys(obj || {});
    if (!names.length) throw new Error('no presets');
    names.slice(0, MAX_PRESETS).forEach(function (rawName) {
      var name = String(rawName).trim().slice(0, 64);
      if (!name || presets[name]) throw new Error('invalid preset name');
      var array = obj[rawName];
      if (!Array.isArray(array)) throw new Error('preset is not an array: ' + name);
      var list = [];
      array.slice(0, MAX_COMPS).forEach(function (item) {
        var comp = compFromJson(item);
        if (!comp) throw new Error('invalid component in ' + name);
        list.push(comp);
      });
      if (!boundsValid(list)) throw new Error('component bounds overlap or exceed the grid: ' + name);
      presets[name] = list;
    });
    return presets;
  }

  /** Accepts an FX backup, an FX shared preset, or the model's own state. */
  function normalizeState(raw) {
    if (!raw || typeof raw !== 'object') throw new Error('preset must be an object');
    if (raw.app && raw.app !== 'WingRDPad-FX') throw new Error('not a WingRDPad-FX JSON');

    var source = raw.presets || raw.layouts;
    if (source && typeof source === 'object' && !Array.isArray(source)) {
      var presets = parsePresetsObject(source);
      var requested = String(raw.activePreset || raw.active || '');
      return {
        presets: presets,
        activePreset: presets[requested] ? requested : Object.keys(presets)[0]
      };
    }

    if (Array.isArray(raw.preset)) {
      var sharedName = String(raw.name || 'Imported').trim().slice(0, 64) || 'Imported';
      var shared = [];
      raw.preset.slice(0, MAX_COMPS).forEach(function (item) {
        var comp = compFromJson(item);
        if (!comp) throw new Error('invalid shared component');
        shared.push(comp);
      });
      if (!boundsValid(shared)) throw new Error('shared preset bounds are invalid');
      var state = { presets: {}, activePreset: sharedName };
      state.presets[sharedName] = shared;
      return state;
    }
    throw new Error('unsupported FX preset format');
  }

  function exportBackup(state) {
    var presets = {};
    Object.keys(state.presets).forEach(function (name) {
      presets[name] = state.presets[name].map(compToJson);
    });
    return { app: 'WingRDPad-FX', version: 1, activePreset: state.activePreset, presets: presets };
  }

  function exportSelected(state) {
    return {
      app: 'WingRDPad-FX',
      version: 1,
      name: state.activePreset,
      preset: activeComps(state).map(compToJson)
    };
  }

  function toW2inPreset(state) {
    var comps = activeComps(state);
    return {
      format: 'w2in.presets',
      version: 1,
      activePreset: state.activePreset,
      presets: [{
        id: state.activePreset.replace(/[^A-Za-z0-9._-]/g, '_').slice(0, 64) || 'fx',
        name: state.activePreset,
        columns: COLUMNS,
        rows: ROWS,
        buttons: comps.map(function (comp, index) {
          var first = comp.entries[0];
          var action = first
            ? (first.kind === 'text'
              ? { type: 'text', text: first.value }
              : { type: 'key', code: (SYSTEM_SCANCODES[first.value] || {}).code || 0 })
            : { type: 'text', text: '' };
          return {
            id: 'fx-' + index,
            label: comp.label || first && first.value || 'Key',
            row: comp.y, column: comp.x,
            rowSpan: comp.h, columnSpan: comp.w,
            componentType: comp.type,
            entries: comp.entries,
            action: action
          };
        })
      }]
    };
  }

  function addComp(state, comp) {
    var normalized = normalizeComp(comp);
    if (!normalized) return false;
    var list = cloneList(activeComps(state));
    if (list.length >= MAX_COMPS) return false;
    if (!boundsValid(list.concat([normalized]))) return false;
    list.push(normalized);
    setActiveComps(state, list);
    return true;
  }

  function removeComp(state, index) {
    var list = cloneList(activeComps(state));
    if (index < 0 || index >= list.length) return false;
    list.splice(index, 1);
    setActiveComps(state, list);
    return true;
  }

  function moveComp(state, index, x, y) {
    var list = cloneList(activeComps(state));
    if (index < 0 || index >= list.length) return false;
    var comp = list[index];
    var next = normalizeComp(Object.assign({}, comp, { x: x, y: y }));
    if (!next) return false;
    var without = list.slice();
    without.splice(index, 1);
    if (!boundsValid(without.concat([next]))) return false;
    list[index] = next;
    setActiveComps(state, list);
    return true;
  }

  function findCompAt(state, x, y) {
    var list = activeComps(state);
    for (var i = list.length - 1; i >= 0; i--) {
      var comp = list[i];
      if (x >= comp.x && x < comp.x + comp.w && y >= comp.y && y < comp.y + comp.h) return i;
    }
    return -1;
  }

  function nearestFreePosition(state, w, h, preferredX, preferredY, ignoreIndex) {
    var list = activeComps(state);
    var best = null;
    var bestDistance = Infinity;
    for (var y = SYSTEM_ROWS; y <= ROWS - h; y++) {
      for (var x = 0; x <= COLUMNS - w; x++) {
        var candidate = { x: x, y: y, w: w, h: h };
        var free = true;
        for (var i = 0; i < list.length; i++) {
          if (i === ignoreIndex) continue;
          if (overlaps(candidate, list[i])) { free = false; break; }
        }
        if (!free) continue;
        var dx = x - preferredX;
        var dy = y - preferredY;
        var distance = dx * dx + dy * dy;
        if (distance < bestDistance) {
          bestDistance = distance;
          best = { x: x, y: y };
        }
      }
    }
    return best;
  }

  function nextFreePosition(state, w, h) {
    var list = activeComps(state);
    for (var y = SYSTEM_ROWS; y <= ROWS - h; y++) {
      for (var x = 0; x <= COLUMNS - w; x++) {
        var candidate = { x: x, y: y, w: w, h: h };
        var free = true;
        for (var i = 0; i < list.length; i++) {
          if (overlaps(candidate, list[i])) { free = false; break; }
        }
        if (free) return { x: x, y: y };
      }
    }
    return null;
  }

  var PALETTE = [
    { type: 'trackpad', w: 16, h: 12 },
    { type: 'trackpad-scroll', w: 20, h: 12 },
    { type: 'key', w: 2, h: 2 }, { type: 'key', w: 4, h: 2 },
    { type: 'key', w: 8, h: 2 }, { type: 'key', w: 10, h: 2 },
    { type: 'key', w: 20, h: 2 }, { type: 'key', w: 2, h: 4 },
    { type: 'key', w: 4, h: 4 }, { type: 'key', w: 8, h: 4 },
    { type: 'key', w: 10, h: 4 }, { type: 'key', w: 20, h: 4 },
    { type: 'key', w: 2, h: 6 }, { type: 'key', w: 4, h: 6 },
    { type: 'key', w: 8, h: 6 }, { type: 'key', w: 10, h: 6 },
    { type: 'key', w: 20, h: 6 }
  ];

  global.W2IN_FX_MODEL = {
    COLUMNS: COLUMNS,
    ROWS: ROWS,
    SYSTEM_ROWS: SYSTEM_ROWS,
    MAX_ENTRIES: MAX_ENTRIES,
    SYSTEM_IDS: SYSTEM_IDS,
    SYSTEM_SCANCODES: SYSTEM_SCANCODES,
    TEXT_SCANCODES: TEXT_SCANCODES,
    PALETTE: PALETTE,
    normalizeSystemValue: normalizeSystemValue,
    normalizeEntry: normalizeEntry,
    normalizeComp: normalizeComp,
    compToJson: compToJson,
    compFromJson: compFromJson,
    boundsValid: boundsValid,
    overlaps: overlaps,
    cloneComp: cloneComp,
    cloneList: cloneList,
    defaultState: defaultState,
    activeComps: activeComps,
    setActiveComps: setActiveComps,
    normalizeState: normalizeState,
    exportBackup: exportBackup,
    exportSelected: exportSelected,
    toW2inPreset: toW2inPreset,
    addComp: addComp,
    removeComp: removeComp,
    moveComp: moveComp,
    findCompAt: findCompAt,
    nearestFreePosition: nearestFreePosition,
    nextFreePosition: nextFreePosition
  };
})(window);
