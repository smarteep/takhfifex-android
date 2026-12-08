اپلیکیشن اندروید تخفیفکس - نسخه اولیه 1.0.0

این پروژه یک اپ بومی اندروید با Java است و اطلاعات را از REST API سایت دریافت می‌کند.
آدرس API: https://takhfifex.ir/wp-json/wp/v2/

امکانات نسخه اولیه:
- دریافت جدیدترین تخفیف‌ها از post type با نام discount
- نمایش دسته‌بندی‌های discount_category
- نمایش فروشگاه‌های دارای show_homepage=1 و count بیشتر از صفر
- جستجو در عنوان و کد تخفیف
- فیلتر تخفیف‌ها بر اساس دسته‌بندی
- کپی کد تخفیف
- باز کردن لینک استفاده از تخفیف

روش باز کردن و ساخت APK:
1) Android Studio را نصب کنید.
2) از صفحه Welcome گزینه Open را بزنید و پوشه takhfifex-android را انتخاب کنید.
3) صبر کنید Gradle Sync کامل شود. در صورت درخواست، نصب Android SDK Platform 35 را تایید کنید.
4) از منوی Build > Build Bundle(s) / APK(s) > Build APK(s) را انتخاب کنید.
5) فایل APK در مسیر app/build/outputs/apk/debug/app-debug.apk ساخته می‌شود.

نکته مهم:
این نسخه سورس اولیه قابل باز شدن در Android Studio است؛ APK امضا‌شده و آماده انتشار در بازار/مایکت نیست.
برای انتشار عمومی باید آیکون نهایی، سیاست حریم خصوصی، تست روی چند گوشی، امضای نسخه Release و بررسی مجوزها انجام شود.

ساختار API مورد انتظار:
GET /wp-json/wp/v2/discount?per_page=50&page=1&orderby=date&order=desc
GET /wp-json/wp/v2/discount_category?per_page=100&hide_empty=true
GET /wp-json/wp/v2/shop?per_page=100&hide_empty=true

فیلدهای تخفیف از meta خوانده می‌شوند:
_discount_code, _discount_link, _discount_amount, _discount_expiry, _discount_type
فیلد فروشگاه show_homepage نیز برای انتخاب فروشگاه‌های منتخب استفاده می‌شود.

ساخت خودکار APK با GitHub (بدون نصب Android Studio):
1) در GitHub یک Repository جدید و خالی بسازید؛ مثلا با نام takhfifex-android.
2) محتویات همین پوشه پروژه را در Repository آپلود کنید؛ دقت کنید فایل .github/workflows/build-apk.yml هم آپلود شود.
3) پس از آپلود، وارد تب Actions شوید و اجرای workflow با نام Build Takhfifex APK را باز کنید.
4) پس از سبز شدن اجرای Build، پایین صفحه در بخش Artifacts فایل takhfifex-debug-apk را دانلود کنید.
5) فایل ZIP دانلودشده را باز کنید؛ فایل app-debug.apk داخل آن قرار دارد.

این خروجی Debug برای نصب و تست است و امضای Release مخصوص انتشار در کافه‌بازار و مایکت نیست.
