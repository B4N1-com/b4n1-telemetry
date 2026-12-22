<?php
/**
 * Collector — el CUADERNO, traido y arrancado por el cliente al primer uso.
 *
 * El paquete publicado es la pluma: manda eventos por HTTP. El colector
 * (`telemetry-server`) viaja como asset del release; sin el, los eventos se
 * quedaban en cola y se perdian. Mismo contrato que el resto del ecosistema
 * (b4n1-audit 70feb433c): B4N1_TELEMETRY_SERVER_BIN gana, cache re-verificado
 * por SHA-256, primer uso descarga asset + SHA256SUMS del MISMO tag.
 * Sin curl: envoltorio de flujo HTTP de la stdlib.
 */

declare(strict_types=1);

namespace B4n1\Telemetry;

final class Collector
{
    private const BIN_ENV   = 'B4N1_TELEMETRY_SERVER_BIN';
    private const CACHE_ENV = 'B4N1_TELEMETRY_CACHE_DIR';
    private const BASE_ENV  = 'B4N1_TELEMETRY_RELEASE_BASE_URL';
    private const OFF_ENV   = 'B4N1_TELEMETRY_LOCAL_SERVER';
    private const CRATE     = 'b4n1-telemetry';
    private const ASSET     = 'telemetry-server';
    private const DEFAULT_BASE = 'https://github.com/B4N1-com/b4n1-telemetry/releases/download';
    private const PUBLISHED = ['linux-amd64', 'linux-arm64', 'linux-ia32', 'macos-x64',
                              'macos-arm64', 'windows-amd64', 'windows-ia32'];

    private static ?string $version = null;

    public static function version(): string
    {
        if (self::$version === null) {
            $f = dirname(__DIR__) . '/VERSION';
            self::$version = is_file($f) ? trim((string) file_get_contents($f)) : '0.1.5';
        }
        return self::$version;
    }

    public static function platformKey(): ?string
    {
        $os = strtolower(PHP_OS_FAMILY);
        $arch = strtolower(php_uname('m'));
        $a = match (true) {
            str_contains($arch, 'x86_64') || str_contains($arch, 'amd64') => 'amd64',
            str_contains($arch, 'aarch64') || str_contains($arch, 'arm64') => 'arm64',
            str_contains($arch, 'i386') || str_contains($arch, 'i686') || $arch === 'x86' => 'ia32',
            default => null,
        };
        if ($a === null) {
            return null;
        }
        return match ($os) {
            'linux' => "linux-$a",
            'darwin' => "macos-$a",
            'windows' => "windows-$a",
            default => null,
        };
    }

    public static function assetName(string $plat): string
    {
        return str_starts_with($plat, 'windows-') ? self::ASSET . "-$plat.exe" : self::ASSET . "-$plat";
    }

    public static function cacheRoot(): string
    {
        $override = trim((string) (getenv(self::CACHE_ENV) ?: ''));
        if ($override !== '') {
            return $override;
        }
        $base = getenv('XDG_CACHE_HOME') ?: (getenv('HOME') ?: sys_get_temp_dir()) . '/.cache';
        return $base . '/b4n1/' . self::CRATE . '/' . self::version();
    }

    /** Descarga/cachea/verifica el colector y devuelve su ruta. */
    public static function resolve(): string
    {
        // B4N1_TELEMETRY_BIN es el nombre uniforme del ecosistema; el nombre
        // propio del colector sigue valiendo como alias.
        $explicit = trim((string) (getenv('B4N1_TELEMETRY_BIN') ?: ''));
        if ($explicit === '') {
            $explicit = trim((string) (getenv(self::BIN_ENV) ?: ''));
        }
        if ($explicit !== '') {
            if (!is_file($explicit)) {
                throw new CollectorError('telemetry-binary-not-found', self::BIN_ENV . "=$explicit no existe (la variable es la puerta offline)");
            }
            return $explicit;
        }

        $plat = self::platformKey();
        if ($plat === null || !in_array($plat, self::PUBLISHED, true)) {
            throw new CollectorError('telemetry-unsupported-platform', 'plataforma fuera de la matriz: ' . PHP_OS_FAMILY . '/' . php_uname('m'));
        }

        $asset = self::assetName($plat);
        $dir   = self::cacheRoot() . "/$plat";
        $file  = "$dir/$asset";
        $sums  = "$dir/SHA256SUMS";
        $base  = rtrim((string) (getenv(self::BASE_ENV) ?: self::DEFAULT_BASE), '/');
        $v     = self::version();

        if (is_file($file) && is_file($sums)) {
            $want = self::readSums((string) file_get_contents($sums), $asset);
            if ($want !== null && hash_equals($want, (string) hash_file('sha256', $file))) {
                return $file;
            }
        }

        if (!is_dir($dir) && !mkdir($dir, 0775, true) && !is_dir($dir)) {
            throw new CollectorError('telemetry-download-failed', "no se pudo crear $dir");
        }
        try {
            self::download("$base/v$v/$asset", $file);
            self::download("$base/v$v/SHA256SUMS", $sums);
        } catch (\Throwable $e) {
            throw new CollectorError(
                'telemetry-download-failed',
                "no se pudo descargar $asset desde $base/v$v ({$e->getMessage()}). pon $asset y SHA256SUMS en $dir o define " . self::BIN_ENV
            );
        }

        $want = self::readSums((string) file_get_contents($sums), $asset);
        $got  = (string) hash_file('sha256', $file);
        if ($want === null || !hash_equals($want, $got)) {
            @unlink($file);
            throw new CollectorError('telemetry-checksum-mismatch', "$asset esperado " . ($want ?? '<sin linea>') . " y recibido $got; NO se ejecuta");
        }
        @chmod($file, 0755);
        return $file;
    }

    /** URL del colector local, arrancandolo la primera vez. null si esta apagado. */
    public static function ensureLocal(): ?string
    {
        $off = strtolower(trim((string) (getenv(self::OFF_ENV) ?: '')));
        if (in_array($off, ['0', 'off', 'false', 'no'], true)) {
            return null;
        }

        $state = self::cacheRoot() . '/local-server.json';
        if (is_file($state)) {
            $prev = json_decode((string) file_get_contents($state), true);
            if (is_array($prev) && !empty($prev['pid']) && !empty($prev['url']) && self::answers((string) $prev['url'])) {
                return (string) $prev['url'];
            }
        }

        $bin  = self::resolve();
        $port = self::freePort();
        $url  = "http://127.0.0.1:$port";
        $data = self::cacheRoot() . '/data';
        if (!is_dir($data)) {
            @mkdir($data, 0775, true);
        }
        $log = self::cacheRoot() . '/collector.log';
        $cmd = escapeshellarg($bin) . ' ' . escapeshellarg((string) $port) . ' ' . escapeshellarg($data);
        // desprendido: el colector sobrevive a la salida del cliente
        $proc = proc_open("setsid $cmd >> " . escapeshellarg($log) . " 2>&1 &", [], $pipes);
        if (!is_resource($proc)) {
            throw new CollectorError('telemetry-collector-died', 'no se pudo lanzar el colector');
        }
        proc_close($proc);

        $deadline = microtime(true) + (float) (getenv('B4N1_TELEMETRY_READY_TIMEOUT') ?: 25);
        while (microtime(true) < $deadline) {
            if (self::answers($url)) {
                file_put_contents($state, json_encode(['url' => $url, 'binary' => $bin, 'pid' => self::pidOf($url)]));
                return $url;
            }
            usleep(200000);
        }
        throw new CollectorError('telemetry-collector-timeout', "no contesto en $url; mira $log");
    }

    private static function pidOf(string $url): int
    {
        $port = (int) parse_url($url, PHP_URL_PORT);
        $out = @shell_exec('ss -lntp 2>/dev/null | grep ":' . $port . ' "');
        if (is_string($out) && preg_match('/pid=(\d+)/', $out, $m)) {
            return (int) $m[1];
        }
        return 0;
    }

    private static function answers(string $url): bool
    {
        $ctx = stream_context_create(['http' => ['timeout' => 1.5, 'ignore_errors' => true]]);
        $body = @file_get_contents("$url/api/v1/stats", false, $ctx);
        return $body !== false;
    }

    private static function freePort(): int
    {
        $s = stream_socket_server('tcp://127.0.0.1:0');
        $name = stream_socket_get_name($s, false);
        fclose($s);
        return (int) substr((string) $name, strrpos((string) $name, ':') + 1);
    }

    private static function download(string $url, string $dest): void
    {
        $ctx = stream_context_create(['http' => ['timeout' => 30, 'follow_location' => 1]]);
        $data = @file_get_contents($url, false, $ctx);
        if ($data === false) {
            throw new \RuntimeException('HTTP no respondio');
        }
        file_put_contents($dest, $data);
    }

    private static function readSums(string $text, string $asset): ?string
    {
        foreach (preg_split('/\R/', $text) as $line) {
            if (preg_match('/^([a-f0-9]{64})\s+\*?(.+)$/', trim($line), $m) && basename($m[2]) === $asset) {
                return $m[1];
            }
        }
        return null;
    }
}
