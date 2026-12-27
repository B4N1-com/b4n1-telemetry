<p align="center">
  <img src="../b4n1telemetry_presentation.png" alt="B4N1 Telemetry — Errors with frames, grouped, on your own disk." width="100%" />
</p>

<div align="center">

# 📊 b4n1-telemetry

[English](../README.md) · [Español](README.es.md) · [Deutsch](README.de.md) · [Français](README.fr.md) · [Italiano](README.it.md) · [Português (BR)](README.pt-BR.md) · [Русский](README.ru.md) · [العربية](README.ar.md) · [हिन्दी](README.hi.md) · [日本語](README.ja.md) · [한국어](README.ko.md) · [中文](README.zh-CN.md)

**Суверенная телеметрия. События, устойчивая очередь на локальном диске, чтение API и пользовательский интерфейс терминала — ни учетной записи SaaS, ни парка агентов, ничего не покидает машину.**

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

> **📖 Полное руководство — [b4n1-com.github.io/b4n1-telemetry](https://b4n1-com.github.io/b4n1-telemetry/)**

</div>

---

## 📦 Установка — 7 реестров, 1 проводной договор

| Реестр | Язык | Упаковка | Команда |
|----------|----------|---------|---------|
| **PyPI** | Python 3.10+ | `b4n1-telemetry` | `pip install b4n1-telemetry` |
| **npm** | Node.js | `b4n1-telemetry` | `npm install b4n1-telemetry` |
| **NuGet** | .NET / C# | `B4n1.Telemetry` | `dotnet add package B4n1.Telemetry` |
| **RubyGems** | Ruby | `b4n1-telemetry` | `gem install b4n1-telemetry` |
| **Packagist** | PHP 8.1+ | `b4n1/b4n1-telemetry` | `composer require b4n1/b4n1-telemetry` |
| **Go** | Go 1.21+ | `b4n1-telemetry/sdks/go` | `go get github.com/B4N1-com/b4n1-telemetry/sdks/go` |
| **Maven Центральный** | Java 11+ | `com.b4n1:b4n1-telemetry` | `com.b4n1:b4n1-telemetry:0.1.1` (там ожидается версия 0.1.6) |

Каждый клиент говорит об одном и том же контракте — `POST /api/v1/events` с JSON массив конвертов и токена на предъявителя — поэтому сборщик запускается один раз, и любой из клиентов обращается к нему.

---

## 🚀 Быстрый старт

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

## ⚡ Что он делает

| Возможность | Что вы получаете |
|------------|--------------|
| **Постоянная очередь** | События записываются в локальное хранилище до их подтверждения; перезапуск не потеряет пакет, который, как вы думали, вы отправили. |
| **Настоящие следы** | Кадры захватываются в процессе, а не восстанавливаются из строк журнала. |
| **Очистка личных данных при приеме пищи** | То, что отфильтровано до того, как попадет на землю, не может просочиться позже. |
| **Причинно-следственная цепочка** | Один идентификатор корреляции возвращает весь путь, пройденный запросом, по порядку. |
| **Сгруппированные проблемы** | Нормализация плюс измеренное слияние сходства: точность 1,00 / полнота 0,72 для помеченного корпуса, закрепленного набором тестов. |
| **Ограниченный след** | Хранилище сжимается до установленного вами ограничения в байтах; полный цикл из 10 000 событий имел размер 17 МБ. |
| **Самостоятельное чтение** | Запрос, проблемы, отслеживание и статистика по одному и тому же API пишут клиенты. |

---

## 🖥 Сборщик: вы его не разворачиваете

Пакеты выше являются *клиентами*. Часть, которая хранит и обслуживает
события — это **сборщик** (`telemetry-server`), и это не то, что вы
приходится запускать вручную: **при первом использовании клиента он загружает
сборщик из релиза этого репозитория для `v<version>`, проверяет его
SHA-256 против того же тега `SHA256SUMS`, запускает его на свободном локальном порту и
использует его**. Каждый последующий вызов повторно использует этот процесс; сеть снова не нужна.

- Кэш и состояние: `<cache>/b4n1/b4n1-telemetry/<version>/` (коллекционер и
  его каталог данных находится там).
- Вместо этого укажите на своего коллекционера: `B4N1_TELEMETRY_URL=http://host:9450`
  (плюс `B4N1_TELEMETRY_TOKEN`), и локальный процесс не запускается.
- Никогда не начинайте: `B4N1_TELEMETRY_LOCAL_SERVER=0`.
- Оффлайн/с воздушным зазором: `B4N1_TELEMETRY_SERVER_BIN=/path/to/telemetry-server`.

## 🖥 Поддержка платформы

| Платформа | Архитектуры |
|----------|---------------|
| **Linux** | x86_64, arm64, x86 |
| **macOS** | x86_64, arm64 |
| **Windows** | х86_64, х86 |

Сборщик — это один процесс без внешних зависимостей; клиенты - тонкие обертки HTTP.

---

## 📄 Лицензия

Лицензия Business Source 1.1 — см. [ЛИЦЕНЗИЯ](../LICENSE) и [EULA.текст](../EULA.txt).

