# Incident Triage

A small runnable example for **b4n1-telemetry** (0.1.5), the Python SDK for a
telemetry collector you own.

The SDK is a thin wrapper: on first use it downloads the precompiled collector
for the platform from the GitHub release, checks the SHA-256 against
`SHA256SUMS`, starts it on a free local port and caches it. No server setup is
needed, and the example runs offline.

## What the example does

1. Release `v1.4.0` starts a checkout request: an `info` event, an upload error,
   a caught exception with its real traceback and a `fatal` crash, all on one
   correlation id.
2. Four more tenants hit the same upload bug on `v1.4.0`, and one event carries
   an email and a password.
3. Release `v1.5.0` ships and the same upload bug returns for two tenants.
4. The example reads the data back from the collector: one ordered trace, one
   grouped issue (7 events across both releases), releases per deploy and
   scrubbed secrets at ingest.
5. A small benchmark sends 100 events through the SDK and reports
   events per second.

## Install

```bash
python3 -m venv .venv
. .venv/bin/activate
pip install b4n1-telemetry==0.1.5
```

To use the collector asset directly from GitHub, download it with its checksum
file and verify the SHA-256:

```bash
base="https://github.com/B4N1-com/b4n1-telemetry/releases/download/v0.1.5"
curl -fsSL "$base/telemetry-server-linux-amd64" -o telemetry-server-linux-amd64
curl -fsSL "$base/SHA256SUMS" -o SHA256SUMS
grep '  telemetry-server-linux-amd64$' SHA256SUMS > SHA256SUMS.asset
sha256sum -c SHA256SUMS.asset
```

## Run

```bash
python incident_triage.py --app incident-demo --bench 100
```

The last line is a JSON summary with the trace, the issue group, the release
counts, the scrub result and the benchmark number.

## Verify everything live

`verify.sh` creates a clean virtual environment, installs the SDK from PyPI,
downloads the GitHub release asset and checks `SHA256SUMS`, runs the example
with cold and warm caches, and asserts the measured results:

```bash
bash verify.sh
```

Exit code `0` and `ALL_CHECKS_PASSED` mean every check passed.
