#!/usr/bin/env python3
"""Check relative Markdown links and anchors in the repository.

External HTTP(S) links are not fetched. Relative file links are errors if the
target does not exist; missing anchors are warnings (GitHub slug rules have
edge cases, especially for duplicate and non-ASCII headings).

Usage:
    python tools/check_docs_links.py
"""

from __future__ import annotations

import re
import sys
from pathlib import Path
from urllib.parse import unquote

ROOT = Path(__file__).resolve().parent.parent
SKIP_DIRS = {".git", ".gradle", "build", "node_modules", "__pycache__"}
FENCE = re.compile(r"```.*?```", re.S)
INLINE_CODE = re.compile(r"`[^`\n]*`")
INLINE_LINK = re.compile(r"\[[^\]]*\]\(([^)\s]+)(?:\s+\"[^\"]*\")?\)")
REF_LINK = re.compile(r"^\[[^\]]+\]:\s*(\S+)", re.M)
HEADING = re.compile(r"^(#{1,6})\s+(.*)$", re.M)
SCHEME = re.compile(r"^[A-Za-z][A-Za-z0-9+.-]*:")


def slug(text: str) -> str:
    text = text.strip().lower()
    text = re.sub(r"<[^>]+>", "", text)
    text = re.sub(r"[^\w\- ]", "", text, flags=re.UNICODE)
    return text.replace(" ", "-")


def anchors(path: Path) -> set[str]:
    if path.suffix.lower() != ".md":
        return set()
    text = path.read_text(encoding="utf-8", errors="replace")
    result: set[str] = set()
    seen: dict[str, int] = {}
    for _, heading in HEADING.findall(text):
        base = slug(heading)
        count = seen.get(base, 0)
        seen[base] = count + 1
        result.add(base if count == 0 else f"{base}-{count}")
    return result


def targets(path: Path):
    text = path.read_text(encoding="utf-8", errors="replace")
    text = FENCE.sub("", text)
    text = INLINE_CODE.sub("", text)
    for match in INLINE_LINK.finditer(text):
        yield match.group(1), match.start()
    for match in REF_LINK.finditer(text):
        yield match.group(1), match.start()


def main() -> None:
    files = [
        path for path in sorted(ROOT.rglob("*.md"))
        if not any(part in SKIP_DIRS for part in path.parts)
    ]
    errors: list[str] = []
    warnings: list[str] = []
    checked = 0

    for path in files:
        for raw, _ in targets(path):
            target = raw.strip().strip("<>")
            if not target or target.startswith("#"):
                continue
            if SCHEME.match(target) and not re.match(r"^[A-Za-z]:[\\/]", target):
                continue
            target = unquote(target.split("?", 1)[0])
            file_part, _, anchor = target.partition("#")
            if not file_part:
                resolved = path
            else:
                resolved = (path.parent / file_part).resolve()
                checked += 1
                if not resolved.exists():
                    errors.append(f"{path.relative_to(ROOT)}: missing target {raw}")
                    continue
            if anchor and resolved.is_file():
                if anchor not in anchors(resolved):
                    warnings.append(
                        f"{path.relative_to(ROOT)}: anchor not found {raw} "
                        f"(in {resolved.relative_to(ROOT)})"
                    )

    print(f"checked {checked} relative link(s) in {len(files)} Markdown file(s)")
    for warning in warnings:
        print(f"WARN {warning}")
    for error in errors:
        print(f"ERROR {error}")
    if errors:
        sys.exit(f"{len(errors)} broken link(s)")
    print("document links OK")


if __name__ == "__main__":
    main()
