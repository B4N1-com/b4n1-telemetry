'use strict';
/**
 * collector.js — el CUADERNO, traido y arrancado por el cliente al primer uso.
 *
 * El paquete publicado es la pluma: manda eventos por HTTP. El colector
 * (`telemetry-server`) viaja como asset del release; sin el, los eventos se
 * quedaban en cola y se perdian (publicar media herramienta).
 *
 * Contrato identico al resto del ecosistema (b4n1-audit 70feb433c):
 *   1. `B4N1_TELEMETRY_SERVER_BIN` es la puerta offline y GANA siempre.
 *   2. cache en `<cache>/b4n1/b4n1-telemetry/<version>/<platform>/` con su
 *      SHA256SUMS; un segundo uso no toca la red pero SI re-verifica el sha.
 *   3. primer uso: descarga asset + SHA256SUMS del MISMO tag v<version>.
 *   4. sin red → `telemetry-download-failed` diciendo fichero, ruta y variable.
 *   5. plataforma no publicada → `telemetry-unsupported-platform`.
 */

const fs = require('fs');
const os = require('os');
const path = require('path');
const net = require('net');
const http = require('http');
const https = require('https');
const crypto = require('crypto');
const { spawn } = require('child_process');

const BIN_ENV = 'B4N1_TELEMETRY_SERVER_BIN';
const CACHE_ENV = 'B4N1_TELEMETRY_CACHE_DIR';
const BASE_ENV = 'B4N1_TELEMETRY_RELEASE_BASE_URL';
const OFF_ENV = 'B4N1_TELEMETRY_LOCAL_SERVER';
const CRATE = 'b4n1-telemetry';
const ASSET = 'telemetry-server';
const DEFAULT_BASE = 'https://github.com/B4N1-com/b4n1-telemetry/releases/download';
const PUBLISHED = ['linux-amd64', 'linux-arm64', 'linux-ia32', 'macos-x64', 'macos-arm64', 'windows-amd64', 'windows-ia32'];

function version() {
  return require('../package.json').version;
}

function platformKey() {
  const p = process.platform;
  const a = process.arch;
  if (p === 'linux') return a === 'x64' ? 'linux-amd64' : a === 'arm64' ? 'linux-arm64' : a === 'ia32' ? 'linux-ia32' : null;
  if (p === 'darwin') return a === 'x64' ? 'macos-x64' : a === 'arm64' ? 'macos-arm64' : null;
  if (p === 'win32') return a === 'x64' ? 'windows-amd64' : a === 'ia32' ? 'windows-ia32' : null;
  return null;
}

function assetName(plat) {
  return plat.startsWith('windows-') ? `${ASSET}-${plat}.exe` : `${ASSET}-${plat}`;
}

function cacheRoot() {
  const override = (process.env[CACHE_ENV] || '').trim();
  if (override) return override;
  const base = process.env.XDG_CACHE_HOME || (process.platform === 'win32'
    ? (process.env.LOCALAPPDATA || path.join(os.homedir(), 'AppData', 'Local'))
    : path.join(os.homedir(), '.cache'));
  return path.join(base, 'b4n1', CRATE, version());
}

function fail(code, message) {
  const e = new Error(`${code}: ${message}`);
  e.code = code;
  return e;
}

function sha256(file) {
  return crypto.createHash('sha256').update(fs.readFileSync(file)).digest('hex');
}

function fetchText(url) {
  return new Promise((resolve, reject) => {
    const mod = url.startsWith('https:') ? https : http;
    mod.get(url, (res) => {
      if (res.statusCode !== 200) {
        res.resume();
        return reject(new Error(`HTTP ${res.statusCode}`));
      }
      let data = '';
      res.setEncoding('utf8');
      res.on('data', (d) => { data += d; });
      res.on('end', () => resolve(data));
    }).on('error', reject);
  });
}

function download(url, dest) {
  return new Promise((resolve, reject) => {
    const mod = url.startsWith('https:') ? https : http;
    mod.get(url, (res) => {
      if (res.statusCode !== 200) {
        res.resume();
        return reject(new Error(`HTTP ${res.statusCode}`));
      }
      const out = fs.createWriteStream(dest);
      res.pipe(out);
      out.on('finish', () => out.close(() => resolve(dest)));
      out.on('error', reject);
    }).on('error', reject);
  });
}

/** Descarga/cachea/verifica el colector y devuelve su ruta. */
async function resolveCollector() {
  // B4N1_TELEMETRY_BIN es el nombre uniforme del ecosistema; el nombre
  // propio del colector sigue valiendo como alias.
  const explicit = (process.env.B4N1_TELEMETRY_BIN || process.env[BIN_ENV] || '').trim();
  if (explicit) {
    if (!fs.existsSync(explicit)) {
      throw fail('telemetry-binary-not-found', `${BIN_ENV}=${explicit} no existe (la variable es la puerta offline y no cae a otra ruta)`);
    }
    return explicit;
  }
  const plat = platformKey();
  if (!plat || !PUBLISHED.includes(plat)) {
    throw fail('telemetry-unsupported-platform', `plataforma "${process.platform}/${process.arch}" fuera de la matriz (${PUBLISHED.join(' ')})`);
  }
  const v = version();
  const asset = assetName(plat);
  const dir = path.join(cacheRoot(), plat);
  const file = path.join(dir, asset);
  const sums = path.join(dir, 'SHA256SUMS');
  const base = (process.env[BASE_ENV] || DEFAULT_BASE).replace(/\/$/, '');

  if (fs.existsSync(file) && fs.existsSync(sums)) {
    const want = readSums(fs.readFileSync(sums, 'utf8'), asset);
    if (want && want === sha256(file)) return file; // cache fiel: sin red
  }
  fs.mkdirSync(dir, { recursive: true });
  try {
    await download(`${base}/v${v}/${asset}`, file);
    await download(`${base}/v${v}/SHA256SUMS`, sums);
  } catch (e) {
    throw fail('telemetry-download-failed',
      `no se pudo descargar ${asset} desde ${base}/v${v} (${e.message}). descarga ${asset} y SHA256SUMS desde v${v}, ponlos en ${dir} o define ${BIN_ENV}`);
  }
  const want = readSums(fs.readFileSync(sums, 'utf8'), asset);
  const got = sha256(file);
  if (!want || want !== got) {
    fs.rmSync(file, { force: true });
    throw fail('telemetry-checksum-mismatch',
      `${asset} esperado ${want || '<sin linea en SHA256SUMS>'} y recibido ${got}; NO se ejecuta`);
  }
  fs.chmodSync(file, 0o755);
  return file;
}

function readSums(text, asset) {
  for (const line of text.split('\n')) {
    const m = line.trim().match(/^([a-f0-9]{64})\s+\*?(.+)$/);
    if (m && path.basename(m[2]) === asset) return m[1];
  }
  return null;
}

function answers(url) {
  return new Promise((resolve) => {
    const req = http.get(`${url}/api/v1/stats`, { timeout: 1500 }, (res) => {
      res.resume();
      resolve(res.statusCode === 200);
    });
    req.on('error', () => resolve(false));
    req.on('timeout', () => { req.destroy(); resolve(false); });
  });
}

function freePort() {
  return new Promise((resolve, reject) => {
    const srv = net.createServer();
    srv.on('error', reject);
    srv.listen(0, '127.0.0.1', () => {
      const p = srv.address().port;
      srv.close(() => resolve(p));
    });
  });
}

/**
 * URL del colector local, arrancandolo la primera vez. `null` si esta apagado
 * (`B4N1_TELEMETRY_LOCAL_SERVER=0`) — el llamador se queda sin cuaderno y lo
 * sabra, en vez de fingir que envia.
 */
async function ensureLocalCollector() {
  const off = (process.env[OFF_ENV] || '').trim().toLowerCase();
  if (['0', 'off', 'false', 'no'].includes(off)) return null;

  const state = path.join(cacheRoot(), 'local-server.json');
  try {
    const s = JSON.parse(fs.readFileSync(state, 'utf8'));
    if (s.pid && s.url) {
      try { process.kill(s.pid, 0); } catch (_) { s.pid = 0; }
      if (s.pid && await answers(s.url)) return s.url;
    }
  } catch (_) { /* sin estado previo */ }

  const bin = await resolveCollector();
  const port = await freePort();
  const url = `http://127.0.0.1:${port}`;
  const dataDir = path.join(cacheRoot(), 'data');
  fs.mkdirSync(dataDir, { recursive: true });
  const log = fs.openSync(path.join(cacheRoot(), 'collector.log'), 'a');
  const child = spawn(bin, [String(port), dataDir], { detached: true, stdio: ['ignore', log, log] });
  child.unref();

  const deadline = Date.now() + Number(process.env.B4N1_TELEMETRY_READY_TIMEOUT || 25000);
  while (Date.now() < deadline) {
    if (await answers(url)) {
      fs.writeFileSync(state, JSON.stringify({ pid: child.pid, url, binary: bin }));
      return url;
    }
    if (child.exitCode !== null) {
      throw fail('telemetry-collector-died', `el colector murio al arrancar (rc=${child.exitCode}); mira ${path.join(cacheRoot(), 'collector.log')}`);
    }
    await new Promise((r) => setTimeout(r, 200));
  }
  try { child.kill(); } catch (_) { /* ya murio */ }
  throw fail('telemetry-collector-timeout', `el colector no contesto en ${url}; mira ${path.join(cacheRoot(), 'collector.log')}`);
}

module.exports = { ensureLocalCollector, resolveCollector, platformKey, assetName, cacheRoot };
