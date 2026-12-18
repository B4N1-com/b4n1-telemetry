"""_local_server — el CUADERNO, arrancado por el cliente la primera vez.

El paquete publicado es la pluma: manda eventos por HTTP. El cuaderno es el
colector (`telemetry-server`), que viaja como asset del release. Sin cuaderno,
la pluma escribe en el aire y los eventos se pierden — eso era publicar media
herramienta.

Este modulo cierra el circulo sin que el usuario despliegue nada:

1. resuelve el colector (``_resolve``: lo descarga del release, verifica su
   SHA-256 y lo cachea; ``B4N1_TELEMETRY_SERVER_BIN`` es la puerta offline).
2. elige un puerto libre y un directorio de datos bajo el cache.
3. lo arranca desprendido (``setsid``) y **espera** a que conteste antes de
   devolver la URL: un colector que no escucha no es un colector.
4. deja un fichero de estado para no arrancar un segundo proceso si el primero
   sigue vivo.

Se apaga con ``B4N1_TELEMETRY_LOCAL_SERVER=0`` (por ejemplo en un contenedor
que ya tiene su propio colector y pasa ``B4N1_TELEMETRY_URL``).
"""

from __future__ import annotations

import json
import os
import socket
import subprocess
import sys
import time
import urllib.request
from pathlib import Path
from typing import Optional

DISABLE_ENV = "B4N1_TELEMETRY_LOCAL_SERVER"
BIN_ENV = "B4N1_TELEMETRY_SERVER_BIN"
STATE_NAME = "local-server.json"
READY_TIMEOUT = float(os.environ.get("B4N1_TELEMETRY_READY_TIMEOUT", "25"))


def enabled() -> bool:
    raw = os.environ.get(DISABLE_ENV, "").strip().lower()
    return raw not in {"0", "off", "false", "no"}


def _state_file() -> Path:
    from ._resolve import cache_root
    root = cache_root()
    root.mkdir(parents=True, exist_ok=True)
    return root / STATE_NAME


def _alive(pid: int, url: str) -> bool:
    try:
        os.kill(pid, 0)
    except OSError:
        return False
    return _answers(url)


def _answers(url: str) -> bool:
    try:
        with urllib.request.urlopen(url + "/api/v1/stats", timeout=1.5) as r:
            return r.status == 200
    except Exception:
        return False


def _free_port() -> int:
    with socket.socket(socket.AF_INET, socket.SOCK_STREAM) as s:
        s.bind(("127.0.0.1", 0))
        return int(s.getsockname()[1])


def _binary() -> str:
    override = os.environ.get(BIN_ENV, "").strip()
    if override:
        if not os.path.isfile(override):
            raise RuntimeError(
                "%s=%s no existe: es la puerta offline y no cae a otra ruta" % (BIN_ENV, override)
            )
        return override
    from . import __version__ as _v
    from ._resolve import resolve
    return resolve(_v)


def ensure_local_collector() -> Optional[str]:
    """URL del colector local, arrancandolo la primera vez. None si esta apagado."""
    if not enabled():
        return None

    state = _state_file()
    if state.exists():
        try:
            data = json.loads(state.read_text(encoding="utf-8"))
            pid, url = int(data.get("pid", 0)), str(data.get("url", ""))
        except Exception:
            pid, url = 0, ""
        if pid and url and _alive(pid, url):
            return url

    binary = _binary()
    port = _free_port()
    url = "http://127.0.0.1:%d" % port
    data_dir = state.parent / "data"
    data_dir.mkdir(parents=True, exist_ok=True)
    log = open(state.parent / "collector.log", "ab", buffering=0)
    kwargs = {}
    if os.name == "posix":  # el colector sobrevive a la salida del cliente
        kwargs["start_new_session"] = True
    proc = subprocess.Popen(
        [binary, str(port), str(data_dir)],
        stdout=log, stderr=log, stdin=subprocess.DEVNULL,
        **kwargs,
    )

    deadline = time.time() + READY_TIMEOUT
    while time.time() < deadline:
        if _answers(url):
            state.write_text(
                json.dumps({"pid": proc.pid, "url": url, "binary": binary}), encoding="utf-8"
            )
            return url
        if proc.poll() is not None:
            raise RuntimeError(
                "el colector murio al arrancar (rc=%s); mira %s"
                % (proc.returncode, state.parent / "collector.log")
            )
        time.sleep(0.2)

    proc.terminate()
    raise RuntimeError(
        "el colector no contesto en %.0fs (%s); mira %s"
        % (READY_TIMEOUT, url, state.parent / "collector.log")
    )
