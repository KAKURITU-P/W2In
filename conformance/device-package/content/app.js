(function () {
  'use strict';

  var logEl = document.getElementById('log');
  var resultsEl = document.getElementById('results');
  var sessionEl = document.getElementById('session');

  function bytes(text) {
    var total = 0;
    for (var i = 0; i < text.length; i++) {
      var code = text.charCodeAt(i);
      if (code < 0x80) total += 1;
      else if (code < 0x800) total += 2;
      else if (code >= 0xD800 && code <= 0xDBFF) { total += 4; i++; }
      else total += 3;
    }
    return total;
  }

  function log(kind, message) {
    var line = document.createElement('div');
    line.className = 'line ' + kind;
    line.textContent = new Date().toLocaleTimeString() + ' [' + kind + '] ' + message;
    logEl.appendChild(line);
    logEl.scrollTop = logEl.scrollHeight;
    if (window.W2INNative && W2INNative.log) W2INNative.log(kind + ': ' + message);
  }

  function record(id, ok, detail) {
    var row = document.createElement('div');
    row.className = 'result ' + (ok ? 'pass' : 'fail');
    row.textContent = id + ': ' + (ok ? 'PASS' : 'FAIL') + (detail ? ' - ' + detail : '');
    resultsEl.appendChild(row);
    log('info', row.textContent);
  }

  function raw(message) {
    if (!window.W2INNative || typeof W2INNative.post !== 'function') {
      return { ok: false, error: { code: 'bridge_unavailable' } };
    }
    try {
      return JSON.parse(W2INNative.post(JSON.stringify(message)));
    } catch (e) {
      return { ok: false, error: { code: 'bridge_error', message: String(e) } };
    }
  }

  W2IN.on('ready', function (ready) {
    sessionEl.textContent = JSON.stringify({
      specVersion: ready.specVersion,
      protocolVersion: ready.protocolVersion,
      package: ready.package,
      transport: ready.transport,
      limits: ready.limits,
      permissions: ready.permissions,
      capabilities: ready.capabilities,
      viewport: ready.viewport
    }, null, 2);
    log('info', 'session.ready');
  });

  W2IN.on('config', function (config) { log('info', 'display.config ' + JSON.stringify(config)); });
  W2IN.on('viewport', function (viewport) { log('info', 'viewport.changed ' + JSON.stringify(viewport)); });
  W2IN.on('permissions', function (changed) { log('info', 'permissions ' + JSON.stringify(changed)); });
  W2IN.on('transport', function (state) { log('info', 'transport ' + JSON.stringify(state)); });
  W2IN.on('storage', function (message) { log('storage', JSON.stringify(message)); });
  W2IN.on('document', function (message) { log('document', JSON.stringify(message)); });
  W2IN.on('error', function (error) { log('error', JSON.stringify(error)); });
  W2IN.on('released', function (released) { log('info', 'input.released ' + JSON.stringify(released)); });

  async function storageCase(key, value, shouldSucceed) {
    try {
      await W2IN.storage.set(key, value);
      record(key, shouldSucceed, 'accepted ' + bytes(value) + ' bytes');
    } catch (e) {
      var message = e && e.message ? e.message : String(e);
      record(key, !shouldSucceed, 'rejected: ' + message + ' (' + bytes(value) + ' bytes)');
    }
  }

  function requestIdCheck(length) {
    var id = 'm'.repeat(length);
    var ack = raw({ v: 1, type: 'storage.set', requestId: id, key: 'check.request-id', value: 'v' });
    var expectedOk = length <= 256;
    var ok = !!ack.ok === expectedOk;
    if (!expectedOk && ack.error) ok = ok && ack.error.detail === 'invalid_request_id';
    record('requestId-' + length, ok, JSON.stringify(ack).slice(0, 180));
  }

  async function documentSave(size, shouldSucceed) {
    var text = 'a'.repeat(size);
    try {
      await W2IN.document.save(text, { suggestedName: 'check-' + size + '.txt', mimeType: 'text/plain' });
      record('document-save-' + size, shouldSucceed, 'accepted ' + bytes(text) + ' bytes');
    } catch (e) {
      var message = e && e.message ? e.message : String(e);
      record('document-save-' + size, !shouldSucceed, 'rejected: ' + message);
    }
  }

  async function documentOpen() {
    try {
      var result = await W2IN.document.open({ mimeTypes: ['text/plain', 'application/json'] });
      record('document-open', true, (result.size || bytes(result.text || '')) + ' bytes');
    } catch (e) {
      var message = e && e.message ? e.message : String(e);
      record('document-open', message === 'cancelled', message);
    }
  }

  function hostApis() {
    var haptic = W2IN.haptic.play('tap');
    record('haptic', haptic.ok, JSON.stringify(haptic.error || {}));
    var clipboard = W2IN.clipboard.write('W2IN device check');
    record('clipboard', clipboard.ok, JSON.stringify(clipboard.error || {}));
    var share = W2IN.share.text('W2IN device check', 'W2IN');
    record('share', share.ok, JSON.stringify(share.error || {}));
  }

  var actions = {
    'storage-small': function () { storageCase('check.small', 'hello', true); },
    'storage-ascii-ok': function () { storageCase('check.ascii.ok', 'a'.repeat(16000), true); },
    'storage-ascii-over': function () { storageCase('check.ascii.over', 'a'.repeat(20000), false); },
    'storage-jp-ok': function () { storageCase('check.jp.ok', 'あ'.repeat(5000), true); },
    'storage-jp-over': function () { storageCase('check.jp.over', 'あ'.repeat(6000), false); },
    'request-id-256': function () { requestIdCheck(256); },
    'request-id-257': function () { requestIdCheck(257); },
    'document-open': documentOpen,
    'document-save-ok': function () { documentSave(16000, true); },
    'document-save-over': function () { documentSave(20000, false); },
    'host-apis': hostApis,
    'clear': function () { logEl.textContent = ''; resultsEl.textContent = ''; }
  };

  document.addEventListener('click', function (event) {
    var button = event.target.closest('button[data-action]');
    if (!button) return;
    var action = actions[button.getAttribute('data-action')];
    if (!action) return;
    log('info', 'action ' + button.getAttribute('data-action'));
    action();
  });
})();
