# كرافت ستوديو — أندرويد أصلي

محرر فيديو أصلي لأندرويد، مكتوب بلغة **Kotlin** وواجهة **Jetpack Compose**. لا WebView ولا تغليف ويب.

## تحميل APK

1. افتح تبويب **Actions** في هذا المستودع.
2. اختر آخر تشغيل ناجح باسم **Build APK**.
3. حمّل الملف **kraft-studio-debug-apk** من قسم Artifacts.
4. فك الضغط عن `app-debug.apk` وثبّته على الهاتف.

## البناء عبر GitHub Actions

البناء يبدأ تلقائيًا عند كل push إلى `main`. أو شغّله يدويًا: **Actions** ← **Build APK** ← **Run workflow**.

## البناء محليًا

افتح المجلد في Android Studio (Ladybug أو أحدث)، أو:

```bash
gradle assembleDebug
```

الملف يخرج في: `app/build/outputs/apk/debug/app-debug.apk`

## الميزات الحالية

- مشاريع محفوظة داخل التطبيق (JSON).
- استيراد فيديو وصور عبر منتقي صور أندرويد، بدون أذونات.
- معاينة عبر ExoPlayer مع قص حسب بداية ونهاية المقطع.
- تايملاين: اختيار، تقسيم عند المؤشر، تقديم/تأخير، حذف.
- نصوص: إضافة، لون، حجم، موضع، وقت.
- موسيقى من الجهاز مع مستوى صوت.
- فلاتر لون: سطوع، تباين، تشبع، وقوالب جاهزة. تظهر في المعاينة والتصدير.
- تراجع وإعادة، وحفظ تلقائي.
- تصدير MP4 عبر Media3 Transformer مع شريط تقدم ومشاركة.

## القيود المعروفة

- النص والموسيقى لا يُدخلان في ملف التصدير بعد.
- لا انتقالات بين المقاطع بعد.
- التصدير يحتاج ذاكرة كافية.

## البنية

```
app/src/main/java/com/kraftstudio/app/
  MainActivity.kt
  data/Model.kt        بيانات المشروع
  data/Store.kt        حفظ المشاريع والملفات
  ui/KraftApp.kt       شاشة البداية
  ui/EditorScreen.kt   شاشة التحرير
  ui/Timeline.kt       التايملاين
  ui/Panels.kt         لوحات الأدوات
  media/Filters.kt     فلاتر اللون
  export/Exporter.kt   تصدير MP4
  util/MediaMeta.kt    قراءة مدة وأبعاد الملف
```
