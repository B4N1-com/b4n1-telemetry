#!/usr/bin/env python3
"""Incident Triage: send failures from two releases and read them back.

Uses the published b4n1-telemetry Python SDK (0.1.4). The SDK starts a local
collector on first use, so the example runs offline with no server setup:

  release v1.4.0  checkout starts, upload fails for 5 tenants, one crash
  release v1.5.0  the same upload failure returns for 2 tenants
  read back       one trace, one grouped issue, releases per deploy and
                  secrets scrubbed at ingest
"""

from __future__ import annotations

import argparse
import json
import time
import traceback
import urllib.parse
import urllib.request
import uuid

import b4n1_telemetry
from b4n1_telemetry import Client


def api(base: str, path: str, **params):
    query = urllib.parse.urlencode(params)
    url = base + path + ("?" + query if query else "")
    with urllib.request.urlopen(url, timeout=10) as resp:
        return json.load(resp)


def send_upload_failure(cid: str, tenant: int, client: Client) -> None:
    client.send(
        level="error",
        message="upload failed for tenant tenant-%d at /tmp/upload-%d/file.zip" % (tenant, tenant),
        module="checkout.upload",
        data={"tenant": "tenant-%d" % tenant, "file": "/tmp/upload-%d/file.zip" % tenant},
        correlation_id=cid,
    )


def run(app: str, bench_events: int) -> dict:
    cid = "req-" + uuid.uuid4().hex[:8]

    t0 = time.perf_counter()
    client = b4n1_telemetry.init(app=app, release="v1.4.0")
    init_seconds = round(time.perf_counter() - t0, 3)
    base = client.url

    t0 = time.perf_counter()
    # One failing request: start -> upload error -> caught error -> crash.
    b4n1_telemetry.capture("checkout started", level="info", module="checkout", correlation_id=cid)
    send_upload_failure(cid, 1, client)
    try:
        raise ConnectionError("payment gateway did not answer in 30s")
    except ConnectionError as exc:
        b4n1_telemetry.capture(
            "%s: %s" % (type(exc).__name__, exc),
            level="error",
            module="checkout.payments",
            backtrace=traceback.format_exception(type(exc), exc, exc.__traceback__),
            correlation_id=cid,
        )
    b4n1_telemetry.capture(
        "checkout crashed: ConnectionError", level="fatal", module="checkout", correlation_id=cid
    )
    # Four more tenants hit the same upload bug on the same release.
    for tenant in range(2, 6):
        send_upload_failure("req-" + uuid.uuid4().hex[:8], tenant, client)
    # A failure with personal data: the collector must scrub it at ingest.
    b4n1_telemetry.capture(
        "login failed for maria@example.com password=hunter2",
        level="error",
        module="auth",
        data={"customer": "maria@example.com"},
        correlation_id="req-" + uuid.uuid4().hex[:8],
    )
    flushed = b4n1_telemetry.flush(5.0)
    stats = client.stats

    # Release v1.5.0 ships, and the upload failure comes back for two tenants.
    next_release = Client(url=base, app=app, release="v1.5.0")
    for tenant in (6, 7):
        send_upload_failure("req-" + uuid.uuid4().hex[:8], tenant, next_release)
    next_flushed = next_release.flush(5.0)
    next_release.shutdown()
    send_seconds = round(time.perf_counter() - t0, 3)

    t0 = time.perf_counter()
    trace = api(base, "/api/v1/trace/" + cid)
    issues = api(base, "/api/v1/issues")
    releases = api(base, "/api/v1/releases")
    events = api(base, "/api/v1/events", app=app, limit=1000)
    read_seconds = round(time.perf_counter() - t0, 3)

    app_issues = [i for i in issues["issues"] if i.get("app") == app]
    upload = [i for i in app_issues if "upload failed" in i.get("message", "")]
    auth = [i for i in app_issues if "login failed" in i.get("message", "")]
    release_counts = {
        r["release"]: r["events"]
        for r in releases["items"]
        if app in r.get("apps", []) and r["release"] in ("v1.4.0", "v1.5.0")
    }
    stored = json.dumps(events["events"])
    auth_events = [
        e["event"] for e in events["events"] if e["event"].get("module") == "auth"
    ]

    bench = {}
    if bench_events > 0:
        bench_client = Client(url=base, app=app, release="bench")
        t0 = time.perf_counter()
        for i in range(bench_events):
            bench_client.send(
                level="warning",
                message="bench synthetic event for job-%d" % i,
                module="bench",
                data={"i": str(i)},
            )
        bench_ok = bench_client.flush(60.0)
        elapsed = time.perf_counter() - t0
        bench = {
            "events": bench_events,
            "flushed": bool(bench_ok),
            "seconds": round(elapsed, 3),
            "events_per_second": round(bench_events / elapsed, 1) if elapsed > 0 else 0.0,
        }
        bench_client.shutdown()

    summary = {
        "app": app,
        "trace_id": cid,
        "trace_count": trace["count"],
        "trace_levels": trace["levels"],
        "trace_order": [
            "%s:%s" % (e["event"].get("module", ""), e["event"].get("level", ""))
            for e in trace["events"]
        ],
        "upload_issues": len(upload),
        "upload_count": upload[0]["count"] if upload else 0,
        "upload_first_release": upload[0].get("first_release", "") if upload else "",
        "upload_last_release": upload[0].get("last_release", "") if upload else "",
        "auth_issue_count": auth[0]["count"] if auth else 0,
        "auth_message": auth[0]["message"] if auth else "",
        "scrubbed_email": bool(auth_events) and "[REDACTED_EMAIL]" in auth_events[0]["message"],
        "scrubbed_password": bool(auth_events) and "[REDACTED_PASSWORD]" in auth_events[0]["message"],
        "raw_email_leaked": "maria@example.com" in stored,
        "raw_password_leaked": "hunter2" in stored,
        "release_events": release_counts,
        "sent": stats["sent"],
        "failed": stats["failed"],
        "dropped": stats["dropped"],
        "flushed": bool(flushed and next_flushed),
        "bench": bench,
        "timings_s": {"init": init_seconds, "send": send_seconds, "read": read_seconds},
    }
    print(json.dumps(summary, indent=2))
    ok = (
        summary["trace_count"] == 4
        and summary["trace_levels"] == {"info": 1, "error": 2, "fatal": 1}
        and summary["upload_issues"] == 1
        and summary["upload_count"] == 7
        and summary["upload_first_release"] == "v1.4.0"
        and summary["upload_last_release"] == "v1.5.0"
        and summary["auth_issue_count"] == 1
        and summary["scrubbed_email"]
        and summary["scrubbed_password"]
        and not summary["raw_email_leaked"]
        and not summary["raw_password_leaked"]
        and summary["release_events"].get("v1.4.0", 0) >= 9
        and summary["release_events"].get("v1.5.0", 0) >= 2
        and summary["flushed"]
        and (not summary["bench"] or summary["bench"].get("flushed", False))
    )
    return 0 if ok else 1


def main() -> int:
    parser = argparse.ArgumentParser(description="Incident Triage telemetry demo")
    parser.add_argument("--app", default="incident-triage")
    parser.add_argument("--bench", type=int, default=100, help="benchmark events (0 = off)")
    args = parser.parse_args()
    return run(args.app, args.bench)


if __name__ == "__main__":
    raise SystemExit(main())
