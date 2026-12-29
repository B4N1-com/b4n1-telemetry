<p align="center">
  <img src="../b4n1telemetry_presentation.png" alt="B4N1 Telemetry — Errors with frames, grouped, on your own disk." width="100%" />
</p>

<div align="center">

# 📊 b4n1-telemetry

[English](../README.md) · [Español](README.es.md) · [Deutsch](README.de.md) · [Français](README.fr.md) · [Italiano](README.it.md) · [Português (BR)](README.pt-BR.md) · [Русский](README.ru.md) · [العربية](README.ar.md) · [हिन्दी](README.hi.md) · [日本語](README.ja.md) · [한국어](README.ko.md) · [中文](README.zh-CN.md)

**Télémétrie souveraine. Des événements dans, une file d'attente durable sur le disque local, une lecture API et une interface utilisateur de terminal : pas de compte SaaS, pas de flotte d'agents, rien ne quitte la machine.**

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

> **📖 Manuel complet — [b4n1-com.github.io/b4n1-telemetry](https://b4n1-com.github.io/b4n1-telemetry/)**

</div>

---

## 📦 Installation — 7 registres, 1 contrat filaire

| Enregistrement | Langue | Emballer | Commande |
|----------|----------|---------|---------|
| **PyPI** | Python 3.10+ | `b4n1-telemetry` | `pip install b4n1-telemetry` |
| **npm** | Node.js | `b4n1-telemetry` | `npm install b4n1-telemetry` |
| **NuGet** | .NET / C# | `B4n1.Telemetry` | `dotnet add package B4n1.Telemetry` |
| **RubyGems** | Ruby | `b4n1-telemetry` | `gem install b4n1-telemetry` |
| **Packagist** | PHP 8.1+ | `b4n1/b4n1-telemetry` | `composer require b4n1/b4n1-telemetry` |
| **Go** | Go 1.21+ | `b4n1-telemetry/sdks/go` | `go get github.com/B4N1-com/b4n1-telemetry/sdks/go` |
| **Maven Central** | Java 11+ | `com.b4n1:b4n1-telemetry` | `com.b4n1:b4n1-telemetry:0.1.6` (0.1.6 en attente là-bas) |

Chaque client parle du même contrat — `POST /api/v1/events` avec un JSON une série d'enveloppes et un jeton au porteur - de sorte que le collecteur s'exécute une fois et que n'importe lequel des clients lui parle.

---

## 🚀 Démarrage rapide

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

## ⚡ Ce que ça fait

| Capacité | Ce que vous obtenez |
|------------|--------------|
| **File d'attente durable** | Les événements sont écrits dans le magasin local avant d'être reconnus ; un redémarrage ne perd pas le lot que vous pensiez avoir envoyé. |
| **De vraies traces** | Les images sont capturées en cours de processus et non reconstruites à partir des lignes de journal. |
| ** Lavage des informations personnelles lors de l'ingestion ** | Ce qui est filtré avant d’atterrir ne peut pas fuir plus tard. |
| **Chaîne causale** | Un identifiant de corrélation renvoie le chemin complet emprunté par une requête, dans l'ordre. |
| **Problèmes groupés** | Normalisation plus une fusion de similarité mesurée : précision 1,00 / rappel 0,72 sur le corpus étiqueté, épinglé par la suite de tests. |
| **Empreinte délimitée** | Le magasin se compacte en fonction d'une limite d'octets que vous avez définie ; une série complète de 10 000 événements a mesuré 17 Mio de résident. |
| **Lecture auto-hébergée** | Requête, problèmes, trace et statistiques sur le même API les clients écrivent. |

---

## 🖥 Le collecteur : vous ne le déployez pas

Les packages ci-dessus sont le *client*. La pièce qui stocke et sert le
events est le **collecteur** (`telemetry-server`), et ce n'est pas quelque chose que vous
doit être exécuté manuellement : **la première fois qu'un client est utilisé, il télécharge le
collecteur de la version de ce référentiel pour `v<version>`, vérifie son
SHA-256 contre les mêmes tags `SHA256SUMS`, le démarre sur un port local libre et
l'utilise**. Chaque appel ultérieur réutilise ce processus ; plus aucun réseau n’est nécessaire.

- Cache et état : `<cache>/b4n1/b4n1-telemetry/<version>/` (le collectionneur et
  son répertoire de données y réside).
- Pointez plutôt votre propre collectionneur : `B4N1_TELEMETRY_URL=http://host:9450`
  (plus `B4N1_TELEMETRY_TOKEN`) et aucun processus local n'est démarré.
- Ne jamais en démarrer un : `B4N1_TELEMETRY_LOCAL_SERVER=0`.
- Hors ligne / air-gapé : `B4N1_TELEMETRY_SERVER_BIN=/path/to/telemetry-server`.

## 🖥 Prise en charge de la plateforme

| Plate-forme | Architectures |
|----------|---------------|
| **Linux** | x86_64, bras64, x86 |
| **macOS** | x86_64, bras64 |
| **Windows** | x86_64, x86 |

Le collecteur est un processus sans dépendances externes ; les clients sont minces HTTP.

---

## 📄 Licence

Licence Business Source 1.1 — voir [LICENCE](../LICENSE) et [EULA.SMS](../EULA.txt).

