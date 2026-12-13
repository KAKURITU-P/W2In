/*
 * W2IN FX grid model - DOM-free and reusable by W2IN Creator.
 *
 * The runtime does not know about this file. Everything here is ordinary
 * package JavaScript using the W2IN SDK only at the UI edge.
 */
(function (global) {
  'use strict';

  var COLUMNS = 20;
  var ROWS = 24;
  var SYSTEM_ROWS = 2;

  function clampInt(value, min, max, fallback) {
    var parsed = parseInt(value, 10);
    if (isNaN(parsed)) parsed = fallback;
    return Math.max(min, Math.min(max, parsed));
  }

  function cleanLabel(value, fallback) {
    var text = String(value == null ? '' : value).replace(/[\u0000-\u001f]/g, ' ').trim();
    return (text || fallback || 'Key').slice(0, 24);
  }

  function normalizeEntry(raw) {
    if (raw == null) return null;
    if (typeof raw === 'string' || typeof raw === 'number') {
      return { type: 'key', code: raw, modifiers: [], label: cleanLabel(raw) };
    }
    if (typeof raw !== 'object') return null;
    var label = cleanLabel(raw.label || raw.name || raw.key || raw.code, 'Key');
    if (raw.type === 'text' || typeof raw.text === 'string') {
      var text = String(raw.text || '').slice(0, 64);
      return text ? { type: 'text', text: text, label: label } : null;
    }
    if (raw.type === 'macro' && Array.isArray(raw.steps)) {
      var steps = [];
      raw.steps.slice(0, 32).forEach(function (step) {
        var normalized = normalizeEntry(step);
        if (normalized && normalized.type !== 'macro') steps.push(normalized);
      });
      return steps.length ? { type: 'macro', steps: steps, label: label } : null;
    }
    if (raw.code == null && raw.key == null) return null;
    return {
      type: 'key',
      code: raw.code != null ? raw.code : raw.key,
      modifiers: Array.isArray(raw.modifiers) ? raw.modifiers.slice(0, 4) : [],
      label: label
    };
  }

  function normalizeButton(raw, row, column) {
    var entries = [];
    if (raw && Array.isArray(raw.entries)) {
      raw.entries.slice(0, 3).forEach(function (entry) {
        var normalized = normalizeEntry(entry);
        if (normalized) entries.push(normalized);
      });
    } else if (raw && Array.isArray(raw.actions)) {
      raw.actions.slice(0, 3).forEach(function (entry) {
        var normalized = normalizeEntry(entry);
        if (normalized) entries.push(normalized);
      });
    } else if (raw) {
      var single = normalizeEntry(raw);
      if (single) entries.push(single);
    }
    return {
      id: 'b-' + row + '-' + column,
      row: row,
      column: column,
      label: cleanLabel(raw && raw.label, entries.length ? entries[0].label : ''),
      entries: entries
    };
  }

  function createEmpty() {
    return {
      format: 'w2in.fx-grid',
      version: 1,
      activePreset: 'main',
      presets: [{
        id: 'main',
        name: 'Main',
        columns: COLUMNS,
        rows: ROWS,
        systemRows: SYSTEM_ROWS,
        buttons: {}
      }]
    };
  }

  function activePreset(state) {
    if (!state || !Array.isArray(state.presets) || !state.presets.length) return null;
    for (var i = 0; i < state.presets.length; i++) {
      if (state.presets[i].id === state.activePreset) return state.presets[i];
    }
    return state.presets[0];
  }

  function buttonAt(state, row, column) {
    var preset = activePreset(state);
    if (!preset) return null;
    return preset.buttons[row + ':' + column] || null;
  }

  function setButton(state, row, column, button) {
    var preset = activePreset(state);
    if (!preset) return null;
    if (!button || !button.entries.length) delete preset.buttons[row + ':' + column];
    else preset.buttons[row + ':' + column] = normalizeButton(button, row, column);
    return preset.buttons[row + ':' + column] || null;
  }

  function setEntry(state, row, column, index, entry) {
    var button = buttonAt(state, row, column) || normalizeButton(null, row, column);
    var normalized = normalizeEntry(entry);
    if (!normalized) return button;
    button.entries[index] = normalized;
    button.entries = button.entries.slice(0, 3);
    button.label = button.entries[0] ? button.entries[0].label : '';
    return setButton(state, row, column, button);
  }

  function removeEntry(state, row, column, index) {
    var button = buttonAt(state, row, column);
    if (!button) return;
    button.entries.splice(index, 1);
    if (button.entries[0]) button.label = button.entries[0].label;
    setButton(state, row, column, button);
  }

  /** Accepts this model, the canonical W2IN preset shape, or an FX shared JSON. */
  function normalizePreset(raw) {
    if (!raw || typeof raw !== 'object') throw new Error('preset must be an object');

    if (raw.format === 'w2in.fx-grid' && Array.isArray(raw.presets)) {
      var own = createEmpty();
      own.activePreset = String(raw.activePreset || 'main');
      own.presets = raw.presets.slice(0, 32).map(function (preset, index) {
        var buttons = {};
        var source = preset && preset.buttons && typeof preset.buttons === 'object' ? preset.buttons : {};
        Object.keys(source).slice(0, 512).forEach(function (key) {
          var parts = key.split(':');
          var row = clampInt(parts[0], 0, ROWS - 1, 0);
          var column = clampInt(parts[1], 0, COLUMNS - 1, 0);
          var button = normalizeButton(source[key], row, column);
          if (button.entries.length) buttons[row + ':' + column] = button;
        });
        return {
          id: String(preset.id || ('preset-' + index)).slice(0, 64),
          name: String(preset.name || ('Preset ' + (index + 1))).slice(0, 64),
          columns: COLUMNS,
          rows: ROWS,
          systemRows: SYSTEM_ROWS,
          buttons: buttons
        };
      });
      if (!own.presets.length) throw new Error('no presets');
      return own;
    }

    // FX shared JSON and compatible exports.
    var fxPresets = Array.isArray(raw.presets) ? raw.presets : (Array.isArray(raw) ? raw : null);
    if (!fxPresets) throw new Error('unsupported preset format');
    var state = createEmpty();
    state.presets = [];
    fxPresets.slice(0, 32).forEach(function (preset, index) {
      if (!preset || typeof preset !== 'object') return;
      var buttons = {};
      var source = preset.buttons || preset.grid || preset.keys || {};
      if (Array.isArray(source)) {
        source.forEach(function (item) {
          if (!item || typeof item !== 'object') return;
          var row = clampInt(item.row != null ? item.row : item.y, SYSTEM_ROWS, ROWS - 1, SYSTEM_ROWS);
          var column = clampInt(item.column != null ? item.column : item.col != null ? item.col : item.x,
            0, COLUMNS - 1, 0);
          var button = normalizeButton(item, row, column);
          if (button.entries.length) buttons[row + ':' + column] = button;
        });
      } else {
        Object.keys(source).slice(0, 512).forEach(function (key) {
          var match = /^(\d+)[:,-](\d+)$/.exec(key);
          if (!match) return;
          var row = clampInt(match[1], SYSTEM_ROWS, ROWS - 1, SYSTEM_ROWS);
          var column = clampInt(match[2], 0, COLUMNS - 1, 0);
          var button = normalizeButton(source[key], row, column);
          if (button.entries.length) buttons[row + ':' + column] = button;
        });
      }
      state.presets.push({
        id: String(preset.id || preset.name || ('preset-' + index)).slice(0, 64),
        name: String(preset.name || preset.id || ('Preset ' + (index + 1))).slice(0, 64),
        columns: COLUMNS,
        rows: ROWS,
        systemRows: SYSTEM_ROWS,
        buttons: buttons
      });
    });
    if (!state.presets.length) throw new Error('no usable presets');
    state.activePreset = String(raw.activePreset || state.presets[0].id);
    if (!activePreset(state)) state.activePreset = state.presets[0].id;
    return state;
  }

  function toW2inPreset(state) {
    var preset = activePreset(state) || { id: 'main', name: 'Main', buttons: {} };
    var buttons = [];
    Object.keys(preset.buttons).sort().forEach(function (key) {
      var button = preset.buttons[key];
      buttons.push({
        id: button.id,
        label: button.label || (button.entries[0] && button.entries[0].label) || 'Key',
        row: button.row,
        column: button.column,
        entries: button.entries
      });
    });
    return {
      format: 'w2in.presets',
      version: 1,
      activePreset: preset.id,
      presets: [{
        id: preset.id,
        name: preset.name,
        columns: COLUMNS,
        rows: ROWS,
        buttons: buttons
      }]
    };
  }

  function toFxShared(state) {
    var preset = activePreset(state) || { id: 'main', name: 'Main', buttons: {} };
    var buttons = [];
    Object.keys(preset.buttons).sort().forEach(function (key) {
      var button = preset.buttons[key];
      buttons.push({
        row: button.row,
        column: button.column,
        label: button.label,
        entries: button.entries
      });
    });
    return {
      app: 'WingRDPad-FX',
      version: 1,
      activePreset: preset.id,
      presets: [{
        id: preset.id,
        name: preset.name,
        columns: COLUMNS,
        rows: ROWS,
        buttons: buttons
      }]
    };
  }

  global.W2IN_FX_MODEL = {
    COLUMNS: COLUMNS,
    ROWS: ROWS,
    SYSTEM_ROWS: SYSTEM_ROWS,
    createEmpty: createEmpty,
    activePreset: activePreset,
    buttonAt: buttonAt,
    setButton: setButton,
    setEntry: setEntry,
    removeEntry: removeEntry,
    normalizeEntry: normalizeEntry,
    normalizeButton: normalizeButton,
    normalizePreset: normalizePreset,
    toW2inPreset: toW2inPreset,
    toFxShared: toFxShared
  };
})(window);
