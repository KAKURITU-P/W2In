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
        var s = M.createEmpty();
        M.setEntry(s, 2, 0, 0, {type: 'key', code: 'A', label: 'A'});
        M.setEntry(s, 2, 0, 1, {type: 'key', code: 'B', label: 'B'});
        var b = M.buttonAt(s, 2, 0);
        if (!b || b.entries.length !== 2) throw new Error('entries');
        var w = M.toW2inPreset(s);
        if (w.presets[0].buttons.length !== 1) throw new Error('w2in export');
        var f = M.toFxShared(s);
        if (f.app !== 'WingRDPad-FX') throw new Error('fx export');
        var imported = M.normalizePreset({
          app: 'WingRDPad-FX', version: 1, activePreset: 'main',
          presets: [{id: 'main', name: 'Main', buttons: [
            {row: 3, column: 4, label: 'X', entries: ['X']}
          ]}]
        });
        if (M.buttonAt(imported, 3, 4).entries[0].code !== 'X') throw new Error('fx import');
        var own = M.normalizePreset(JSON.parse(JSON.stringify(w)));
        if (!M.buttonAt(own, 2, 0)) throw new Error('roundtrip');
        """
    )
    print("fx model OK")


if __name__ == "__main__":
    main()
