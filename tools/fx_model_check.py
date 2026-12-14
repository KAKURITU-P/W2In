#!/usr/bin/env python3
"""Exercise the DOM-free FX model with a JavaScript interpreter.

Requires: pip install js2py
This is a development check for package JavaScript; the runtime does not use it.
"""

from __future__ import annotations

from pathlib import Path

import js2py

ROOT = Path(__file__).resolve().parent.parent
MODEL = ROOT / "packages" / "fx" / "content" / "fx-model.js"


def main() -> None:
    ctx = js2py.EvalJs()
    ctx.execute("var window = {};")
    ctx.execute(MODEL.read_text(encoding="utf-8"))
    ctx.execute(
        """
        var M = window.W2IN_FX_MODEL;
        var s = M.defaultState();
        if (!M.activeComps(s).length) throw new Error('default comps');
        var backup = M.exportBackup(s);
        if (backup.app !== 'WingRDPad-FX' || backup.version !== 1) throw new Error('backup header');
        var restored = M.normalizeState(JSON.parse(JSON.stringify(backup)));
        if (!M.activeComps(restored).length) throw new Error('backup roundtrip');
        var selected = M.exportSelected(s);
        if (!Array.isArray(selected.preset)) throw new Error('selected format');
        var shared = M.normalizeState(JSON.parse(JSON.stringify(selected)));
        if (!M.activeComps(shared).length) throw new Error('shared roundtrip');
        var before = M.activeComps(s).length;
        if (M.addComp(s, {type: 'key', x: 0, y: 2, w: 4, h: 2, entries: []})) {
          throw new Error('overlap was accepted');
        }
        if (M.activeComps(s).length !== before) throw new Error('state changed on reject');
        var snap = M.nearestFreePosition(s, 2, 2, 0, 2, -1);
        if (!snap || snap.x == null || snap.y == null) throw new Error('nearest free position');
        var invalid = false;
        try {
          M.normalizeState({app: 'WingRDPad-FX', presets: {
            bad: [{type: 'key', x: 19, y: 2, w: 4, h: 2, entries: []}]
          }});
        } catch (e) { invalid = true; }
        if (!invalid) throw new Error('out-of-bounds comp was accepted');
        var legacy = M.normalizeState({app: 'WingRDPad-FX', version: 1,
          activePreset: 'P', presets: {P: [
            {type: 'key', label: 'X', x: 0, y: 2, w: 4, h: 2,
             entries: [{kind: 'system', value: '左クリック'}]}
          ]}});
        if (M.activeComps(legacy)[0].entries[0].value !== 'left_click') {
          throw new Error('legacy system label');
        }
        """
    )
    print("fx model OK")


if __name__ == "__main__":
    main()
