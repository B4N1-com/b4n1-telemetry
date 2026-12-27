<p align="center">
  <img src="../b4n1telemetry_presentation.png" alt="B4N1 Telemetry — Errors with frames, grouped, on your own disk." width="100%" />
</p>

<div align="center">

# 📊 b4n1-telemetry

[English](../README.md) · [Español](README.es.md) · [Deutsch](README.de.md) · [Français](README.fr.md) · [Italiano](README.it.md) · [Português (BR)](README.pt-BR.md) · [Русский](README.ru.md) · [العربية](README.ar.md) · [हिन्दी](README.hi.md) · [日本語](README.ja.md) · [한국어](README.ko.md) · [中文](README.zh-CN.md)

**主权遥测。事件，本地磁盘上的持久队列，读取 API 和终端 UI 输出 - 没有 SaaS 帐户，没有代理团队，没有任何东西离开机器。**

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

> **📖 完整手册 — [b4n1-com.github.io/b4n1-telemetry](https://b4n1-com.github.io/b4n1-telemetry/)**

</div>

---

## 📦 安装 — 7 个注册表，1 个电汇合同

| 登记处 | 语言 | 包裹 | 命令 |
|----------|----------|---------|---------|
| **PyPI** | Python 3.10+ | `b4n1-telemetry` | `pip install b4n1-telemetry` |
| **npm** | Node.js | `b4n1-telemetry` | `npm install b4n1-telemetry` |
| **NuGet** | .NET / C# | `B4n1.Telemetry` | `dotnet add package B4n1.Telemetry` |
| **RubyGems** | Ruby | `b4n1-telemetry` | `gem install b4n1-telemetry` |
| **Packagist** | PHP 8.1+ | `b4n1/b4n1-telemetry` | `composer require b4n1/b4n1-telemetry` |
| **Go** | Go 1.21+ | `b4n1-telemetry/sdks/go` | `go get github.com/B4N1-com/b4n1-telemetry/sdks/go` |
| **Maven 中央** | Java 11+ | `com.b4n1:b4n1-telemetry` | `com.b4n1:b4n1-telemetry:0.1.1` （0.1.6 待定） |

每个客户都讲同一份合同—— `POST /api/v1/events` 与一个 JSON 一组信封和一个不记名令牌——因此收集器运行一次，任何客户端都可以与它对话。

---

## 🚀 快速入门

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

## ⚡ 它的作用

| 能力 | 你得到什么 |
|------------|--------------|
| **持久队列** | 事件在被确认之前被写入本地存储；重新启动不会丢失您认为已发送的批次。 |
| **真实的回溯** | 帧是在进程中捕获的，而不是从日志行重建的。 |
| **摄取时清除 PII** | 降落前经过过滤的物质以后不会泄漏。 |
| **因果链** | 一个相关 ID 按顺序返回请求所采用的整个路径。 |
| **分组问题** | 标准化加上测量的相似性合并：标记语料库上的精度 1.00 / 召回率 0.72，由测试套件固定。 |
| **有界足迹** | 存储压缩到您设置的字节上限；完整运行 10 000 个事件测量了 17 MiB 驻留。 |
| **自托管阅读** | 查询、问题、跟踪和统计数据 API 客户写信给。 |

---

## 🖥 收集器：你不部署它

上面的包是*客户端*。存储和服务的部分
events 是 **collector** (`telemetry-server`），这不是你的东西
必须手动运行：**第一次使用客户端时，它会下载
来自此存储库版本的收集器 `v<version>`，验证其
SHA-256 针对相同标签的 `SHA256SUMS`，在空闲的本地端口上启动它并且
使用它**。以后的每个调用都会重用该进程；不再需要网络。

- 缓存和状态： `<cache>/b4n1/b4n1-telemetry/<version>/` （收集者和
  它的数据目录就在那里）。
- 指向你自己的收集器： `B4N1_TELEMETRY_URL=http://host:9450`
  （加 `B4N1_TELEMETRY_TOKEN`）并且没有启动本地进程。
- 永远不要开始： `B4N1_TELEMETRY_LOCAL_SERVER=0`。
- 离线/气隙： `B4N1_TELEMETRY_SERVER_BIN=/path/to/telemetry-server`。

## 🖥 平台支持

| 平台 | 架构 |
|----------|---------------|
| **Linux** | x86_64、arm64、x86 |
| **macOS** | x86_64、arm64 |
| **Windows** | x86_64, x86 |

收集器是一个没有外部依赖的进程；客户是薄薄的包装纸 HTTP。

---

## 📄 许可证

商业源许可证 1.1 — 请参阅 [许可证](../LICENSE) 和 [EULA。TXT](../EULA.txt)。

