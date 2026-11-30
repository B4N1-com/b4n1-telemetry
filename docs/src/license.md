# License

`telemetry-server license [--key KEY] [--json]` reports the current tier.

The observability core is **community** and needs no key: `serve`, ingest,
`query`, `issues`, `trace`, `stats`, `tail`, `purge`, `demo`, `docs` and the
TUI. Paid tiers add `alerts` (webhooks) and `export`.

```bash
B4N1_TELEMETRY_LICENSE_KEY      customer key (client side)
B4N1_TELEMETRY_LICENSE_SECRET   issuer signing secret (release/server side)
```

A key without a configured secret is rejected loudly — the binary never
pretends to have verified something. `--licenses` (third-party notices) stays
keyless: the legal surface is never gated by the commercial one.

The SDKs in the registries are distributed under **BUSL-1.1**; the bundled
binary carries its own **EULA**. Both files ship with the package.
