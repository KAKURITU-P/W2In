#!/usr/bin/env python3
"""Serve the W2IN repository with a mock /__w2in/sdk.js for browser previews.

Usage:
    python verification/preview_server.py [--port 8765] [--root .]

Then open http://localhost:<port>/packages/vn/content/index.html
Query parameters understood by the mock SDK: lang, theme, cursor, scroll,
natural, inertia (for example ?lang=ja&theme=light&cursor=1.5).
"""

from __future__ import annotations

import argparse
import functools
from http.server import SimpleHTTPRequestHandler, ThreadingHTTPServer
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
MOCK_SDK = Path(__file__).resolve().parent / "preview" / "w2in-sdk-mock.js"


class Handler(SimpleHTTPRequestHandler):
    def do_GET(self) -> None:  # noqa: N802 - http.server API
        if self.path.split("?")[0] == "/__w2in/sdk.js":
            body = MOCK_SDK.read_bytes()
            self.send_response(200)
            self.send_header("Content-Type", "application/javascript; charset=utf-8")
            self.send_header("Content-Length", str(len(body)))
            self.send_header("Cache-Control", "no-store")
            self.end_headers()
            self.wfile.write(body)
            return
        super().do_GET()

    def log_message(self, fmt: str, *args: object) -> None:
        print("%s - %s" % (self.address_string(), fmt % args), flush=True)


def main() -> None:
    parser = argparse.ArgumentParser()
    parser.add_argument("--port", type=int, default=8765)
    parser.add_argument("--root", type=Path, default=ROOT)
    args = parser.parse_args()
    handler = functools.partial(Handler, directory=str(args.root))
    server = ThreadingHTTPServer(("127.0.0.1", args.port), handler)
    print(f"preview: http://localhost:{args.port}/ (root {args.root})", flush=True)
    server.serve_forever()


if __name__ == "__main__":
    main()
