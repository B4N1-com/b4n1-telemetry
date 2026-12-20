package com.b4n1.telemetry;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.time.Duration;
import java.util.Locale;

/**
 * Collector — el CUADERNO, traido y arrancado por el cliente al primer uso.
 *
 * <p>El paquete publicado es la pluma: manda eventos por HTTP. El colector
 * ({@code telemetry-server}) viaja como asset del release; sin el, los eventos
 * se quedaban en cola y se perdian. Mismo contrato que el resto del ecosistema
 * (b4n1-audit 70feb433c): {@code B4N1_TELEMETRY_SERVER_BIN} gana siempre, el
 * cache se re-verifica por SHA-256 y el primer uso descarga asset + SHA256SUMS
 * del MISMO tag.
 */
public final class Collector {

    private static final String BIN_ENV = "B4N1_TELEMETRY_SERVER_BIN";
    private static final String CACHE_ENV = "B4N1_TELEMETRY_CACHE_DIR";
    private static final String BASE_ENV = "B4N1_TELEMETRY_RELEASE_BASE_URL";
    private static final String OFF_ENV = "B4N1_TELEMETRY_LOCAL_SERVER";
    private static final String CRATE = "b4n1-telemetry";
    private static final String ASSET = "telemetry-server";
    private static final String DEFAULT_BASE =
            "https://github.com/B4N1-com/b4n1-telemetry/releases/download";
    private static final String[] PUBLISHED = {
        "linux-amd64", "linux-arm64", "linux-ia32", "macos-x64",
        "macos-arm64", "windows-amd64", "windows-ia32"
    };

    private Collector() {
    }

    /** Error tipado: el prefijo del mensaje ES el codigo. */
    public static final class CollectorError extends RuntimeException {
        private static final long serialVersionUID = 1L;
        private final String code;

        public CollectorError(String code, String message) {
            super(code + ": " + message);
            this.code = code;
        }

        public String code() {
            return code;
        }
    }

    public static String version() {
        String v = System.getenv("B4N1_TELEMETRY_VERSION");
        return v != null && !v.isBlank() ? v : "0.1.4";
    }

    /** (so, arch) → plataforma publicada, o null. */
    public static String platformKey() {
        String os = System.getProperty("os.name", "").toLowerCase(Locale.ROOT);
        String arch = System.getProperty("os.arch", "").toLowerCase(Locale.ROOT);
        String a = arch.contains("aarch64") || arch.equals("arm64") ? "arm64"
                : arch.equals("x86") || arch.equals("i386") || arch.equals("i686") ? "ia32"
                : arch.contains("64") ? "amd64" : null;
        if (a == null) {
            return null;
        }
        if (os.contains("linux")) {
            return "linux-" + a;
        }
        if (os.contains("mac") || os.contains("darwin")) {
            return "macos-" + a;
        }
        if (os.contains("win")) {
            return "windows-" + a;
        }
        return null;
    }

    public static String assetName(String plat) {
        return plat.startsWith("windows-") ? ASSET + "-" + plat + ".exe" : ASSET + "-" + plat;
    }

    public static Path cacheRoot() {
        String override = env(CACHE_ENV);
        if (!override.isEmpty()) {
            return Paths.get(override);
        }
        String xdg = env("XDG_CACHE_HOME");
        Path base = xdg.isEmpty()
                ? Paths.get(System.getProperty("user.home"), ".cache")
                : Paths.get(xdg);
        return base.resolve("b4n1").resolve(CRATE).resolve(version());
    }

    private static String env(String name) {
        String v = System.getenv(name);
        return v == null ? "" : v.trim();
    }

    private static String sha256(Path file) throws Exception {
        return sha256Hex(Files.readAllBytes(file));
    }

    private static String readSums(String text, String asset) {
        for (String line : text.split("\\R")) {
            String[] parts = line.trim().split("\\s+");
            if (parts.length == 2 && parts[0].length() == 64
                    && Paths.get(parts[1].replaceFirst("^\\*", "")).getFileName().toString().equals(asset)) {
                return parts[0];
            }
        }
        return null;
    }

    private static void download(String url, Path dest) throws Exception {
        HttpClient client = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(30)).build();
        HttpRequest req = HttpRequest.newBuilder(URI.create(url))
                .timeout(Duration.ofSeconds(120)).GET().build();
        HttpResponse<byte[]> res = client.send(req, HttpResponse.BodyHandlers.ofByteArray());
        if (res.statusCode() != 200) {
            throw new IOException("HTTP " + res.statusCode());
        }
        Files.write(dest, res.body());
    }

    /** Descarga/cachea/verifica el colector y devuelve su ruta. */
    public static Path resolve() {
        // B4N1_TELEMETRY_BIN es el nombre uniforme del ecosistema; el nombre
        // propio del colector sigue valiendo como alias.
        String explicit = env("B4N1_TELEMETRY_BIN");
        if (explicit.isEmpty()) {
            explicit = env(BIN_ENV);
        }
        if (!explicit.isEmpty()) {
            Path p = Paths.get(explicit);
            if (!Files.isRegularFile(p)) {
                throw new CollectorError("telemetry-binary-not-found",
                        BIN_ENV + "=" + explicit + " no existe (la variable es la puerta offline)");
            }
            return p;
        }
        String plat = platformKey();
        boolean known = false;
        for (String p : PUBLISHED) {
            known |= p.equals(plat);
        }
        if (!known) {
            throw new CollectorError("telemetry-unsupported-platform",
                    "plataforma " + System.getProperty("os.name") + "/"
                            + System.getProperty("os.arch") + " fuera de la matriz");
        }

        String asset = assetName(plat);
        Path dir = cacheRoot().resolve(plat);
        Path file = dir.resolve(asset);
        Path sums = dir.resolve("SHA256SUMS");
        String base = env(BASE_ENV);
        if (base.isEmpty()) {
            base = DEFAULT_BASE;
        }
        base = base.replaceAll("/$", "");
        String v = version();

        try {
            if (Files.isRegularFile(file) && Files.isRegularFile(sums)) {
                String want = readSums(Files.readString(sums, StandardCharsets.UTF_8), asset);
                if (want != null && want.equals(sha256(file))) {
                    return file; // cache fiel: sin red
                }
            }
        } catch (Exception ignored) {
            // cache ilegible: se vuelve a descargar
        }

        try {
            Files.createDirectories(dir);
            download(base + "/v" + v + "/" + asset, file);
            download(base + "/v" + v + "/SHA256SUMS", sums);
        } catch (Exception e) {
            throw new CollectorError("telemetry-download-failed",
                    "no se pudo descargar " + asset + " desde " + base + "/v" + v + " ("
                            + e.getMessage() + "). pon " + asset + " y SHA256SUMS en " + dir
                            + " o define " + BIN_ENV);
        }

        try {
            String want = readSums(Files.readString(sums, StandardCharsets.UTF_8), asset);
            String got = sha256(file);
            if (want == null || !want.equals(got)) {
                Files.deleteIfExists(file);
                throw new CollectorError("telemetry-checksum-mismatch",
                        asset + " esperado " + want + " y recibido " + got + "; NO se ejecuta");
            }
            file.toFile().setExecutable(true, false);
        } catch (CollectorError e) {
            throw e;
        } catch (Exception e) {
            throw new CollectorError("telemetry-checksum-mismatch", "no se pudo verificar " + asset + ": " + e.getMessage());
        }
        return file;
    }

    private static boolean answers(String url) {
        try {
            HttpClient client = HttpClient.newBuilder()
                    .connectTimeout(Duration.ofMillis(1500)).build();
            HttpRequest req = HttpRequest.newBuilder(URI.create(url + "/api/v1/stats"))
                    .timeout(Duration.ofMillis(1500)).GET().build();
            return client.send(req, HttpResponse.BodyHandlers.discarding()).statusCode() == 200;
        } catch (Exception e) {
            return false;
        }
    }

    private static int freePort() throws IOException {
        try (ServerSocket s = new ServerSocket(0, 1, java.net.InetAddress.getByName("127.0.0.1"))) {
            return s.getLocalPort();
        }
    }

    /**
     * URL del colector local, arrancandolo la primera vez. Null si esta apagado
     * ({@code B4N1_TELEMETRY_LOCAL_SERVER=0}).
     */
    public static String ensureLocalCollector() {
        String off = env(OFF_ENV).toLowerCase(Locale.ROOT);
        if (off.equals("0") || off.equals("off") || off.equals("false") || off.equals("no")) {
            return null;
        }
        Path root = cacheRoot();
        Path state = root.resolve("local-server.json");
        try {
            if (Files.isRegularFile(state)) {
                String raw = Files.readString(state, StandardCharsets.UTF_8);
                int i = raw.indexOf("\"url\"");
                if (i >= 0) {
                    String tail = raw.substring(i);
                    int a = tail.indexOf('"', tail.indexOf(':') + 1);
                    int b = tail.indexOf('"', a + 1);
                    if (a > 0 && b > a) {
                        String prev = tail.substring(a + 1, b);
                        if (!prev.isEmpty() && answers(prev)) {
                            return prev;
                        }
                    }
                }
            }
        } catch (Exception ignored) {
            // sin estado previo util
        }

        Path bin = resolve();
        int port;
        try {
            port = freePort();
        } catch (IOException e) {
            throw new CollectorError("telemetry-collector-died", "sin puerto libre: " + e.getMessage());
        }
        String url = "http://127.0.0.1:" + port;
        Path data = root.resolve("data");
        try {
            Files.createDirectories(data);
        } catch (IOException e) {
            throw new CollectorError("telemetry-collector-died", "no se pudo crear " + data + ": " + e.getMessage());
        }
        Path log = root.resolve("collector.log");
        ProcessBuilder pb = new ProcessBuilder(bin.toString(), Integer.toString(port), data.toString());
        pb.redirectErrorStream(true);
        pb.redirectOutput(ProcessBuilder.Redirect.appendTo(log.toFile()));
        Process proc;
        try {
            proc = pb.start();
        } catch (IOException e) {
            throw new CollectorError("telemetry-collector-died", "no se pudo arrancar: " + e.getMessage());
        }

        long timeoutMs = 25000L;
        String raw = env("B4N1_TELEMETRY_READY_TIMEOUT");
        if (!raw.isEmpty()) {
            try {
                timeoutMs = (long) (Double.parseDouble(raw) * 1000);
            } catch (NumberFormatException ignored) {
                // se queda el default
            }
        }
        long deadline = System.currentTimeMillis() + timeoutMs;
        while (System.currentTimeMillis() < deadline) {
            if (answers(url)) {
                try {
                    Files.writeString(state, "{\"url\":\"" + url + "\",\"pid\":" + proc.pid()
                            + ",\"binary\":\"" + bin.toString().replace("\\", "\\\\") + "\"}");
                } catch (IOException ignored) {
                    // el estado es una optimizacion, no un requisito
                }
                return url;
            }
            if (!proc.isAlive()) {
                throw new CollectorError("telemetry-collector-died",
                        "el colector murio al arrancar (rc=" + proc.exitValue() + "); mira " + log);
            }
            try {
                Thread.sleep(200);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                break;
            }
        }
        proc.destroy();
        throw new CollectorError("telemetry-collector-timeout", "no contesto en " + url + "; mira " + log);
    }

    /** Lowercase hex of a SHA-256 digest of the given bytes.
     *
     * `HexFormat.of().formatHex(...)` is Java 17+ and these SDKs target 11 (pom),
     * so the JDK 11 build refused the whole wrapper with `cannot find symbol
     * HexFormat` and the example never ran. The loop is the same bytes without
     * the newer API.
     */
    private static String sha256Hex(byte[] bytes) throws Exception {
        java.security.MessageDigest md =
                java.security.MessageDigest.getInstance("SHA-256");
        byte[] digest = md.digest(bytes);
        StringBuilder hex = new StringBuilder(digest.length * 2);
        for (byte b : digest) {
            hex.append(Character.forDigit((b >> 4) & 0xF, 16));
            hex.append(Character.forDigit(b & 0xF, 16));
        }
        return hex.toString();
    }
}
