# Examples — b4n1-telemetry

Runnable examples that use the published Python SDK and a local collector.
Every example runs offline and ships a live verification script.

## Incident Triage

[`incident-triage/`](incident-triage/) sends failures from two releases through
the SDK, then reads them back: one ordered trace, one grouped issue across
releases, secrets scrubbed at ingest and a small ingest benchmark.

```bash
cd incident-triage
bash verify.sh
```

See [`incident-triage/README.md`](incident-triage/README.md) for the full
commands.
