# Quick start

## 1. Start the collector

```bash
bash cli.sh telemetry start
bash cli.sh telemetry status
```

Defaults: port `9450`, data directory `/tmp/b4n1-telemetry`. Both are
overridable through `B4N1_TELEMETRY_PORT` and `B4N1_TELEMETRY_DATA`.

## 2. Send an event

With an SDK:

```python
from b4n1_telemetry import init

telemetry = init(url="http://127.0.0.1:9450", app="demo")
telemetry.capture("error", "boom", module="api")
telemetry.flush()
```

From anything that cannot link the crate — a shell hook, a cron job, a CI step:

```bash
telemetry-server capture --app deploy --message "deploy failed" \
    --data step=migrate --correlation-id "deploy-$CI_PIPELINE_ID"
```

Or raw HTTP:

```bash
curl -s http://127.0.0.1:9450/api/v1/events \
    -H 'Content-Type: application/json' \
    -d '[{"v":1,"event":{"timestamp":"2026-01-01T00:00:00Z","app":"demo","level":"error","message":"boom","module":"api"}}]'
```

## 3. Read it back

```bash
bash cli.sh telemetry query --limit 20
bash cli.sh telemetry issues
bash cli.sh telemetry trace <correlation_id>
bash cli.sh telemetry stats
```

## 4. One-click demo

```bash
bash cli.sh telemetry demo
```

`telemetry-server demo` starts an ephemeral collector, ingests five events,
reads them back, groups them, resolves a correlation trace and prints the
measured numbers plus this process's resident memory. Offline and
self-contained: nothing outside the machine is contacted.

## 5. Offline manual

```bash
bash cli.sh telemetry docs --list
bash cli.sh telemetry docs --section query
```

The manual ships inside the binary, so it works on a client machine with no
network and no web portal.
