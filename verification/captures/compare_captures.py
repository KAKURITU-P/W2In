#!/usr/bin/env python3
"""Build side-by-side and diff images for upstream vs W2IN captures.

Usage:
    python verification/captures/compare_captures.py spec.json

spec.json:
    {
      "pairs": [
        {
          "name": "vn-main-dark",
          "upstream": "captures/upstream-vn-main.png",
          "upstreamCrop": [0, 75, 1080, 1855],
          "port": "verification/captures/vn/vn-main-ja-dark.png",
          "output": "verification/captures/compare"
        }
      ]
    }
"""

from __future__ import annotations

import json
import sys
from collections import Counter
from pathlib import Path

from PIL import Image, ImageChops, ImageDraw

ROOT = Path(__file__).resolve().parent.parent.parent


def resolve(path: str) -> Path:
    candidate = Path(path)
    return candidate if candidate.is_absolute() else ROOT / candidate


def dominant_colors(image: Image.Image, count: int = 5) -> list[tuple[str, float]]:
    small = image.convert("RGB").resize((160, max(1, int(160 * image.height / image.width))))
    quantized = small.quantize(colors=count, method=Image.Quantize.MEDIANCUT).convert("RGB")
    pixels = list(quantized.getdata())
    totals = Counter(pixels)
    total = len(pixels)
    result = []
    for color, amount in totals.most_common(count):
        result.append(("#%02X%02X%02X" % color, round(amount * 100 / total, 1)))
    return result


def metrics(upstream: Image.Image, port: Image.Image) -> dict:
    a = upstream.convert("RGB")
    b = port.convert("RGB")
    diff = ImageChops.difference(a, b)
    values = list(diff.convert("L").getdata())
    mae = sum(values) / len(values)
    near = sum(1 for v in values if v <= 32) * 100 / len(values)
    bright_a = sum(sum(p) / 3 for p in a.getdata()) / (a.width * a.height)
    bright_b = sum(sum(p) / 3 for p in b.getdata()) / (b.width * b.height)
    return {
        "mae": round(mae, 2),
        "nearMatchPercent": round(near, 1),
        "upstreamBrightness": round(bright_a, 1),
        "portBrightness": round(bright_b, 1),
        "upstreamDominant": dominant_colors(a),
        "portDominant": dominant_colors(b),
    }


def build(pair: dict) -> dict:
    upstream = Image.open(resolve(pair["upstream"])).convert("RGB")
    if pair.get("upstreamCrop"):
        upstream = upstream.crop(tuple(pair["upstreamCrop"]))
    port = Image.open(resolve(pair["port"])).convert("RGB")
    target = port.size
    upstream_scaled = upstream.resize(target, Image.Resampling.LANCZOS)

    report = metrics(upstream_scaled, port)

    diff = ImageChops.difference(upstream_scaled, port)
    diff = diff.point(lambda v: min(255, v * 3))
    label_height = 20
    sheet = Image.new("RGB", (target[0] * 3 + 16, target[1] + label_height), (24, 28, 33))
    sheet.paste(upstream_scaled, (0, label_height))
    sheet.paste(port, (target[0] + 8, label_height))
    sheet.paste(diff, (target[0] * 2 + 16, label_height))
    draw = ImageDraw.Draw(sheet)
    draw.text((4, 4), "upstream (scaled)", fill=(255, 255, 255))
    draw.text((target[0] + 12, 4), "W2IN port", fill=(255, 255, 255))
    draw.text((target[0] * 2 + 20, 4), "difference x3", fill=(255, 255, 255))

    output = resolve(pair["output"])
    output.mkdir(parents=True, exist_ok=True)
    sheet.save(output / (pair["name"] + ".png"))
    return {"name": pair["name"], **report}


def main(path: str) -> None:
    spec = json.loads(Path(path).read_text(encoding="utf-8"))
    reports = [build(pair) for pair in spec["pairs"]]
    output = resolve(spec["pairs"][0]["output"]) / "metrics.json"
    output.write_text(json.dumps(reports, ensure_ascii=False, indent=2), encoding="utf-8")
    for report in reports:
        print(json.dumps(report, ensure_ascii=False))


if __name__ == "__main__":
    main(sys.argv[1])
