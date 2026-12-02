"""FastAPI entrypoint (for Cloud Run / uvicorn) + stdlib HTTP fallback runner."""

from __future__ import annotations

import json
import os
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer
from typing import Any, Optional

from .config import BridgeSettings
from .service import AnikaGoogleBridgeService

_bridge_singleton: Optional[AnikaGoogleBridgeService] = None


def get_bridge_service() -> AnikaGoogleBridgeService:
    global _bridge_singleton
    if _bridge_singleton is None:
        _bridge_singleton = AnikaGoogleBridgeService(settings=BridgeSettings.from_env())
    return _bridge_singleton


def create_fastapi_app(service: Optional[AnikaGoogleBridgeService] = None):
    """Builds the FastAPI ASGI app for Google Cloud Run (`uvicorn app.main:app`)."""
    from fastapi import FastAPI, Request
    from fastapi.responses import JSONResponse

    bridge = service or get_bridge_service()
    api = FastAPI(
        title="ANIKA Google Bridge",
        version=bridge.settings.version,
        description="Shared backend integration and authorization layer for IP-LIQUIDATOR, Garcia Sounds, and ANIKA Android.",
    )

    @api.api_route("/{full_path:path}", methods=["GET", "POST"])
    async def dispatch_bridge(request: Request, full_path: str):
        body_dict: dict[str, Any] = {}
        if request.method == "POST":
            raw = await request.body()
            if raw:
                try:
                    body_dict = json.loads(raw.decode("utf-8"))
                except Exception:
                    return JSONResponse(status_code=400, content={"error": "Malformed JSON payload."})
        status, content = bridge.handle_request(
            method=request.method,
            path="/" + full_path,
            headers=dict(request.headers),
            body=body_dict,
        )
        return JSONResponse(status_code=status, content=content)

    return api


try:  # pragma: no cover - exposed for `uvicorn app.main:app` on Cloud Run
    app = create_fastapi_app()
except ImportError:
    app = None


def run_stdlib_server(host: str = "0.0.0.0", port: int = 8080, service: Optional[AnikaGoogleBridgeService] = None) -> None:
    """Zero-dependency HTTP runner compatible with local dev or Python 3.11 container."""
    bridge = service or get_bridge_service()

    class _Handler(BaseHTTPRequestHandler):
        def _send(self, code: int, payload: dict[str, Any]) -> None:
            raw = json.dumps(payload).encode("utf-8")
            self.send_response(code)
            self.send_header("Content-Type", "application/json; charset=utf-8")
            self.send_header("Content-Length", str(len(raw)))
            self.end_headers()
            self.wfile.write(raw)

        def do_GET(self) -> None:
            code, payload = bridge.handle_request("GET", self.path, headers=dict(self.headers))
            self._send(code, payload)

        def do_POST(self) -> None:
            length = int(self.headers.get("Content-Length", "0"))
            raw = self.rfile.read(length) if length > 0 else b"{}"
            try:
                body = json.loads(raw.decode("utf-8"))
            except Exception:
                self._send(400, {"error": "Malformed JSON payload."})
                return
            code, payload = bridge.handle_request("POST", self.path, headers=dict(self.headers), body=body)
            self._send(code, payload)

    server = ThreadingHTTPServer((host, port), _Handler)
    server.serve_forever()


if __name__ == "__main__":  # pragma: no cover
    port = int(os.environ.get("PORT", "8080"))
    if app is not None:
        import uvicorn  # type: ignore

        uvicorn.run(app, host="0.0.0.0", port=port)
    else:
        run_stdlib_server(port=port)
