/*
 * FX model tests. Runs in the W2IN runtime's JS engine or under js2py:
 *   python verification/run_js_tests.py verification/tests/fx_model.test.js
 */
(function () {
  'use strict';
  var M = window.W2IN_FX_MODEL;
  var tests = 0;

  function assert(condition, message) {
    tests++;
    if (!condition) throw new Error('assert failed: ' + message);
  }
  function equal(actual, expected, message) {
    assert(JSON.stringify(actual) === JSON.stringify(expected),
      message + ' (got ' + JSON.stringify(actual) + ', want ' + JSON.stringify(expected) + ')');
  }

  // Constants and catalogs
  equal([M.COLUMNS, M.ROWS, M.SYSTEM_ROWS], [20, 24, 2], 'grid dimensions');
  equal(M.PALETTE.length, 17, '17 palette definitions');
  equal([M.PALETTE[0].type, M.PALETTE[0].w, M.PALETTE[0].h], ['trackpad', 16, 12], 'trackpad palette');
  equal([M.PALETTE[1].type, M.PALETTE[1].w, M.PALETTE[1].h], ['trackpad-scroll', 20, 12], 'trackpad-scroll palette');
  equal([M.PALETTE[2].w, M.PALETTE[2].h], [2, 2], 'smallest key');
  equal([M.PALETTE[6].w, M.PALETTE[6].h], [20, 2], 'full-width 2-row key');
  equal([M.PALETTE[16].w, M.PALETTE[16].h], [20, 6], 'full-width 6-row key');
  equal(M.SYSTEM_IDS.length, 33, '33 system keys');
  equal(M.LEGACY_SYSTEM_LABELS.length, 33, '33 legacy labels');
  equal(M.normalizeSystemValue('左クリック'), 'left_click', 'legacy Japanese label');
  equal(M.normalizeSystemValue('↑'), 'arrow_up', 'legacy arrow label');
  equal(M.normalizeSystemValue('page_up'), 'page_up', 'canonical id');
  equal(M.normalizeSystemValue('unknown'), 'unknown', 'unknown kept');
  equal(M.SYSTEM_SCANCODES.delete.ext, true, 'delete extended');
  equal(M.SYSTEM_SCANCODES.wheel_up.wheel, 120, 'wheel up');

  // Default layout
  var defaults = M.defaultComponents();
  equal(defaults.length, 8, '8 default components');
  equal(defaults[0].label, 'ESC', 'first default label');
  equal(defaults[0].entries.length, 0, 'default entries empty (upstream stores labels only)');
  equal([defaults[7].type, defaults[7].x, defaults[7].y, defaults[7].w, defaults[7].h],
    ['trackpad-scroll', 0, 12, 20, 12], 'default trackpad');
  assert(M.boundsValid(defaults), 'default bounds valid');

  var state = M.defaultState('既定');
  equal(state.activePreset, '既定', 'default preset name');
  equal(M.activeComps(state).length, 8, 'active comps');
  equal(M.orderOf(state), ['既定'], 'preset order');

  // Component JSON
  var encoded = M.compToJson(defaults[1]);
  equal(encoded, { type: 'key', label: 'A', x: 4, y: 2, w: 4, h: 4, entries: [] }, 'compToJson');
  var decoded = M.compFromJson(encoded, 'Key');
  equal(M.compToJson(decoded), encoded, 'comp roundtrip');
  assert(M.compFromJson({ w: 0 }) === null, 'w=0 is null');
  var withoutSize = M.compFromJson({});
  equal([withoutSize.w, withoutSize.h, withoutSize.x, withoutSize.y], [2, 2, 0, 0], 'missing fields default');
  var normalized = M.compFromJson({ type: 'trackpad', label: 'T', x: 0, y: 2, w: 16, h: 12,
    entries: [{ kind: 'system', value: '左クリック' }, { kind: 'bad', value: 'x' }, { kind: 'text', value: 'Q' }] });
  equal(normalized.entries, [{ kind: 'system', value: 'left_click' }, { kind: 'text', value: 'Q' }],
    'entries normalized and invalid kinds skipped');

  // Bounds
  assert(!M.boundsValid([{ x: 0, y: 1, w: 2, h: 2 }]), 'system rows are reserved');
  assert(!M.boundsValid([{ x: 19, y: 2, w: 2, h: 2 }]), 'right edge');
  assert(!M.boundsValid([
    { x: 0, y: 2, w: 4, h: 2 }, { x: 3, y: 3, w: 4, h: 2 }
  ]), 'overlap rejected');
  assert(M.boundsValid([
    { x: 0, y: 2, w: 4, h: 2 }, { x: 4, y: 2, w: 4, h: 2 }
  ]), 'touching edges are valid');

  // Internal state JSON
  var internal = M.parseStateJson({ layouts: { P: [M.compToJson(defaults[0])], Empty: [] }, active: 'missing' }, 'Key');
  equal(internal.activePreset, 'P', 'internal state active fallback');
  equal(Object.keys(internal.presets), ['P', 'Empty'], 'empty layouts are kept');
  equal(M.parseStateJson({ layouts: {} }, 'Key'), null, 'no layouts');
  equal(M.parseStateJson({}, 'Key'), null, 'missing layouts');

  // Backup / selected JSON
  var backup = M.exportBackup(state);
  equal([backup.app, backup.version, backup.activePreset], ['WingRDPad-FX', 1, '既定'], 'backup header');
  equal(backup.presets['既定'].length, 8, 'backup preset size');
  var restored = M.importJson(JSON.parse(JSON.stringify(backup)), null, 'Key');
  equal(M.activeComps(restored).length, 8, 'backup roundtrip');
  equal(restored.activePreset, '既定', 'backup active');

  var selected = M.exportSelected(state);
  equal([selected.app, selected.version, selected.name], ['WingRDPad-FX', 1, '既定'], 'selected header');
  var shared = M.importJson(JSON.parse(JSON.stringify(selected)), state, 'Key');
  equal(shared.activePreset, '既定', 'shared keeps name');
  equal(M.activeComps(shared).length, 8, 'shared roundtrip');

  // Import validation
  equal(M.importJson({ app: 'Other', presets: { P: [] } }, state, 'Key'), null, 'wrong app');
  equal(M.importJson({ app: 'WingRDPad-FX', presets: {} }, state, 'Key'), null, 'empty presets');
  equal(M.importJson({ presets: { P: [{ type: 'key', x: 19, y: 2, w: 4, h: 2 }] } }, state, 'Key'), null,
    'out of bounds');
  equal(M.importJson({ presets: { P: [{ type: 'key', x: 0, y: 2, w: 4, h: 2 }, { type: 'key', x: 0, y: 2, w: 4, h: 2 }] } },
    state, 'Key'), null, 'overlap');
  equal(M.importJson({ presets: { P: [{ type: 'key', w: 0 }] } }, state, 'Key'), null, 'invalid comp');
  equal(M.importJson({ presets: { ' ': [] } }, state, 'Key'), null, 'blank preset name');
  var legacy = M.importJson({ layouts: { L: [M.compToJson(defaults[0])] }, active: 'L' }, state, 'Key');
  equal(legacy.activePreset, 'L', 'legacy layouts accepted');
  var noApp = M.importJson({ presets: { P: [M.compToJson(defaults[0])] } }, state, 'Key');
  assert(noApp !== null, 'missing app accepted');

  var sharedNoName = M.importJson({ preset: [M.compToJson(defaults[0])] }, state, 'Key');
  equal(sharedNoName.activePreset, '既定', 'shared name falls back to active');
  var overwritten = M.importJson({ name: '既定', preset: [M.compToJson(defaults[0])] }, state, 'Key');
  equal(M.activeComps(overwritten).length, 1, 'shared import overwrites same name');
  equal(M.importJson({ name: 'X', preset: 'bad' }, state, 'Key'), null, 'shared preset must be array');

  // Entries derived from labels
  equal(M.initialEntries({ label: 'A', entries: [] }), [{ kind: 'text', value: 'A' }], 'single letter');
  equal(M.initialEntries({ label: 'AB', entries: [] }), [{ kind: 'text', value: 'A' }, { kind: 'text', value: 'B' }],
    'two letters');
  equal(M.initialEntries({ label: 'ESC', entries: [] }),
    [{ kind: 'text', value: 'E' }, { kind: 'text', value: 'S' }, { kind: 'text', value: 'C' }],
    'upstream quirk: ESC label is read as E+S+C');
  equal(M.initialEntries({ label: 'Enter', entries: [] }), [{ kind: 'system', value: 'enter' }], 'Enter label');
  equal(M.initialEntries({ label: '???', entries: [] }), [], 'unknown label');
  equal(M.initialEntries({ label: 'X', entries: [{ kind: 'system', value: '左クリック' }] }),
    [{ kind: 'system', value: 'left_click' }], 'existing entries win');

  // Key sequence
  var seq = M.buildKeySequence([
    { kind: 'system', value: 'ctrl' }, { kind: 'text', value: 'A' },
    { kind: 'system', value: 'left_click' }
  ]);
  equal(seq, [
    { op: 'down', sc: 0x1D, ext: false },
    { op: 'down', sc: 0x1E, ext: false }, { op: 'up', sc: 0x1E, ext: false },
    { op: 'click', button: 'left' },
    { op: 'up', sc: 0x1D, ext: false }
  ], 'modifier ordering');
  equal(M.buildKeySequence([{ kind: 'system', value: 'wheel_up' }]),
    [{ op: 'scroll', dx: 0, dy: 120 }], 'wheel action');
  equal(M.buildKeySequence([{ kind: 'text', value: '?' }]), [], 'unsupported text is skipped');
  equal(M.buildKeySequence([{ kind: 'system', value: 'delete' }]),
    [{ op: 'down', sc: 0x53, ext: true }, { op: 'up', sc: 0x53, ext: true }], 'extended key');

  // Placement and snapping
  var comps = [{ x: 0, y: 2, w: 4, h: 4 }];
  assert(M.isValidPlacement(comps, 4, 2, 4, 4, -1), 'free placement');
  assert(!M.isValidPlacement(comps, 2, 3, 4, 4, -1), 'overlapping placement');
  assert(M.isValidPlacement(comps, 2, 3, 4, 4, 0), 'ignore index');
  var tieComps = [{ x: 1, y: 2, w: 1, h: 1 }];
  equal(M.nearestFreePosition(tieComps, 1, 1, 1, 2, -1), { x: 0, y: 2 },
    'equal Manhattan distance resolves row-major (x before later y)');
  var blocked = M.nearestFreePosition([{ x: 18, y: 22, w: 2, h: 2 }], 2, 2, 19, 23, -1);
  equal(blocked, { x: 18, y: 20 }, 'nearest valid after blocking (row-major tie)');
  equal(M.nearestFreePosition([{ x: 0, y: 2, w: 20, h: 22 }], 2, 2, 0, 2, -1), null, 'no free position');

  // Hit testing uses the last drawn component first
  var stacked = [{ x: 0, y: 2, w: 4, h: 4 }, { x: 0, y: 2, w: 4, h: 4 }];
  equal(M.findCompAt(stacked, 15, 35, 10, 10), 1, 'reverse hit test');
  equal(M.findCompAt(stacked, 50, 50, 10, 10), -1, 'miss');

  // Labels
  equal(M.summaryForEntries([{ kind: 'text', value: 'A' }, { kind: 'system', value: 'enter' }],
    function (id) { return id.toUpperCase(); }), 'A+ENTER', 'entry summary');

  return 'fx model: ' + tests + ' assertions OK';
})();
