<p align="center">
  <img src="../b4n1telemetry_presentation.png" alt="B4N1 Telemetry — Errors with frames, grouped, on your own disk." width="100%" />
</p>

<div align="center">

# 📊 b4n1-telemetry

[English](../README.md) · [Español](README.es.md) · [Deutsch](README.de.md) · [Français](README.fr.md) · [Italiano](README.it.md) · [Português (BR)](README.pt-BR.md) · [Русский](README.ru.md) · [العربية](README.ar.md) · [हिन्दी](README.hi.md) · [日本語](README.ja.md) · [한국어](README.ko.md) · [中文](README.zh-CN.md)

**Telemetría soberana. Eventos en, una cola duradera en el disco local, una lectura API y una interfaz de usuario de terminal: sin cuenta SaaS, sin flota de agentes, nada sale de la máquina.**

[![License](https://img.shields.io/badge/license-BUSL--1.1-blue.svg)](../LICENSE)
[![PyPI](https://img.shields.io/pypi/v/b4n1-telemetry.svg)](https://pypi.org/project/b4n1-telemetry/)
[![PyPI downloads](https://img.shields.io/pypi/dm/b4n1-telemetry.svg)](https://pypi.org/project/b4n1-telemetry/)
[![Pepy downloads](https://img.shields.io/pepy/dt/b4n1-telemetry.svg)](https://pepy.tech/project/b4n1-telemetry)
[![npm](https://img.shields.io/npm/v/b4n1-telemetry.svg)](https://www.npmjs.com/package/b4n1-telemetry)
[![npm downloads](https://img.shields.io/npm/dm/b4n1-telemetry.svg)](https://www.npmjs.com/package/b4n1-telemetry)
[![NuGet](https://img.shields.io/nuget/v/B4n1.Telemetry.svg)](https://www.nuget.org/packages/B4n1.Telemetry)
[![NuGet downloads](https://img.shields.io/nuget/dt/B4n1.Telemetry.svg)](https://www.nuget.org/packages/B4n1.Telemetry)
[![RubyGems](https://img.shields.io/gem/v/b4n1-telemetry.svg)](https://rubygems.org/gems/b4n1-telemetry)
[![Packagist](https://img.shields.io/packagist/v/b4n1/b4n1-telemetry.svg)](https://packagist.org/packages/b4n1/b4n1-telemetry)
[![Go Reference](https://pkg.go.dev/badge/github.com/B4N1-com/b4n1-telemetry/sdks/go.svg)](https://pkg.go.dev/github.com/B4N1-com/b4n1-telemetry/sdks/go)

> **📖 Manual completo — [b4n1-com.github.io/b4n1-telemetry](https://b4n1-com.github.io/b4n1-telemetry/)**

</div>

---

## 📦 Instalación: 7 registros, 1 contrato electrónico

| Registro | Idioma | Paquete | Dominio |
|----------|----------|---------|---------|
| **PyPI** | Python 3.10+ | `b4n1-telemetry` | `pip install b4n1-telemetry` |
| **npm** | Node.js | `b4n1-telemetry` | `npm install b4n1-telemetry` |
| **NuGet** | .NET / C# | `B4n1.Telemetry` | `dotnet add package B4n1.Telemetry` |
| **RubyGems** | Ruby | `b4n1-telemetry` | `gem install b4n1-telemetry` |
| **Packagist** | PHP 8.1+ | `b4n1/b4n1-telemetry` | `composer require b4n1/b4n1-telemetry` |
| **Go** | Go 1.21+ | `b4n1-telemetry/sdks/go` | `go get github.com/B4N1-com/b4n1-telemetry/sdks/go` |
| **Maven Central** | Java 11+ | `com.b4n1:b4n1-telemetry` | `com.b4n1:b4n1-telemetry:0.1.6` (0.1.6 pendiente ahí) |

Cada cliente habla el mismo contrato. `POST /api/v1/events` con un JSON conjunto de sobres y una ficha al portador, de modo que el recolector se ejecuta una vez y cualquiera de los clientes le habla.

---

## 🚀 Inicio rápido

```python
# Python
import b4n1_telemetry

b4n1_telemetry.init(app="checkout")
b4n1_telemetry.capture("payment failed", level="error", module="payments",
                       correlation_id="req-42")
b4n1_telemetry.flush()
```

```javascript
// Node.js
const telemetry = require('b4n1-telemetry');

telemetry.init({ app: 'checkout' });
telemetry.capture('payment failed', { level: 'error', module: 'payments', correlationId: 'req-42' });
await telemetry.flush();
```

```csharp
// .NET / C#
using B4n1.Telemetry;

Telemetry.Init(new Options { App = "checkout" });
Telemetry.InstallUncaughtHandlers();
Telemetry.Capture("payment failed", "error", "payments");
```

```ruby
# Ruby
require "b4n1_telemetry"

B4N1Telemetry.init(app: "checkout")
B4N1Telemetry.correlation_id = "req-42"
B4N1Telemetry.capture("payment failed", level: "error", component: "payments")
B4N1Telemetry.flush(2.0)
```

```php
// PHP
\B4n1\Telemetry\Telemetry::init(['app' => 'checkout']);
\B4n1\Telemetry\Telemetry::installErrorHandlers();
\B4n1\Telemetry\Telemetry::capture('payment failed', component: 'payments');
```

```go
// Go
import telem "github.com/B4N1-com/b4n1-telemetry/sdks/go"

telem.Init(telem.Options{App: "checkout"})
defer telem.Close()
telem.Capture("error", "payment failed", "payments", nil)
```

---

## ⚡ Qué hace

| Capacidad | lo que obtienes |
|------------|--------------|
| **Cola duradera** | Los eventos se escriben en la tienda local antes de que se reconozcan; un reinicio no pierde el lote que creía haber enviado. |
| **Rastros reales** | Los fotogramas se capturan durante el proceso, no se reconstruyen a partir de líneas de registro. |
| **Lavado de PII al ingerir** | Lo que se filtra antes de aterrizar no puede filtrarse más tarde. |
| **Cadena causal** | Una identificación de correlación devuelve la ruta completa que tomó una solicitud, en orden. |
| **Temas agrupados** | Normalización más una combinación de similitud medida: precisión 1,00/recuperación 0,72 en el corpus etiquetado, fijado por el conjunto de pruebas. |
| **Huella delimitada** | La tienda se compacta hasta un límite de bytes que usted establezca; una serie completa de 10 000 eventos midió 17 MiB residentes. |
| **Lectura autohospedada** | Consulta, incidencias, seguimiento y estadísticas sobre el mismo. API los clientes escriben. |

---

## 🖥 El coleccionista: no lo despliegas

Los paquetes anteriores son el *cliente*. La pieza que almacena y sirve al
eventos es el **coleccionista** (`telemetry-server`), y no es algo que usted
debe ejecutarse manualmente: **la primera vez que se utiliza un cliente, descarga el
recopilador de la versión de este repositorio para `v<version>`, verifica su
SHA-256 contra la misma etiqueta `SHA256SUMS`, lo inicia en un puerto local libre y
lo usa**. Cada llamada posterior reutiliza ese proceso; no se necesita ninguna red nuevamente.

- Caché y estado: `<cache>/b4n1/b4n1-telemetry/<version>/` (el coleccionista y
  su directorio de datos se encuentra allí).
- En su lugar, señale a su propio coleccionista: `B4N1_TELEMETRY_URL=http://host:9450`
  (más `B4N1_TELEMETRY_TOKEN`) y no se inicia ningún proceso local.
- Nunca inicies uno: `B4N1_TELEMETRY_LOCAL_SERVER=0`.
- Sin conexión / con espacio de aire: `B4N1_TELEMETRY_SERVER_BIN=/path/to/telemetry-server`.

## 🖥 Soporte de plataforma

| Plataforma | Arquitecturas |
|----------|---------------|
| **Linux** | x86_64, arm64, x86 |
| **macOS** | x86_64, arm64 |
| **Windows** | x86_64, x86 |

El recopilador es un proceso sin dependencias externas; los clientes son delgados envoltorios HTTP.

---

## 📄 Licencia

Licencia de origen empresarial 1.1: consulte [LICENCIA](../LICENSE) y [EULA.TXT](../EULA.txt).

