<p align="center">
  <img src="../b4n1telemetry_presentation.png" alt="B4N1 Telemetry — Errors with frames, grouped, on your own disk." width="100%" />
</p>

<div align="center">

# 📊 b4n1-telemetry

[English](../README.md) · [Español](README.es.md) · [Deutsch](README.de.md) · [Français](README.fr.md) · [Italiano](README.it.md) · [Português (BR)](README.pt-BR.md) · [Русский](README.ru.md) · [العربية](README.ar.md) · [हिन्दी](README.hi.md) · [日本語](README.ja.md) · [한국어](README.ko.md) · [中文](README.zh-CN.md)

**Telemetria soberana. Eventos em, uma fila durável no disco local, uma leitura API e uma interface de usuário de terminal — sem conta SaaS, sem frota de agentes, nada saindo da máquina.**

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

## 📦 Instalação — 7 registros, 1 contrato de transferência

| Registro | Linguagem | Pacote | Comando |
|----------|----------|---------|---------|
| **PyPI** | Python 3.10+ | `b4n1-telemetry` | `pip install b4n1-telemetry` |
| **npm** | Node.js | `b4n1-telemetry` | `npm install b4n1-telemetry` |
| **NuGet** | .NET / C# | `B4n1.Telemetry` | `dotnet add package B4n1.Telemetry` |
| **RubyGems** | Ruby | `b4n1-telemetry` | `gem install b4n1-telemetry` |
| **Packagist** | PHP 8.1+ | `b4n1/b4n1-telemetry` | `composer require b4n1/b4n1-telemetry` |
| **Go** | Go 1.21+ | `b4n1-telemetry/sdks/go` | `go get github.com/B4N1-com/b4n1-telemetry/sdks/go` |
| **Maven Central** | Java 11+ | `com.b4n1:b4n1-telemetry` | `com.b4n1:b4n1-telemetry:0.1.6` (0.1.6 pendente lá) |

Cada cliente fala o mesmo contrato - `POST /api/v1/events` com um JSON conjunto de envelopes e um token ao portador - para que o coletor seja executado uma vez e qualquer um dos clientes fale com ele.

---

## 🚀 Início rápido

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

## ⚡ O que faz

| Capacidade | O que você ganha |
|------------|--------------|
| **Fila durável** | Os eventos são gravados na loja local antes de serem reconhecidos; uma reinicialização não perde o lote que você pensou ter enviado. |
| **Traços reais** | Os quadros são capturados em processo, não reconstruídos a partir de linhas de registro. |
| **Esfregação de PII na ingestão** | O que é filtrado antes de pousar não pode vazar depois. |
| **Cadeia causal** | Um ID de correlação retorna todo o caminho que uma solicitação percorreu, em ordem. |
| **Problemas agrupados** | Normalização mais uma mesclagem de similaridade medida: precisão 1,00 / recall 0,72 no corpus rotulado, fixado pelo conjunto de testes. |
| **Pegada limitada** | A loja é compactada para um limite de bytes que você define; uma série completa de 10.000 eventos mediu 17 MiB residentes. |
| **Leitura auto-hospedada** | Consulta, problemas, rastreamento e estatísticas sobre o mesmo API para quem os clientes escrevem. |

---

## 🖥 O coletor: você não implanta

Os pacotes acima são o *cliente*. A peça que armazena e serve o
events é o **colecionador** (`telemetry-server`), e não é algo que você
tem que ser executado manualmente: **na primeira vez que um cliente é usado, ele baixa o
coletor do lançamento deste repositório para `v<version>`, verifica sua
SHA-256 contra a mesma tag `SHA256SUMS`, inicia-o em uma porta local livre e
usa**. Cada chamada posterior reutiliza esse processo; nenhuma rede é necessária novamente.

- Cache e estado: `<cache>/b4n1/b4n1-telemetry/<version>/` (o coletor e
  seu diretório de dados reside lá).
- Aponte para seu próprio coletor: `B4N1_TELEMETRY_URL=http://host:9450`
  (mais `B4N1_TELEMETRY_TOKEN`) e nenhum processo local é iniciado.
- Nunca comece um: `B4N1_TELEMETRY_LOCAL_SERVER=0`.
- Off-line / sem ar: `B4N1_TELEMETRY_SERVER_BIN=/path/to/telemetry-server`.

## 🖥 Suporte de plataforma

| Plataforma | Arquiteturas |
|----------|---------------|
| **Linux** | x86_64, arm64, x86 |
| **macOS** | x86_64, arm64 |
| **Windows** | x86_64, x86 |

O coletor é um processo sem dependências externas; os clientes são invólucros finos HTTP.

---

## 📄 Licença

Licença de fonte comercial 1.1 — consulte [LICENÇA](../LICENSE) e [EULA.TXT](../EULA.txt).

