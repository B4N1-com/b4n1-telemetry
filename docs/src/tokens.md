# Tokens and read scoping

One shared token makes every reporter a reader of everything. A per-app token
is bound to one app id: it may only report as that app, and its reads are
scoped to it.

```bash
export B4N1_TELEMETRY_DATA=/var/lib/b4n1-telemetry
telemetry-server tokens create svc-api --label ci      # plaintext printed ONCE
telemetry-server tokens list [--json]                  # ids + apps, hashes only
telemetry-server tokens revoke tok_1a2b3c4d            # dead immediately
```

The collector resolves one scope per request, before any handler runs:

| Caller | May do | Refusal |
|---|---|---|
| app token | `POST /events` for **its own app** | 403 `urn:b4n1:error:app-mismatch` |
| app token | `GET /events` (own app forced), `GET /issues`, `GET /releases`, `GET /trace/<id>` | 403 `urn:b4n1:error:cross-app-read` |
| app token | — | 403 `urn:b4n1:error:admin-required` for `stats`, `purge` |
| admin token (`B4N1_TELEMETRY_TOKEN`) | everything, whole fleet | — |

- **Only the SHA-256 is stored** (`tokens.json`, mode 0600). A stolen file
  hands over no working credential.
- **No anonymous admin:** once `tokens.json` has entries, a request without a
  valid token is a 401 — the old "no token = open" behaviour is gone.
- **Traces stay opaque:** another app's trace answers exactly like a missing one
  (404), so a 403 cannot confirm that a correlation id exists.
- **A broken token file stops the collector** instead of starting with every
  credential dropped.
- The stream is scoped the same way.

## The admin token from a vault

The admin token is the one credential an operator may need to *read*, so it can
live in a `b4n1-secrets` vault instead of a `.env`:

```bash
telemetry-server 9450 /var/lib/b4n1-telemetry \
    --vault /srv/.secrets --secret-key telemetry/ADMIN_TOKEN
```

or through the environment: `B4N1_TELEMETRY_VAULT` +
`B4N1_TELEMETRY_SECRET_KEY`. The plaintext is resolved once at startup, in RAM,
and the token never appears in argv or in the child environment.

- **One source only.** Vault configured **and** `B4N1_TELEMETRY_TOKEN` set is
  refused (`urn:b4n1:error:conflicting-secret-sources`): ranking them silently
  would leave the ignored one looking enforced.
- **Half a vault is an error** (`incomplete-vault-config`), never a guess at
  the missing half.
- **Typed startup failures** — `secrets:locked`, `secrets:key-not-found`,
  `vault-empty`, `vault-unavailable` — all exit non-zero before binding.
- **Positional token refused.** `telemetry-server 9450 DIR TOKEN` used to work;
  argv is readable through `/proc/<pid>/cmdline`, so it now fails with
  `urn:b4n1:error:token-in-argv`.
- **A locked vault cannot restart unattended.** That is the honest trade: a
  service that must come back alone after a reboot keeps its credential in its
  own env file (`B4N1_TELEMETRY_TOKEN`) and uses the vault for operator
  credentials. Pick per deployment, never both.
- Per-app tokens are **not** vault material: only their hash is persisted, and
  a hash is not a secret to retrieve.
