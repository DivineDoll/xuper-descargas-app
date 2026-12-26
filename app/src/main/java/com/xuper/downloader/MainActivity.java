package com.xuper.downloader;

import android.app.Activity;
import android.app.DownloadManager;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

public class MainActivity extends Activity {

    // Links directos a los APKs (release de GitHub)
    private static final String XUPER_URL = "https://github.com/DivineDoll/xuper-apks/releases/download/v1/Xuper.apk";
    private static final String XUPER_TV_URL = "https://github.com/DivineDoll/xuper-apks/releases/download/v1/Xuper_Tv_NF.apk";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (Build.VERSION.SDK_INT >= 21) {
            getWindow().setStatusBarColor(Color.parseColor("#0F172A"));
            getWindow().setNavigationBarColor(Color.parseColor("#0F172A"));
        }

        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(Color.parseColor("#0F172A"));
        scroll.setFillViewport(true);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(20), dp(28), dp(20), dp(28));

        // Header
        TextView badge = new TextView(this);
        badge.setText("XUPER");
        badge.setTextColor(Color.parseColor("#38BDF8"));
        badge.setTextSize(13);
        badge.setTypeface(Typeface.DEFAULT_BOLD);
        badge.setLetterSpacing(0.25f);
        root.addView(badge);

        TextView title = new TextView(this);
        title.setText("Centro de descargas");
        title.setTextColor(Color.WHITE);
        title.setTextSize(28);
        title.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        title.setPadding(0, dp(6), 0, dp(6));
        root.addView(title);

        TextView subtitle = new TextView(this);
        subtitle.setText("Descarga e instala la versión que necesites. Todo en un solo lugar, rápido y fácil.");
        subtitle.setTextColor(Color.parseColor("#94A3B8"));
        subtitle.setTextSize(15);
        subtitle.setLineSpacing(dp(4), 1f);
        subtitle.setPadding(0, 0, 0, dp(24));
        root.addView(subtitle);

        // Card 1
        root.addView(makeCard(
                "Xuper",
                "Versión para celular",
                "La app Xuper para tu teléfono Android. Películas y series en la palma de tu mano.",
                "v4.99.20",
                "34 MB",
                "#38BDF8",
                "#0C4A6E",
                XUPER_URL,
                "Xuper.apk"
        ));

        // Spacer
        View spacer = new View(this);
        spacer.setLayoutParams(new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(16)));
        root.addView(spacer);

        // Card 2
        root.addView(makeCard(
                "Xuper TV NF",
                "Versión para TV / Android TV",
                "La edición NF de Xuper pensada para pantallas grandes. Ideal para tu TV o TV Box.",
                "v4.35.2",
                "52 MB",
                "#A78BFA",
                "#3B1F6B",
                XUPER_TV_URL,
                "Xuper_Tv_NF.apk"
        ));

        // Footer
        TextView footer = new TextView(this);
        footer.setText("Toca \"Descargar APK\" y cuando termine abre el archivo para instalarlo.\nSi Android te lo pide, permite instalar apps de esta fuente.");
        footer.setTextColor(Color.parseColor("#64748B"));
        footer.setTextSize(13);
        footer.setLineSpacing(dp(3), 1f);
        footer.setGravity(Gravity.CENTER_HORIZONTAL);
        footer.setPadding(dp(8), dp(28), dp(8), dp(8));
        root.addView(footer);

        scroll.addView(root);
        setContentView(scroll);
    }

    private LinearLayout makeCard(String name, String tag, String desc, String version, String size,
                                  String accent, String accentDark, final String url, final String fileName) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(20), dp(20), dp(20), dp(20));
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(Color.parseColor("#1E293B"));
        bg.setCornerRadius(dp(20));
        bg.setStroke(dp(1), Color.parseColor("#334155"));
        card.setBackground(bg);

        // Top row: icon + name + tag
        LinearLayout top = new LinearLayout(this);
        top.setOrientation(LinearLayout.HORIZONTAL);
        top.setGravity(Gravity.CENTER_VERTICAL);

        // Icon circle
        TextView icon = new TextView(this);
        icon.setText(name.substring(0, 1).toUpperCase());
        icon.setTextColor(Color.WHITE);
        icon.setTextSize(22);
        icon.setTypeface(Typeface.DEFAULT_BOLD);
        icon.setGravity(Gravity.CENTER);
        GradientDrawable iconBg = new GradientDrawable();
        iconBg.setColor(Color.parseColor(accentDark));
        iconBg.setCornerRadius(dp(16));
        iconBg.setStroke(dp(2), Color.parseColor(accent));
        icon.setBackground(iconBg);
        LinearLayout.LayoutParams iconLp = new LinearLayout.LayoutParams(dp(56), dp(56));
        iconLp.setMargins(0, 0, dp(14), 0);
        top.addView(icon, iconLp);

        LinearLayout nameBox = new LinearLayout(this);
        nameBox.setOrientation(LinearLayout.VERTICAL);

        TextView nameTv = new TextView(this);
        nameTv.setText(name);
        nameTv.setTextColor(Color.WHITE);
        nameTv.setTextSize(20);
        nameTv.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        nameBox.addView(nameTv);

        TextView tagTv = new TextView(this);
        tagTv.setText(tag);
        tagTv.setTextColor(Color.parseColor(accent));
        tagTv.setTextSize(13);
        tagTv.setPadding(0, dp(2), 0, 0);
        nameBox.addView(tagTv);

        top.addView(nameBox, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        card.addView(top);

        // Description
        TextView descTv = new TextView(this);
        descTv.setText(desc);
        descTv.setTextColor(Color.parseColor("#CBD5E1"));
        descTv.setTextSize(14);
        descTv.setLineSpacing(dp(3), 1f);
        descTv.setPadding(0, dp(14), 0, dp(14));
        card.addView(descTv);

        // Meta row
        LinearLayout meta = new LinearLayout(this);
        meta.setOrientation(LinearLayout.HORIZONTAL);
        meta.setPadding(0, 0, 0, dp(16));
        meta.addView(makePill(version, "#334155", "#E2E8F0"));
        View dot = new View(this);
        dot.setLayoutParams(new LinearLayout.LayoutParams(dp(8), 1));
        meta.addView(dot);
        meta.addView(makePill(size, "#334155", "#E2E8F0"));
        card.addView(meta);

        // Download button
        Button btn = new Button(this);
        btn.setText("Descargar APK");
        btn.setAllCaps(false);
        btn.setTextSize(16);
        btn.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        btn.setTextColor(Color.parseColor("#0F172A"));
        btn.setPadding(dp(16), dp(14), dp(16), dp(14));
        GradientDrawable btnBg = new GradientDrawable();
        btnBg.setColor(Color.parseColor(accent));
        btnBg.setCornerRadius(dp(14));
        btn.setBackground(btnBg);
        btn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startDownload(url, fileName);
            }
        });
        card.addView(btn, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));

        return card;
    }

    private TextView makePill(String text, String bgColor, String fgColor) {
        TextView tv = new TextView(this);
        tv.setText(text);
        tv.setTextColor(Color.parseColor(fgColor));
        tv.setTextSize(12);
        tv.setPadding(dp(10), dp(5), dp(10), dp(5));
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(Color.parseColor(bgColor));
        bg.setCornerRadius(dp(20));
        tv.setBackground(bg);
        return tv;
    }

    private void startDownload(String url, String fileName) {
        try {
            DownloadManager.Request req = new DownloadManager.Request(Uri.parse(url));
            req.setTitle(fileName);
            req.setDescription("Descargando " + fileName + "...");
            req.setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED);
            req.setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, fileName);
            if (Build.VERSION.SDK_INT >= 11) {
                req.allowScanningByMediaScanner();
            }
            DownloadManager dm = (DownloadManager) getSystemService(Context.DOWNLOAD_SERVICE);
            if (dm != null) {
                dm.enqueue(req);
                Toast.makeText(this, "Descarga iniciada: " + fileName, Toast.LENGTH_LONG).show();
            } else {
                openInBrowser(url);
            }
        } catch (Exception e) {
            // Fallback: abrir en navegador
            openInBrowser(url);
        }
    }

    private void openInBrowser(String url) {
        try {
            Intent i = new Intent(Intent.ACTION_VIEW, Uri.parse(url));
            startActivity(i);
        } catch (Exception e) {
            Toast.makeText(this, "No se pudo iniciar la descarga", Toast.LENGTH_LONG).show();
        }
    }

    private int dp(int value) {
        float density = getResources().getDisplayMetrics().density;
        return Math.round(value * density);
    }
}
