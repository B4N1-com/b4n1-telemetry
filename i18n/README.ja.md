<p align="center">
  <img src="../b4n1telemetry_presentation.png" alt="B4N1 Telemetry — Errors with frames, grouped, on your own disk." width="100%" />
</p>

<div align="center">

# 📊 b4n1-telemetry

[English](../README.md) · [Español](README.es.md) · [Deutsch](README.de.md) · [Français](README.fr.md) · [Italiano](README.it.md) · [Português (BR)](README.pt-BR.md) · [Русский](README.ru.md) · [العربية](README.ar.md) · [हिन्दी](README.hi.md) · [日本語](README.ja.md) · [한국어](README.ko.md) · [中文](README.zh-CN.md)

**ソブリンテレメトリ。イベント、ローカル ディスク上の永続キュー、読み取り API そしてターミナル UI が出力されます。SaaS アカウントもエージェント フリートも、マシンから何も出ません。**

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

> **📖 完全なマニュアル — [b4n1-com.github.io/b4n1-telemetry](https://b4n1-com.github.io/b4n1-telemetry/)**

</div>

---

## 📦 インストール — 7 つのレジストリ、1 つの通信契約

| レジストリ | 言語 | パッケージ | 指示 |
|----------|----------|---------|---------|
| **PyPI** | Python 3.10+ | `b4n1-telemetry` | `pip install b4n1-telemetry` |
| **npm** | Node.js | `b4n1-telemetry` | `npm install b4n1-telemetry` |
| **NuGet** | .NET / C# | `B4n1.Telemetry` | `dotnet add package B4n1.Telemetry` |
| **RubyGems** | Ruby | `b4n1-telemetry` | `gem install b4n1-telemetry` |
| **Packagist** | PHP 8.1+ | `b4n1/b4n1-telemetry` | `composer require b4n1/b4n1-telemetry` |
| **Go** | Go 1.21+ | `b4n1-telemetry/sdks/go` | `go get github.com/B4N1-com/b4n1-telemetry/sdks/go` |
| **Maven 中央** | Java 11+ | `com.b4n1:b4n1-telemetry` | `com.b4n1:b4n1-telemetry:0.1.6` (0.1.6は保留中です) |

すべてのクライアントは同じ契約を話します — `POST /api/v1/events` と JSON エンベロープの配列とベアラー トークン - したがって、コレクターは 1 回実行され、クライアントのいずれかがコレクターと通信します。

---

## 🚀 クイックスタート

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

## ⚡ 機能

| 能力 | 得られるもの |
|------------|--------------|
| **耐久性のあるキュー** | イベントは、確認される前にローカル ストアに書き込まれます。再起動しても、送信したはずのバッチは失われません。 |
| **実際のバックトレース** | フレームはログ行から再構築されるのではなく、プロセス中にキャプチャされます。 |
| **取り込み時の PII スクラブ** | 着地前にろ過されたものは、後で漏れることはありません。 |
| **因果連鎖** | 1 つの相関 ID は、リクエストがたどったパス全体を順番に返します。 |
| **グループ化された問題** | 正規化と測定された類似性のマージ: テスト スイートによって固定されたラベル付きコーパスの精度 1.00 / 再現率 0.72。 |
| **境界のあるフットプリント** | ストアは、設定したバイト キャップに圧縮されます。 10,000 イベントのフル実行では、17 MiB の常駐が測定されました。 |
| **自己ホスト型の読み取り** | 同じものに対するクエリ、問題、トレース、統計 API クライアントが手紙を書きます。 |

---

## 🖥 コレクター: あなたはそれを展開しません

上記のパッケージは *クライアント* です。を保存し提供する部分
events は **コレクター** (`telemetry-server`）そしてそれはあなたのものではありません
手動で実行する必要があります: **クライアントを初めて使用するとき、クライアントは
このリポジトリのリリースのコレクター `v<version>`、それを検証します
SHA-256 同じタグに対して `SHA256SUMS`、空いているローカルポートで起動し、
それを使用します**。その後の呼び出しごとにそのプロセスが再利用されます。ネットワークはもう必要ありません。

- キャッシュと状態: `<cache>/b4n1/b4n1-telemetry/<version>/` (コレクターと
  データ ディレクトリがそこに存在します)。
- 代わりに自分のコレクターを指してください: `B4N1_TELEMETRY_URL=http://host:9450`
  （プラス `B4N1_TELEMETRY_TOKEN`) ローカルプロセスは開始されません。
- 決して始めないでください: `B4N1_TELEMETRY_LOCAL_SERVER=0`。
- オフライン/エアギャップ: `B4N1_TELEMETRY_SERVER_BIN=/path/to/telemetry-server`。

## 🖥 プラットフォームのサポート

| プラットフォーム | アーキテクチャ |
|----------|---------------|
| **Linux** | x86_64、arm64、x86 |
| **macOS** | x86_64、arm64 |
| **Windows** | x86_64、x86 |

コレクターは外部依存関係のない 1 つのプロセスです。クライアントは薄いラッパーです HTTP。

---

## 📄ライセンス

ビジネス ソース ライセンス 1.1 — [ライセンス] を参照](../LICENSE) そして [EULA。TXT](../EULA.txt)。

