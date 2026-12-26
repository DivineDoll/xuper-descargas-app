package com.xuper.downloader;

import android.app.Activity;
import android.app.DownloadManager;
import android.app.UiModeManager;
import android.content.Context;
import android.content.pm.PackageInfo;
import android.content.res.Configuration;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.os.Handler;
import android.os.Looper;
import android.util.DisplayMetrics;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.List;

/**
 * Xuper Descargas: descarga de los APKs de Xuper para teléfono y Android TV / Google TV.
 * Los enlaces se leen de apps.json (actualizables sin recompilar) y la app
 * comprueba si existe una versión nueva de sí misma en GitHub Releases.
 */
public class MainActivity extends Activity {

    private static final String CONFIG_URL =
            "https://raw.githubusercontent.com/DivineDoll/xuper-apks/main/apps.json";
    private static final String LATEST_RELEASE_URL =
            "https://api.github.com/repos/DivineDoll/xuper-descargas-app/releases/latest";

    // Valores por defecto (si no hay conexión)
    private final List<AppItem> items = new ArrayList<>();
    private String updateTag = null;
    private String updateApkUrl = null;

    private LinearLayout root;
    private LinearLayout updateBox;
    private LinearLayout cardsRow;
    private final List<Button> allButtons = new ArrayList<>();
    private Button chosenButton = null;
    private final Handler ui = new Handler(Looper.getMainLooper());

    private static class AppItem {
        String id, name, subtitle, desc, version, size, url, fileName, icon;
        AppItem(String id, String name, String subtitle, String desc,
                String version, String size, String url, String fileName, String icon) {
            this.id = id; this.name = name; this.subtitle = subtitle; this.desc = desc;
            this.version = version; this.size = size; this.url = url;
            this.fileName = fileName; this.icon = icon;
        }
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (Build.VERSION.SDK_INT >= 21) {
            getWindow().setStatusBarColor(Color.parseColor("#111318"));
            getWindow().setNavigationBarColor(Color.parseColor("#111318"));
        }

        items.add(new AppItem("xuper", "Xuper", "Para teléfono Android",
                "Versión móvil de Xuper para ver contenido en tu celular.",
                "v4.99.20", "34 MB",
                "https://github.com/DivineDoll/xuper-apks/releases/download/v1/Xuper.apk",
                "Xuper.apk", "xuper"));
        items.add(new AppItem("xuper_tv", "Xuper TV NF", "Para Android TV / Google TV",
                "Edición NF para TV y TV Box, sin marcas de terceros en el icono.",
                "v4.35.2", "52 MB",
                "https://github.com/DivineDoll/xuper-apks/releases/download/v2/Xuper_Tv_NF.apk",
                "Xuper_Tv_NF.apk", "xuper_tv"));

        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(Color.parseColor("#111318"));
        scroll.setFillViewport(true);

        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(24), dp(28), dp(24), dp(28));
        scroll.addView(root);
        setContentView(scroll);

        render();

        // Consultar configuración remota y versión nueva en segundo plano
        new Thread(() -> {
            fetchConfig();
            fetchUpdate();
            ui.post(this::render);
        }).start();
    }

    private boolean isWide() {
        DisplayMetrics m = getResources().getDisplayMetrics();
        int widthDp = (int) (m.widthPixels / m.density);
        int heightDp = (int) (m.heightPixels / m.density);
        Configuration cfg = getResources().getConfiguration();
        boolean tv = false;
        if (Build.VERSION.SDK_INT >= 17) {
            UiModeManager um = (UiModeManager) getSystemService(Context.UI_MODE_SERVICE);
            tv = um != null && um.getCurrentModeType() == Configuration.UI_MODE_TYPE_TELEVISION;
        }
        return tv || widthDp >= 700 || (widthDp > heightDp && widthDp >= 560);
    }

    private boolean isTv() {
        if (Build.VERSION.SDK_INT >= 17) {
            UiModeManager um = (UiModeManager) getSystemService(Context.UI_MODE_SERVICE);
            return um != null && um.getCurrentModeType() == Configuration.UI_MODE_TYPE_TELEVISION;
        }
        return false;
    }

    private void render() {
        root.removeAllViews();
        allButtons.clear();
        chosenButton = null;
        boolean wide = isWide();
        boolean tv = isTv();
        int pad = dp(tv ? 36 : 24);
        root.setPadding(pad, dp(tv ? 32 : 28), pad, dp(tv ? 32 : 28));

        // Cabecera
        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        TextView title = new TextView(this);
        title.setText("Xuper Descargas");
        title.setTextColor(Color.parseColor("#F2F3F5"));
        title.setTextSize(tv ? 30 : 25);
        title.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        header.addView(title, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        TextView version = new TextView(this);
        version.setText("v" + currentVersion());
        version.setTextColor(Color.parseColor("#8B929E"));
        version.setTextSize(13);
        header.addView(version);
        root.addView(header);

        TextView sub = new TextView(this);
        sub.setText("Elige la versión que quieres descargar e instalar.");
        sub.setTextColor(Color.parseColor("#8B929E"));
        sub.setTextSize(tv ? 16 : 14);
        sub.setPadding(0, dp(6), 0, dp(wide ? 22 : 20));
        root.addView(sub);

        // Aviso de actualización de la propia app
        updateBox = new LinearLayout(this);
        updateBox.setOrientation(LinearLayout.HORIZONTAL);
        updateBox.setGravity(Gravity.CENTER_VERTICAL);
        updateBox.setPadding(dp(16), dp(12), dp(12), dp(12));
        GradientDrawable ub = new GradientDrawable();
        ub.setColor(Color.parseColor("#20242C"));
        ub.setCornerRadius(dp(12));
        ub.setStroke(dp(1), Color.parseColor("#3A404C"));
        updateBox.setBackground(ub);
        if (updateTag != null && updateApkUrl != null) {
            TextView ut = new TextView(this);
            ut.setText("Nueva versión disponible: " + updateTag);
            ut.setTextColor(Color.parseColor("#F2F3F5"));
            ut.setTextSize(14);
            updateBox.addView(ut, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
            Button ubtn = new Button(this);
            ubtn.setText("Actualizar app");
            ubtn.setAllCaps(false);
            ubtn.setTextColor(Color.parseColor("#111318"));
            ubtn.setTextSize(14);
            GradientDrawable bg = new GradientDrawable();
            bg.setColor(Color.parseColor("#F2F3F5"));
            bg.setCornerRadius(dp(8));
            ubtn.setBackground(bg);
            ubtn.setPadding(dp(14), dp(8), dp(14), dp(8));
            setupButton(ubtn, v -> startDownload(updateApkUrl, "XuperDescargas.apk"));
            updateBox.addView(ubtn);
            root.addView(updateBox);
            View gap = new View(this);
            gap.setLayoutParams(new LinearLayout.LayoutParams(1, dp(18)));
            root.addView(gap);
        }

        // Tarjetas
        cardsRow = new LinearLayout(this);
        cardsRow.setOrientation(wide ? LinearLayout.HORIZONTAL : LinearLayout.VERTICAL);
        int gapPx = dp(wide ? 20 : 16);
        for (int i = 0; i < items.size(); i++) {
            AppItem it = items.get(i);
            LinearLayout card = makeCard(it, tv || wide);
            LinearLayout.LayoutParams lp = wide
                    ? new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
                    : new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            if (i > 0) {
                if (wide) lp.setMargins(gapPx, 0, 0, 0);
                else lp.setMargins(0, gapPx, 0, 0);
            }
            cardsRow.addView(card, lp);
        }
        root.addView(cardsRow);

        TextView footer = new TextView(this);
        footer.setText("Los APKs se guardan en Descargas. Ábrelos para instalarlos.");
        footer.setTextColor(Color.parseColor("#6B727E"));
        footer.setTextSize(13);
        footer.setGravity(Gravity.CENTER_HORIZONTAL);
        footer.setPadding(0, dp(26), 0, 0);
        root.addView(footer);
    }

    private LinearLayout makeCard(AppItem it, boolean large) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        int p = dp(large ? 24 : 18);
        card.setPadding(p, p, p, p);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(Color.parseColor("#1B1E25"));
        bg.setCornerRadius(dp(16));
        bg.setStroke(dp(1), Color.parseColor("#2D323C"));
        card.setBackground(bg);

        // Icono real del APK + nombre
        LinearLayout top = new LinearLayout(this);
        top.setOrientation(LinearLayout.HORIZONTAL);
        top.setGravity(Gravity.CENTER_VERTICAL);

        TextView icon = new TextView(this);
        int iconRes = "xuper_tv".equals(it.icon) ? R.drawable.ic_xuper_tv : R.drawable.ic_xuper;
        icon.setBackgroundResource(iconRes);
        int iconSize = dp(large ? 80 : 56);
        LinearLayout.LayoutParams ilp = new LinearLayout.LayoutParams(iconSize, iconSize);
        ilp.setMargins(0, 0, dp(16), 0);
        top.addView(icon, ilp);

        LinearLayout names = new LinearLayout(this);
        names.setOrientation(LinearLayout.VERTICAL);
        TextView name = new TextView(this);
        name.setText(it.name);
        name.setTextColor(Color.parseColor("#F2F3F5"));
        name.setTextSize(large ? 21 : 18);
        name.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        names.addView(name);

        TextView meta = new TextView(this);
        meta.setText(it.version + "  ·  " + it.size);
        meta.setTextColor(Color.parseColor("#9AA1AC"));
        meta.setTextSize(13);
        meta.setPadding(0, dp(4), 0, 0);
        names.addView(meta);

        TextView tag = new TextView(this);
        tag.setText(it.subtitle);
        tag.setTextColor(Color.parseColor("#C6CCD6"));
        tag.setTextSize(13);
        tag.setPadding(0, dp(2), 0, 0);
        names.addView(tag);

        top.addView(names, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        card.addView(top);

        TextView desc = new TextView(this);
        desc.setText(it.desc);
        desc.setTextColor(Color.parseColor("#8B929E"));
        desc.setTextSize(large ? 15 : 14);
        desc.setLineSpacing(dp(3), 1f);
        desc.setPadding(0, dp(16), 0, dp(18));
        card.addView(desc);

        Button btn = new Button(this);
        btn.setText("Descargar APK");
        btn.setAllCaps(false);
        btn.setTextColor(Color.parseColor("#111318"));
        btn.setTextSize(large ? 16 : 15);
        btn.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        btn.setPadding(dp(16), dp(12), dp(16), dp(12));
        GradientDrawable btnBg = new GradientDrawable();
        btnBg.setColor(Color.parseColor("#E8EAED"));
        btnBg.setCornerRadius(dp(10));
        btn.setBackground(btnBg);
        setupButton(btn, v -> startDownload(it.url, it.fileName));
        card.addView(btn, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT));
        return card;
    }

    /** Contorno gris blanqueado cuando un botón toma foco o se elige (D-pad o toque). */
    private void setupButton(Button btn, View.OnClickListener action) {
        allButtons.add(btn);
        applyButtonStyle(btn, false);
        btn.setOnFocusChangeListener((v, focused) -> {
            if (focused) chosenButton = btn;
            refreshButtons();
        });
        btn.setOnTouchListener((v, event) -> {
            chosenButton = btn;
            refreshButtons();
            return false;
        });
        btn.setOnClickListener(v -> {
            chosenButton = btn;
            refreshButtons();
            action.onClick(v);
        });
    }

    private void refreshButtons() {
        for (Button b : allButtons) {
            applyButtonStyle(b, b == chosenButton || b.hasFocus());
        }
    }

    private void applyButtonStyle(Button btn, boolean marked) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(marked ? Color.parseColor("#F7F8FA") : Color.parseColor("#E8EAED"));
        g.setCornerRadius(dp(10));
        // Contorno gris blanqueado: sutil en reposo, marcado al elegirlo
        g.setStroke(dp(marked ? 4 : 1),
                Color.parseColor(marked ? "#DDE2EA" : "#AEB5C0"));
        btn.setBackground(g);
        btn.setScaleX(marked ? 1.02f : 1f);
        btn.setScaleY(marked ? 1.02f : 1f);
    }

    private void fetchConfig() {
        try {
            String json = get(CONFIG_URL);
            if (json == null) return;
            JSONObject obj = new JSONObject(json);
            JSONArray arr = obj.getJSONArray("apps");
            List<AppItem> loaded = new ArrayList<>();
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.getJSONObject(i);
                loaded.add(new AppItem(
                        o.optString("id", "app"),
                        o.optString("name", "APK"),
                        o.optString("subtitle", ""),
                        o.optString("desc", ""),
                        o.optString("version", ""),
                        o.optString("size", ""),
                        o.optString("url", ""),
                        o.optString("fileName", "app.apk"),
                        o.optString("icon", "xuper")
                ));
            }
            if (!loaded.isEmpty()) {
                items.clear();
                for (AppItem a : loaded) if (!a.url.isEmpty()) items.add(a);
            }
        } catch (Exception ignored) {
            // Se conservan los valores por defecto
        }
    }

    private void fetchUpdate() {
        try {
            String json = get(LATEST_RELEASE_URL);
            if (json == null) return;
            JSONObject rel = new JSONObject(json);
            String tag = rel.optString("tag_name", "");
            if (tag.isEmpty() || !isNewer(tag, currentVersion())) return;
            JSONArray assets = rel.getJSONArray("assets");
            for (int i = 0; i < assets.length(); i++) {
                JSONObject a = assets.getJSONObject(i);
                if ("XuperDescargas.apk".equalsIgnoreCase(a.optString("name"))) {
                    updateTag = tag;
                    updateApkUrl = a.optString("browser_download_url");
                    return;
                }
            }
        } catch (Exception ignored) {
        }
    }

    private String currentVersion() {
        try {
            PackageInfo p = getPackageManager().getPackageInfo(getPackageName(), 0);
            return p.versionName == null ? "1.0" : p.versionName;
        } catch (Exception e) {
            return "1.0";
        }
    }

    private boolean isNewer(String remote, String local) {
        String r = remote.replaceFirst("(?i)^v", "").trim();
        String l = local.replaceFirst("(?i)^v", "").trim();
        String[] rp = r.split("\\."), lp = l.split("\\.");
        for (int i = 0; i < Math.max(rp.length, lp.length); i++) {
            int rv = i < rp.length ? parseInt(rp[i]) : 0;
            int lv = i < lp.length ? parseInt(lp[i]) : 0;
            if (rv > lv) return true;
            if (rv < lv) return false;
        }
        return false;
    }

    private int parseInt(String s) {
        try { return Integer.parseInt(s.replaceAll("[^0-9]", "")); }
        catch (Exception e) { return 0; }
    }

    private String get(String urlString) {
        HttpURLConnection c = null;
        try {
            c = (HttpURLConnection) new URL(urlString).openConnection();
            c.setConnectTimeout(6000);
            c.setReadTimeout(6000);
            c.setRequestProperty("Accept", "application/json");
            c.setRequestProperty("User-Agent", "XuperDescargas/1.1");
            if (c.getResponseCode() != 200) return null;
            BufferedReader br = new BufferedReader(new InputStreamReader(c.getInputStream(), "UTF-8"));
            StringBuilder sb = new StringBuilder();
            String line;
            while ((line = br.readLine()) != null) sb.append(line);
            br.close();
            return sb.toString();
        } catch (Exception e) {
            return null;
        } finally {
            if (c != null) c.disconnect();
        }
    }

    private void startDownload(String url, String fileName) {
        try {
            DownloadManager.Request req = new DownloadManager.Request(Uri.parse(url));
            req.setTitle(fileName);
            req.setDescription("Descargando " + fileName + "...");
            req.setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED);
            req.setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, fileName);
            req.setMimeType("application/vnd.android.package-archive");
            DownloadManager dm = (DownloadManager) getSystemService(Context.DOWNLOAD_SERVICE);
            if (dm != null) {
                dm.enqueue(req);
                Toast.makeText(this, "Descarga iniciada: " + fileName, Toast.LENGTH_LONG).show();
            } else {
                openInBrowser(url);
            }
        } catch (Exception e) {
            openInBrowser(url);
        }
    }

    private void openInBrowser(String url) {
        try {
            startActivity(new android.content.Intent(android.content.Intent.ACTION_VIEW, Uri.parse(url)));
        } catch (Exception e) {
            Toast.makeText(this, "No se pudo iniciar la descarga", Toast.LENGTH_LONG).show();
        }
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }
}
