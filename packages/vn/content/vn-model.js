/*
 * W2IN VN model - DOM-free key catalog, entry conversion, and preset JSON.
 * Compatible with WingRDPad-VN's export format:
 *   { app: "WingRDPad-VN", version: 2, activePreset, presets: { name: { action: { entries: [...] } } } }
 */
(function (global) {
  'use strict';

  var ACTIONS = ['save', 'load', 'auto', 'backlog', 'forward'];
  var MAX_SLOTS = 3;

  // Same order and scan codes as WingRDPad-VN KeyCatalog.kt.
  var SYSTEM_OPTIONS = [
    { id: 'none', sc: 0, ext: false, mouse: 'none' },
    { id: 'enter', sc: 0x1C, ext: false, mouse: 'none' },
    { id: 'space', sc: 0x39, ext: false, mouse: 'none' },
    { id: 'ctrl', sc: 0x1D, ext: false, mouse: 'none' },
    { id: 'shift', sc: 0x2A, ext: false, mouse: 'none' },
    { id: 'alt', sc: 0x38, ext: false, mouse: 'none' },
    { id: 'esc', sc: 0x01, ext: false, mouse: 'none' },
    { id: 'tab', sc: 0x0F, ext: false, mouse: 'none' },
    { id: 'backspace', sc: 0x0E, ext: false, mouse: 'none' },
    { id: 'delete', sc: 0x53, ext: true, mouse: 'none' },
    { id: 'f1', sc: 0x3B, ext: false, mouse: 'none' },
    { id: 'f2', sc: 0x3C, ext: false, mouse: 'none' },
    { id: 'f3', sc: 0x3D, ext: false, mouse: 'none' },
    { id: 'f4', sc: 0x3E, ext: false, mouse: 'none' },
    { id: 'f5', sc: 0x3F, ext: false, mouse: 'none' },
    { id: 'f6', sc: 0x40, ext: false, mouse: 'none' },
    { id: 'f7', sc: 0x41, ext: false, mouse: 'none' },
    { id: 'f8', sc: 0x42, ext: false, mouse: 'none' },
    { id: 'f9', sc: 0x43, ext: false, mouse: 'none' },
    { id: 'f10', sc: 0x44, ext: false, mouse: 'none' },
    { id: 'f11', sc: 0x57, ext: false, mouse: 'none' },
    { id: 'f12', sc: 0x58, ext: false, mouse: 'none' },
    { id: 'up', sc: 0x48, ext: true, mouse: 'none' },
    { id: 'down', sc: 0x50, ext: true, mouse: 'none' },
    { id: 'left', sc: 0x4B, ext: true, mouse: 'none' },
    { id: 'right', sc: 0x4D, ext: true, mouse: 'none' },
    { id: 'pageup', sc: 0x49, ext: true, mouse: 'none' },
    { id: 'pagedown', sc: 0x51, ext: true, mouse: 'none' },
    { id: 'home', sc: 0x47, ext: true, mouse: 'none' },
    { id: 'end', sc: 0x4F, ext: true, mouse: 'none' },
    { id: 'mouse-left', sc: 0, ext: false, mouse: 'left' },
    { id: 'mouse-right', sc: 0, ext: false, mouse: 'right' },
    { id: 'wheel-up', sc: 0, ext: false, mouse: 'wheel_up' },
    { id: 'wheel-down', sc: 0, ext: false, mouse: 'wheel_down' }
  ];

  var TEXT_SCANCODES = {
    A: 0x1E, B: 0x30, C: 0x2E, D: 0x20, E: 0x12, F: 0x21, G: 0x22, H: 0x23,
    I: 0x17, J: 0x24, K: 0x25, L: 0x26, M: 0x32, N: 0x31, O: 0x18, P: 0x19,
    Q: 0x10, R: 0x13, S: 0x1F, T: 0x14, U: 0x16, V: 0x2F, W: 0x11, X: 0x2D,
    Y: 0x15, Z: 0x2C,
    '1': 0x02, '2': 0x03, '3': 0x04, '4': 0x05, '5': 0x06,
    '6': 0x07, '7': 0x08, '8': 0x09, '9': 0x0A, '0': 0x0B
  };

  function optionById(id) {
    for (var i = 0; i < SYSTEM_OPTIONS.length; i++) if (SYSTEM_OPTIONS[i].id === id) return SYSTEM_OPTIONS[i];
    return SYSTEM_OPTIONS[0];
  }

  function optionForEntry(entry) {
    if (!entry) return SYSTEM_OPTIONS[0];
    if (entry.mouse && entry.mouse !== 'none') {
      return SYSTEM_OPTIONS.filter(function (o) { return o.mouse === entry.mouse; })[0] || SYSTEM_OPTIONS[0];
    }
    return SYSTEM_OPTIONS.filter(function (o) {
      return o.mouse === 'none' && o.sc === entry.sc && o.ext === !!entry.ext;
    })[0] || SYSTEM_OPTIONS[0];
  }

  function normalizeEntry(raw) {
    if (!raw || typeof raw !== 'object') return null;
    var text = String(raw.text == null ? '' : raw.text).trim();
    if (text) {
      var ch = text.charAt(0).toUpperCase();
      return /^[A-Z0-9]$/.test(ch) ? { text: ch } : null;
    }
    var mouse = String(raw.mouse || 'none').toLowerCase();
    if (['left', 'right', 'wheel_up', 'wheel_down'].indexOf(mouse) >= 0) {
      return { sc: 0, ext: false, mouse: mouse };
    }
    var sc = parseInt(raw.sc, 10);
    if (isNaN(sc) || sc < 0 || sc > 0x7F) return null;
    if (sc === 0) return null;
    return { sc: sc, ext: !!raw.ext, mouse: 'none' };
  }

  function entryToOption(entry) {
    return optionForEntry(entry).id;
  }

  function entryFromOption(id) {
    var option = optionById(id);
    if (!option || option.id === 'none') return null;
    return { sc: option.sc, ext: option.ext, mouse: option.mouse };
  }

  function normalizeMapping(raw) {
    var entries = [];
    if (raw && Array.isArray(raw.entries)) {
      raw.entries.slice(0, MAX_SLOTS).forEach(function (entry) {
        var normalized = normalizeEntry(entry);
        if (normalized) entries.push(normalized);
      });
    }
    return { entries: entries };
  }

  function normalizePresetsObject(raw) {
    var presets = {};
    var names = Object.keys(raw || {});
    names.forEach(function (name) {
      var source = raw[name];
      if (!source || typeof source !== 'object') return;
      var mapping = {};
      var known = 0;
      ACTIONS.forEach(function (action) {
        if (source[action] && typeof source[action] === 'object') {
          mapping[action] = normalizeMapping(source[action]);
          known++;
        } else {
          mapping[action] = { entries: [] };
        }
      });
      if (known > 0) presets[String(name).slice(0, 64)] = mapping;
    });
    return presets;
  }

  function defaultPresets() {
    function text(value) { return { entries: [{ text: value }] }; }
    function system(sc, ext) { return { entries: [{ sc: sc, ext: !!ext, mouse: 'none' }] }; }
    function mouse(value) { return { entries: [{ sc: 0, ext: false, mouse: value }] }; }
    return {
      'Default': {
        save: text('S'), load: text('L'), auto: text('A'), backlog: text('R'),
        forward: system(0x1C, false)
      },
      'サノバウィッチ': {
        save: text('S'), load: text('L'), auto: text('A'), backlog: text('R'),
        forward: system(0x1C, false)
      },
      '天神乱漫': {
        save: text('S'), load: text('L'), auto: text('A'), backlog: text('R'),
        forward: mouse('left')
      },
      'ティンクル☆くるせいだーす': {
        save: system(0x3B, false), load: system(0x41, false), auto: { entries: [] },
        backlog: mouse('wheel_up'), forward: mouse('left')
      }
    };
  }

  function createState() {
    return { presets: defaultPresets(), activePreset: 'Default' };
  }

  function cloneMappings(mapping) {
    var result = {};
    ACTIONS.forEach(function (action) {
      result[action] = {
        entries: ((mapping && mapping[action] && mapping[action].entries) || [])
          .slice(0, MAX_SLOTS).map(function (entry) { return JSON.parse(JSON.stringify(entry)); })
      };
    });
    return result;
  }

  function exportJson(state) {
    var presets = {};
    Object.keys(state.presets).forEach(function (name) {
      presets[name] = cloneMappings(state.presets[name]);
    });
    return {
      app: 'WingRDPad-VN',
      version: 2,
      activePreset: state.activePreset,
      presets: presets
    };
  }

  /**
   * Accepts the VN preset format and the older flat assignment-only format.
   * Throws on JSON with no known actions.
   */
  function importJson(raw, currentState) {
    if (!raw || typeof raw !== 'object') throw new Error('preset must be an object');
    var base = currentState || createState();
    var next = {
      presets: JSON.parse(JSON.stringify(base.presets)),
      activePreset: base.activePreset
    };
    if (raw.presets && typeof raw.presets === 'object' && !Array.isArray(raw.presets)) {
      var imported = normalizePresetsObject(raw.presets);
      if (!Object.keys(imported).length) throw new Error('no known actions');
      next.presets = imported;
      var requested = String(raw.activePreset || '');
      next.activePreset = imported[requested] ? requested : Object.keys(imported)[0];
      return next;
    }
    var flat = normalizePresetsObject({ Imported: raw });
    if (!flat.Imported) throw new Error('no known actions');
    next.presets[next.activePreset] = flat.Imported;
    return next;
  }

  function parseJson(text, currentState) {
    return importJson(JSON.parse(String(text)), currentState);
  }

  global.W2IN_VN_MODEL = {
    ACTIONS: ACTIONS,
    MAX_SLOTS: MAX_SLOTS,
    SYSTEM_OPTIONS: SYSTEM_OPTIONS,
    TEXT_SCANCODES: TEXT_SCANCODES,
    optionById: optionById,
    optionForEntry: optionForEntry,
    entryToOption: entryToOption,
    entryFromOption: entryFromOption,
    normalizeEntry: normalizeEntry,
    normalizeMapping: normalizeMapping,
    defaultPresets: defaultPresets,
    createState: createState,
    cloneMappings: cloneMappings,
    exportJson: exportJson,
    importJson: importJson,
    parseJson: parseJson
  };
})(window);
