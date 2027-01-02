# القرآن الكريم — Android application module

This is a standalone Android application module inside the Thbat repository.
It is intentionally isolated from the existing Thbat application:

- Independent Gradle application module: `:quran-app`
- Independent namespace and application ID: `com.quran.app`
- Own Android manifest, Kotlin source tree, theme and dependencies
- No dependency on the Thbat `:app` module and no shared runtime state

## Build

```bash
gradle :quran-app:assembleDebug
```

## Current implementation boundary

The first implementation establishes the independent app shell, Arabic RTL Compose UI,
the three-card home screen, online/offline entry points, the three Quran modes and
settings navigation.

Quran text, tafsir and recitation providers are deliberately not fabricated. They must
be selected, verified for Hafs 'an Asim, completeness, verse numbering, attribution and
licensing before production integration. The visible Quran mode screens currently
identify these integration points rather than displaying unverified scripture.

## Architecture direction

Follow Android's recommended layered architecture and unidirectional data flow:
UI (Compose) -> screen state holder (ViewModel) -> repositories -> data sources.
Persist user preferences through DataStore in the data layer. Background playback
will use Media3 with a MediaSessionService and the system media notification.


## مدير التنزيلات الداخلي

تُدار الملفات التي يختارها المستخدم من داخل التطبيق عبر `AppDownloadManager`، ويُعرض سجلها في صفحة «من الهاتف».

- سجل التنزيلات محفوظ محلياً عبر Preferences DataStore.
- تُنفّذ التنزيلات في الخلفية باستخدام WorkManager مع شرط توفر الشبكة وإعادة المحاولة عند انقطاع الاتصال.
- يحتفظ العامل بملف جزئي `.part` ويستخدم HTTP Range لاستكمال التنزيل عندما يدعم المصدر ذلك.
- لا يُنقل الملف إلى مساحة المحتوى الجاهز دون اتصال إلا بعد التحقق من SHA-256.
- يدعم المدير الإيقاف المؤقت والاستئناف والإلغاء وإعادة المحاولة وحذف الملف المحلي.
- تحفظ الملفات في مساحة التطبيق الخاصة `filesDir/offline` ولا تحتاج إلى صلاحية تخزين عامة.

لا تُضاف روابط تنزيل أو بصمات تجريبية. يجب أن يزوّد كتالوج المصادر لاحقاً المدير برابط HTTPS وبصمة SHA-256 موثوقة لكل حزمة قبل إتاحتها للتنزيل.
