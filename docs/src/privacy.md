# Privacy and retention

## Scrubbing happens at ingest

Every event is scrubbed **before bytes reach disk**: message, `data`, backtrace
lines and breadcrumb messages. A client can be old, foreign or simply forget to
scrub; the collector cannot.

```
B4N1_TELEMETRY_SCRUB=on        default: structured secrets + provider tokens
B4N1_TELEMETRY_SCRUB=strict    also long digit runs (national IDs, accounts)
B4N1_TELEMETRY_SCRUB=off       store verbatim (explicit opt-out)
```

Redacted: emails, cards, `password=`, bearer tokens, API keys, AWS keys,
GitHub/Slack/provider tokens, JWTs, PEM private-key headers, `*_KEY=...`
assignments and high-entropy blobs. Placeholders are typed
(`[REDACTED_EMAIL]`, `[REDACTED_JWT]`, …) so a consumer knows what was removed.
Long lowercase hex digests (commit SHAs) and UUIDs are left readable on
purpose: redacting them would make every error line useless.

An unknown mode is a startup error — never a silent downgrade to `off`.
`GET /api/v1/stats` reports the active mode (`standard`/`strict`/`off`).

## PII families

Emails, credit cards (**Luhn-validated**, so a 16-digit order id survives),
Spanish DNI/NIF, IBANs and phone numbers. Overlapping matches keep the longest
span, so a DNI that also looks like a short phone is reported as a DNI. IPv4
addresses are redacted **only in `strict`**: the peer address is the most
useful signal in a network error. Dates and `12:34:56` timestamps are never
classified as phones.

## What survives (debuggability contract)

The variable/field name, the placeholder type, the value length, and a stable
fingerprint of the value:

```
DB_TOKEN=[REDACTED_CREDENTIAL fp=3f2a1c9d len=42]
```

Same value → same fingerprint, so two events can be compared without either
carrying the secret; the value itself never reaches disk. Redacting the name
too would leave an event that says something was wrong but not where.

## Retention

The store is capped by `B4N1_TELEMETRY_MAX_BYTES` (default 64 MiB). Retention
runs after each successful write and on `POST /api/v1/purge`; compaction always
cuts on a line boundary, so no event is ever truncated in half. A bad value
panics at startup instead of silently disabling the cap.

```bash
bash cli.sh telemetry purge     # apply retention now
bash cli.sh telemetry stats     # counters + bytes + the active cap
```

## Durability

`B4N1_TELEMETRY_FSYNC=always|none` (default `always`): `none` keeps bytes in
the page cache — it survives a process crash, not a power cut — and removes the
per-batch `fsync`. An invalid value aborts startup.
