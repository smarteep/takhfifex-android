
package ir.takhfifex.app;

import android.app.Activity;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.content.*;
import android.graphics.Typeface;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.view.Gravity;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.widget.*;
import android.text.*;
import org.json.*;
import java.io.*;
import java.net.*;
import java.util.*;
import java.util.concurrent.*;

public class MainActivity extends Activity {

    private static final String API =
        "https://takhfifex.ir/wp-json/wp/v2/";

    private final int RED = Color.rgb(237,30,72);
    private final int DARK = Color.rgb(38,39,45);
    private final int MUTED = Color.rgb(125,128,138);
    private final int BG = Color.rgb(247,247,249);

    private final ExecutorService executor =
        Executors.newFixedThreadPool(3);

    private final Handler main =
        new Handler(Looper.getMainLooper());

    private LinearLayout root, content, discountList;
    private EditText searchInput;

    private JSONArray discounts = new JSONArray();
    private JSONArray categories = new JSONArray();
    private JSONArray shops = new JSONArray();

    private String activeCategory = "";

    private Typeface regular, bold;

    private boolean discountsLoaded = false;
    private boolean loadingDiscounts = false;

    @Override
    public void onCreate(Bundle b) {
        super.onCreate(b);

        getWindow().setStatusBarColor(Color.WHITE);
        getWindow().setNavigationBarColor(Color.WHITE);

        getWindow().getDecorView().setSystemUiVisibility(
            View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR |
            View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR
        );

        showSplash();
        loadFonts();
        buildShell();
        loadData();
    }

    // صفحه شروع
    private void showSplash() {

        FrameLayout frame = new FrameLayout(this);
        frame.setBackgroundColor(Color.WHITE);

        ImageView logo = new ImageView(this);
        logo.setScaleType(ImageView.ScaleType.FIT_CENTER);

        try {
            InputStream input =
                getAssets().open("takhfifex_splash.jpg");

            android.graphics.Bitmap bitmap =
                android.graphics.BitmapFactory.decodeStream(input);

            input.close();

            if (bitmap != null) {
                logo.setImageBitmap(bitmap);
            }

        } catch (Exception e) {

            TextView fallback =
                txt("تخفیفکس",30,RED,true);

            fallback.setGravity(Gravity.CENTER);

            frame.addView(
                fallback,
                new FrameLayout.LayoutParams(-1,-1)
            );
        }

        frame.addView(
            logo,
            new FrameLayout.LayoutParams(-1,-1)
        );

        ProgressBar progress = new ProgressBar(this);

        FrameLayout.LayoutParams pp =
            new FrameLayout.LayoutParams(
                dp(34),
                dp(34),
                Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL
            );

        pp.bottomMargin = dp(35);

        frame.addView(progress,pp);

        setContentView(frame);
    }

    private void showHome() {

        root.setAlpha(0f);
        setContentView(root);

        root.animate()
            .alpha(1f)
            .setDuration(300)
            .start();
    }

    // بارگذاری فونت
    private void loadFonts() {

        try {

            regular = Typeface.createFromAsset(
                getAssets(),
                "fonts/Vazirmatn-Regular.ttf"
            );

            bold = Typeface.createFromAsset(
                getAssets(),
                "fonts/Vazirmatn-Bold.ttf"
            );

        } catch (Exception e) {

            regular = Typeface.create(
                "sans-serif",
                Typeface.NORMAL
            );

            bold = Typeface.create(
                "sans-serif",
                Typeface.BOLD
            );
        }
    }

    // ساخت ساختار اصلی صفحه
    private void buildShell() {

        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(BG);

        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.VERTICAL);

        header.setPadding(
            dp(18),dp(15),dp(18),dp(16)
        );

        header.setBackgroundColor(RED);
        root.addView(header);

        TextView logo =
            txt("تخفیفکس",24,Color.WHITE,true);

        header.addView(logo);

        TextView slogan =
            txt("کشف بهترین تخفیف‌ها",12,0xFFFFE5EA,false);

        slogan.setPadding(0,dp(1),0,dp(12));
        header.addView(slogan);

        searchInput = new EditText(this);

        searchInput.setSingleLine(true);
        searchInput.setTextSize(14);
        searchInput.setHint("جستجوی فروشگاه یا کد تخفیف");
        searchInput.setHintTextColor(0xFF9696A0);
        searchInput.setTextColor(DARK);
        searchInput.setTypeface(regular);

        searchInput.setGravity(
            Gravity.RIGHT | Gravity.CENTER_VERTICAL
        );

        searchInput.setPadding(
            dp(14),0,dp(14),0
        );

        searchInput.setBackground(bg(Color.WHITE,14));
        searchInput.setImeOptions(EditorInfo.IME_ACTION_SEARCH);

        header.addView(
            searchInput,
            new LinearLayout.LayoutParams(-1,dp(48))
        );

        ScrollView scroll = new ScrollView(this);

        scroll.setFillViewport(true);
        scroll.setClipToPadding(false);

        root.addView(
            scroll,
            new LinearLayout.LayoutParams(-1,0,1)
        );

        content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);

        content.setPadding(
            dp(16),dp(4),dp(16),dp(24)
        );

        scroll.addView(content);

        TextView loading =
            txt("در حال دریافت تخفیف‌ها...",14,MUTED,false);

        loading.setGravity(Gravity.CENTER);

        loading.setPadding(
            0,dp(35),0,dp(35)
        );

        content.addView(loading);

        searchInput.addTextChangedListener(new TextWatcher() {

            public void beforeTextChanged(
                CharSequence s,int st,int c,int a
            ) {}

            public void onTextChanged(
                CharSequence s,int st,int before,int count
            ) {
                renderDiscounts(s.toString());
            }

            public void afterTextChanged(Editable e) {}
        });
    }

    // دریافت مستقل اطلاعات
    private void loadData() {

        if (loadingDiscounts) return;

        loadingDiscounts = true;

        // دریافت تخفیف‌ها
        executor.execute(() -> {

            try {

                JSONArray result = getArrayWithRetry(
                    "discount?per_page=50&page=1&orderby=date&order=desc"
                );

                main.post(() -> {

                    if (isFinishing() || isDestroyed()) return;

                    discounts = result;
                    discountsLoaded = true;
                    loadingDiscounts = false;

                    renderHome();
                    showHome();
                });

            } catch (Exception e) {

                main.post(() -> {

                    if (isFinishing() || isDestroyed()) return;

                    loadingDiscounts = false;

                    if (!discountsLoaded) {

                        content.removeAllViews();

                        TextView t = txt(
                            "دریافت اطلاعات با خطا مواجه شد. لطفا دوباره تلاش کنید.",
                            14,MUTED,false
                        );

                        t.setGravity(Gravity.CENTER);

                        t.setPadding(
                            dp(10),dp(25),dp(10),dp(15)
                        );

                        content.addView(t);

                        Button b = new Button(this);
                        b.setText("تلاش دوباره");

                        b.setOnClickListener(v -> loadData());

                        content.addView(b);

                        showHome();
                    }
                });
            }
        });

        // دریافت دسته‌بندی‌ها
        executor.execute(() -> {

            try {

                JSONArray result = getArrayWithRetry(
                    "discount_category?per_page=100&hide_empty=true"
                );

                main.post(() -> {

                    if (isFinishing() || isDestroyed()) return;

                    categories = result;

                    if (discountsLoaded) {
                        renderHome();
                    }
                });

            } catch (Exception e) {
                // خطای دسته‌بندی مانع نمایش تخفیف‌ها نمی‌شود.
            }
        });

        // دریافت فروشگاه‌ها
        executor.execute(() -> {

            try {

                JSONArray result = getArrayWithRetry(
                    "shop?per_page=100&hide_empty=true"
                );

                main.post(() -> {

                    if (isFinishing() || isDestroyed()) return;

                    shops = result;

                    if (discountsLoaded) {
                        renderHome();
                    }
                });

            } catch (Exception e) {
                // خطای فروشگاه مانع نمایش تخفیف‌ها نمی‌شود.
            }
        });
    }

    // یک تلاش اولیه و سه تلاش مجدد
    private JSONArray getArrayWithRetry(String path)
        throws Exception {

        Exception lastError = null;

        for (int attempt = 1; attempt <= 4; attempt++) {

            try {

                return getArray(path);

            } catch (Exception e) {

                lastError = e;

                if (attempt < 4) {

                    try {

                        Thread.sleep(attempt * 1000L);

                    } catch (InterruptedException interrupted) {

                        Thread.currentThread().interrupt();

                        throw new Exception(
                            "Request interrupted",
                            interrupted
                        );
                    }
                }
            }
        }

        throw lastError;
    }

    // اتصال به API
    private JSONArray getArray(String path)
        throws Exception {

        HttpURLConnection connection = null;

        try {

            URL url = new URL(API + path);

            connection =
                (HttpURLConnection) url.openConnection();

            connection.setRequestMethod("GET");

            connection.setConnectTimeout(15000);
            connection.setReadTimeout(20000);

            connection.setRequestProperty(
                "Accept",
                "application/json"
            );

            connection.setRequestProperty(
                "User-Agent",
                "Takhfifex-Android/1.0"
            );

            int code = connection.getResponseCode();

            if (code < 200 || code >= 300) {
                throw new Exception("HTTP " + code);
            }

            StringBuilder out = new StringBuilder();

            try (
                BufferedReader reader =
                    new BufferedReader(
                        new InputStreamReader(
                            connection.getInputStream(),
                            "UTF-8"
                        )
                    )
            ) {

                String line;

                while ((line = reader.readLine()) != null) {
                    out.append(line);
                }
            }

            return new JSONArray(out.toString());

        } finally {

            if (connection != null) {
                connection.disconnect();
            }
        }
    }

    // نمایش صفحه اصلی
    private void renderHome() {

        content.removeAllViews();

        section("دسته‌بندی‌ها");

        HorizontalScrollView cs =
            new HorizontalScrollView(this);

        cs.setHorizontalScrollBarEnabled(false);
        cs.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);

        LinearLayout cr = new LinearLayout(this);

        cr.setOrientation(LinearLayout.HORIZONTAL);
        cr.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);

        addChip(cr,"همه","");

        for (int i=0;i<categories.length();i++) {

            JSONObject x = categories.optJSONObject(i);

            if (x != null) {

                addChip(
                    cr,
                    x.optString("name"),
                    String.valueOf(x.optInt("id"))
                );
            }
        }

        cs.addView(cr);
        content.addView(cs);

        section("فروشگاه‌های منتخب");

        HorizontalScrollView ss =
            new HorizontalScrollView(this);

        ss.setHorizontalScrollBarEnabled(false);
        ss.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);

        LinearLayout sr = new LinearLayout(this);

        sr.setOrientation(LinearLayout.HORIZONTAL);
        sr.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);

        int n = 0;

        for (int i=0;i<shops.length() && n<12;i++) {

            JSONObject x = shops.optJSONObject(i);

            if (
                x == null ||
                !"1".equals(x.optString("show_homepage","1")) ||
                x.optInt("count") == 0
            ) continue;

            TextView v = txt(
                x.optString("name"),
                12,DARK,true
            );

            v.setGravity(Gravity.CENTER);

            v.setPadding(
                dp(16),dp(10),dp(16),dp(10)
            );

            v.setBackground(bg(Color.WHITE,12));

            LinearLayout.LayoutParams p =
                new LinearLayout.LayoutParams(-2,dp(44));

            p.setMargins(dp(4),0,dp(4),0);

            sr.addView(v,p);

            n++;
        }

        ss.addView(sr);
        content.addView(ss);

        section("جدیدترین تخفیف‌ها");

        discountList = new LinearLayout(this);

        discountList.setOrientation(
            LinearLayout.VERTICAL
        );

        content.addView(discountList);

        renderDiscounts(
            searchInput == null
                ? ""
                : searchInput.getText().toString()
        );

        TextView footer = txt(
            "تخفیفکس؛ کشف بهترین تخفیف‌ها",
            11,MUTED,false
        );

        footer.setGravity(Gravity.CENTER);

        footer.setPadding(0,dp(22),0,0);

        content.addView(footer);
    }

    // دکمه دسته‌بندی
    private void addChip(
        LinearLayout row,
        String label,
        String id
    ) {

        TextView v = txt(
            label,
            12,
            id.equals(activeCategory) ? Color.WHITE : DARK,
            true
        );

        v.setGravity(Gravity.CENTER);

        v.setPadding(
            dp(15),dp(9),dp(15),dp(9)
        );

        v.setBackground(
            bg(
                id.equals(activeCategory) ? RED : Color.WHITE,
                22
            )
        );

        LinearLayout.LayoutParams p =
            new LinearLayout.LayoutParams(-2,dp(40));

        p.setMargins(dp(4),0,dp(4),0);

        row.addView(v,p);

        v.setOnClickListener(w -> {

            activeCategory = id;
            renderHome();

        });
    }

    // نمایش تخفیف‌ها
    private void renderDiscounts(String query) {

        if (discountList == null) return;

        discountList.removeAllViews();

        int count = 0;

        for (int i=0;i<discounts.length();i++) {

            JSONObject d = discounts.optJSONObject(i);

            if (d == null) continue;

            if (
                !activeCategory.isEmpty() &&
                !containsId(
                    d.optJSONArray("discount_category"),
                    activeCategory
                )
            ) continue;

            String title = strip(
                d.optString("title")
            );

            JSONObject m = d.optJSONObject("meta");

            if (m == null) {
                m = new JSONObject();
            }

            String code = m.optString(
                "_discount_code",
                ""
            );

            String hay = (
                title + " " + code
            ).toLowerCase(Locale.ROOT);

            if (
                !query.trim().isEmpty() &&
                !hay.contains(
                    query.trim().toLowerCase(Locale.ROOT)
                )
            ) continue;

            discountList.addView(card(title,m));

            count++;
        }

        if (count == 0) {

            TextView e = txt(
                "موردی با این مشخصات پیدا نشد.",
                13,MUTED,false
            );

            e.setGravity(Gravity.CENTER);

            e.setPadding(
                0,dp(25),0,dp(25)
            );

            discountList.addView(e);
        }
    }

    // کارت تخفیف
    private View card(String title,JSONObject m) {

        LinearLayout card = new LinearLayout(this);

        card.setOrientation(LinearLayout.VERTICAL);

        card.setPadding(
            dp(15),dp(14),dp(15),dp(14)
        );

        card.setBackground(bg(Color.WHITE,16));
        card.setElevation(dp(1));

        LinearLayout.LayoutParams cp =
            new LinearLayout.LayoutParams(-1,-2);

        cp.setMargins(0,0,0,dp(11));

        card.setLayoutParams(cp);

        TextView name = txt(
            title,14,DARK,true
        );

        name.setGravity(Gravity.RIGHT);
        name.setLineSpacing(dp(2),1f);

        card.addView(name);

        String amount = m.optString(
            "_discount_amount",
            ""
        );

        String type = m.optString(
            "_discount_type",
            ""
        );

        String offer = "";

        if (
            !amount.isEmpty() &&
            !"0".equals(amount)
        ) {

            offer = amount;

            if ("thousand".equals(type)) {
                offer += " هزار تومان تخفیف";
            } else if ("percent".equals(type)) {
                offer += "٪ تخفیف";
            } else {
                offer += " تخفیف";
            }
        }

        if (!offer.isEmpty()) {

            TextView a = txt(
                offer,13,RED,true
            );

            a.setPadding(
                0,dp(7),0,dp(9)
            );

            card.addView(a);
        }

        String expiry = m.optString(
            "_discount_expiry",
            ""
        );

        if (!expiry.isEmpty()) {

            TextView e = txt(
                "مهلت استفاده: " + expiry,
                10,MUTED,false
            );

            e.setPadding(
                0,0,0,dp(8)
            );

            card.addView(e);
        }

        String code = m.optString(
            "_discount_code",
            ""
        );

        String link = m.optString(
            "_discount_link",
            ""
        );

        if (!code.isEmpty()) {

            TextView label = txt(
                "کد تخفیف",10,MUTED,false
            );

            label.setPadding(
                0,dp(3),0,dp(6)
            );

            card.addView(label);

            LinearLayout row = new LinearLayout(this);

            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setOrientation(LinearLayout.HORIZONTAL);

            row.setPadding(
                dp(10),dp(8),dp(10),dp(8)
            );

            row.setBackground(
                bg(0xFFFFF0F3,11)
            );

            TextView cv = txt(
                code,16,DARK,true
            );

            cv.setGravity(Gravity.CENTER);
            cv.setLetterSpacing(0.06f);

            row.addView(
                cv,
                new LinearLayout.LayoutParams(0,dp(38),1)
            );

            TextView copy = txt(
                "کپی کد و مشاهده تخفیف",
                11,Color.WHITE,true
            );

            copy.setGravity(Gravity.CENTER);

            copy.setPadding(
                dp(13),dp(11),dp(13),dp(11)
            );

            copy.setBackground(bg(RED,9));

            row.addView(copy);

            row.setOnClickListener(
                v -> copyAndOpen(code,link)
            );

            card.addView(row);

        } else {

            TextView no = txt(
                "برای این تخفیف کدی ثبت نشده است.",
                11,MUTED,false
            );

            no.setPadding(
                0,dp(8),0,0
            );

            card.addView(no);

            if (!link.isEmpty()) {

                TextView go = txt(
                    "مشاهده تخفیف",
                    12,RED,true
                );

                go.setPadding(
                    0,dp(10),0,0
                );

                go.setOnClickListener(
                    v -> openLink(link)
                );

                card.addView(go);
            }
        }

        return card;
    }

    // کپی کد و باز کردن لینک
    private void copyAndOpen(
        String code,
        String link
    ) {

        android.content.ClipboardManager cm =
            (android.content.ClipboardManager)
            getSystemService(Context.CLIPBOARD_SERVICE);

        cm.setPrimaryClip(
            ClipData.newPlainText("کد تخفیف",code)
        );

        Toast.makeText(
            this,
            "کد تخفیف کپی شد",
            Toast.LENGTH_SHORT
        ).show();

        if (
            link != null &&
            !link.trim().isEmpty()
        ) {
            openLink(link);
        }
    }

    // باز کردن لینک
    private void openLink(String link) {

        try {

            startActivity(
                new Intent(
                    Intent.ACTION_VIEW,
                    Uri.parse(link)
                )
            );

        } catch (Exception e) {

            Toast.makeText(
                this,
                "امکان باز کردن لینک وجود ندارد",
                Toast.LENGTH_SHORT
            ).show();
        }
    }

    // بررسی دسته‌بندی تخفیف
    private boolean containsId(
        JSONArray a,
        String id
    ) {

        if (a == null) return false;

        for (int i=0;i<a.length();i++) {

            if (
                String.valueOf(a.optInt(i)).equals(id)
            ) {
                return true;
            }
        }

        return false;
    }

    // پاک‌سازی عنوان
    private String strip(String s) {

        try {

            return new JSONObject(s)
                .optString("rendered",s)
                .replaceAll("<[^>]*>","")
                .replace("&amp;","&")
                .replace("&#8211;","–")
                .replace("&#8217;","’")
                .trim();

        } catch (Exception e) {

            return s
                .replaceAll("<[^>]*>","")
                .trim();
        }
    }

    // عنوان بخش‌ها
    private void section(String s) {

        TextView t = txt(
            s,15,DARK,true
        );

        t.setGravity(Gravity.RIGHT);

        t.setPadding(
            0,dp(19),0,dp(10)
        );

        content.addView(t);
    }

    // ساخت TextView
    private TextView txt(
        String s,
        int size,
        int color,
        boolean isBold
    ) {

        TextView t = new TextView(this);

        t.setText(s);
        t.setTextSize(size);
        t.setTextColor(color);

        t.setTypeface(
            isBold ? bold : regular
        );

        t.setTextDirection(
            View.TEXT_DIRECTION_FIRST_STRONG_RTL
        );

        return t;
    }

    // پس‌زمینه گرد
    private GradientDrawable bg(
        int color,
        int radius
    ) {

        GradientDrawable d =
            new GradientDrawable();

        d.setColor(color);
        d.setCornerRadius(dp(radius));

        return d;
    }

    // تبدیل dp
    private int dp(int v) {

        return (int)(
            v * getResources()
                .getDisplayMetrics()
                .density + 0.5f
        );
    }

    @Override
    protected void onDestroy() {

        super.onDestroy();

        executor.shutdownNow();
    }
}
