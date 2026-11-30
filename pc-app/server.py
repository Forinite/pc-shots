"""PC side: tiny HTTP server that takes a screenshot when the phone asks.

Run:  python server.py [PIN]      (default PIN is 1234)
"""
import secrets
import socket
import sys
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer

import mss
import mss.tools

PORT = 8765
PIN = sys.argv[1] if len(sys.argv) > 1 else "1234"


def local_ip() -> str:
    s = socket.socket(socket.AF_INET, socket.SOCK_DGRAM)
    try:
        s.connect(("8.8.8.8", 80))  # no packets are actually sent
        return s.getsockname()[0]
    except OSError:
        return "127.0.0.1"
    finally:
        s.close()


class Handler(BaseHTTPRequestHandler):
    def _reply(self, code: int, body: bytes = b"", ctype: str = "text/plain"):
        self.send_response(code)
        self.send_header("Content-Type", ctype)
        self.send_header("Content-Length", str(len(body)))
        self.end_headers()
        self.wfile.write(body)

    def do_GET(self):
        if self.path != "/screenshot":
            return self._reply(404, b"Not found")
        sent_pin = self.headers.get("X-Pin", "")
        if not secrets.compare_digest(sent_pin.encode(), PIN.encode()):
            return self._reply(401, b"Wrong PIN")
        try:
            with mss.mss() as sct:
                shot = sct.grab(sct.monitors[1])  # primary monitor
                png = mss.tools.to_png(shot.rgb, shot.size)
        except Exception as e:  # noqa: BLE001
            return self._reply(500, f"Capture failed: {e}".encode())
        print("Screenshot sent to", self.client_address[0])
        self._reply(200, png, "image/png")

    def log_message(self, *args):  # keep console quiet
        pass


if __name__ == "__main__":
    ip = local_ip()
    print("Screenshot server running.")
    print(f"  Address in the phone app: {ip}:{PORT}")
    print(f"  PIN: {PIN}")
    print("  Press Ctrl+C to stop.")
    try:
        ThreadingHTTPServer(("0.0.0.0", PORT), Handler).serve_forever()
    except KeyboardInterrupt:
        print("\nStopped.")
