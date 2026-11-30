# Operations

## Environment

| Variable | Default | Meaning |
|---|---|---|
| `B4N1_TELEMETRY_PORT` | `9450` | collector port |
| `B4N1_TELEMETRY_DATA` | `/tmp/b4n1-telemetry` | data directory |
| `B4N1_TELEMETRY_MAX_BYTES` | 64 MiB | retention cap |
| `B4N1_TELEMETRY_TOKEN` | — | admin token |
| `B4N1_TELEMETRY_VAULT` / `B4N1_TELEMETRY_SECRET_KEY` | — | admin token from a vault |
| `B4N1_TELEMETRY_SCRUB` | `on` | `on` / `strict` / `off` |
| `B4N1_TELEMETRY_FSYNC` | `always` | `always` / `none` |
| `B4N1_TELEMETRY_WEBHOOK` | — | paid alert channel |
| `B4N1_TELEMETRY_RATE_EVENTS`, `_RATE_BYTES`, `_SAMPLE` | `0` | default per-app quotas |
| `B4N1_TELEMETRY_MAX_EVENT_BYTES` | `65536` | envelope cap |
| `B4N1_TELEMETRY_MAX_FIELD_BYTES` | `8192` | per-field cap |
| `B4N1_TELEMETRY_STREAM_CLIENTS` | `16` | concurrent SSE readers |
| `B4N1_TELEMETRY_INDEX` | off | embedded `b4n1-db` index |
| `B4N1_TELEMETRY_LICENSE_KEY` / `_SECRET` | — | paid tier |

Producer side (in the SDKs): `B4N1_TELEMETRY_{ENABLED,URL,TOKEN,LOG_DIR,RELEASE}`.
An `ENABLED` value other than `true`/`false`/`1`/`0` is a startup error.

## `bench` — where the time goes

```bash
telemetry-server bench [--events N] [--json]   # default 200 000, offline
```

Fills a throwaway store, then times the same functions the server uses: `tail`
(`page(0,50)`), a filtered `query` (scan + parse + match) and `issues` (scan +
fingerprint grouping). It prints store size, RSS, the host load average and the
split between generating events and appending them — a slow number on a
contended box is the box, and the output says so.

Measured on a small machine, 100 000 events / 20.3 MiB (load ≈16): tail
0.3 ms, query 35 ms, issues 0.6 s. Both `query` and `issues` scan the whole
store, so they grow linearly.

## Optional index (`b4n1-db`)

```bash
cargo build --release --features tui,db-index
B4N1_TELEMETRY_INDEX=on telemetry-server 9450 /var/lib/telemetry
```

Exact lookups — a trace by `correlation_id`, events by `fingerprint` — are
answered from an embedded index instead of scanning the JSONL. It is opt-in
because it is not free: with 20 000 events, trace latency goes 224 ms → 9.4 ms,
but ingest goes 11.0 s → 47.5 s, RSS 4.5 MiB → 56 MiB and the binary
2.6 MB → 3.6 MB. Below ~1M events the scan is the better default.

## MCP

```bash
telemetry-server mcp [--url URL] [--token TOKEN]
```

JSON-RPC 2.0 over stdio, one object per line:

```json
{"jsonrpc":"2.0","id":1,"method":"initialize","params":{}}
{"jsonrpc":"2.0","id":2,"method":"tools/list"}
{"jsonrpc":"2.0","id":3,"method":"tools/call","params":{"name":"issues","arguments":{}}}
```

Tools: `issues`, `query`, `stats`, `trace` (`correlation_id` required) and
`releases`. Notifications get no answer, `initialize`/`ping` work offline, and a
failing call is a **tool** error (`isError: true`) so the bridge keeps
answering. Nothing is cached: every call is the collector's answer.

`bash cli.sh mcp install` registers `b4n1-telemetry` for every detected agent
config.

## TUI

`telemetry-tui` is a separate binary and a pure client: it reads the same HTTP
API, never opens the store and never mutates anything.

```
telemetry-tui [--url http://HOST:PORT] [--token TOKEN]
```

Three panes: issue groups, the events of the selected issue, the causal chain
of the selected event. `j`/`k` move, `tab` switches pane, `enter` drills,
`r` reloads, `q` quits; the mouse selects rows and focuses panes. Read-only on
purpose: `purge` stays an admin CLI verb, never a key next to `q`.

## Exit codes

`0` ok · `1` runtime failure (transport, storage, bind) · `2` usage error.
