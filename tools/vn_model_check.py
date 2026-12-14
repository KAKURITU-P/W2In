#!/usr/bin/env python3
"""Exercise the DOM-free VN preset model with a JavaScript interpreter.

Requires: pip install js2py
"""

from __future__ import annotations

from pathlib import Path

import js2py

ROOT = Path(__file__).resolve().parent.parent
MODEL = ROOT / "packages" / "vn" / "content" / "vn-model.js"


def main() -> None:
    ctx = js2py.EvalJs()
    ctx.execute("var window = {};")
    ctx.execute(MODEL.read_text(encoding="utf-8"))
    ctx.execute(
        """
        var M = window.W2IN_VN_MODEL;
        var s = M.createState();
        if (!s.presets[s.activePreset]) throw new Error('default preset');
        var exported = M.exportJson(s);
        if (exported.app !== 'WingRDPad-VN' || exported.version !== 2) throw new Error('header');
        var imported = M.importJson(JSON.parse(JSON.stringify(exported)), s);
        if (!imported.presets[imported.activePreset]) throw new Error('roundtrip');
        var flat = M.importJson(
          { forward: { entries: [{ sc: 28, ext: false, mouse: 'none' }] } },
          s
        );
        if (!flat.presets[flat.activePreset].forward.entries.length) throw new Error('flat');
        var bad = false;
        try { M.importJson({ unknown: { entries: [] } }, s); } catch (e) { bad = true; }
        if (!bad) throw new Error('invalid JSON was accepted');
        """
    )
    print("vn model OK")


if __name__ == "__main__":
    main()
