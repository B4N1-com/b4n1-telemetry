<p align="center">
  <img src="../b4n1telemetry_presentation.png" alt="B4N1 Telemetry — Errors with frames, grouped, on your own disk." width="100%" />
</p>

<div align="center">

# 📊 b4n1-telemetry

[English](../README.md) · [Español](README.es.md) · [Deutsch](README.de.md) · [Français](README.fr.md) · [Italiano](README.it.md) · [Português (BR)](README.pt-BR.md) · [Русский](README.ru.md) · [العربية](README.ar.md) · [हिन्दी](README.hi.md) · [日本語](README.ja.md) · [한국어](README.ko.md) · [中文](README.zh-CN.md)

** القياس عن بعد السيادي. الأحداث الموجودة في قائمة الانتظار الدائمة على القرص المحلي، للقراءة API وواجهة مستخدم طرفية - لا يوجد حساب SaaS، ولا يوجد أسطول من الوكلاء، ولا شيء يترك الجهاز.**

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

> **📖 الدليل كاملاً — [b4n1-com.github.io/b4n1-telemetry](https://b4n1-com.github.io/b4n1-telemetry/)**

</div>

---

## 📦 التثبيت — 7 سجلات، عقد سلكي واحد

| التسجيل | لغة | طَرد | يأمر |
|----------|----------|---------|---------|
| **PyPI** | Python 3.10+ | `b4n1-telemetry` | `pip install b4n1-telemetry` |
| **npm** | Node.js | `b4n1-telemetry` | `npm install b4n1-telemetry` |
| **NuGet** | .NET / C# | `B4n1.Telemetry` | `dotnet add package B4n1.Telemetry` |
| **RubyGems** | Ruby | `b4n1-telemetry` | `gem install b4n1-telemetry` |
| **Packagist** | PHP 8.1+ | `b4n1/b4n1-telemetry` | `composer require b4n1/b4n1-telemetry` |
| **Go** | Go 1.21+ | `b4n1-telemetry/sdks/go` | `go get github.com/B4N1-com/b4n1-telemetry/sdks/go` |
| **Maven المركزية** | Java 11+ | `com.b4n1:b4n1-telemetry` | `com.b4n1:b4n1-telemetry:0.1.6` (0.1.6 معلق هناك) |

كل عميل يتحدث نفس العقد - `POST /api/v1/events` مع أ JSON مجموعة من الأظرف والرمز المميز لحاملها - بحيث يعمل المجمع مرة واحدة ويتحدث إليه أي من العملاء.

---

## 🚀 بداية سريعة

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

## ⚡ ماذا يفعل

| القدرة | ما تحصل عليه |
|------------|--------------|
| ** طابور دائم ** | تتم كتابة الأحداث إلى المتجر المحلي قبل أن يتم الإقرار بها؛ لن تؤدي إعادة التشغيل إلى فقدان الدفعة التي اعتقدت أنك أرسلتها. |
| **الخلفيات الحقيقية** | يتم التقاط الإطارات أثناء العملية، ولا يتم إعادة بنائها من سطور السجل. |
| **تنقية معلومات تحديد الهوية الشخصية عند الابتلاع** | ما يتم تصفيته قبل أن يهبط لا يمكن أن يتسرب لاحقًا. |
| **السلسلة السببية** | يقوم أحد معرفات الارتباط بإرجاع المسار الكامل الذي اتخذه الطلب بالترتيب. |
| **قضايا جماعية** | التطبيع بالإضافة إلى دمج التشابه المقاس: الدقة 1.00 / الاستدعاء 0.72 على المجموعة المسمى، المثبتة بواسطة مجموعة الاختبار. |
| **بصمة محدودة** | يضغط المتجر إلى الحد الأقصى للبايت الذي قمت بتعيينه؛ مجموعة كاملة من 10000 حدث بقياس 17 ميجابايت مقيم. |
| ** القراءة الذاتية ** | الاستعلام والقضايا والتتبع والإحصائيات على نفسه API يكتب العملاء إلى. |

---

## 🖥الجامع : لا تنشره

الحزم المذكورة أعلاه هي *العميل*. القطعة التي تخزن وتخدم
الأحداث هي **المجمع** (`telemetry-server`)، وليس شيئا منك
يجب أن يتم تشغيله يدويًا: ** عند استخدام العميل لأول مرة، يقوم بتنزيل ملف
جامع من إصدار هذا المستودع لـ `v<version>`، يتحقق منها
SHA-256 ضد نفس العلامة `SHA256SUMS`، يبدأ تشغيله على منفذ محلي مجاني و
يستخدمه **. كل مكالمة لاحقة تعيد استخدام هذه العملية؛ ليست هناك حاجة إلى شبكة مرة أخرى.

- ذاكرة التخزين المؤقت والدولة: `<cache>/b4n1/b4n1-telemetry/<version>/` (الجامع و
  دليل البيانات الخاص به يعيش هناك).
- أشر إلى جامعك بدلاً من ذلك: `B4N1_TELEMETRY_URL=http://host:9450`
  (زائد `B4N1_TELEMETRY_TOKEN`) ولم يتم بدء أي عملية محلية.
- لا تبدأ أبدًا: `B4N1_TELEMETRY_LOCAL_SERVER=0`.
- غير متصل / معزول الهواء: `B4N1_TELEMETRY_SERVER_BIN=/path/to/telemetry-server`.

## 🖥 دعم المنصة

| منصة | أبنية |
|----------|---------------|
| **Linux** | x86_64, الذراع64, x86 |
| **macOS** | x86_64, الذراع64 |
| **Windows** | x86_64, x86 |

المجمع عبارة عن عملية واحدة بدون أي تبعيات خارجية؛ العملاء هم أغلفة رقيقة HTTP.

---

## 📄 الترخيص

ترخيص مصدر الأعمال 1.1 - راجع [الترخيص](../LICENSE) و [EULA.رسالة قصيرة](../EULA.txt).

