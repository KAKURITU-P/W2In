/*
 * W2IN VN model - DOM-free data model for the WingRDPad-VN port.
 *
 * Derived from WingRDPad-VN (Apache License 2.0), Copyright 2026 kakuritu:
 *   KeyMapping.kt, KeyCatalog.kt, MainActivity.kt
 *
 * JSON compatibility (the exact shapes written by the Android app):
 *   entry:  { "text": "S" } | { "sc": 28, "ext": false, "mouse": "none" }
 *   preset: { "save": { "entries": [ ... ] }, ... }
 *   export: { "app": "WingRDPad-VN", "version": 2,
 *             "activePreset": "...", "presets": { "name": preset } }
 *   legacy: a flat preset object (action -> { entries: [...] })
 *
 * This file has no DOM dependency so it can be reused and tested directly.
 */
(function (global) {
  'use strict';

  var ACTIONS = ['save', 'load', 'auto', 'backlog', 'forward'];
  var MAX_SLOTS = 3;

  /* R.array.system_key_options order from WingRDPad-VN. Labels are i18n keys. */
  var SYSTEM_OPTIONS = [
    { id: 'none', sc: 0, ext: false, mouse: 'none', labelKey: 'sys.none' },
    { id: 'enter', sc: 0x1C, ext: false, mouse: 'none', labelKey: 'sys.enter' },
    { id: 'space', sc: 0x39, ext: false, mouse: 'none', labelKey: 'sys.space' },
    { id: 'ctrl', sc: 0x1D, ext: false, mouse: 'none', labelKey: 'sys.ctrl' },
    { id: 'shift', sc: 0x2A, ext: false, mouse: 'none', labelKey: 'sys.shift' },
    { id: 'alt', sc: 0x38, ext: false, mouse: 'none', labelKey: 'sys.alt' },
    { id: 'esc', sc: 0x01, ext: false, mouse: 'none', labelKey: 'sys.esc' },
    { id: 'tab', sc: 0x0F, ext: false, mouse: 'none', labelKey: 'sys.tab' },
    { id: 'backspace', sc: 0x0E, ext: false, mouse: 'none', labelKey: 'sys.backspace' },
    { id: 'delete', sc: 0x53, ext: true, mouse: 'none', labelKey: 'sys.delete' },
    { id: 'f1', sc: 0x3B, ext: false, mouse: 'none', labelKey: 'sys.f1' },
    { id: 'f2', sc: 0x3C, ext: false, mouse: 'none', labelKey: 'sys.f2' },
    { id: 'f3', sc: 0x3D, ext: false, mouse: 'none', labelKey: 'sys.f3' },
    { id: 'f4', sc: 0x3E, ext: false, mouse: 'none', labelKey: 'sys.f4' },
    { id: 'f5', sc: 0x3F, ext: false, mouse: 'none', labelKey: 'sys.f5' },
    { id: 'f6', sc: 0x40, ext: false, mouse: 'none', labelKey: 'sys.f6' },
    { id: 'f7', sc: 0x41, ext: false, mouse: 'none', labelKey: 'sys.f7' },
    { id: 'f8', sc: 0x42, ext: false, mouse: 'none', labelKey: 'sys.f8' },
    { id: 'f9', sc: 0x43, ext: false, mouse: 'none', labelKey: 'sys.f9' },
    { id: 'f10', sc: 0x44, ext: false, mouse: 'none', labelKey: 'sys.f10' },
    { id: 'f11', sc: 0x57, ext: false, mouse: 'none', labelKey: 'sys.f11' },
    { id: 'f12', sc: 0x58, ext: false, mouse: 'none', labelKey: 'sys.f12' },
    { id: 'up', sc: 0x48, ext: true, mouse: 'none', labelKey: 'sys.up' },
    { id: 'down', sc: 0x50, ext: true, mouse: 'none', labelKey: 'sys.down' },
    { id: 'left', sc: 0x4B, ext: true, mouse: 'none', labelKey: 'sys.left' },
    { id: 'right', sc: 0x4D, ext: true, mouse: 'none', labelKey: 'sys.right' },
    { id: 'pageup', sc: 0x49, ext: true, mouse: 'none', labelKey: 'sys.pageup' },
    { id: 'pagedown', sc: 0x51, ext: true, mouse: 'none', labelKey: 'sys.pagedown' },
    { id: 'home', sc: 0x47, ext: true, mouse: 'none', labelKey: 'sys.home' },
    { id: 'end', sc: 0x4F, ext: true, mouse: 'none', labelKey: 'sys.end' },
    { id: 'mouse-left', sc: 0, ext: false, mouse: 'left', labelKey: 'sys.leftClick' },
    { id: 'mouse-right', sc: 0, ext: false, mouse: 'right', labelKey: 'sys.rightClick' },
    { id: 'wheel-up', sc: 0, ext: false, mouse: 'wheel_up', labelKey: 'sys.wheelUp' },
    { id: 'wheel-down', sc: 0, ext: false, mouse: 'wheel_down', labelKey: 'sys.wheelDown' }
  ];

  var TEXT_SCANCODES = {
    A: 0x1E, B: 0x30, C: 0x2E, D: 0x20, E: 0x12, F: 0x21, G: 0x22, H: 0x23,
    I: 0x17, J: 0x24, K: 0x25, L: 0x26, M: 0x32, N: 0x31, O: 0x18, P: 0x19,
    Q: 0x10, R: 0x13, S: 0x1F, T: 0x14, U: 0x16, V: 0x2F, W: 0x11, X: 0x2D,
    Y: 0x15, Z: 0x2C,
    '1': 0x02, '2': 0x03, '3': 0x04, '4': 0x05, '5': 0x06,
    '6': 0x07, '7': 0x08, '8': 0x09, '9': 0x0A, '0': 0x0B
  };

  var MODIFIER_SCANCODES = [0x1D, 0x2A, 0x38];
  var MOUSE_ACTIONS = ['none', 'left', 'right', 'wheel_up', 'wheel_down'];

  function entry(text, sc, ext, mouse) {
    return {
      text: text == null ? null : String(text),
      sc: sc || 0,
      ext: !!ext,
      mouse: mouse || 'none'
    };
  }

  function isNone(e) {
    return e.text == null && e.sc <= 0 && e.mouse === 'none';
  }

  function isModifier(e) {
    return e.mouse === 'none' && MODIFIER_SCANCODES.indexOf(e.sc) >= 0;
  }

  function scanCodeForChar(ch) {
    var key = String(ch || '').toUpperCase();
    return TEXT_SCANCODES[key] || 0;
  }

  function defaultEntriesFor(action) {
    switch (action) {
      case 'forward': return [entry('E')];
      case 'backlog': return [entry(null, 0, false, 'wheel_up')];
      case 'auto': return [entry('A')];
      case 'save': return [entry(null, 0x3F, false, 'none')];
      case 'load': return [entry(null, 0x41, false, 'none')];
      default: return [];
    }
  }

  // The Android 1.0.x distribution default is the "Sanoba Witch" assignment.
  function sanobaMappings() {
    return {
      save: { entries: [entry('S')] },
      load: { entries: [entry('L')] },
      auto: { entries: [entry('A')] },
      backlog: { entries: [entry('R')] },
      forward: { entries: [entry(null, 0x1C, false, 'none')] }
    };
  }

  function defaultMappings() {
    var result = {};
    ACTIONS.forEach(function (action) {
      result[action] = { entries: defaultEntriesFor(action) };
    });
    return result;
  }

  function cloneEntry(e) {
    return entry(e.text, e.sc, e.ext, e.mouse);
  }

  function cloneMapping(mapping) {
    return {
      entries: ((mapping && mapping.entries) || []).slice(0, MAX_SLOTS).map(cloneEntry)
    };
  }

  function cloneMappings(mappings) {
    var result = {};
    ACTIONS.forEach(function (action) {
      result[action] = cloneMapping(mappings && mappings[action]);
    });
    return result;
  }

  function mappingFromJson(obj) {
    if (!obj || typeof obj !== 'object') throw new Error('mapping must be an object');
    var arr = obj.entries;
    var result = [];
    if (arr != null) {
      if (!Array.isArray(arr)) throw new Error('entries must be an array');
      var count = Math.min(arr.length, MAX_SLOTS);
      for (var i = 0; i < count; i++) {
        var raw = arr[i];
        if (!raw || typeof raw !== 'object' || Array.isArray(raw)) {
          throw new Error('entry must be an object');
        }
        result.push(entryFromJson(raw));
      }
    }
    return { entries: result };
  }

  function entryFromJson(raw) {
    var text = String(raw.text == null ? '' : raw.text).trim();
    if (text) return entry(text.charAt(0).toUpperCase());
    var mouse = String(raw.mouse == null ? 'none' : raw.mouse).toLowerCase();
    if (MOUSE_ACTIONS.indexOf(mouse) < 0) mouse = 'none';
    var sc = parseInt(raw.sc, 10);
    if (isNaN(sc)) sc = 0;
    return entry(null, sc, !!raw.ext, mouse);
  }

  function entryToJson(e) {
    if (e.text != null) return { text: e.text };
    return { sc: e.sc, ext: !!e.ext, mouse: e.mouse || 'none' };
  }

  function mappingToJson(mapping) {
    return {
      entries: ((mapping && mapping.entries) || []).slice(0, MAX_SLOTS).map(entryToJson)
    };
  }

  /**
   * MainActivity.parseMappingsValidated: at least one known action object is
   * required; missing actions fall back to ActionMapping.defaultFor(action).
   */
  function parseMappingsValidated(obj) {
    var found = false;
    var result = {};
    ACTIONS.forEach(function (action) {
      var actionObj = obj ? obj[action] : null;
      if (actionObj && typeof actionObj === 'object' && !Array.isArray(actionObj)) {
        found = true;
        result[action] = mappingFromJson(actionObj);
      }
    });
    if (!found) return null;
    ACTIONS.forEach(function (action) {
      if (!result[action]) result[action] = { entries: defaultEntriesFor(action) };
    });
    return result;
  }

  function parseMappings(obj) {
    var result = {};
    ACTIONS.forEach(function (action) {
      var actionObj = obj ? obj[action] : null;
      result[action] = actionObj && typeof actionObj === 'object'
        ? mappingFromJson(actionObj)
        : { entries: defaultEntriesFor(action) };
    });
    return result;
  }

  function createInitialState(defaultPresetName) {
    var name = defaultPresetName || 'Default';
    var presets = {};
    presets[name] = sanobaMappings();
    return { presets: presets, activePreset: name };
  }

  function mappingsToJson(mappings) {
    var obj = {};
    ACTIONS.forEach(function (action) {
      obj[action] = mappingToJson(mappings[action] || { entries: defaultEntriesFor(action) });
    });
    return obj;
  }

  function exportPayload(state) {
    var presets = {};
    Object.keys(state.presets).forEach(function (name) {
      presets[name] = mappingsToJson(state.presets[name]);
    });
    return {
      app: 'WingRDPad-VN',
      version: 2,
      activePreset: state.activePreset,
      presets: presets
    };
  }

  /**
   * MainActivity.importSettingsJson. Returns a new state, or null when the
   * document is invalid (the caller keeps the current state).
   */
  function importPayload(raw, currentState) {
    if (!raw || typeof raw !== 'object' || Array.isArray(raw)) return null;
    var presetsObj = raw.presets;
    if (presetsObj && typeof presetsObj === 'object' && !Array.isArray(presetsObj)) {
      var loaded = {};
      var loadedOrder = [];
      var names = Object.keys(presetsObj);
      for (var i = 0; i < names.length; i++) {
        var rawName = names[i];
        var name = String(rawName).trim();
        var presetObj = presetsObj[rawName];
        if (!presetObj || typeof presetObj !== 'object' || Array.isArray(presetObj)) continue;
        if (!name) continue;
        var parsed = parseMappingsValidated(presetObj);
        if (!parsed) return null;
        if (!Object.prototype.hasOwnProperty.call(loaded, name)) loadedOrder.push(name);
        loaded[name] = parsed;
      }
      if (!loadedOrder.length) return null;
      var requested = String(raw.activePreset == null ? '' : raw.activePreset);
      return {
        presets: loaded,
        presetOrder: loadedOrder,
        activePreset: Object.prototype.hasOwnProperty.call(loaded, requested)
          ? requested : loadedOrder[0]
      };
    }
    var imported = parseMappingsValidated(raw);
    if (!imported) return null;
    var base = currentState || createInitialState();
    var presets = {};
    var order = base.presetOrder ? base.presetOrder.slice() : Object.keys(base.presets);
    order.forEach(function (name) { presets[name] = cloneMappings(base.presets[name]); });
    presets[base.activePreset] = imported;
    if (order.indexOf(base.activePreset) < 0) order.push(base.activePreset);
    return { presets: presets, presetOrder: order, activePreset: base.activePreset };
  }

  function parseJson(text, currentState) {
    try {
      return importPayload(JSON.parse(String(text)), currentState);
    } catch (e) {
      return null;
    }
  }

  function mappingToEntryIndexes(mapping) {
    var indexes = [];
    ((mapping && mapping.entries) || []).forEach(function (e) {
      if (isNone(e)) return;
      var index = -1;
      if (e.text != null) return; // text entries are not in the system list
      for (var i = 0; i < SYSTEM_OPTIONS.length; i++) {
        var o = SYSTEM_OPTIONS[i];
        if (o.mouse === e.mouse && o.sc === e.sc && o.ext === !!e.ext) { index = i; break; }
      }
      indexes.push(index);
    });
    return indexes;
  }

  function optionForEntry(e) {
    if (!e) return SYSTEM_OPTIONS[0];
    for (var i = 0; i < SYSTEM_OPTIONS.length; i++) {
      var o = SYSTEM_OPTIONS[i];
      if (o.mouse !== 'none' && o.mouse === e.mouse) return o;
      if (o.mouse === 'none' && e.mouse === 'none' && o.sc === e.sc && o.ext === !!e.ext) return o;
    }
    return SYSTEM_OPTIONS[0];
  }

  function optionFromId(id) {
    for (var i = 0; i < SYSTEM_OPTIONS.length; i++) {
      if (SYSTEM_OPTIONS[i].id === id) return SYSTEM_OPTIONS[i];
    }
    return SYSTEM_OPTIONS[0];
  }

  function mappingsEqual(a, b) {
    return JSON.stringify(mappingsToJson(a)) === JSON.stringify(mappingsToJson(b));
  }

  global.W2IN_VN_MODEL = {
    ACTIONS: ACTIONS,
    MAX_SLOTS: MAX_SLOTS,
    SYSTEM_OPTIONS: SYSTEM_OPTIONS,
    TEXT_SCANCODES: TEXT_SCANCODES,
    MODIFIER_SCANCODES: MODIFIER_SCANCODES,
    entry: entry,
    isNone: isNone,
    isModifier: isModifier,
    scanCodeForChar: scanCodeForChar,
    defaultEntriesFor: defaultEntriesFor,
    defaultMappings: defaultMappings,
    sanobaMappings: sanobaMappings,
    cloneEntry: cloneEntry,
    cloneMapping: cloneMapping,
    cloneMappings: cloneMappings,
    entryFromJson: entryFromJson,
    entryToJson: entryToJson,
    mappingFromJson: mappingFromJson,
    mappingToJson: mappingToJson,
    parseMappingsValidated: parseMappingsValidated,
    parseMappings: parseMappings,
    createInitialState: createInitialState,
    mappingsToJson: mappingsToJson,
    exportPayload: exportPayload,
    importPayload: importPayload,
    parseJson: parseJson,
    optionForEntry: optionForEntry,
    optionFromId: optionFromId,
    mappingToEntryIndexes: mappingToEntryIndexes,
    mappingsEqual: mappingsEqual
  };
})(typeof window !== 'undefined' ? window : globalThis);
