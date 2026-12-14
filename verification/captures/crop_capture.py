#!/usr/bin/env python3
"""Crop iframe panels out of a full-page harness screenshot.

Usage:
    python verification/captures/crop_capture.py spec.json

spec.json:
    {
      "image": "C:/.../screenshot.png",
      "output": "verification/captures/vn",
      "panels": [{"label": "VN main ja light", "x": 10, "y": 34, "w": 402, "h": 662}]
    }
"""

from __future__ import annotations

import json
import re
import sys
from pathlib import Path

from PIL import Image


def slug(name: str) -> str:
    value = re.sub(r"[^A-Za-z0-9]+", "-", name.strip().lower()).strip("-")
    return value or "panel"


def main(path: str) -> None:
    spec = json.loads(Path(path).read_text(encoding="utf-8"))
    image = Image.open(spec["image"])
    output = Path(spec["output"])
    output.mkdir(parents=True, exist_ok=True)
    for panel in spec["panels"]:
        box = (
            int(panel["x"]),
            int(panel["y"]),
            int(panel["x"] + panel["w"]),
            int(panel["y"] + panel["h"]),
        )
        image.crop(box).save(output / (slug(panel["label"]) + ".png"))
    print(f"cropped {len(spec['panels'])} panels into {output}")


if __name__ == "__main__":
    main(sys.argv[1])
