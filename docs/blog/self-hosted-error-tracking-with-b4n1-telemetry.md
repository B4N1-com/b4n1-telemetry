---
title: "Error Tracking on Your Own Disk — b4n1-telemetry"
slug: self-hosted-error-tracking-with-b4n1-telemetry
summary: "b4n1-telemetry is a Python client plus a local collector that stores events on your own disk. A real run sent 5 events with pip install b4n1-telemetry, then read them back: query returned 3 errors (one scrubbed), issues grouped the two identical failures as one with 2 events, trace rebuilt a 3-event request chain, and the one-click demo reported 7 MiB resident."
language: en
author: b4n1
status: published
date_posted: 2026-12-22
tags: [b4n1-telemetry, observability, tracing, privacy, python]
---

# Error Tracking on Your Own Disk

Error tracking usually means shipping your stack traces and user data to someone else's account. `b4n1-telemetry` keeps them: events go to a collector you own, stored on local disk, readable through the same API the clients write to.

```bash
pip install b4n1-telemetry
```

One install. The first time a client is used, it downloads the collector for your platform from the release, checks its SHA-256 against `SHA256SUMS`, starts it on a free local port and caches it. No server setup is needed, and every later call reuses that process. To point at your own collector instead, set `B4N1_TELEMETRY_URL` (and `B4N1_TELEMETRY_TOKEN` if the collector requires one).

## The one-click demo first

The collector carries an offline demo that fills a temporary store, ingests events, reads them back, groups them and resolves a trace — then exits and prints what it measured on your machine.

```bash
base="https://github.com/B4N1-com/b4n1-telemetry/releases/download/v0.1.5"
curl -fsSL "$base/telemetry-server-linux-amd64" -o telemetry-server-linux-amd64
curl -fsSL "$base/SHA256SUMS" -o SHA256SUMS
grep '  telemetry-server-linux-amd64$' SHA256SUMS > SHA256SUMS.asset
sha256sum -c SHA256SUMS.asset
chmod +x telemetry-server-linux-amd64
./telemetry-server-linux-amd64 demo
```

Real output on the test machine:

```text
telemetry-server-linux-amd64: OK
[b4n1-telemetry demo]
server:        http://127.0.0.1:40187 (ephemeral port, temp data dir)
ingested:      7 events in 186.9ms (cold: store created), 1 event warm in 10.0ms
query:         8 rows in 1.8ms
issues:        6 groups over 8 events (7 raw fingerprints)
grouping:      'database timeout' x2 (2 variants, overlap >= 0.7)
trace demo-1:  5 events across 1 apps in 82.6ms
resident:      7 MiB (this process)
retention:     1 MiB cap, no external service
OK
```

No network outside the machine, no account, no external service. Exit code 0 and `OK`.

## Use case: exactly these commands

Copy and paste this whole block into an empty directory. It downloads and verifies the collector, starts it on port 9472 with its own data directory, creates a clean Python environment, installs the client, sends one real event and reads it back with `query`, `issues` and `trace`.

```bash
set -e
base="https://github.com/B4N1-com/b4n1-telemetry/releases/download/v0.1.5"
curl -fsSL "$base/telemetry-server-linux-amd64" -o telemetry-server-linux-amd64
curl -fsSL "$base/SHA256SUMS" -o SHA256SUMS
grep '  telemetry-server-linux-amd64$' SHA256SUMS > SHA256SUMS.asset
sha256sum -c SHA256SUMS.asset
chmod +x telemetry-server-linux-amd64

./telemetry-server-linux-amd64 9472 ./telemetry-data > collector.log 2>&1 &
for i in $(seq 1 40); do (echo > /dev/tcp/127.0.0.1/9472) 2>/dev/null && break; sleep 0.25; done

python3 -m venv .venv
. .venv/bin/activate
pip install -q b4n1-telemetry

cat > incident.py <<'PY'
import b4n1_telemetry

b4n1_telemetry.init(url="http://127.0.0.1:9472", app="checkout", release="v1.4.2")
b4n1_telemetry.capture("payment failed", level="error", module="payments",
                       correlation_id="req-42", data={"order": "order-1001"})
print("flushed", b4n1_telemetry.flush())
PY

python incident.py

export B4N1_TELEMETRY_URL=http://127.0.0.1:9472
./telemetry-server-linux-amd64 query --app checkout --level error --json
./telemetry-server-linux-amd64 issues --json
./telemetry-server-linux-amd64 trace req-42 --json
```

Any free port works: change `9472` in the three places where it appears (collector start, `init(url=...)`, `B4N1_TELEMETRY_URL`).

Real output of that block on the test machine (exit code 0):

```text
telemetry-server-linux-amd64: OK
flushed True
{"bytes":244,"count":1,"events":[{"event":{"app":"checkout","backtrace":[],"breadcrumbs":[],"correlation_id":"req-42","data":{"order":"order-1001"},"level":"error","message":"payment failed","module":"payments","release":"v1.4.2","timestamp":"2026-12-22T18:06:37.811Z"},"v":1}],"has_more":false,"next_cursor":244,"scanned":1,"skipped":0}
{"groups":1,"issues":[{"app":"checkout","count":1,"fingerprint":"593192dec7d143bb","first_release":"v1.4.2","first_seen":"2026-12-22T18:06:37.811Z","last_release":"v1.4.2","last_seen":"2026-12-22T18:06:37.811Z","level":"error","message":"payment failed","module":"payments","normalized":"payment failed","top_frame":""}],"merge":{"pairs":0,"threshold":0.7,"truncated":false},"merged":1,"overflow":0,"raw_groups":1,"scanned":1,"truncated":false}
{"apps":["checkout"],"correlation_id":"req-42","count":1,"events":[{"event":{"app":"checkout","backtrace":[],"breadcrumbs":[],"correlation_id":"req-42","data":{"order":"order-1001"},"level":"error","message":"payment failed","module":"payments","release":"v1.4.2","timestamp":"2026-12-22T18:06:37.811Z"},"v":1}],"levels":{"error":1},"returned":1,"truncated":false}
```

One captured event; `query` found it (`count: 1`, `scanned: 1`); `issues` put it in one group with fingerprint `593192dec7d143bb`; `trace req-42` returned the same event on its correlation chain.

### A broader incident on the same collector

Five events through the same client show the rest: scrubbing, grouping, a fatal with backtrace, and per-release counts.

```python
import b4n1_telemetry

b4n1_telemetry.init(url="http://127.0.0.1:9472", app="checkout", release="v1.4.2")
b4n1_telemetry.capture("checkout started", level="info", module="checkout",
                       correlation_id="req-42", data={"order": "order-1001"})
b4n1_telemetry.capture("payment failed", level="error", module="payments",
                       correlation_id="req-42", data={"order": "order-1001", "gateway": "card"})
b4n1_telemetry.capture("payment failed", level="error", module="payments",
                       correlation_id="req-43", data={"order": "order-1002", "gateway": "card"})
b4n1_telemetry.capture("crash on upload", level="fatal", module="upload",
                       correlation_id="req-42",
                       backtrace=["at upload (/app/upload.py:42)",
                                  "at handler (/app/http.py:18)"])
b4n1_telemetry.capture("login failed for alice@example.com password=supersecret",
                       level="error", module="auth", correlation_id="req-44")
print("flushed", b4n1_telemetry.flush())
```

`query --app checkout --level error --json` then returned `count: 3`, `scanned: 5`:

```json
{"count": 3, "has_more": false, "next_cursor": 1341, "scanned": 5, "skipped": 0, "events": [
  {"event": {"level": "error", "module": "payments", "message": "payment failed", "correlation_id": "req-42", "release": "v1.4.2"}},
  {"event": {"level": "error", "module": "payments", "message": "payment failed", "correlation_id": "req-43", "release": "v1.4.2"}},
  {"event": {"level": "error", "module": "auth", "message": "login failed for [REDACTED_EMAIL] password=[REDACTED_PASSWORD] [fp=f75778f7 len=11]", "correlation_id": "req-44", "release": "v1.4.2"}}
]}
```

The auth event shows `[REDACTED_EMAIL]` and `[REDACTED_PASSWORD]`: scrubbing happens at ingest, so what is filtered before storage cannot leak later. `query --q payment --json` returned `count: 2` — the two payment events, with their order ids intact.

## Grouping, the request chain and deploys

**Grouped issues.** `./telemetry-server-linux-amd64 issues --json` on the same store returned `groups: 4` over 5 events:

```json
{"groups": 4, "issues": [
  {"fingerprint": "593192dec7d143bb", "count": 2, "level": "error", "module": "payments",
   "message": "payment failed", "first_release": "v1.4.2", "last_release": "v1.4.2"},
  {"fingerprint": "5010190be44e2b70", "count": 1, "level": "error", "module": "auth",
   "message": "login failed for [REDACTED_EMAIL] password=[REDACTED_PASSWORD] [fp=f75778f7 len=11]",
   "normalized": "login failed for [REDACTED_EMAIL] password=[REDACTED_PASSWORD] [fp=<hex> len=#]"},
  {"fingerprint": "633d68b172e7b21a", "count": 1, "level": "fatal", "module": "upload",
   "message": "crash on upload", "top_frame": "at upload (/app/upload.py:42)"},
  {"fingerprint": "01b27a51ac5dc3e7", "count": 1, "level": "info", "module": "checkout",
   "message": "checkout started"}
], "merge": {"pairs": 1, "threshold": 0.7, "truncated": false}, "merged": 4,
   "raw_groups": 4, "scanned": 5, "truncated": false}
```

The two identical failures from different requests collapsed into **one issue with count 2**. The auth message kept its fingerprint suffix because volatile parts (`<hex>`, `#`) are normalised before grouping.

**One request, the whole chain.** `./telemetry-server-linux-amd64 trace req-42 --json` returned `count: 3`, `levels: {"info": 1, "error": 1, "fatal": 1}` in order: `checkout started` → `payment failed` → `crash on upload` with the two backtrace frames. Ingest, error and crash, connected by one correlation id.

**Per deploy.** `releases --json` returned `{"releases": 1, "items": [{"release": "v1.4.2", "events": 5, "issues": 4}]}`.

**What the collector is doing.** `stats --json` returned `stored: 5`, `scrub: "standard"`, `bytes: 1341`, `apps: [{"app": "checkout", "kept": 5, "rejected": 0}]` and the retention cap of 64 MiB.

## Why it is better

- **Durable queue on disk.** Events are written to the local store before they are acknowledged; a restart does not lose the batch you thought you sent.
- **Real backtraces.** Frames are captured in-process, not reconstructed from log lines.
- **Privacy by position.** Scrubbing runs at ingest, before anything lands on disk.
- **Small footprint.** The demo measured 7 MiB resident for the collector process; a full run of 10,000 events measured 17 MiB resident. The store compacts to the byte cap you set.
- **Grouping backed by numbers.** Normalisation plus a similarity merge inside the same app and level; on the labelled corpus it measured precision 1.00 and recall 0.72, pinned by the test suite.
- **You do not deploy the collector by hand.** The client fetches, verifies and starts it; a single binary has no runtime dependency, no database server and no message broker.
- **Seven SDKs, one wire contract.** Python, JavaScript, .NET, Ruby, PHP, Go and Java all post the same JSON batch to `POST /api/v1/events`, so one collector serves them all.

## How to check it yourself

1. Copy the `set -e` block from [Use case](#use-case-exactly-these-commands) into an empty directory; it must print `telemetry-server-linux-amd64: OK` and `flushed True`, and exit 0.
2. Check the three JSON answers: `count: 1` from `query`, one issue with `count: 1` from `issues`, and one event from `trace req-42`.
3. Optional: run `./telemetry-server-linux-amd64 demo`; expect `OK` and exit code 0.

Useful extras: `./telemetry-server-linux-amd64 docs --list` prints the offline manual, `tail --follow` streams events live, and `mcp` speaks JSON-RPC over stdio so an agent reads the same data.

The full manual is at [b4n1-com.github.io/b4n1-telemetry](https://b4n1-com.github.io/b4n1-telemetry/).

## License

Business Source License 1.1 (BUSL-1.1) plus an EULA for the collector binary. Free for development, evaluation, personal projects and organizations under USD 100K annual revenue; terms at [b4n1.com/licensing](https://b4n1.com/licensing).
