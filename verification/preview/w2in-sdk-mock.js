/*
 * W2IN SDK mock for local preview and browser-driven interaction tests.
 * It is served as /__w2in/sdk.js by verification/preview_server.py and is
 * never part of a .w2in package.
 */
(function (global) {
  'use strict';

  var listeners = {};
  var events = [];
  var held = {};
  var storagePrefix = 'w2in.preview.';
  var params = new URLSearchParams(global.location.search);

  function numberParam(name, fallback) {
    var raw = params.get(name);
    if (raw == null || raw === '') return fallback;
    var value = parseFloat(raw);
    return isNaN(value) ? fallback : value;
  }
  function boolParam(name, fallback) {
    var raw = params.get(name);
    if (raw == null || raw === '') return fallback;
    return raw === '1' || raw === 'true';
  }

  var display = {
    uiLanguage: params.get('lang') || 'ja',
    keyboardLayout: 'us',
    theme: params.get('theme') || 'light',
    cursorSpeed: numberParam('cursor', 1),
    scrollSpeed: numberParam('scroll', 1),
    naturalScroll: boolParam('natural', false),
    scrollInertia: boolParam('inertia', false)
  };

  var viewport = {
    widthCss: global.innerWidth,
    heightCss: global.innerHeight,
    devicePixelRatio: global.devicePixelRatio || 1,
    densityDpi: Math.round((global.devicePixelRatio || 1) * 160),
    orientation: global.innerWidth > global.innerHeight ? 'landscape' : 'portrait',
    displayId: 0,
    insetsCss: { top: 0, right: 0, bottom: 0, left: 0 }
  };

  var session = {
    v: 1,
    type: 'session.ready',
    sessionId: 'preview-session',
    protocolVersion: 1,
    specVersion: '0.1',
    package: {
      id: 'dev.w2in.preview',
      name: 'W2IN Preview',
      version: '0.0.0',
      publisherId: 'dev.w2in',
      publisherName: 'W2IN Reference',
      manifestSha256: '',
      packageSha256: '',
      signatureVerified: false,
      signerKeyId: null
    },
    transport: { kind: 'preview', state: 'connected' },
    capabilities: [
      'display.info', 'input.display-touch', 'input.keyboard', 'input.pointer',
      'input.scroll', 'input.text', 'session.disconnect', 'storage.private',
      'storage.document', 'feedback.haptic', 'clipboard.write', 'system.share',
      'text.unicode', 'transport.legacy-tcp-v1'
    ],
    permissions: [
      'input.keyboard', 'input.pointer', 'input.scroll', 'input.text', 'storage.private',
      'display.info', 'storage.document', 'feedback.haptic', 'clipboard.write',
      'system.share', 'input.display-touch', 'session.disconnect'
    ],
    requestedPermissions: [],
    requiredPermissions: [],
    optionalPermissions: [],
    permissionDetails: [],
    viewport: viewport,
    limits: {
      maxMessageBytes: 16384, maxHeldKeys: 16, maxTextCodePoints: 64, maxDelta: 2048,
      maxWheel: 1200, maxStorageValue: 65536, maxDocumentBytes: 262144,
      maxClipboardBytes: 8192, maxShareBytes: 8192, maxHapticMs: 50
    },
    client: { requestedCapabilities: [] },
    display: display
  };

  var transport = 'connected';
  var ready = true;

  function emit(type, payload) {
    (listeners[type] || []).slice().forEach(function (callback) {
      try { callback(payload); } catch (e) { log('listener error: ' + e); }
    });
    (listeners['*'] || []).slice().forEach(function (callback) {
      try { callback(type, payload); } catch (e) { /* ignore */ }
    });
  }

  function record(message) {
    events.push(message);
    if (typeof global.__W2IN_HOOK === 'function') {
      try { global.__W2IN_HOOK(message); } catch (e) { /* ignore */ }
    }
  }

  function log(message) {
    if (global.console && global.console.log) global.console.log('[W2IN mock] ' + message);
  }

  function ack(message) {
    record(message);
    return { ok: true };
  }

  function on(type, callback) {
    if (typeof callback !== 'function') return api;
    (listeners[type] || (listeners[type] = [])).push(callback);
    if (type === 'ready' && ready) global.setTimeout(function () { callback(session); }, 0);
    if (type === 'config' && display) global.setTimeout(function () { callback(display); }, 0);
    if (type === 'transport') global.setTimeout(function () { callback({ v: 1, type: 'transport.state', state: transport }); }, 0);
    if (type === 'viewport') global.setTimeout(function () { callback(viewport); }, 0);
    if (type === 'permissions') global.setTimeout(function () { callback({ v: 1, type: 'permissions.changed', permissions: session.permissions.slice(), revoked: [] }); }, 0);
    if (type === 'capabilities') global.setTimeout(function () { callback(session.capabilities.slice()); }, 0);
    return api;
  }

  function off(type, callback) {
    var list = listeners[type];
    if (!list) return api;
    if (!callback) { delete listeners[type]; return api; }
    var index = list.indexOf(callback);
    if (index >= 0) list.splice(index, 1);
    return api;
  }

  function codesFor() {
    return {
      ESC: 1, ENTER: 28, SPACE: 57, TAB: 15, BACKSPACE: 14, DELETE: 83,
      CTRL: 29, SHIFT: 42, ALT: 56, WIN: 91,
      F1: 59, F2: 60, F3: 61, F4: 62, F5: 63, F6: 64, F7: 65, F8: 66,
      F9: 67, F10: 68, F11: 87, F12: 88,
      UP: 72, DOWN: 80, LEFT: 75, RIGHT: 77,
      PAGEUP: 73, PAGEDOWN: 81, HOME: 71, END: 79
    };
  }

  var api = {
    __sdk: true,
    version: '0.1-preview',
    codes: codesFor(),
    on: on,
    off: off,
    key: {
      down: function (code) {
        var value = Number(code);
        held[value] = (held[value] || 0) + 1;
        return ack({ type: 'key.down', code: value, extended: !!api.isExtended(value) });
      },
      up: function (code) {
        var value = Number(code);
        if (held[value]) {
          held[value] -= 1;
          if (held[value] <= 0) delete held[value];
        }
        return ack({ type: 'key.up', code: value, extended: !!api.isExtended(value) });
      },
      tap: function (code) {
        var value = Number(code);
        var ackDown = api.key.down(value);
        var ackUp = api.key.up(value);
        return ackDown.ok === false ? ackDown : ackUp;
      },
      chord: function (modifiers, code) {
        (modifiers || []).forEach(function (m) { api.key.down(m); });
        api.key.tap(code);
        (modifiers || []).slice().reverse().forEach(function (m) { api.key.up(m); });
        return { ok: true };
      }
    },
    text: function (value) { return ack({ type: 'text', text: String(value) }); },
    pointer: {
      move: function (dx, dy) { return ack({ type: 'pointer.move', dx: Math.round(dx), dy: Math.round(dy) }); },
      button: function (button, down) {
        return ack({ type: 'pointer.button', button: button === 'right' ? 'right' : 'left', down: !!down });
      },
      click: function (button) {
        return ack({ type: 'pointer.click', button: button === 'right' ? 'right' : 'left' });
      },
      scroll: function (dx, dy) { return ack({ type: 'wheel', dx: Math.round(dx), dy: Math.round(dy) }); },
      wheel: function (dx, dy) { return api.pointer.scroll(dx, dy); }
    },
    displayTouch: function (enabled) { return ack({ type: 'display.touch', enabled: !!enabled }); },
    releaseAll: function () {
      held = {};
      return ack({ type: 'input.releaseAll' });
    },
    disconnect: function () { return ack({ type: 'session.disconnect' }); },
    storage: {
      get: function (key) {
        try { return Promise.resolve(global.localStorage.getItem(storagePrefix + key)); }
        catch (e) { return Promise.reject(e); }
      },
      set: function (key, value) {
        try { global.localStorage.setItem(storagePrefix + key, String(value)); return Promise.resolve(true); }
        catch (e) { return Promise.reject(e); }
      }
    },
    document: {
      open: function () {
        if (global.__W2IN_NEXT_DOCUMENT != null) {
          var preset = String(global.__W2IN_NEXT_DOCUMENT);
          global.__W2IN_NEXT_DOCUMENT = null;
          return Promise.resolve({
            v: 1, type: 'document.result', action: 'open', ok: true, cancelled: false,
            name: 'preview.json', mimeType: 'application/json', text: preset, size: preset.length
          });
        }
        return new Promise(function (resolve) {
          var input = global.document.createElement('input');
          input.type = 'file';
          input.accept = '.json,application/json,text/plain';
          input.addEventListener('change', function () {
            var file = input.files && input.files[0];
            if (!file) { resolve({ v: 1, type: 'document.result', action: 'open', ok: true, cancelled: true }); return; }
            var reader = new FileReader();
            reader.onload = function () {
              resolve({
                v: 1, type: 'document.result', action: 'open', ok: true, cancelled: false,
                name: file.name, mimeType: file.type, text: String(reader.result || ''), size: file.size
              });
            };
            reader.onerror = function () {
              resolve({ v: 1, type: 'document.result', action: 'open', ok: false, cancelled: false, error: 'read_failed' });
            };
            reader.readAsText(file);
          });
          input.click();
        });
      },
      save: function (text, options) {
        options = options || {};
        var filename = options.suggestedName || 'w2in-document.json';
        global.__W2IN_SAVED_DOCUMENT = { text: String(text), name: filename };
        try {
          var blob = new Blob([String(text)], { type: options.mimeType || 'application/json' });
          var a = global.document.createElement('a');
          a.href = URL.createObjectURL(blob);
          a.download = filename;
          a.click();
          global.setTimeout(function () { URL.revokeObjectURL(a.href); }, 1000);
          return Promise.resolve({
            v: 1, type: 'document.result', action: 'save', ok: true, cancelled: false,
            name: filename, mimeType: options.mimeType || 'application/json', size: String(text).length
          });
        } catch (e) {
          return Promise.reject(new Error('write_failed'));
        }
      }
    },
    haptic: { play: function (effect) { return ack({ type: 'haptic.pulse', effect: String(effect || 'tap') }); } },
    clipboard: { write: function (text) { return ack({ type: 'clipboard.write', text: String(text) }); } },
    share: { text: function (text, subject) { return ack({ type: 'share.text', text: String(text), subject: subject == null ? null : String(subject) }); } },
    whenReady: function () { return Promise.resolve(session); },
    hasPermission: function (id) { return session.permissions.indexOf(String(id)) >= 0; },
    isExtended: function (code) {
      return [83, 72, 80, 75, 77, 73, 81, 71, 79, 91].indexOf(Number(code)) >= 0;
    },
    _native: function (raw) {
      var message = typeof raw === 'string' ? JSON.parse(raw) : raw;
      if (!message || !message.type) return;
      emit(message.type, message);
    }
  };

  Object.defineProperty(api, 'ready', { get: function () { return ready; } });
  Object.defineProperty(api, 'session', { get: function () { return session; } });
  Object.defineProperty(api, 'display', { get: function () { return display; } });
  Object.defineProperty(api, 'transport', { get: function () { return transport; } });
  Object.defineProperty(api, 'viewport', { get: function () { return viewport; } });
  Object.defineProperty(api, 'permissions', { get: function () { return session.permissions.slice(); } });
  Object.defineProperty(api, 'capabilities', { get: function () { return session.capabilities.slice(); } });
  Object.defineProperty(api, 'heldModifiers', { get: function () { return Object.keys(held).map(Number); } });

  global.W2IN = api;
  global.W2INNative = {
    post: function (json) {
      var message = JSON.parse(json);
      record(message);
      return JSON.stringify({ ok: true });
    },
    log: function (message) { log(message); }
  };

  global.__W2IN_EVENTS = events;
  global.__W2IN_CLEAR_EVENTS = function () { events.length = 0; };
  global.__W2IN_SET_TRANSPORT = function (next) {
    transport = next;
    session.transport.state = next;
    emit('transport', { v: 1, type: 'transport.state', state: next });
  };
  global.__W2IN_SET_DISPLAY = function (config) {
    Object.keys(config || {}).forEach(function (key) { display[key] = config[key]; });
    session.display = display;
    emit('config', display);
  };
  global.__W2IN_EMIT = emit;
})(window);
