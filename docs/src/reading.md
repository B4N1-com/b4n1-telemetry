# Reading: query, issues, trace, releases

## `query` — one page of events

`GET /api/v1/events` (or `telemetry-server query`) returns one page with a
continuation cursor:

```
--app NAME --level debug|info|warning|error|fatal
--q TEXT --correlation-id ID --since RFC3339 --until RFC3339
--limit 1..1000 --cursor BYTES
```

`limit` bounds how many stored lines are scanned, not how many match; a page
may contain fewer rows than the limit. `next_cursor` is the byte offset to pass
back. `has_more` says whether the store continues after this page.

```bash
bash cli.sh telemetry query --app svc --level error --limit 20
bash cli.sh telemetry query --q timeout --json
```

## `issues` — grouped by fingerprint

`GET /api/v1/issues` groups a bounded sample (200k events, 5000 groups) by
fingerprint: app, level, normalized message, module and top stack frame.
Volatile numbers and hex ids are collapsed, so `failed to open /tmp/x-1` and
`/tmp/x-2` are one issue. `truncated` and `overflow` are reported instead of
being hidden.

Groups that are still similar are merged:

- **Normalisation** replaces uuid, email, path, long hex, quoted values and
  numbers with placeholders, so one bug in ten tenants is one message.
- **Merge** joins groups with an overlap coefficient ≥ `0.7` **within the same
  app and level** — the same words from another service or another severity is
  a different bug, and merging it away would hide a regression behind a
  warning. The threshold was chosen by measurement: precision 1.00 / recall
  0.72 on the labelled corpus, where Jaccard at 0.8 gave recall 0.24.
- **Merging is deterministic**: the input is sorted before pairing, so the same
  store yields the same groups after a restart.
- The response carries `groups`, `raw_groups`, `merged` and
  `merge.{threshold,pairs,truncated}`; each merged group carries `variants` and
  up to 10 `members`. A merge that swallows everything is visible.

```bash
telemetry-server issues --json | jq '.groups, .raw_groups'
```

## `trace` — one task's whole chain

`GET /api/v1/trace/{correlation_id}` returns every event sharing a correlation
id, ordered by timestamp, with a per-app and per-level summary. Ingest, span,
finding, crash: the chain, not a single stack trace.

```bash
bash cli.sh telemetry trace deploy-1234
```

## `releases` — errors per deploy

Every envelope may carry a `release`. `GET /api/v1/releases` reports events,
distinct issues, apps and first/last seen per release; events without one are
reported as `release: null` — an inventory gap worth seeing, never silently
dropped.

```bash
telemetry-server capture --app svc --message boom --release v1.4.2
B4N1_TELEMETRY_RELEASE=v1.4.2 telemetry-server capture --app svc --message boom
telemetry-server releases
telemetry-server issues --json   # each group: first_release / last_release
```

The SDKs do the same with `init(app="svc", release="v1.4.2")` or the
`B4N1_TELEMETRY_RELEASE` environment variable — what a container exports
anyway.

## `stats` — what the collector is doing

```bash
bash cli.sh telemetry stats --json
```

Counters, byte sizes, retention cap, scrub mode, per-app ingest counters,
`stream_clients`, and `index.enabled` / `index.entries` when the optional index
is on.
