# Activity and Checkpoint — AAIP2LITE

## قرارداد درخواست و مرز پروژه
- فقط ریپوی جدید https://github.com/alisport1384/AAIP2LITE تغییر می‌کند. پروژه‌ها و ریپوهای قبلی منجمد و خارج از دامنه‌اند.
- اپ Android با اجرای CPU بومی هستهٔ GGUF و نقاد LoRA، بارگذاری خودکار بعد از انتخاب اولیهٔ فایل‌ها؛ بدون آموزش تازه.
- workspace قبل از گفتگو؛ تاریخچه، فایل، ویرایش، حافظه، Git و ابزارهای محاسبه/عکس/لینوکس. ساخت اپ Android توسط دستیار فعلاً حذف شده است.
- دانش خارجی HF بعداً توسط کاربر معرفی می‌شود؛ RAG اختصاصی خصوصی به نام پروژه باید اکنون در حساب خود او ایجاد شود. فقط اپ و مدل مصرف‌کننده و تکمیل‌کنندهٔ منطقی آن هستند؛ مالک حساب همچنان اختیار مدیریت دارد.
- توکن‌ها را کاربر آگاهانه داده است؛ هیچ مقدار محرمانه در کد/گزارش/Git/APK قرار نمی‌گیرد. توکن‌های زمان استفاده را خود کاربر در تنظیمات ذخیره می‌کند.
- ابزار تصویر حتماً مسیر رایگان داشته باشد؛ رایگان بودن نرم‌افزار با تضمین سرویس ابری رایگان/سریع یکی نیست.
- قبل از هر مرحله پژوهش وب، تلاش برای رد با مثال نقض و ثبت علت قبول/رد؛ شکست‌ها و نتیجهٔ واقعی ثبت شوند. صرف شروع CI، قبولی محصول نیست.

## مرحله۱ — بررسی و ایجاد مقصدها
پژوهش: مستند AGP8.7 و نیاز JDK17/Gradle8.9؛ API خصوصی create_repo و upload در HF؛ RUN_COMMAND و مجوز Termux؛ llama.cpp API بومی؛ stable-diffusion.cpp و SD1.5.
منابع:
- https://developer.android.com/build/releases/agp-8-7-0-release-notes
- https://huggingface.co/docs/huggingface_hub/quick-start
- https://github.com/termux/termux-app/wiki/RUN_COMMAND-Intent
- https://github.com/leejet/stable-diffusion.cpp
- https://huggingface.co/stable-diffusion-v1-5/stable-diffusion-v1-5
- https://raw.githubusercontent.com/ggml-org/llama.cpp/a4e5552dbbb8128d5a3335b7dafba40a45a24eac/include/llama.h

اقدام: مجوز push فقط برای AAIP2LITE با API تأیید، ریپوی خالی clone شد. dataset خصوصی `AliErfun/AAIP2LITE` ایجاد و private=true با API احرازشده تأیید شد. نوع dataset عمداً به‌جای Space انتخاب شد: مقصد فایل/کارت دانش است، نه سرور inference. شاهد بدون توکن در reports/hf-private-repository.json.
مثال نقض: repository خصوصی به معنی اینکه فقط یک نرم‌افزار خاص به آن دسترسی دارد نیست؛ هر دارندهٔ مجوز معتبر و خود مالک هم می‌تواند بخواند. عبارت «مخصوص اپ» قرارداد مصرف است، نه محدودیت هویتی تضمین‌شدهٔ HF.

## تصمیم اجرایی مرحله۲
نسخهٔ اول باید واقعاً قابل ساخت باشد: رابط بومی فارسی، workspace خصوصی، فایل‌های مدل انتخابی و نگهداری‌شده، JNI CPU با revision ثابت، حافظهٔ قابل جست‌وجو، اتصال HF و موتور ابزار. bash/Git/Python/تصویر سنگین از bridge اختیاری Termux می‌آیند؛ نصب و اعطای اجازه توسط کاربر لازم است.
مثال نقض: app-private workspace از Termux قابل دسترسی مستقیم نیست. پس مسیر مشترک فرض نمی‌شود؛ bridge با انتقال صریح فایل کار می‌کند. تغییر cwd sandbox نیست؛ bash قابلیت پرقدرت و نیازمند تأیید است. PRoot مرز امنیتی محسوب نمی‌شود.
تصویر رایگان: SVG/نمودار محلی برای خروجی سبک، پردازش/OCR آزاد، و stable-diffusion.cpp روی CPU برای تولید تصویری اختیاری. به API تصویری پولی یا اعتبار آزمایشی متکی نمی‌شویم. اجرای diffusion روی گوشی کم‌حافظه/۲GB تأیید نشده و نصب وزن و ابزار لازم است؛ صرف نام ابزار به معنی آماده بودن آن نیست.

## چک‌پوینت کامل ادامه
۱. ایجاد ساختار build و اسناد شواهد.
۲. ساخت فایل/حافظه/مجوز و تنظیمات امن؛ ابزارها با ورودی تایپ‌شده و سقف منابع.
۳. JNI هسته/نقاد و UI؛ استثناها و وضعیت واقعی load/generate.
۴. HF read و write جدا، کارت دانش با provenance و وضعیت اعتبار؛ تست بدون دادهٔ خصوصی.
۵. bridge و ابزارهای رایگان؛ آزمون مثال نقض مسیر/توکن/حدود خروجی.
۶. build/تست واقعی CI تا پایان؛ APK و شواهد. بدون گوشی واقعی، سازگاری دستگاه و کیفیت مدل تأیید نمی‌شود.
۷. تکمیل همین گزارش با نتایج واقعی، نه جایگزین‌کردن شواهد شکست.

## مرحله۲ — پیاده‌سازی آلفا و مثال‌های نقض
- ساختار Android/AGP8.7.3، Java بومی، minSdk26/target35، دو ABI، JNI با revision ثابت llama.cpp و checksum آرشیو ایجاد شد. هیچ فایل پروژهٔ قبلی خوانده/تغییر داده نشد.
- workspace خصوصی اجباری، نگهداری یک‌بارهٔ وزن انتخابی، بارگذاری خودکار، گفتگو با جست‌وجوی وب اجباری و pass نقاد پیاده شد. مدل واقعی هنوز اجرا نشده است؛ UI ادعای صحت نمی‌کند.
- ابزارهای محلی فایل/backup/محاسبه/SVG/حافظه و bridge احرازشدهٔ loopback با انتقال صریح فایل، Git/bash/OCR/Pillow/SymPy/diffusion اختیاری اضافه شد. ابزارهای نصب‌نشده unavailable گزارش می‌شوند.
- آزمون حملات مسیر و symlink، دستور محاسبهٔ مخرب، تزریق SVG، auth و مجوز shell: ۹/۹ روی میزبان پاس شدند؛ reports/bridge-tests.txt. این نتیجه آزمون Android یا مدل نیست.
- مثال نقض مهم: sympify عمومی می‌تواند ورودی را به کد تفسیر کند؛ استفاده نشد. AST محدود برای محاسبه انتخاب شد. بااین‌حال bash عامدانه قدرتمند و خارج از sandbox است.
- تنظیمات توکن با Android Keystore AES-GCM؛ source HF فقط خواندنی و حافظهٔ app-owned قابل آپلود دستی است. schema و README غیرمحرمانه در dataset خصوصی initialized شد؛ کارت خصوصی کاربر آپلود نشد. reports/hf-initialization.json.
- مسیر SVG تضمین سرویس رایگان می‌دهد اما تولید تصویریِ متن‌به‌عکس نیست. مسیر diffusion رایگان اختیاری CLI جدا پیاده شده ولی نه وزن دانلود شده نه روی گوشی اجرا شده است. lazy unloading هنگام diffusion هنوز انجام نشده؛ ادعای آماده‌بودن آن نادرست خواهد بود.
- شکست ابزارسازی: دانلود JDK17 از Adoptium در این محیط HTTP403 داد؛ نصب یا build محلی موفق اعلام نمی‌شود. CI مستقل JDK17/SDK/NDK راه جایگزین ساخت است.
- انحراف آگاهانهٔ آلفا: حافظهٔ فعلی LIKE است، نه FTS5/BM25؛ حالت‌های revision/verification UI، خلاصه‌سازی کامل، OpenCV/vision، restore ZIP، diff/rollback بصری و RUN_COMMAND خودکار هنوز کامل نیستند. README فهرست پذیرش باز را صریح نگه می‌دارد. اجازهٔ کاربر برای کل نقشه به معنی تکمیل این موارد نیست.
- برای جلوگیری از نشانی فرضی، endpoint جست‌وجوی EdgeSearch از تنظیمات وارد می‌شود؛ سازگاری دقیق endpoint واقعیِ ضمیمه هنوز نیازمند بررسی است. هیچ توکن وارد source/APK نمی‌شود.

## چک‌پوینت مرحله۳ — build واقعی
workflow با تست Python، دریافت source بومی checksum-locked، ساخت دو ABI و lint و artifact اضافه شد. نتیجهٔ نهایی باید از اجرای workflow خوانده شود؛ ثبت push یا آغاز job نتیجهٔ نهایی نیست.
- شکست واقعی syntax-check نخست JNI: فیلد قدیمی use_mmap در revision ثابت دیگر وجود نداشت. علت: تغییر API upstream؛ به load_mode=LLAMA_LOAD_MODE_MMAP اصلاح شد و syntax-check مجدد با header همان revision پاس شد (هشدار API deprecated باقی است). نتیجهٔ نخست به‌عنوان موفقیت گزارش نشد. pipeline تست از اینجا pipefail دارد تا tee خطای کامپایل را پنهان نکند.
- CI واقعی run51391393061 شکست خورد، پیش از کامپایل اپ: action setup-android پیش‌فرض package حذف‌شدهٔ tools را درخواست کرد. لاگ reports/ci-sdk-failure.txt؛ تست‌های Python همان run پاس شدند. پژوهش action.yml رسمی نشان داد packages پیش‌فرض tools platform-tools است؛ به platform-tools محدود شد تا نصب SDKهای نسخه‌دار در مرحلهٔ بعد انجام شود. هنوز APK موفق نداریم.
- مرحلهٔ بعد CI: Java و JNI برای هر دو ABI کامپایل شدند و assembleDebug واقعاً APK ساخت؛ ولی lint شکست خورد، پس gate نهایی پاس نبود. خطاها: سه setOrientation(1) به‌جای ثابت VERTICAL و includeSubdomains حذف‌شده در network_security_config. با پژوهش lint WrongConstant و خواندن XML artifact رسمی اصلاح شدند، نه با خاموش‌کردن lint. exclusions برای انتقال/backup Android12 نیز افزوده شد. هشدارهای upstream32bit و deprecated native باقی و تست عملکرد دستگاه لازم است.
- آزمون مستقل Java برای محاسبهٔ اعشاری دقیق 0.1+0.2 و ورودی غیرمجاز پاس؛ reports/calculator-tests.txt. اسکن pattern توکن روی فایل‌های trackشده چیزی نیافت.

## چک‌پوینت نهایی این مرحله — آلفای قابل ساخت، نه محصول کامل
- CI run **51392611424** برای source commit **427f1f791354c6c116d43bb50c3387e00bd3f54d** تمام شد: **success**. تست bridge، compile Java/JNI هر دو ABI، assembleDebug و lintDebug همگی پاس شدند. هشدارهای غیرمسدودکننده موجودند؛ reports/lint-success.xml.
- artifact واقعی دانلود و SHA256 آن با فایل شاهد داخل CI تطبیق داده شد؛ reports/apk-evidence.json. APK debug برای تحویل آزمایشی، نه release امضاشدهٔ انتشار عمومی است. هیچ مدل/توکن در بسته قرار نگرفت.
- مسیر تحویل workspace: /home/user/AAIP2LITE-delivery/AAIP2LITE-0.1.0-alpha-debug.apk. این فایل بیرون Git است؛ artifact در همان run موجود است.
- روی گوشی و با وزن واقعی تست نشده؛ کیفیت ابزارگزینی/نقاد و diffusion گواهی نشده است. FTS5/BM25 و قابلیت‌های باز در README هنوز باقی‌اند. این مرحله به معنی اتمام کل درخواست نیست.
- قدم بعدی: دریافت مشخصات گوشی و وزن‌های انتخابی از کاربر، smoke-test نصب/بارگذاری/پاسخ/مجوزها، تکمیل retrieval فارسی FTS5/BM25 و حافظهٔ revisionدار؛ نه آموزش تازه یا دست‌زدن به پروژهٔ قدیمی.
