/*
 * VN model tests. Runs in the W2IN runtime's JS engine or under js2py:
 *   python verification/run_js_tests.py verification/tests/vn_model.test.js
 */
(function () {
  'use strict';
  var M = window.W2IN_VN_MODEL;
  var tests = 0;

  function assert(condition, message) {
    tests++;
    if (!condition) throw new Error('assert failed: ' + message);
  }
  function equal(actual, expected, message) {
    assert(JSON.stringify(actual) === JSON.stringify(expected),
      message + ' (got ' + JSON.stringify(actual) + ', want ' + JSON.stringify(expected) + ')');
  }
  function throws(fn, message) {
    var threw = false;
    try { fn(); } catch (e) { threw = true; }
    assert(threw, message);
  }

  // Key catalog
  equal(M.SYSTEM_OPTIONS.length, 34, '34 system options');
  equal(M.SYSTEM_OPTIONS[3].sc, 0x1D, 'Ctrl scan code');
  equal(M.SYSTEM_OPTIONS[4].sc, 0x2A, 'Shift scan code');
  equal(M.SYSTEM_OPTIONS[5].sc, 0x38, 'Alt scan code');
  equal(M.SYSTEM_OPTIONS[9].ext, true, 'Delete is extended');
  equal(M.SYSTEM_OPTIONS[22].sc, 0x48, 'Up arrow scan code');
  equal(M.SYSTEM_OPTIONS[30].mouse, 'left', 'left click option');
  equal(M.scanCodeForChar('a'), 0x1E, 'A scan code');
  equal(M.scanCodeForChar('0'), 0x0B, '0 scan code');
  equal(M.scanCodeForChar('!'), 0, 'unsupported char');

  // Defaults (KeyEntry.defaultFor)
  var defaults = M.defaultMappings();
  equal(defaults.forward.entries[0].text, 'E', 'forward default');
  equal(defaults.backlog.entries[0].mouse, 'wheel_up', 'backlog default');
  equal(defaults.auto.entries[0].text, 'A', 'auto default');
  equal(defaults.save.entries[0].sc, 0x3F, 'save default F5');
  equal(defaults.load.entries[0].sc, 0x41, 'load default F7');

  // Distribution default (MainActivity.applyDistributionDefault)
  var initial = M.createInitialState('既定');
  equal(initial.activePreset, '既定', 'initial preset name');
  var sanoba = initial.presets['既定'];
  equal(sanoba.save.entries[0].text, 'S', 'sanoba save');
  equal(sanoba.load.entries[0].text, 'L', 'sanoba load');
  equal(sanoba.auto.entries[0].text, 'A', 'sanoba auto');
  equal(sanoba.backlog.entries[0].text, 'R', 'sanoba backlog');
  equal(sanoba.forward.entries[0].sc, 0x1C, 'sanoba forward Enter');

  // Entry JSON
  equal(M.entryFromJson({ text: 's' }).text, 'S', 'text is uppercased');
  equal(M.entryFromJson({ text: 'abc' }).text, 'A', 'text takes first char');
  equal(M.entryFromJson({ sc: 28, ext: false, mouse: 'none' }),
    M.entry(null, 28, false, 'none'), 'system entry');
  equal(M.entryFromJson({ mouse: 'left' }).mouse, 'left', 'mouse entry');
  equal(M.entryFromJson({ sc: '0' }).sc, 0, 'missing scan code is 0');
  equal(M.entryToJson(M.entry('S')), { text: 'S' }, 'text JSON');
  equal(M.entryToJson(M.entry(null, 28, false, 'none')),
    { sc: 28, ext: false, mouse: 'none' }, 'system JSON');

  // Mapping JSON
  var mapping = M.mappingFromJson({ entries: [
    { text: 'S' }, { sc: 60, ext: false, mouse: 'none' },
    { sc: 61, ext: false, mouse: 'none' }, { text: 'X' }
  ] });
  equal(mapping.entries.length, 3, 'max 3 entries');
  throws(function () { M.mappingFromJson({ entries: ['bad'] }); }, 'non-object entry throws');
  throws(function () { M.mappingFromJson({ entries: 'bad' }); }, 'entries must be an array');

  // Validated preset import
  var validated = M.parseMappingsValidated({ forward: { entries: [{ text: 'E' }] } });
  equal(validated.forward.entries[0].text, 'E', 'validated forward');
  equal(validated.save.entries[0].sc, 0x3F, 'missing action gets default');
  equal(M.parseMappingsValidated({ unknown: { entries: [] } }), null, 'no known action is rejected');
  equal(M.parseMappingsValidated({}), null, 'empty object is rejected');
  equal(M.parseMappingsValidated({ forward: { entries: [{ sc: 999 }] } }).forward.entries[0].sc,
    999, 'upstream does not range-check scan codes');

  // Export / import round trip
  var state = M.createInitialState('既定');
  var exported = M.exportPayload(state);
  equal(exported.app, 'WingRDPad-VN', 'export app');
  equal(exported.version, 2, 'export version');
  equal(exported.activePreset, '既定', 'export active');
  var imported = M.importPayload(JSON.parse(JSON.stringify(exported)), state);
  equal(imported.activePreset, '既定', 'round trip active');
  equal(imported.presets['既定'].forward.entries[0].sc, 0x1C, 'round trip mapping');

  // Preset import edge cases
  var multi = M.importPayload({
    presets: {
      ' A ': { save: { entries: [{ text: 'S' }] } },
      '': { save: { entries: [{ text: 'X' }] } },
      B: { save: { entries: [{ text: 'B' }] } }
    },
    activePreset: 'missing'
  }, state);
  equal(Object.keys(multi.presets), ['A', 'B'], 'names trimmed, empty skipped');
  equal(multi.activePreset, 'A', 'unknown active falls back to first');
  equal(M.importPayload({ presets: { bad: { unknown: { entries: [] } } } }, state), null,
    'invalid preset rejects whole document');
  equal(M.importPayload({ presets: {} }, state), null, 'no presets is rejected');

  // Flat legacy JSON is applied to the active preset
  var flat = M.importPayload({ forward: { entries: [{ sc: 28, ext: false, mouse: 'none' }] } }, state);
  equal(flat.presets[flat.activePreset].forward.entries[0].sc, 28, 'flat import applied');

  // App/version fields are not validated by the upstream importer
  assert(M.importPayload({ app: 'something-else', version: 9,
    presets: { P: { save: { entries: [] } } } }) !== null, 'app field is ignored on import');

  // Equality and option lookup
  assert(M.mappingsEqual(M.defaultMappings(), M.defaultMappings()), 'mappings equal');
  assert(!M.mappingsEqual(M.defaultMappings(), M.sanobaMappings()), 'mappings differ');
  var left = M.optionForEntry(M.entry(null, 0, false, 'left'));
  equal(left.id, 'mouse-left', 'option for mouse entry');
  var pageUp = M.optionForEntry(M.entry(null, 0x49, true, 'none'));
  equal(pageUp.id, 'pageup', 'option for extended entry');
  equal(M.optionFromId('f5').sc, 0x3F, 'option by id');

  return 'vn model: ' + tests + ' assertions OK';
})();
