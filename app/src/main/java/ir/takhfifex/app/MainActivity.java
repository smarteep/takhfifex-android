package ir.takhfifex.app;

import android.app.Activity;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.graphics.Typeface;
import android.graphics.Color;
import android.net.Uri;
import android.view.Gravity;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.widget.*;
import org.json.JSONArray;
import org.json.JSONObject;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.util.*;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends Activity {
    private static final String API = "https://takhfifex.ir/wp-json/wp/v2/";
    private final int RED = Color.rgb(237,30,72);
    private final int DARK = Color.rgb(35,35,40);
    private final int MUTED = Color.rgb(115,115,125);
    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final Handler main = new Handler(Looper.getMainLooper());
    private LinearLayout root, content, discountList;
    private EditText searchInput;
    private TextView status;
    private JSONArray discounts = new JSONArray(), categories = new JSONArray(), shops = new JSONArray();
    private String activeCategory = "";

    @Override public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().setStatusBarColor(RED);
        getWindow().setNavigationBarColor(Color.WHITE);
        getWindow().getDecorView().setSystemUiVisibility(0);
        buildShell();
        loadData();
    }

    private void buildShell() {
        root = new LinearLayout(this); root.setOrientation(LinearLayout.VERTICAL); root.setBackgroundColor(Color.rgb(248,248,250));
        setContentView(root);
        LinearLayout header = new LinearLayout(this); header.setOrientation(LinearLayout.VERTICAL); header.setPadding(dp(18),dp(18),dp(18),dp(16)); header.setBackgroundColor(RED);
        TextView logo = text("تخفیفکس", 25, Color.WHITE, true); header.addView(logo);
        TextView slogan = text("کشف بهترین تخفیف‌ها", 13, Color.WHITE, false); slogan.setPadding(0,dp(3),0,dp(12)); header.addView(slogan);
        searchInput = new EditText(this); searchInput.setSingleLine(true); searchInput.setTextSize(14); searchInput.setHint("جستجوی فروشگاه یا کد تخفیف"); searchInput.setHintTextColor(MUTED); searchInput.setTextColor(DARK); searchInput.setPadding(dp(14),0,dp(14),0); searchInput.setBackground(roundBg(Color.WHITE, 12)); searchInput.setImeOptions(EditorInfo.IME_ACTION_SEARCH);
        header.addView(searchInput, new LinearLayout.LayoutParams(-1,dp(48))); root.addView(header);
        ScrollView scroll = new ScrollView(this); scroll.setFillViewport(true); root.addView(scroll, new LinearLayout.LayoutParams(-1,0,1));
        content = new LinearLayout(this); content.setOrientation(LinearLayout.VERTICAL); content.setPadding(dp(16),dp(16),dp(16),dp(24)); scroll.addView(content);
        status = text("در حال دریافت اطلاعات تخفیفکس...",14,MUTED,false); status.setGravity(Gravity.CENTER); status.setPadding(0,dp(28),0,dp(28)); content.addView(status);
        searchInput.addTextChangedListener(new android.text.TextWatcher(){ public void beforeTextChanged(CharSequence s,int st,int c,int a){} public void onTextChanged(CharSequence s,int st,int before,int count){ renderDiscounts(s.toString()); } public void afterTextChanged(android.text.Editable e){} });
    }

    private void loadData() {
        executor.execute(() -> {
            try {
                JSONArray d = getArray("discount?per_page=50&page=1&orderby=date&order=desc");
                JSONArray c = getArray("discount_category?per_page=100&hide_empty=true");
                JSONArray s = getArray("shop?per_page=100&hide_empty=true");
                main.post(() -> { discounts=d; categories=c; shops=s; renderHome(); });
            } catch (Exception e) {
                main.post(() -> { status.setText("دریافت اطلاعات با خطا مواجه شد. اتصال اینترنت را بررسی و دوباره تلاش کنید."); addRetry(); });
            }
        });
    }

    private JSONArray getArray(String path) throws Exception {
        HttpURLConnection conn = (HttpURLConnection)new URL(API + path).openConnection();
        conn.setRequestMethod("GET"); conn.setConnectTimeout(15000); conn.setReadTimeout(20000); conn.setRequestProperty("Accept","application/json");
        int code=conn.getResponseCode(); if(code<200 || code>=300) throw new Exception("HTTP "+code);
        BufferedReader br=new BufferedReader(new InputStreamReader(conn.getInputStream(),"UTF-8")); StringBuilder out=new StringBuilder(); String line; while((line=br.readLine())!=null) out.append(line); br.close(); conn.disconnect(); return new JSONArray(out.toString());
    }

    private void renderHome() {
        content.removeAllViews();
        sectionTitle("دسته‌بندی‌ها");
        HorizontalScrollView catScroll=new HorizontalScrollView(this); catScroll.setHorizontalScrollBarEnabled(false); LinearLayout catRow=new LinearLayout(this); catRow.setOrientation(LinearLayout.HORIZONTAL);
        addChip(catRow,"همه","");
        for(int i=0;i<categories.length();i++){ JSONObject c=categories.optJSONObject(i); if(c!=null) addChip(catRow,c.optString("name"),String.valueOf(c.optInt("id"))); }
        catScroll.addView(catRow); content.addView(catScroll);
        sectionTitle("فروشگاه‌های منتخب");
        HorizontalScrollView shopScroll=new HorizontalScrollView(this); shopScroll.setHorizontalScrollBarEnabled(false); LinearLayout shopRow=new LinearLayout(this); shopRow.setOrientation(LinearLayout.HORIZONTAL);
        int shown=0;
        for(int i=0;i<shops.length() && shown<12;i++){ JSONObject s=shops.optJSONObject(i); if(s==null)continue; if(!"1".equals(s.optString("show_homepage","1"))) continue; if(s.optInt("count",0)==0)continue; TextView chip=text(s.optString("name"),13,DARK,true); chip.setGravity(Gravity.CENTER); chip.setPadding(dp(16),dp(12),dp(16),dp(12)); chip.setBackground(roundBg(Color.WHITE,12)); LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-2,dp(48)); p.setMargins(0,0,dp(8),0); shopRow.addView(chip,p); shown++; }
        shopScroll.addView(shopRow); content.addView(shopScroll);
        sectionTitle("جدیدترین تخفیف‌ها");
        discountList=new LinearLayout(this); discountList.setOrientation(LinearLayout.VERTICAL); content.addView(discountList); renderDiscounts("");
        TextView footer=text("تخفیفکس؛ کشف بهترین تخفیف‌ها",12,MUTED,false); footer.setGravity(Gravity.CENTER); footer.setPadding(0,dp(24),0,0); content.addView(footer);
    }

    private void addChip(LinearLayout row,String label,String id){ TextView v=text(label,13,id.equals(activeCategory)?Color.WHITE:DARK,true); v.setGravity(Gravity.CENTER); v.setPadding(dp(15),dp(10),dp(15),dp(10)); v.setBackground(roundBg(id.equals(activeCategory)?RED:Color.WHITE,22)); LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-2,dp(42)); p.setMargins(0,0,dp(8),0); row.addView(v,p); v.setOnClickListener(x->{activeCategory=id; renderHome();}); }

    private void renderDiscounts(String query) {
        if(discountList==null)return; discountList.removeAllViews(); int count=0;
        for(int i=0;i<discounts.length();i++){
            JSONObject d=discounts.optJSONObject(i); if(d==null)continue;
            if(!activeCategory.isEmpty() && !containsId(d.optJSONArray("discount_category"),activeCategory))continue;
            String title=strip(d.optString("title")); JSONObject meta=d.optJSONObject("meta"); if(meta==null)meta=new JSONObject();
            String code=meta.optString("_discount_code",""); String hay=(title+" "+code).toLowerCase(Locale.ROOT); if(!query.trim().isEmpty()&&!hay.contains(query.trim().toLowerCase(Locale.ROOT)))continue;
            discountList.addView(discountCard(d,title,meta)); count++;
        }
        if(count==0){ TextView empty=text("موردی با این مشخصات پیدا نشد.",14,MUTED,false); empty.setGravity(Gravity.CENTER); empty.setPadding(0,dp(24),0,dp(24)); discountList.addView(empty); }
    }

    private View discountCard(JSONObject d,String title,JSONObject meta){
        LinearLayout card=new LinearLayout(this); card.setOrientation(LinearLayout.VERTICAL); card.setPadding(dp(15),dp(14),dp(15),dp(14)); card.setBackground(roundBg(Color.WHITE,14)); LinearLayout.LayoutParams cp=new LinearLayout.LayoutParams(-1,-2); cp.setMargins(0,0,0,dp(10)); card.setLayoutParams(cp);
        TextView name=text(title,15,DARK,true); card.addView(name);
        String amount=meta.optString("_discount_amount",""); String type=meta.optString("_discount_type",""); String offer="";
        if(!amount.isEmpty()&&!"0".equals(amount)){ offer=amount; if("thousand".equals(type))offer+=" هزار تومان تخفیف"; else if("percent".equals(type))offer+="٪ تخفیف"; else offer+=" تخفیف"; }
        if(!offer.isEmpty()){ TextView amountView=text(offer,13,RED,true); amountView.setPadding(0,dp(8),0,0); card.addView(amountView); }
        String expiry=meta.optString("_discount_expiry",""); if(!expiry.isEmpty()){ TextView exp=text("مهلت استفاده: "+expiry,11,MUTED,false); exp.setPadding(0,dp(5),0,0); card.addView(exp); }
        LinearLayout actions=new LinearLayout(this); actions.setGravity(Gravity.CENTER_VERTICAL); actions.setPadding(0,dp(12),0,0);
        String code=meta.optString("_discount_code",""); if(!code.isEmpty()){ TextView codeView=text("کد: "+code,13,DARK,true); actions.addView(codeView,new LinearLayout.LayoutParams(0,-2,1)); TextView copy=text("کپی کد",12,Color.WHITE,true); copy.setGravity(Gravity.CENTER); copy.setPadding(dp(15),dp(9),dp(15),dp(9)); copy.setBackground(roundBg(RED,9)); actions.addView(copy); copy.setOnClickListener(v->{ ClipboardManager cm=(ClipboardManager)getSystemService(Context.CLIPBOARD_SERVICE); cm.setPrimaryClip(ClipData.newPlainText("کد تخفیف",code)); Toast.makeText(this,"کد تخفیف کپی شد",Toast.LENGTH_SHORT).show(); }); }
        else { TextView noCode=text("بدون کد تخفیف",12,MUTED,false); actions.addView(noCode,new LinearLayout.LayoutParams(0,-2,1)); }
        String link=meta.optString("_discount_link",""); if(!link.isEmpty()){ TextView go=text("مشاهده تخفیف",12,RED,true); go.setPadding(dp(12),dp(8),0,dp(8)); actions.addView(go); go.setOnClickListener(v->{ try{startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(link)));}catch(Exception ignored){} }); }
        card.addView(actions); return card;
    }

    private boolean containsId(JSONArray a,String id){ if(a==null)return false; for(int i=0;i<a.length();i++)if(String.valueOf(a.optInt(i)).equals(id))return true; return false; }
    private String strip(String s){ try{return new JSONObject(s).optString("rendered",s).replaceAll("<[^>]*>","").replace("&amp;","&").replace("&#8211;","–").replace("&#8217;","’").trim();}catch(Exception e){return s.replaceAll("<[^>]*>","").trim();} }
    private void sectionTitle(String s){ TextView t=text(s,17,DARK,true); t.setPadding(0,dp(20),0,dp(12)); content.addView(t); }
    private TextView text(String s,int size,int color,boolean bold){ TextView t=new TextView(this); t.setText(s); t.setTextSize(size); t.setTextColor(color); if(bold)t.setTypeface(Typeface.DEFAULT,Typeface.BOLD); return t; }
    private android.graphics.drawable.GradientDrawable roundBg(int color,int radius){ android.graphics.drawable.GradientDrawable d=new android.graphics.drawable.GradientDrawable(); d.setColor(color); d.setCornerRadius(dp(radius)); return d; }
    private int dp(int v){return (int)(v*getResources().getDisplayMetrics().density+0.5f);}
    private void addRetry(){ Button b=new Button(this); b.setText("تلاش دوباره"); b.setOnClickListener(v->loadData()); content.addView(b); }
    @Override protected void onDestroy(){super.onDestroy();executor.shutdownNow();}
}
