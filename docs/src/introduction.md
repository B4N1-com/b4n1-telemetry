# b4n1-telemetry

Telemetry you own. Events are appended to a local JSONL store, scrubbed at
ingest — before bytes reach disk — and read back through a bounded cursor API.
One portable binary: no Docker, no Postgres, no Kafka, no SaaS.

## What it is

- **A collector** (`telemetry-server`) that accepts batches on
  `POST /api/v1/events` and answers reads on the same HTTP surface.
- **Seven thin SDKs** (Python, JavaScript, .NET, Ruby, PHP, Go, Java) that speak
  one wire format. A fix in the format reaches all of them at once.
- **A CLI** over the same store: `query`, `issues`, `trace`, `releases`,
  `stats`, `tail`, `purge`, `capture`, plus an offline `demo` and `docs`.
- **Agents can query it**: `telemetry-server mcp` speaks JSON-RPC 2.0 over
  stdio, so an MCP client reads real errors instead of shelling out.

## What it is not

- Not a metrics time-series database. It stores events (log-shaped) with a
  level, an app, a module, a message, structured `data` and a backtrace.
- Not a hosted product. The data directory is yours; nothing leaves the machine
  unless you configure a webhook or forward it yourself.
- Not a replacement for a log file on the same volume: the store is capped
  (64 MiB by default) and compacts on a line boundary.

## Why one binary

The capability that matters is *reading the failure back*. A collector you can
query with the same binary that ingested — and that runs from a single file
with zero runtime dependencies — is what makes it usable on a small machine, on
a client install, or in front of an app that cannot carry a stack of services.

Paid tiers add `alerts` (webhooks) and `export`. The observability core
(`serve`, ingest, `query`, `issues`, `trace`, `stats`, `tail`, `purge`, `demo`,
`docs`, the TUI) is community and needs no key.
