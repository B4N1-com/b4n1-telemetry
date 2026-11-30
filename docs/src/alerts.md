# Alerts

Alerter v1 fired on "any fatal" and "any new fingerprint" — a rule nobody can
tune: one noisy deploy either floods the channel or teaches everybody to ignore
it. Rules are now data, in `<data-dir>/alerts.json`:

```json
{
  "cooldown_sec": 300,
  "channels": ["sink"],
  "rules": [
    { "name": "fatal", "on": "fatal" },
    { "name": "new-issue", "on": "new_issue" },
    { "name": "burst", "on": "threshold", "count": 50, "window_sec": 60 },
    { "name": "burn", "on": "rate", "count": 20, "ratio": 0.5, "window_sec": 60 }
  ]
}
```

- `fatal` — any event at level `fatal`.
- `new_issue` — the first time a fingerprint is seen.
- `threshold` — `count` events inside `window_sec`.
- `rate` — `count` events inside `window_sec` of which `ratio` are error/fatal.

**One page per issue per `cooldown`, across rules.** A brand-new fatal matches
both `fatal` and `new_issue`; that is one alert, not two, and ten thousand
identical requests are one alert, not ten thousand. A *different* fingerprint
is never silenced by the first.

## Channels

- **`sink`** (default) appends one JSON line to `<data-dir>/alerts.jsonl`,
  rotated at 1 MiB. Inspectable and testable without a network, and it is what
  `telemetry-server alerts` reads.
- **`webhook`** POSTs the same payload. It is the paid channel: configuring
  `B4N1_TELEMETRY_WEBHOOK` without the `alerts` entitlement refuses to start.

```bash
bash cli.sh telemetry alerts --limit 20
```

A malformed `alerts.json` stops the collector naming the offending rule —
alerting on a threshold nobody declared is worse than not booting. A missing
file means the two defaults above, so adding the collector to an app needs no
configuration to alert at all.

A webhook delivery failure is logged and never blocks ingestion: losing an
alert is bad, losing the event is worse.
