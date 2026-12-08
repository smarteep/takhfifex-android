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
    private static final String API="https://takhfifex.ir/wp-json/wp/v2/";
    private final int RED=Color.rgb(237,30,72), DARK=Color.rgb(38,39,45), MUTED=Color.rgb(125,128,138), BG=Color.rgb(247,247,249);
    private final ExecutorService executor=Executors.newFixedThreadPool(3);
    private final Handler main=new Handler(Looper.getMainLooper());
    private LinearLayout root,content,discountList;
    private EditText searchInput;
    private JSONArray discounts=new JSONArray(),categories=new JSONArray(),shops=new JSONArray();
    private String activeCategory="";
    private Typeface regular,bold;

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

    // صفحه شروع: لوگو تا زمان آماده شدن اطلاعات نمایش داده می‌شود.
    private void showSplash() {
        FrameLayout frame=new FrameLayout(this);
        frame.setBackgroundColor(Color.WHITE);

        ImageView logo=new ImageView(this);
        logo.setScaleType(ImageView.ScaleType.FIT_CENTER);
        try {
            InputStream input=getAssets().open("takhfifex_splash.jpg");
            android.graphics.Bitmap bitmap=android.graphics.BitmapFactory.decodeStream(input);
            input.close();
            if(bitmap!=null) logo.setImageBitmap(bitmap);
        } catch(Exception e) {
            TextView fallback=txt("تخفیفکس",30,RED,true);
            fallback.setGravity(Gravity.CENTER);
            frame.addView(fallback,new FrameLayout.LayoutParams(-1,-1));
        }

        frame.addView(logo,new FrameLayout.LayoutParams(-1,-1));

        ProgressBar progress=new ProgressBar(this);
        FrameLayout.LayoutParams pp=new FrameLayout.LayoutParams(
            dp(34),dp(34),Gravity.BOTTOM|Gravity.CENTER_HORIZONTAL
        );
        pp.bottomMargin=dp(35);
        frame.addView(progress,pp);
        setContentView(frame);
    }

    private void showHome() {
        root.setAlpha(0f);
        setContentView(root);
        root.animate().alpha(1f).setDuration(300).start();
    }

    private void loadFonts() {
        try {
            regular=Typeface.createFromAsset(getAssets(),"fonts/Vazirmatn-Regular.ttf");
            bold=Typeface.createFromAsset(getAssets(),"fonts/Vazirmatn-Bold.ttf");
        } catch(Exception e) {
            regular=Typeface.create("sans-serif",Typeface.NORMAL);
            bold=Typeface.create("sans-serif",Typeface.BOLD);
        }
    }

    private void buildShell() {
        root=new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
