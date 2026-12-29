<p align="center">
  <img src="../b4n1telemetry_presentation.png" alt="B4N1 Telemetry — Errors with frames, grouped, on your own disk." width="100%" />
</p>

<div align="center">

# 📊 b4n1-telemetry

[English](../README.md) · [Español](README.es.md) · [Deutsch](README.de.md) · [Français](README.fr.md) · [Italiano](README.it.md) · [Português (BR)](README.pt-BR.md) · [Русский](README.ru.md) · [العربية](README.ar.md) · [हिन्दी](README.hi.md) · [日本語](README.ja.md) · [한국어](README.ko.md) · [中文](README.zh-CN.md)

**संप्रभु टेलीमेट्री। में घटनाएँ, स्थानीय डिस्क पर एक टिकाऊ कतार, एक रीड API और एक टर्मिनल यूआई आउट - कोई SaaS खाता नहीं, कोई एजेंट बेड़ा नहीं, मशीन से कुछ भी नहीं निकल रहा।**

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

> **📖 पूर्ण मैनुअल — [b4n1-com.github.io/b4n1-telemetry](https://b4n1-com.github.io/b4n1-telemetry/)**

</div>

---

## 📦 स्थापना - 7 रजिस्ट्रियां, 1 तार अनुबंध

| रजिस्ट्री | भाषा | पैकेट | आज्ञा |
|----------|----------|---------|---------|
| **PyPI** | Python 3.10+ | `b4n1-telemetry` | `pip install b4n1-telemetry` |
| **npm** | Node.js | `b4n1-telemetry` | `npm install b4n1-telemetry` |
| **NuGet** | .NET / C# | `B4n1.Telemetry` | `dotnet add package B4n1.Telemetry` |
| **RubyGems** | Ruby | `b4n1-telemetry` | `gem install b4n1-telemetry` |
| **Packagist** | PHP 8.1+ | `b4n1/b4n1-telemetry` | `composer require b4n1/b4n1-telemetry` |
| **Go** | Go 1.21+ | `b4n1-telemetry/sdks/go` | `go get github.com/B4N1-com/b4n1-telemetry/sdks/go` |
| **Maven सेंट्रल** | Java 11+ | `com.b4n1:b4n1-telemetry` | `com.b4n1:b4n1-telemetry:0.1.6` (0.1.6 वहां लंबित है) |

प्रत्येक ग्राहक एक ही अनुबंध बोलता है - `POST /api/v1/events` के साथ JSON लिफाफों की श्रृंखला और एक वाहक टोकन - इसलिए कलेक्टर एक बार चलता है और कोई भी ग्राहक उससे बात करता है।

---

## 🚀 त्वरित शुरुआत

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

## ⚡यह क्या करता है

| क्षमता | आपको क्या मिलता है |
|------------|--------------|
| **टिकाऊ कतार** | घटनाओं को स्वीकार करने से पहले स्थानीय स्टोर को लिखा जाता है; पुनरारंभ करने से वह बैच नहीं खोता जिसे आपने सोचा था कि आपने भेजा है। |
| **असली पृष्ठभूमि के निशान** | फ़्रेम को प्रक्रिया के दौरान कैप्चर किया जाता है, लॉग लाइनों से पुनर्निर्मित नहीं किया जाता है। |
| **निगलने पर पीआईआई स्क्रबिंग** | जमीन पर उतरने से पहले जो फ़िल्टर किया जाता है वह बाद में लीक नहीं हो सकता। |
| **कारण श्रृंखला** | एक सहसंबंध आईडी अनुरोध द्वारा लिए गए पूरे पथ को क्रमानुसार लौटाता है। |
| **समूहीकृत मुद्दे** | सामान्यीकरण प्लस एक मापा समानता मर्ज: लेबल किए गए कॉर्पस पर परिशुद्धता 1.00 / रिकॉल 0.72, परीक्षण सूट द्वारा पिन किया गया। |
| **सीमाबद्ध पदचिह्न** | स्टोर आपके द्वारा निर्धारित बाइट कैप से संकुचित हो जाता है; 10,000 आयोजनों की पूरी श्रृंखला में 17 एमआईबी निवासी को मापा गया। |
| **स्व-मेजबान पढ़ना** | क्वेरी, मुद्दे, ट्रेस और आँकड़े API ग्राहक लिखते हैं. |

---

## 🖥कलेक्टर : आप इसे तैनात मत करो

उपरोक्त पैकेज *क्लाइंट* हैं। वह टुकड़ा जो भंडारण करता है और परोसता है
इवेंट **कलेक्टर** है (`telemetry-server`), और यह कुछ आप नहीं हैं
हाथ से चलाना होगा: **पहली बार जब क्लाइंट का उपयोग किया जाता है, तो वह इसे डाउनलोड करता है
इस रिपॉजिटरी की रिलीज़ से संग्राहक `v<version>`, इसका सत्यापन करता है
SHA-256 उसी टैग के विरुद्ध `SHA256SUMS`, इसे एक निःशुल्क स्थानीय पोर्ट पर शुरू करता है और
इसका उपयोग करता है**। प्रत्येक बाद की कॉल उस प्रक्रिया का पुन: उपयोग करती है; फिर किसी नेटवर्क की जरूरत नहीं है.

- कैश और स्थिति: `<cache>/b4n1/b4n1-telemetry/<version>/` (कलेक्टर और
  इसकी डेटा निर्देशिका वहां रहती है)।
- इसके बजाय अपने स्वयं के संग्राहक पर इंगित करें: `B4N1_TELEMETRY_URL=http://host:9450`
  (प्लस `B4N1_TELEMETRY_TOKEN`) और कोई स्थानीय प्रक्रिया प्रारंभ नहीं की गई है.
- कभी भी एक शुरुआत न करें: `B4N1_TELEMETRY_LOCAL_SERVER=0`.
- ऑफ़लाइन / एयर-गैप्ड: `B4N1_TELEMETRY_SERVER_BIN=/path/to/telemetry-server`.

## 🖥 प्लेटफार्म समर्थन

| प्लैटफ़ॉर्म | वास्तुकला |
|----------|---------------|
| **Linux** | x86_64, आर्म64, x86 |
| **macOS** | x86_64, आर्म64 |
| **Windows** | x86_64, x86 |

संग्राहक एक ऐसी प्रक्रिया है जिसमें कोई बाहरी निर्भरता नहीं है; ग्राहक पतले आवरण वाले होते हैं HTTP.

---

## 📄लाइसेंस

बिजनेस सोर्स लाइसेंस 1.1 - देखें [लाइसेंस](../LICENSE) और [EULA।TXT](../EULA.txt).

