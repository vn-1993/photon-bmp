#!/usr/bin/env python3
"""Mini proxy Maven local: Gradle pide por HTTP a [::1] y esto descarga el
upstream con requests (que si pasa el proxy de salida) y sirve los bytes."""
import socket
import sys
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer

import requests

UPSTREAMS = {
    "google": "https://dl.google.com/dl/android/maven2/",
    "central": "https://repo.maven.apache.org/maven2/",
    "gplugin": "https://plugins.gradle.org/m2/",
}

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
        url = UPSTREAMS[parts[0]] + parts[1]
        try:
            r = SESSION.get(url, timeout=120, stream=True)
        except Exception as e:
            self.send_error(502, str(e))
            return
        body = r.content if send_body else b""
        self.send_response(r.status_code)
        ctype = r.headers.get("Content-Type", "application/octet-stream")
        self.send_header("Content-Type", ctype)
        self.send_header("Content-Length", str(len(body) if send_body else int(r.headers.get("Content-Length", "0") or "0")))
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
    server = DualStackServer(("::", 8765), Handler)
    print("maven proxy en [::]:8765", flush=True)
    server.serve_forever()
