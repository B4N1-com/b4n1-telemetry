#!/usr/bin/env bash
# Live verification of the Incident Triage example and of every install command
# in the post. Installs b4n1-telemetry from PyPI in a clean venv, verifies the
# GitHub release asset against SHA256SUMS, runs the example twice (cold cache and
# warm cache) and asserts the measured results. Exit 0 only when all checks pass.
set -euo pipefail

HERE="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
WORK="$(mktemp -d /tmp/incident-triage-verify.XXXXXX)"
TELEMETRY_VER=0.1.4
CACHE="$WORK/cache/telemetry"
export B4N1_TELEMETRY_CACHE_DIR="$CACHE"

cleanup() {
    state="$CACHE/b4n1/b4n1-telemetry/$TELEMETRY_VER/local-server.json"
    if [ -f "$state" ]; then
        pid="$(python3 -c 'import json,sys; print(json.load(open(sys.argv[1])).get("pid",0))' "$state" 2>/dev/null || echo 0)"
        [ -n "$pid" ] && [ "$pid" != "0" ] && kill "$pid" 2>/dev/null || true
    fi
    rm -rf "$WORK"
}
trap cleanup EXIT
cd "$WORK"

echo "== 1. Install from PyPI (clean venv) =="
PY=python3
command -v python3.10 >/dev/null 2>&1 && PY=python3.10
"$PY" -m venv .venv
. .venv/bin/activate
T0=$(date +%s%N)
pip install -q --disable-pip-version-check "b4n1-telemetry==$TELEMETRY_VER"
T1=$(date +%s%N)
INSTALL_SECONDS=$(awk -v a="$T0" -v b="$T1" 'BEGIN{printf "%.2f", (b-a)/1000000000}')
echo "METRIC install_seconds=$INSTALL_SECONDS"
pip list --format=freeze | grep -E '^b4n1-telemetry==' | sort

echo "== 2. Install the collector asset from GitHub release + verify SHA256SUMS =="
mkdir -p gh
base="https://github.com/B4N1-com/b4n1-telemetry/releases/download/v$TELEMETRY_VER"
asset="telemetry-server-linux-amd64"
curl -fsSL "$base/$asset" -o "gh/$asset"
curl -fsSL "$base/SHA256SUMS" -o gh/SHA256SUMS
(cd gh && grep "  $asset\$" SHA256SUMS > SHA256SUMS.asset && sha256sum -c SHA256SUMS.asset >/dev/null)
sum=$(sha256sum "gh/$asset" | awk '{print $1}')
size=$(stat -c%s "gh/$asset")
echo "METRIC github_asset=b4n1-telemetry@$TELEMETRY_VER name=$asset bytes=$size sha256=$sum verified=yes"

echo "== 3. Run incident_triage.py (cold cache, collector downloaded on first use) =="
python "$HERE/incident_triage.py" --app incident-cold --bench 100 > cold.json
cat cold.json

echo "== 4. Run incident_triage.py again (warm cache, same local collector) =="
python "$HERE/incident_triage.py" --app incident-warm --bench 100 > warm.json
cat warm.json

echo "== 5. Assert measured results and print metrics =="
python - <<'PY'
import json

cold = json.load(open("cold.json"))
warm = json.load(open("warm.json"))
expected_order = [
    "checkout:info",
    "checkout.upload:error",
    "checkout.payments:error",
    "checkout:fatal",
]
for label, run in (("cold", cold), ("warm", warm)):
    assert run["trace_count"] == 4, (label, run)
    assert run["trace_levels"] == {"info": 1, "error": 2, "fatal": 1}, (label, run)
    assert run["trace_order"] == expected_order, (label, run)
    assert run["upload_issues"] == 1, (label, run)
    assert run["upload_count"] == 7, (label, run)
    assert run["upload_first_release"] == "v1.4.0", (label, run)
    assert run["upload_last_release"] == "v1.5.0", (label, run)
    assert run["auth_issue_count"] == 1, (label, run)
    assert run["scrubbed_email"] is True, (label, run)
    assert run["scrubbed_password"] is True, (label, run)
    assert run["raw_email_leaked"] is False, (label, run)
    assert run["raw_password_leaked"] is False, (label, run)
    # Releases are counted per store, so the warm run (same store) adds its own
    # 9 events on v1.4.0 and 2 on v1.5.0 to the cold run's counts.
    expected_releases = {"v1.4.0": 9, "v1.5.0": 2}
    if label == "warm":
        expected_releases = {"v1.4.0": 18, "v1.5.0": 4}
    assert run["release_events"] == expected_releases, (label, run)
    assert run["sent"] == 9, (label, run)
    assert run["failed"] == 0 and run["dropped"] == 0, (label, run)
    assert run["flushed"] is True, (label, run)
    bench = run["bench"]
    assert bench["events"] == 100 and bench["flushed"] is True, (label, run)
    assert bench["events_per_second"] > 0, (label, run)
    t = run["timings_s"]
    print(
        "METRIC run=%s trace_count=%d trace_levels=%s upload_issue_count=%d upload_issues=1 "
        "first_release=%s last_release=%s release_events_v1.4.0=%d release_events_v1.5.0=%d "
        "scrubbed_email=%s scrubbed_password=%s sent=%d init_s=%s send_s=%s read_s=%s "
        "bench_events_per_second=%s"
        % (
            label,
            run["trace_count"],
            json.dumps(run["trace_levels"], separators=(",", ":")),
            run["upload_count"],
            run["upload_first_release"],
            run["upload_last_release"],
            run["release_events"].get("v1.4.0", 0),
            run["release_events"].get("v1.5.0", 0),
            str(run["scrubbed_email"]).lower(),
            str(run["scrubbed_password"]).lower(),
            run["sent"],
            t["init"],
            t["send"],
            t["read"],
            bench["events_per_second"],
        )
    )
PY

echo "== 6. Verify the cached collector downloaded by the SDK resolver =="
rel="b4n1/b4n1-telemetry/$TELEMETRY_VER/linux-amd64/telemetry-server-linux-amd64"
if [ -f "$CACHE/$rel" ]; then
    echo "METRIC resolver_cache=telemetry bytes=$(stat -c%s "$CACHE/$rel") present=yes"
else
    echo "METRIC resolver_cache=telemetry present=no"
    exit 1
fi
echo "ALL_CHECKS_PASSED"
