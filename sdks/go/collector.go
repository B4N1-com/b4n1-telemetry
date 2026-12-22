package b4n1telemetry

// collector.go — el CUADERNO, traido y arrancado por el cliente al primer uso.
//
// El paquete publicado es la pluma: manda eventos por HTTP. El colector
// (`telemetry-server`) viaja como asset del release; sin el, los eventos se
// quedaban en cola y se perdian. Mismo contrato que el resto del ecosistema
// (b4n1-audit 70feb433c): B4N1_TELEMETRY_SERVER_BIN gana, cache re-verificado
// por SHA-256, primer uso descarga asset + SHA256SUMS del MISMO tag.

import (
	"crypto/sha256"
	"encoding/hex"
	"encoding/json"
	"errors"
	"fmt"
	"io"
	"net"
	"net/http"
	"os"
	"os/exec"
	"path/filepath"
	"runtime"
	"strings"
	"time"
)

const (
	binEnv       = "B4N1_TELEMETRY_SERVER_BIN"
	cacheEnv     = "B4N1_TELEMETRY_CACHE_DIR"
	baseEnv      = "B4N1_TELEMETRY_RELEASE_BASE_URL"
	offEnv       = "B4N1_TELEMETRY_LOCAL_SERVER"
	readyEnv     = "B4N1_TELEMETRY_READY_TIMEOUT"
	crateName    = "b4n1-telemetry"
	assetBase    = "telemetry-server"
	defaultBase  = "https://github.com/B4N1-com/b4n1-telemetry/releases/download"
	defaultReady = 25 * time.Second
)

var published = []string{"linux-amd64", "linux-arm64", "linux-ia32", "macos-x64",
	"macos-arm64", "windows-amd64", "windows-ia32"}

// CollectorError is the typed failure; its message starts with the code.
type CollectorError struct {
	Code string
	Msg  string
}

func (e *CollectorError) Error() string { return e.Code + ": " + e.Msg }

func cErr(code, format string, args ...any) error {
	return &CollectorError{Code: code, Msg: fmt.Sprintf(format, args...)}
}

func collectorVersion() string {
	if v := os.Getenv("B4N1_TELEMETRY_VERSION"); v != "" {
		return v
	}
	return "0.1.5"
}

// PlatformKey maps (goos, goarch) to a published platform or "".
func PlatformKey() string {
	arch := map[string]string{"amd64": "amd64", "arm64": "arm64", "386": "ia32"}[runtime.GOARCH]
	if arch == "" {
		return ""
	}
	switch runtime.GOOS {
	case "linux":
		return "linux-" + arch
	case "darwin":
		return "macos-" + arch
	case "windows":
		return "windows-" + arch
	}
	return ""
}

func assetName(plat string) string {
	if strings.HasPrefix(plat, "windows-") {
		return assetBase + "-" + plat + ".exe"
	}
	return assetBase + "-" + plat
}

func cacheRoot() string {
	if o := strings.TrimSpace(os.Getenv(cacheEnv)); o != "" {
		return o
	}
	base := os.Getenv("XDG_CACHE_HOME")
	if base == "" {
		home, _ := os.UserHomeDir()
		base = filepath.Join(home, ".cache")
	}
	return filepath.Join(base, "b4n1", crateName, collectorVersion())
}

func sha256Of(path string) (string, error) {
	f, err := os.Open(path)
	if err != nil {
		return "", err
	}
	defer f.Close()
	h := sha256.New()
	if _, err := io.Copy(h, f); err != nil {
		return "", err
	}
	return hex.EncodeToString(h.Sum(nil)), nil
}

func readSums(text, asset string) string {
	for _, line := range strings.Split(text, "\n") {
		fields := strings.Fields(strings.TrimSpace(line))
		if len(fields) == 2 && len(fields[0]) == 64 &&
			filepath.Base(strings.TrimPrefix(fields[1], "*")) == asset {
			return fields[0]
		}
	}
	return ""
}

func download(url, dest string) error {
	client := &http.Client{Timeout: 60 * time.Second}
	resp, err := client.Get(url)
	if err != nil {
		return err
	}
	defer resp.Body.Close()
	if resp.StatusCode != http.StatusOK {
		return fmt.Errorf("HTTP %d", resp.StatusCode)
	}
	out, err := os.Create(dest)
	if err != nil {
		return err
	}
	defer out.Close()
	_, err = io.Copy(out, resp.Body)
	return err
}

// ResolveCollector downloads/caches/verifies the collector and returns its path.
func ResolveCollector() (string, error) {
	// B4N1_TELEMETRY_BIN es el nombre uniforme del ecosistema; el nombre
	// propio del colector sigue valiendo como alias.
	explicit := strings.TrimSpace(os.Getenv("B4N1_TELEMETRY_BIN"))
	if explicit == "" {
		explicit = strings.TrimSpace(os.Getenv(binEnv))
	}
	if explicit != "" {
		if _, err := os.Stat(explicit); err != nil {
			return "", cErr("telemetry-binary-not-found",
				"%s=%s no existe (la variable es la puerta offline)", binEnv, explicit)
		}
		return explicit, nil
	}
	plat := PlatformKey()
	ok := false
	for _, p := range published {
		if p == plat {
			ok = true
		}
	}
	if !ok {
		return "", cErr("telemetry-unsupported-platform",
			"plataforma %s/%s fuera de la matriz (%s)", runtime.GOOS, runtime.GOARCH, strings.Join(published, " "))
	}

	asset := assetName(plat)
	dir := filepath.Join(cacheRoot(), plat)
	file := filepath.Join(dir, asset)
	sums := filepath.Join(dir, "SHA256SUMS")
	base := strings.TrimRight(os.Getenv(baseEnv), "/")
	if base == "" {
		base = defaultBase
	}
	v := collectorVersion()

	if sumText, err := os.ReadFile(sums); err == nil {
		if want := readSums(string(sumText), asset); want != "" {
			if got, err := sha256Of(file); err == nil && got == want {
				return file, nil // cache fiel: sin red
			}
		}
	}

	if err := os.MkdirAll(dir, 0o755); err != nil {
		return "", cErr("telemetry-download-failed", "no se pudo crear %s: %v", dir, err)
	}
	if err := download(base+"/v"+v+"/"+asset, file); err != nil {
		return "", cErr("telemetry-download-failed",
			"no se pudo descargar %s desde %s/v%s (%v). pon %s y SHA256SUMS en %s o define %s",
			asset, base, v, err, asset, dir, binEnv)
	}
	if err := download(base+"/v"+v+"/SHA256SUMS", sums); err != nil {
		return "", cErr("telemetry-download-failed", "no se pudo descargar SHA256SUMS (%v)", err)
	}

	sumText, _ := os.ReadFile(sums)
	want := readSums(string(sumText), asset)
	got, err := sha256Of(file)
	if err != nil || want == "" || want != got {
		os.Remove(file)
		return "", cErr("telemetry-checksum-mismatch",
			"%s esperado %s y recibido %s; NO se ejecuta", asset, want, got)
	}
	os.Chmod(file, 0o755)
	return file, nil
}

func answers(url string) bool {
	client := &http.Client{Timeout: 1500 * time.Millisecond}
	resp, err := client.Get(url + "/api/v1/stats")
	if err != nil {
		return false
	}
	defer resp.Body.Close()
	return resp.StatusCode == http.StatusOK
}

func freePort() (int, error) {
	l, err := net.Listen("tcp", "127.0.0.1:0")
	if err != nil {
		return 0, err
	}
	port := l.Addr().(*net.TCPAddr).Port
	l.Close()
	return port, nil
}

// EnsureLocalCollector returns the local collector URL, starting it the first
// time. It returns "" when disabled (B4N1_TELEMETRY_LOCAL_SERVER=0).
func EnsureLocalCollector() (string, error) {
	switch strings.ToLower(strings.TrimSpace(os.Getenv(offEnv))) {
	case "0", "off", "false", "no":
		return "", nil
	}

	root := cacheRoot()
	state := filepath.Join(root, "local-server.json")
	if raw, err := os.ReadFile(state); err == nil {
		var prev struct {
			URL string `json:"url"`
		}
		if json.Unmarshal(raw, &prev) == nil && prev.URL != "" && answers(prev.URL) {
			return prev.URL, nil
		}
	}

	bin, err := ResolveCollector()
	if err != nil {
		return "", err
	}
	port, err := freePort()
	if err != nil {
		return "", cErr("telemetry-collector-died", "sin puerto libre: %v", err)
	}
	url := fmt.Sprintf("http://127.0.0.1:%d", port)
	data := filepath.Join(root, "data")
	os.MkdirAll(data, 0o755)
	logPath := filepath.Join(root, "collector.log")
	logFile, err := os.OpenFile(logPath, os.O_APPEND|os.O_CREATE|os.O_WRONLY, 0o644)
	if err != nil {
		return "", cErr("telemetry-collector-died", "no se pudo abrir %s: %v", logPath, err)
	}
	defer logFile.Close()

	cmd := exec.Command(bin, fmt.Sprint(port), data)
	cmd.Stdout, cmd.Stderr = logFile, logFile
	setDetached(cmd)
	if err := cmd.Start(); err != nil {
		return "", cErr("telemetry-collector-died", "no se pudo arrancar: %v", err)
	}
	go func() { _ = cmd.Wait() }()

	timeout := defaultReady
	if raw := os.Getenv(readyEnv); raw != "" {
		if d, err := time.ParseDuration(raw + "s"); err == nil {
			timeout = d
		}
	}
	deadline := time.Now().Add(timeout)
	for time.Now().Before(deadline) {
		if answers(url) {
			blob, _ := json.Marshal(map[string]any{"url": url, "binary": bin, "pid": cmd.Process.Pid})
			os.WriteFile(state, blob, 0o644)
			return url, nil
		}
		time.Sleep(200 * time.Millisecond)
	}
	_ = cmd.Process.Kill()
	return "", cErr("telemetry-collector-timeout", "no contesto en %s; mira %s", url, logPath)
}

var _ = errors.New
