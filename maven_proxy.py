#!/usr/bin/env python3
"""Mini proxy Maven local: Gradle pide por HTTP a [::1] y esto descarga el
upstream con requests (que si pasa el proxy de salida) y sirve los bytes."""
import re
import socket
import sys
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer

import requests

UPSTREAMS = {
    "google": "https://dl.google.com/dl/android/maven2/",
    "central": "https://repo.maven.apache.org/maven2/",
    "gplugin": "https://plugins.gradle.org/m2/",
}

ALLOWED_CONTENT_TYPES = {
    "application/java-archive": "application/java-archive",
    "application/xml": "application/xml",
    "text/xml": "text/xml",
    "application/json": "application/json",
    "text/plain": "text/plain",
    "application/octet-stream": "application/octet-stream",
}

_SAFE_PATH_RE = re.compile(r"^[A-Za-z0-9._/+=-]+$")

SESSION = requests.Session()


class Handler(BaseHTTPRequestHandler):
    protocol_version = "HTTP/1.1"

    def log_message(self, fmt, *args):
        sys.stderr.write("%s - %s\n" % (self.address_string(), fmt % args))
        sys.stderr.flush()

    def _handle(self, send_body):
        parts = self.path.lstrip("/").split("/", 1)
        if len(parts) != 2 or parts[0] not in UPSTREAMS:
            self.send_error(404, "unknown repo")
            return
        artifact_path = parts[1]
        if (
            not artifact_path
            or ".." in artifact_path
            or "//" in artifact_path
            or not _SAFE_PATH_RE.fullmatch(artifact_path)
        ):
            self.send_error(400, "invalid artifact path")
            return
        url = UPSTREAMS[parts[0]] + artifact_path
        try:
            r = SESSION.get(url, timeout=120, stream=True)
        except Exception:
            self.send_error(502, "upstream request failed")
            return
        body = r.content if send_body else b""
        self.send_response(r.status_code)
        raw_ctype = r.headers.get("Content-Type", "").split(";", 1)[0].strip().lower()
        safe_ctype = ALLOWED_CONTENT_TYPES.get(raw_ctype, "application/octet-stream")
        self.send_header("Content-Type", safe_ctype)
        if send_body:
            content_length = len(body)
        else:
            try:
                content_length = max(0, int(r.headers.get("Content-Length", "0") or "0"))
            except ValueError:
                content_length = 0
        self.send_header("Content-Length", str(content_length))
        self.end_headers()
        if send_body:
            self.wfile.write(body)

    def do_GET(self):
        self._handle(True)

    def do_HEAD(self):
        self._handle(False)


class DualStackServer(ThreadingHTTPServer):
    address_family = socket.AF_INET6
    daemon_threads = True

    def server_bind(self):
        self.socket.setsockopt(socket.IPPROTO_IPV6, socket.IPV6_V6ONLY, 0)
        super().server_bind()


if __name__ == "__main__":
    server = DualStackServer(("::1", 8765), Handler)
    print("maven proxy en [::1]:8765", flush=True)
    server.serve_forever()
