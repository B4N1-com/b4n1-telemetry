# Ingest

## The wire format

`POST /api/v1/events` accepts a JSON **array** of v1 envelopes:

```json
[{"v":1,"event":{"timestamp":"2026-01-01T00:00:00Z","app":"svc","level":"error","message":"db down","module":"db"}}]
```

- `v` is the envelope version. An unknown version is rejected, never guessed.
- `release` is optional (git sha, version tag, image tag) and omitted from the
  wire when unset, so older clients keep working.
- Rejections are typed `4xx` with
  `urn:b4n1:error:{malformed,unsupported-version,not-an-object,missing-event,empty-batch}`.
  A `500` is never a valid answer from this server.

## `capture` — one-shot ingest

```bash
telemetry-server capture --app A --message TEXT [--level L] [--module M] \
    [--correlation-id ID] [--release R] [--data k=v]... [--backtrace LINE]...
```

For anything that cannot link a crate: shell hooks, cron, CI steps, foreign
binaries. Exit `0` when the collector accepted the event, `1` on
transport/rejection, `2` on usage (missing `--app`/`--message`, unknown level,
malformed `--data`). The level defaults to `error`, because that is what a
capture hook is for.

```bash
./deploy.sh || telemetry-server capture --app deploy --message "deploy failed" \
    --data step=migrate --correlation-id "deploy-$CI_PIPELINE_ID"
```

## Size caps

A document is not an event.

```bash
B4N1_TELEMETRY_MAX_EVENT_BYTES=65536   # default; larger envelope => 413
B4N1_TELEMETRY_MAX_FIELD_BYTES=8192    # default; larger message/data => truncated
```

An oversized envelope is rejected with `urn:b4n1:error:event-too-large` (the
body names the actual size and the cap); a field past the cap is cut and marked
`…[truncated]`. Both are reported by `stats`.

## Per-app quotas

One runaway service must not fill the store or starve the others. Quotas are
per app, both optional, and live in `<data-dir>/quotas.json`:

```json
{
  "default": { "events_per_sec": 200, "bytes_per_sec": 262144, "sample": 1.0 },
  "apps": {
    "noisy-frontend": { "events_per_sec": 50, "sample": 0.25 }
  }
}
```

Env defaults for every app without an override:
`B4N1_TELEMETRY_RATE_EVENTS`, `B4N1_TELEMETRY_RATE_BYTES`,
`B4N1_TELEMETRY_SAMPLE`. `0` means unmetered, which is the default: adding the
collector to a new app never starts by dropping its events.

- **Over the limit → 429**, `Retry-After: <seconds>` and
  `urn:b4n1:error:rate-limited`. The whole batch is refused and **nothing is
  stored**, so a client never has to guess which half landed.
- **Buckets are per app, not per fleet.** A flooding app exhausts its own
  bucket and leaves a quiet one untouched.
- **Sampling is a deterministic stride** (every 1/ratio-th event), not random:
  the same input gives the same decision twice, and the response reports
  `sampled` so a client can tell "accepted" from "accepted and thinned".
- **A sampled-out event is not charged** to the bucket, so lowering the ratio
  raises throughput instead of hitting the same 429.
- **A malformed `quotas.json` stops the collector**, naming the field. Running
  unmetered because of a typo is the failure mode this avoids.
- `/api/v1/stats` reports
  `apps[] = {app, seen, kept, sampled, rejected, events_per_sec, bytes_per_sec, sample}`,
  so an operator sees who floods without grepping logs.
