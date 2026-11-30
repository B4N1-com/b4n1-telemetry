# Install

## The collector

The collector is the `telemetry-server` binary. Build it from the crate or use
a release artifact:

```bash
bash cli.sh telemetry build     # release binary
bash cli.sh telemetry start     # collector on :9450
bash cli.sh telemetry status    # pid, port, /health
bash cli.sh telemetry stop
```

It is a standalone Linux/macOS/Windows binary with no runtime dependency: no
interpreter, no database, no container.

## The SDKs

One wire format, seven thin wrappers. Every wrapper is standard-library only —
it posts a JSON batch, keeps a bounded queue and honours `Retry-After`.

| Language | Registry | Command |
|---|---|---|
| Python | PyPI | `pip install b4n1-telemetry` |
| JavaScript | npm | `npm install b4n1-telemetry` |
| .NET | NuGet | `dotnet add package B4n1.Telemetry` |
| Ruby | RubyGems | `gem install b4n1_telemetry` |
| PHP | Packagist | `composer require b4n1/b4n1-telemetry` |
| Go | module | `go get github.com/B4N1-com/b4n1-telemetry/sdks/go` |
| Java | JAR | built from the tree, distributed as a release artifact |

The scripts that generate the artifacts are in `sdks/`, one directory per
language, each with its own tests.

## Next

- [Quick start](quickstart.md) — send your first event and read it back.
- [Ingest](ingest.md) — envelope format, quotas, size caps.
