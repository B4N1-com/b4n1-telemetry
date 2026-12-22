using System;
using System.Collections.Generic;
using System.Diagnostics;
using System.IO;
using System.Net;
using System.Net.Http;
using System.Net.Sockets;
using System.Runtime.InteropServices;
using System.Security.Cryptography;
using System.Text;
using System.Threading;

namespace B4n1.Telemetry
{
    /// <summary>
    /// Collector — el CUADERNO, traido y arrancado por el cliente al primer uso.
    ///
    /// El paquete publicado es la pluma: manda eventos por HTTP. El colector
    /// (telemetry-server) viaja como asset del release; sin el, los eventos se
    /// quedaban en cola y se perdian. Mismo contrato que el resto del
    /// ecosistema (b4n1-audit 70feb433c): B4N1_TELEMETRY_SERVER_BIN gana
    /// siempre, el cache se re-verifica por SHA-256 y el primer uso descarga
    /// asset + SHA256SUMS del MISMO tag. netstandard2.0: sin System.Text.Json,
    /// el estado se escribe a mano.
    /// </summary>
    public static class Collector
    {
        private const string BinEnv = "B4N1_TELEMETRY_SERVER_BIN";
        private const string CacheEnv = "B4N1_TELEMETRY_CACHE_DIR";
        private const string BaseEnv = "B4N1_TELEMETRY_RELEASE_BASE_URL";
        private const string OffEnv = "B4N1_TELEMETRY_LOCAL_SERVER";
        private const string ReadyEnv = "B4N1_TELEMETRY_READY_TIMEOUT";
        private const string Crate = "b4n1-telemetry";
        private const string Asset = "telemetry-server";
        private const string DefaultBase = "https://github.com/B4N1-com/b4n1-telemetry/releases/download";

        private static readonly string[] Published =
        {
            "linux-amd64", "linux-arm64", "linux-ia32", "macos-x64",
            "macos-arm64", "windows-amd64", "windows-ia32"
        };

        /// <summary>Error tipado: el prefijo del mensaje ES el codigo.</summary>
        public sealed class CollectorError : Exception
        {
            public CollectorError(string code, string message) : base(code + ": " + message)
            {
                Code = code;
            }

            public string Code { get; }
        }

        public static string Version
        {
            get
            {
                var v = Environment.GetEnvironmentVariable("B4N1_TELEMETRY_VERSION");
                return string.IsNullOrWhiteSpace(v) ? "0.1.5" : v.Trim();
            }
        }

        /// <summary>(so, arch) → plataforma publicada, o null.</summary>
        public static string PlatformKey()
        {
            string arch;
            switch (RuntimeInformation.ProcessArchitecture)
            {
                case Architecture.X64: arch = "amd64"; break;
                case Architecture.Arm64: arch = "arm64"; break;
                case Architecture.X86: arch = "ia32"; break;
                default: return null;
            }
            if (RuntimeInformation.IsOSPlatform(OSPlatform.Linux)) return "linux-" + arch;
            if (RuntimeInformation.IsOSPlatform(OSPlatform.OSX)) return "macos-" + arch;
            if (RuntimeInformation.IsOSPlatform(OSPlatform.Windows)) return "windows-" + arch;
            return null;
        }

        public static string AssetName(string platform)
        {
            return platform.StartsWith("windows-", StringComparison.Ordinal)
                ? Asset + "-" + platform + ".exe"
                : Asset + "-" + platform;
        }

        public static string CacheRoot()
        {
            var over = Environment.GetEnvironmentVariable(CacheEnv);
            if (!string.IsNullOrWhiteSpace(over)) return over.Trim();

            var xdg = Environment.GetEnvironmentVariable("XDG_CACHE_HOME");
            var baseDir = string.IsNullOrWhiteSpace(xdg)
                ? Path.Combine(Environment.GetFolderPath(Environment.SpecialFolder.UserProfile), ".cache")
                : xdg;
            return Path.Combine(baseDir, "b4n1", Crate, Version);
        }

        private static string Sha256(string path)
        {
            using (var sha = SHA256.Create())
            using (var stream = File.OpenRead(path))
            {
                return BitConverter.ToString(sha.ComputeHash(stream)).Replace("-", string.Empty).ToLowerInvariant();
            }
        }

        private static string ReadSums(string text, string asset)
        {
            foreach (var raw in text.Split('\n'))
            {
                var parts = raw.Trim().Split(new[] { ' ', '\t' }, StringSplitOptions.RemoveEmptyEntries);
                if (parts.Length == 2 && parts[0].Length == 64 &&
                    Path.GetFileName(parts[1].TrimStart('*')) == asset)
                {
                    return parts[0];
                }
            }
            return null;
        }

        private static void Download(string url, string dest)
        {
            using (var client = new HttpClient { Timeout = TimeSpan.FromSeconds(120) })
            {
                var bytes = client.GetByteArrayAsync(url).GetAwaiter().GetResult();
                File.WriteAllBytes(dest, bytes);
            }
        }

        /// <summary>Descarga/cachea/verifica el colector y devuelve su ruta.</summary>
        public static string Resolve()
        {
            // La variable especifica manda; B4N1_TELEMETRY_BIN es el alias que el
            // resto del ecosistema usa para la misma puerta offline, asi que tambien
            // se honra (un solo nombre propio, un alias por convencion).
            var explicitBin = Environment.GetEnvironmentVariable(BinEnv);
            if (string.IsNullOrWhiteSpace(explicitBin))
            {
                explicitBin = Environment.GetEnvironmentVariable("B4N1_TELEMETRY_BIN");
            }
            if (!string.IsNullOrWhiteSpace(explicitBin))
            {
                if (!File.Exists(explicitBin.Trim()))
                {
                    throw new CollectorError("telemetry-binary-not-found",
                        BinEnv + "=" + explicitBin + " no existe (la variable es la puerta offline)");
                }
                return explicitBin.Trim();
            }

            var platform = PlatformKey();
            if (platform == null || Array.IndexOf(Published, platform) < 0)
            {
                throw new CollectorError("telemetry-unsupported-platform",
                    "plataforma fuera de la matriz: " + RuntimeInformation.OSDescription + "/" +
                    RuntimeInformation.ProcessArchitecture);
            }

            var asset = AssetName(platform);
            var dir = Path.Combine(CacheRoot(), platform);
            var file = Path.Combine(dir, asset);
            var sums = Path.Combine(dir, "SHA256SUMS");
            var baseUrl = Environment.GetEnvironmentVariable(BaseEnv);
            if (string.IsNullOrWhiteSpace(baseUrl)) baseUrl = DefaultBase;
            baseUrl = baseUrl.TrimEnd('/');
            var v = Version;

            if (File.Exists(file) && File.Exists(sums))
            {
                var want = ReadSums(File.ReadAllText(sums), asset);
                if (want != null && want == Sha256(file)) return file; // cache fiel: sin red
            }

            try
            {
                Directory.CreateDirectory(dir);
                Download(baseUrl + "/v" + v + "/" + asset, file);
                Download(baseUrl + "/v" + v + "/SHA256SUMS", sums);
            }
            catch (Exception e)
            {
                throw new CollectorError("telemetry-download-failed",
                    "no se pudo descargar " + asset + " desde " + baseUrl + "/v" + v + " (" + e.Message +
                    "). pon " + asset + " y SHA256SUMS en " + dir + " o define " + BinEnv);
            }

            // netstandard2.0 no tiene File.SetUnixFileMode: sin el bit de
            // ejecucion, Process.Start falla ("An error occurred trying to
            // start process") aunque el binario sea correcto (medido 2026-12-14).
            if (!RuntimeInformation.IsOSPlatform(OSPlatform.Windows))
            {
                try
                {
                    var chmod = Process.Start(new ProcessStartInfo
                    {
                        FileName = "/bin/chmod",
                        Arguments = "755 \"" + file + "\"",
                        UseShellExecute = false,
                        CreateNoWindow = true,
                        RedirectStandardOutput = true,
                        RedirectStandardError = true
                    });
                    chmod?.WaitForExit(5000);
                }
                catch
                {
                    // si no hay chmod, el error de arranque dira por que
                }
            }

            var expected = ReadSums(File.ReadAllText(sums), asset);
            var got = Sha256(file);
            if (expected == null || expected != got)
            {
                File.Delete(file);
                throw new CollectorError("telemetry-checksum-mismatch",
                    asset + " esperado " + (expected ?? "<sin linea>") + " y recibido " + got + "; NO se ejecuta");
            }
            return file;
        }

        private static bool Answers(string url)
        {
            try
            {
                using (var client = new HttpClient { Timeout = TimeSpan.FromMilliseconds(1500) })
                {
                    var res = client.GetAsync(url + "/api/v1/stats").GetAwaiter().GetResult();
                    return (int)res.StatusCode == 200;
                }
            }
            catch
            {
                return false;
            }
        }

        private static int FreePort()
        {
            var listener = new TcpListener(IPAddress.Loopback, 0);
            listener.Start();
            var port = ((IPEndPoint)listener.LocalEndpoint).Port;
            listener.Stop();
            return port;
        }

        /// <summary>
        /// URL del colector local, arrancandolo la primera vez. null si esta
        /// apagado (B4N1_TELEMETRY_LOCAL_SERVER=0).
        /// </summary>
        public static string EnsureLocalCollector()
        {
            var off = (Environment.GetEnvironmentVariable(OffEnv) ?? string.Empty).Trim().ToLowerInvariant();
            if (off == "0" || off == "off" || off == "false" || off == "no") return null;

            var root = CacheRoot();
            var state = Path.Combine(root, "local-server.json");
            if (File.Exists(state))
            {
                try
                {
                    var prev = ReadStateUrl(File.ReadAllText(state));
                    if (!string.IsNullOrEmpty(prev) && Answers(prev)) return prev;
                }
                catch
                {
                    // estado ilegible: se arranca uno nuevo
                }
            }

            var bin = Resolve();
            var port = FreePort();
            var url = "http://127.0.0.1:" + port;
            var data = Path.Combine(root, "data");
            Directory.CreateDirectory(data);
            var log = Path.Combine(root, "collector.log");

            var psi = new ProcessStartInfo
            {
                FileName = bin,
                Arguments = port.ToString() + " \"" + data + "\"",
                UseShellExecute = false,
                CreateNoWindow = true,
                RedirectStandardOutput = true,
                RedirectStandardError = true
            };
            var proc = Process.Start(psi);
            if (proc == null)
            {
                throw new CollectorError("telemetry-collector-died", "no se pudo arrancar " + bin);
            }
            // El colector no debe morir con el cliente: sus salidas van a un
            // log propio, nunca a un buffer que se cierra al salir.
            proc.OutputDataReceived += (s, e) => Append(log, e.Data);
            proc.ErrorDataReceived += (s, e) => Append(log, e.Data);
            proc.BeginOutputReadLine();
            proc.BeginErrorReadLine();

            var timeoutMs = 25000;
            var raw = Environment.GetEnvironmentVariable(ReadyEnv);
            if (!string.IsNullOrWhiteSpace(raw) &&
                double.TryParse(raw.Trim(), out var secs)) timeoutMs = (int)(secs * 1000);

            var deadline = DateTime.UtcNow.AddMilliseconds(timeoutMs);
            while (DateTime.UtcNow < deadline)
            {
                if (Answers(url))
                {
                    File.WriteAllText(state,
                        "{\"url\":\"" + url + "\",\"pid\":" + proc.Id +
                        ",\"binary\":\"" + bin.Replace("\\", "\\\\") + "\"}");
                    return url;
                }
                if (proc.HasExited)
                {
                    throw new CollectorError("telemetry-collector-died",
                        "el colector murio al arrancar (rc=" + proc.ExitCode + "); mira " + log);
                }
                Thread.Sleep(200);
            }
            try { proc.Kill(); } catch { }
            throw new CollectorError("telemetry-collector-timeout", "no contesto en " + url + "; mira " + log);
        }

        private static void Append(string path, string line)
        {
            if (string.IsNullOrEmpty(line)) return;
            try { File.AppendAllText(path, line + Environment.NewLine); } catch { }
        }

        private static string ReadStateUrl(string raw)
        {
            const string key = "\"url\"";
            var i = raw.IndexOf(key, StringComparison.Ordinal);
            if (i < 0) return null;
            var start = raw.IndexOf('"', raw.IndexOf(':', i) + 1);
            if (start < 0) return null;
            var end = raw.IndexOf('"', start + 1);
            return end > start ? raw.Substring(start + 1, end - start - 1) : null;
        }
    }
}
