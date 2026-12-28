package com.luismi.launcher;

import android.app.*;
import android.app.role.RoleManager;
import android.content.*;
import android.content.pm.*;
import android.graphics.*;
import android.graphics.drawable.*;
import android.media.tv.*;
import android.net.Uri;
import android.os.*;
import android.provider.Settings;
import android.text.*;
import android.view.*;
import android.widget.*;
import org.json.JSONObject;
import org.json.JSONArray;
import java.io.*;
import java.net.*;
import java.text.Collator;
import java.util.*;
import java.net.*;
import android.media.AudioManager;
import android.app.DownloadManager;
import android.os.Handler;
import android.os.Looper;
import android.view.KeyEvent;

public class MainActivity extends Activity {
    static class App { String name, pkg; Drawable icon; Intent intent; }
    static final int[] COLORS = {0xFF0A84FF, 0xFF5E5CE6, 0xFF409CFF, 0xFF30D158, 0xFFFF9F0A, 0xFFFF375F};
    static final String[] COLOR_NAMES = {"Grafito", "Medianoche", "Océano", "Bosque", "Arena", "Rosa"};
    static final String[] FILTERS = {"Sin filtro", "Amarillo suave", "Amarillo fuerte", "Ámbar", "Oscuro", "Rojo noche"};
    static final int[] TINTS = {0, 0x22FFE000, 0x44FFE000, 0x44FF8800, 0x77000000, 0x55990000};
    static final String[] STREAMING = {"netflix", "youtube", "crunchyroll", "disney", "primevideo", "amazon.avod", "amazonvideo", "wbd.stream", "hbo", "vix", "paramount", "plutotv", "pluto.tv", "twitch", "spotify", "appletv", "plexapp"};
    static List<App> apps;
    static View overlay;

    SharedPreferences prefs;
    ImageView background;
    LinearLayout buttons, content;
    TextView weather, heroName, heroSub;
    boolean loading;
    AbstractBg abstractBg;
    CatView cat;
    TextView updateBanner;
    View saver;
    final Handler idle = new Handler(Looper.getMainLooper());
    final Runnable showSaver = this::showSaver;
    ImageView heroIcon;
    View tint;
    String query = "";
    boolean cinema, dirty = true;
    long lastWeather;

    final BroadcastReceiver packages = new BroadcastReceiver() {
        @Override public void onReceive(Context c, Intent i) { apps = null; dirty = true; }
    };

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        prefs = getSharedPreferences("allinicio", MODE_PRIVATE);
        IntentFilter f = new IntentFilter(Intent.ACTION_PACKAGE_ADDED);
        f.addAction(Intent.ACTION_PACKAGE_REMOVED);
        f.addAction(Intent.ACTION_PACKAGE_CHANGED);
        f.addDataScheme("package");
        registerReceiver(packages, f);

        FrameLayout root = new FrameLayout(this);
        GradientDrawable rootBg = new GradientDrawable(GradientDrawable.Orientation.TL_BR,
            new int[]{0xFF1C1C1E, 0xFF000000, 0xFF101014});
        root.setBackground(rootBg);
        abstractBg = new AbstractBg(this); 
        root.addView(abstractBg);
        background = new ImageView(this);
        background.setScaleType(ImageView.ScaleType.CENTER_CROP);
        background.setColorFilter(0x80000000, PorterDuff.Mode.SRC_ATOP);
        root.addView(background);
        LinearLayout page = column();
        page.setPadding(dp(56), dp(18), dp(56), 0);
        LinearLayout top = new LinearLayout(this);
        top.setGravity(Gravity.CENTER_VERTICAL);
        TextClock clock = new TextClock(this);
        clock.setFormat12Hour("h:mm a"); clock.setFormat24Hour("HH:mm");
        clock.setTextSize(34); clock.setTextColor(Color.WHITE); clock.setTypeface(Typeface.create("sans-serif-light", Typeface.NORMAL)); clock.setLetterSpacing(-0.02f);
        TextClock date = new TextClock(this);
        date.setFormat12Hour("EEEE d 'de' MMMM"); date.setFormat24Hour("EEEE d 'de' MMMM");
        date.setTextLocale(new Locale("es", "MX"));
        date.setTextSize(17); date.setTextColor(0xFFAEAEB2); date.setPadding(dp(20), 0, dp(20), 0);
        weather = text(prefs.getString("weather", "Mérida: cargando…"), 17);
        weather.setTextColor(0xFFAEAEB2); weather.setPadding(dp(16), dp(8), dp(16), dp(8)); style(weather); weather.setFocusable(false);
        top.addView(clock); top.addView(date); top.addView(weather);
        page.addView(top);
        LinearLayout hero = column();
        hero.setGravity(Gravity.CENTER);
        heroIcon = new ImageView(this);
        hero.addView(heroIcon, new LinearLayout.LayoutParams(dp(48), dp(48)));
        heroName = text("ALLInicio", 26);
        heroName.setTypeface(Typeface.DEFAULT_BOLD);
        heroName.setGravity(Gravity.CENTER);
        heroName.setPadding(0, dp(8), 0, 0);
        hero.addView(heroName);
        heroSub = text("Elige una app", 14);
        heroSub.setTextColor(0xFFAEAEB2);
        heroSub.setGravity(Gravity.CENTER);
        hero.addView(heroSub);
        hero.setVisibility(View.GONE); page.addView(hero, new LinearLayout.LayoutParams(-1, 0));
        HorizontalScrollView bar = new HorizontalScrollView(this);
        bar.setHorizontalScrollBarEnabled(false);
        GradientDrawable dock = new GradientDrawable();
        dock.setColor(0x1AFFFFFF); dock.setStroke(dp(1), 0x2EFFFFFF); dock.setCornerRadius(dp(28));
        bar.setBackground(dock);
        bar.setPadding(dp(10), dp(4), dp(10), dp(4));
        LinearLayout.LayoutParams barLp = new LinearLayout.LayoutParams(-1, -2);
        barLp.setMargins(0, dp(8), 0, dp(4));
        bar.setLayoutParams(barLp);
        buttons = new LinearLayout(this);
        bar.addView(buttons);
        page.addView(bar);
        updateBanner = text("", 15);
        updateBanner.setGravity(Gravity.CENTER);
        updateBanner.setTypeface(Typeface.DEFAULT_BOLD);
        updateBanner.setPadding(dp(16), dp(10), dp(16), dp(10));
        GradientDrawable bannerBg = new GradientDrawable();
        bannerBg.setColor(0xFF0A84FF); bannerBg.setCornerRadius(dp(18));
        updateBanner.setBackground(bannerBg);
        updateBanner.setVisibility(View.GONE);
        updateBanner.setFocusable(true);
        updateBanner.setOnClickListener(v -> checkUpdate());
        LinearLayout.LayoutParams bp = new LinearLayout.LayoutParams(-1, -2);
        bp.setMargins(0, dp(8), 0, 0);
        page.addView(updateBanner, bp);
        ScrollView scroll = new ScrollView(this);
        content = column();
        scroll.setVerticalScrollBarEnabled(false); scroll.setFadingEdgeLength(dp(48)); scroll.addView(content);
        page.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));
        root.addView(page);
        tint = new View(this);
        root.addView(tint);
        cat = new CatView(this); cat.applyPrefs(prefs); cat.setVisibility(View.GONE);
        root.addView(cat);
        setContentView(root);
        loadBackground();
        buildButtons();
    }

    @Override protected void onResume() {
        super.onResume();
        if (dirty) render();
        if (!prefs.getBoolean("askedDefault", false) && Build.VERSION.SDK_INT >= 29) {
            RoleManager r = getSystemService(RoleManager.class);
            if (r != null && r.isRoleAvailable(RoleManager.ROLE_HOME) && !r.isRoleHeld(RoleManager.ROLE_HOME)) {
                prefs.edit().putBoolean("askedDefault", true).apply();
                new AlertDialog.Builder(this)
                    .setTitle("¿ALLInicio al encender?")
                    .setMessage("Para que el proyector entre directo a ALLInicio al prenderlo, elígela como pantalla de inicio predeterminada.")
                    .setPositiveButton("Elegir ahora", (d, w) -> setDefault())
                    .setNegativeButton("Luego", null).show();
            }
        }
        if (Settings.canDrawOverlays(this)) applyFilter();
        if (System.currentTimeMillis() - lastWeather > 15 * 60000) loadWeather();
        greet();
        nightMode();
        startControl();
        silentUpdateCheck();
        resetIdle();
    }

    @Override protected void onDestroy() { unregisterReceiver(packages); super.onDestroy(); }

    @Override public void onBackPressed() {
        if (!query.isEmpty() || cinema) { query = ""; cinema = false; render(); }
    }

    int dp(int v) { return Math.round(v * getResources().getDisplayMetrics().density); }
    int accent() { return COLORS[prefs.getInt("color", 0)]; }
    LinearLayout column() { LinearLayout l = new LinearLayout(this); l.setOrientation(LinearLayout.VERTICAL); return l; }
    TextView text(String s, int size) {
        TextView t = new TextView(this);
        t.setText(s); t.setTextSize(size); t.setTextColor(Color.WHITE);
        return t;
    }
    void toast(String s) { Toast.makeText(this, s, Toast.LENGTH_LONG).show(); }
    boolean start(Intent i) {
        try { startActivity(i); return true; } catch (Exception e) { return false; }
    }

    void style(View v) {
        GradientDrawable normal = new GradientDrawable(), focus = new GradientDrawable();
        normal.setColor(0x24FFFFFF); normal.setStroke(dp(1), 0x38FFFFFF); normal.setCornerRadius(dp(22));
        focus.setColor(0x60FFFFFF); focus.setStroke(dp(2), 0xE6FFFFFF); focus.setCornerRadius(dp(22));
        StateListDrawable s = new StateListDrawable();
        s.addState(new int[]{android.R.attr.state_focused}, focus);
        s.addState(new int[]{android.R.attr.state_pressed}, focus);
        s.addState(new int[]{}, normal);
        v.setBackground(s);
        v.setFocusable(true);
        v.setOnFocusChangeListener((view, focused) -> {
            view.animate().scaleX(focused ? 1.08f : 1f).scaleY(focused ? 1.08f : 1f)
                .setDuration(220).start();
            view.setElevation(focused ? dp(12) : 0);
            if (focused && cat != null) view.post(() -> { int[] loc = new int[2]; view.getLocationOnScreen(loc); cat.moveTo(loc[0] + view.getWidth() - dp(6), loc[1] - dp(10)); });
            if (focused && view.getTag() instanceof App && heroName != null) {
                App a = (App) view.getTag();
                heroName.setText(a.name);
                heroSub.setText("Pulsa OK para abrir");
                // Fondo fijo: sin cambio de color al enfocar apps.
                heroIcon.setImageDrawable(a.icon.getConstantState() == null ? a.icon
                    : a.icon.getConstantState().newDrawable());
            }
        });
    }

    void button(String label, Runnable action) {
        TextView t = text(label, 14);
        t.setPadding(dp(18), dp(10), dp(18), dp(10));
        style(t);
        t.setOnClickListener(v -> action.run());
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-2, -2);
        p.setMargins(dp(3), dp(6), dp(3), dp(6));
        buttons.addView(t, p);
    }

    String museTopic() {
        String code = prefs.getString("museCode", "");
        if (code.isEmpty()) { code = String.valueOf(100000 + new java.util.Random().nextInt(900000)); prefs.edit().putString("museCode", code).apply(); }
        return "allinicio-" + code;
    }
    void museCode() {
        new AlertDialog.Builder(this).setTitle("🤖 Control desde Muse")
            .setMessage("Dile a Muse en el chat este código:\n\n" + prefs.getString("museCode", museTopic().substring(10)) + "\n\nCon eso Muse puede abrir apps, mover el volumen y navegar tu proyector desde el chat. No lo compartas con nadie más.")
            .setPositiveButton("Entendido", null).show();
    }
    void catSettings() {
        String[] opts = {"Color: gris", "Color: naranja", "Color: negro", "Color: blanco", "Tamaño: chico", "Tamaño: normal", "Tamaño: grande", prefs.getBoolean("catSound", true) ? "Sonido: SÍ (tocar para silenciar)" : "Sonido: NO (tocar para activar)"};
        new AlertDialog.Builder(this).setTitle("🐱 Tu gato").setItems(opts, (d, i) -> {
            if (i < 4) prefs.edit().putInt("catColor", i).apply();
            else if (i < 7) prefs.edit().putInt("catSize", i - 4).apply();
            else prefs.edit().putBoolean("catSound", !prefs.getBoolean("catSound", true)).apply();
            if (cat != null) { cat.applyPrefs(prefs); cat.paw(); }
            toast("Gato actualizado");
        }).show();
    }

    void buildButtons() {
        buttons.removeAllViews();
        button("Predeterminada", this::setDefault);
        button("Favoritas", this::pickFavorites);
        button("🐱 Gato", this::catSettings);
        button("🔥 Burnice", this::burnicePanel);
        button("🤖 Muse", this::museCode);
        button("Optimizar", () -> toast("RAM liberada: " + freeMemory() + " MB"));
        button("Modo Juego: " + (prefs.getBoolean("game", false) ? "SÍ" : "NO"), () -> {
            boolean on = !prefs.getBoolean("game", false);
            prefs.edit().putBoolean("game", on).apply();
            if (on) {
                prefs.edit().putInt("filter", 0).apply();
                applyFilter();
                toast("Modo Juego activado. RAM liberada: " + freeMemory() + " MB");
            } else toast("Modo Juego desactivado");
            buildButtons();
            buttons.getChildAt(3).requestFocus();
        });
        button("Fondo", () -> {
            if (!photo().exists()) { pickPhoto(); return; }
            prefs.edit().putBoolean("background", !prefs.getBoolean("background", true)).apply();
            loadBackground();
        });
        buttons.getChildAt(4).setOnLongClickListener(v -> { pickPhoto(); return true; });
        button("Buscar", this::search);
        button("Modo Cine", this::cinemaMode);
        button("HDMI 1", () -> hdmi(1));
        button("HDMI 2", () -> hdmi(2));
        button("Mis series", this::editSeries);
        button("Archivos", this::fileBrowser);
        button("Actualizar", this::checkUpdate);
        button("Respaldo", this::backup);
        button("Tema", () -> new AlertDialog.Builder(this).setTitle("Color del tema")
            .setItems(COLOR_NAMES, (d, i) -> { prefs.edit().putInt("color", i).apply(); buildButtons(); render(); }).show());
    }

    void loadApps() {
        if (apps != null) return;
        PackageManager pm = getPackageManager();
        Map<String, App> found = new HashMap<>();
        for (String category : new String[]{Intent.CATEGORY_LAUNCHER, Intent.CATEGORY_LEANBACK_LAUNCHER})
            for (ResolveInfo r : pm.queryIntentActivities(new Intent(Intent.ACTION_MAIN).addCategory(category), 0)) {
                ActivityInfo a = r.activityInfo;
                add(found, pm, a.packageName, new Intent(Intent.ACTION_MAIN).addCategory(category).setClassName(a.packageName, a.name));
            }
        for (ApplicationInfo a : pm.getInstalledApplications(0)) {
            if (found.containsKey(a.packageName)) continue;
            Intent i = pm.getLaunchIntentForPackage(a.packageName);
            if (i == null) i = pm.getLeanbackLaunchIntentForPackage(a.packageName);
            if (i != null) add(found, pm, a.packageName, i);
        }
        apps = new ArrayList<>(found.values());
        Collator order = Collator.getInstance(new Locale("es"));
        apps.sort((x, y) -> order.compare(x.name, y.name));
    }

    void add(Map<String, App> found, PackageManager pm, String pkg, Intent intent) {
        if (pkg.equals(getPackageName()) || found.containsKey(pkg)) return;
        try {
            ApplicationInfo info = pm.getApplicationInfo(pkg, 0);
            App a = new App();
            a.pkg = pkg;
            a.name = info.loadLabel(pm).toString();
            a.icon = info.loadIcon(pm);
            a.intent = intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED);
            found.put(pkg, a);
        } catch (PackageManager.NameNotFoundException e) { }
    }

    boolean isStreaming(App a) {
        String p = a.pkg.toLowerCase(Locale.ROOT);
        for (String k : STREAMING) if (p.contains(k)) return true;
        return a.name.equalsIgnoreCase("Max");
    }

    void render() {
        dirty = false;
        if (apps == null) {
            content.removeAllViews();
            TextView wait = text("Cargando tus apps…", 16);
            wait.setTextColor(0xFFAEAEB2);
            wait.setPadding(dp(4), dp(16), 0, 0);
            content.addView(wait);
            if (!loading) {
                loading = true;
                new Thread(() -> {
                    loadApps();
                    runOnUiThread(() -> { loading = false; render(); });
                }).start();
            }
            return;
        }
        content.removeAllViews();
        List<App> mine = new ArrayList<>(), favorites = new ArrayList<>(), streaming = new ArrayList<>(), result = new ArrayList<>();
        Set<String> fav = prefs.getStringSet("favorites", new HashSet<>());
        for (App a : apps) {
            if (a.pkg.startsWith("com.luismi.")) mine.add(a);
            if (fav.contains(a.pkg)) favorites.add(a);
            if (isStreaming(a)) streaming.add(a);
            if (a.name.toLowerCase().contains(query.toLowerCase())) result.add(a);
        }
        if (!query.isEmpty() || cinema) {
            TextView all = text("Ver todas", 16);
            all.setPadding(dp(14), dp(8), dp(14), dp(8));
            style(all);
            all.setOnClickListener(v -> { query = ""; cinema = false; render(); });
            content.addView(all, new LinearLayout.LayoutParams(-2, -2));
            if (cinema) section("Streaming", streaming);
            else section("Resultados de «" + query + "»", result);
            all.requestFocus();
            return;
        }
        List<App> recents = recentApps();
        remindersSection();
        dockRow(!recents.isEmpty() ? recents : favorites.isEmpty() ? streaming : favorites);
        seriesRow();
        section("Streaming", streaming);
        section("Mis apps creadas para ti", mine);
        section("Todas las apps", apps);
    }

    void section(String title, List<App> list) {
        TextView h = text(title.toUpperCase(Locale.US), 13);
        h.setTextColor(0xFFAEAEB2); h.setTypeface(Typeface.DEFAULT_BOLD);
        h.setLetterSpacing(0.14f);
        h.setPadding(dp(8), dp(26), 0, dp(8));
        content.addView(h);
        if (list.isEmpty()) { TextView e = text("Sin apps por ahora", 14); e.setTextColor(0xFF8E8E93); e.setPadding(dp(4),0,0,dp(8)); content.addView(e); }
        LinearLayout row = null;
        for (int n = 0; n < list.size(); n++) {
            if (n % 4 == 0) { row = new LinearLayout(this); row.setWeightSum(4); content.addView(row); }
            App a = list.get(n);
            LinearLayout card = column();
            card.setGravity(Gravity.CENTER);
            card.setTag(a);
            style(card);
            ImageView icon = new ImageView(this);
            icon.setImageDrawable(a.icon.getConstantState() == null ? a.icon : a.icon.getConstantState().newDrawable());
            card.setPadding(dp(8), dp(16), dp(8), dp(12));
            card.addView(icon, new LinearLayout.LayoutParams(dp(64), dp(64)));
            TextView name = text(a.name, 13); name.setTextColor(0xE6FFFFFF); name.setPadding(0, dp(10), 0, 0);
            name.setSingleLine(); name.setEllipsize(TextUtils.TruncateAt.END); name.setGravity(Gravity.CENTER);
            card.addView(name, new LinearLayout.LayoutParams(-1, -2));
            card.setOnClickListener(v -> openApp(a));
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, dp(112), 1);
            p.setMargins(dp(6), dp(6), dp(6), dp(6));
            row.addView(card, p);
        }
    }

    void setDefault() {
        if (Build.VERSION.SDK_INT >= 29) {
            RoleManager r = getSystemService(RoleManager.class);
            if (r.isRoleHeld(RoleManager.ROLE_HOME)) { toast("ALLInicio ya es la predeterminada"); return; }
            if (r.isRoleAvailable(RoleManager.ROLE_HOME)) {
                try { startActivityForResult(r.createRequestRoleIntent(RoleManager.ROLE_HOME), 2); return; } catch (Exception e) { }
            }
        }
        if (!start(new Intent(Settings.ACTION_HOME_SETTINGS)) && !start(new Intent("android.settings.MANAGE_DEFAULT_APPS_SETTINGS"))) {
            start(new Intent(Settings.ACTION_SETTINGS));
            toast("Busca Apps predeterminadas y elige ALLInicio");
        }
    }

    void pickFavorites() {
        loadApps();
        List<App> list = apps;
        Set<String> chosen = new HashSet<>(prefs.getStringSet("favorites", new HashSet<>()));
        String[] names = new String[list.size()];
        boolean[] checked = new boolean[list.size()];
        for (int i = 0; i < names.length; i++) { names[i] = list.get(i).name; checked[i] = chosen.contains(list.get(i).pkg); }
        new AlertDialog.Builder(this).setTitle("Elige tus favoritas")
            .setMultiChoiceItems(names, checked, (d, i, on) -> { if (on) chosen.add(list.get(i).pkg); else chosen.remove(list.get(i).pkg); })
            .setPositiveButton("Guardar", (d, w) -> { prefs.edit().putStringSet("favorites", chosen).apply(); render(); })
            .setNegativeButton("Cancelar", null).show();
    }

    long availableMb() {
        ActivityManager.MemoryInfo m = new ActivityManager.MemoryInfo();
        getSystemService(ActivityManager.class).getMemoryInfo(m);
        return m.availMem / 1048576;
    }

    long freeMemory() {
        long before = availableMb();
        ActivityManager am = getSystemService(ActivityManager.class);
        loadApps();
        for (App a : apps) am.killBackgroundProcesses(a.pkg);
        SystemClock.sleep(400);
        return Math.max(0, availableMb() - before);
    }

    void search() {
        EditText input = new EditText(this);
        input.setSingleLine();
        input.setText(query);
        input.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s, int a, int b, int c) { }
            public void afterTextChanged(Editable s) { }
            public void onTextChanged(CharSequence s, int a, int b, int c) { cinema = false; query = s.toString().trim(); render(); }
        });
        AlertDialog d = new AlertDialog.Builder(this).setTitle("Buscar app").setView(input)
            .setPositiveButton("Listo", null)
            .setNegativeButton("Ver todas", (x, w) -> { query = ""; render(); }).create();
        d.getWindow().setGravity(Gravity.TOP);
        d.show();
        input.requestFocus();
    }

    void cinemaMode() {
        freeMemory();
        new AlertDialog.Builder(this).setTitle("Filtro de pantalla").setItems(FILTERS, (d, i) -> {
            prefs.edit().putInt("filter", i).apply();
            cinema = true; query = "";
            render();
            applyFilter();
            if (i > 0 && !Settings.canDrawOverlays(this))
                new AlertDialog.Builder(this).setMessage("Para que el filtro se vea también dentro de Netflix, YouTube, etc., activa «Mostrar sobre otras apps» para ALLInicio.")
                    .setPositiveButton("Activar", (x, w) -> {
                        if (!start(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:" + getPackageName()))))
                            toast("Tu proyector no permite activarlo; el filtro solo se verá en el inicio");
                    })
                    .setNegativeButton("Solo en el inicio", null).show();
        }).show();
    }

    void applyFilter() {
        int color = TINTS[prefs.getInt("filter", 0)];
        WindowManager wm = (WindowManager) getApplicationContext().getSystemService(WINDOW_SERVICE);
        if (overlay != null) { wm.removeView(overlay); overlay = null; }
        boolean global = Build.VERSION.SDK_INT >= 26 && Settings.canDrawOverlays(this);
        tint.setBackgroundColor(global ? 0 : color);
        if (!global || color == 0) return;
        overlay = new View(getApplicationContext());
        overlay.setBackgroundColor(color);
        WindowManager.LayoutParams p = new WindowManager.LayoutParams(-1, -1, WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT);
        p.alpha = 0.8f;
        wm.addView(overlay, p);
    }

    void hdmi(int number) {
        try {
            TvInputManager tv = (TvInputManager) getSystemService(TV_INPUT_SERVICE);
            List<String> ids = new ArrayList<>();
            if (tv != null) for (TvInputInfo i : tv.getTvInputList())
                if (i.getType() == TvInputInfo.TYPE_HDMI) ids.add(i.getId());
            Collections.sort(ids);
            if (ids.size() >= number && start(new Intent(Intent.ACTION_VIEW, TvContract.buildChannelUriForPassthroughInput(ids.get(number - 1))))) return;
        } catch (Exception e) { }
        toast("No puedo cambiar directo a HDMI " + number + ". Elígelo aquí o con el botón de fuente del control.");
        if (!start(new Intent("android.settings.TV_INPUT_SETTINGS"))) start(new Intent(Settings.ACTION_SETTINGS));
    }

    File photo() { return new File(getFilesDir(), "fondo"); }

    void pickPhoto() {
        Intent i = new Intent(Intent.ACTION_GET_CONTENT).setType("image/*").addCategory(Intent.CATEGORY_OPENABLE);
        try { startActivityForResult(i, 1); } catch (Exception e) { toast("Instala un explorador de archivos para elegir la foto"); }
    }

    @Override protected void onActivityResult(int request, int result, Intent data) {
        if (request == 77 && result == RESULT_OK && data != null) {
            java.util.ArrayList<String> heard = data.getStringArrayListExtra(android.speech.RecognizerIntent.EXTRA_RESULTS);
            if (heard != null && !heard.isEmpty()) burniceCommand(heard.get(0));
            return;
        }
        if (request != 1 || result != RESULT_OK || data == null || data.getData() == null) return;
        try (InputStream in = getContentResolver().openInputStream(data.getData()); OutputStream out = new FileOutputStream(photo())) {
            byte[] buf = new byte[65536];
            for (int n; (n = in.read(buf)) > 0; ) out.write(buf, 0, n);
        } catch (Exception e) { toast("No se pudo copiar la foto"); return; }
        prefs.edit().putBoolean("background", true).apply();
        loadBackground();
    }

    void loadBackground() {
        background.setImageDrawable(null);
        if (!photo().exists() || !prefs.getBoolean("background", true)) return;
        new Thread(this::decodeBackground).start();
    }

    void decodeBackground() {
        BitmapFactory.Options o = new BitmapFactory.Options();
        o.inJustDecodeBounds = true;
        BitmapFactory.decodeFile(photo().getPath(), o);
        o.inSampleSize = 1;
        while (o.outWidth / (o.inSampleSize * 2) >= 1280 && o.outHeight / (o.inSampleSize * 2) >= 720) o.inSampleSize *= 2;
        o.inJustDecodeBounds = false;
        o.inPreferredConfig = Bitmap.Config.RGB_565;
        android.graphics.Bitmap bmp = BitmapFactory.decodeFile(photo().getPath(), o);
        runOnUiThread(() -> background.setImageBitmap(bmp));
    }

    void loadWeather() {
        lastWeather = System.currentTimeMillis();
        new Thread(() -> {
            try {
                HttpURLConnection c = (HttpURLConnection) new URL("https://api.open-meteo.com/v1/forecast?latitude=20.97&longitude=-89.62&current=temperature_2m,weather_code").openConnection();
                c.setConnectTimeout(10000); c.setReadTimeout(10000);
                StringBuilder s = new StringBuilder();
                try (BufferedReader r = new BufferedReader(new InputStreamReader(c.getInputStream()))) {
                    for (String line; (line = r.readLine()) != null; ) s.append(line);
                }
                JSONObject now = new JSONObject(s.toString()).getJSONObject("current");
                int k = now.getInt("weather_code");
                String sky = k == 0 ? "Despejado" : k <= 2 ? "Parcialmente nublado" : k == 3 ? "Nublado" : k <= 48 ? "Niebla"
                    : k <= 57 ? "Llovizna" : k <= 67 ? "Lluvia" : k <= 77 ? "Nieve" : k <= 82 ? "Chubascos" : k <= 86 ? "Nevadas" : "Tormenta";
                String result = "Mérida " + Math.round(now.getDouble("temperature_2m")) + "°C · " + sky;
                prefs.edit().putString("weather", result).apply();
                runOnUiThread(() -> weather.setText(result));
            } catch (Exception e) { lastWeather = 0; }
        }).start();
    }

    void openApp(App a) {
        List<String> r = new ArrayList<>(Arrays.asList(prefs.getString("recents", "").split(",")));
        r.remove(a.pkg); r.remove("");
        r.add(0, a.pkg);
        while (r.size() > 8) r.remove(r.size() - 1);
        int bucket = java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY) / 6;
        String key = "use_" + a.pkg + "_" + bucket;
        prefs.edit().putString("recents", String.join(",", r)).putInt(key, prefs.getInt(key, 0) + 1)
            .putInt("use_" + a.pkg, prefs.getInt("use_" + a.pkg, 0) + 1).apply();
        if (!start(a.intent)) toast("No se pudo abrir " + a.name);
    }

    List<App> recentApps() {
        List<App> out = new ArrayList<>();
        if (apps == null) return out;
        for (String pkg : prefs.getString("recents", "").split(","))
            for (App a : apps) if (a.pkg.equals(pkg)) out.add(a);
        return out;
    }

    List<App> smartApps() {
        List<App> out = new ArrayList<>();
        if (apps == null) return out;
        int bucket = java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY) / 6;
        List<App> scored = new ArrayList<>();
        for (App a : apps) if (prefs.getInt("use_" + a.pkg, 0) > 0) scored.add(a);
        scored.sort((x, y) -> {
            int sx = prefs.getInt("use_" + x.pkg + "_" + bucket, 0) * 3 + prefs.getInt("use_" + x.pkg, 0);
            int sy = prefs.getInt("use_" + y.pkg + "_" + bucket, 0) * 3 + prefs.getInt("use_" + y.pkg, 0);
            return Integer.compare(sy, sx);
        });
        for (App a : scored) { out.add(a); if (out.size() >= 12) break; }
        if (out.isEmpty()) return recentApps();
        return out;
    }

    int dominant(Drawable d) {
        try {
            Bitmap b = Bitmap.createBitmap(24, 24, Bitmap.Config.ARGB_8888);
            Canvas cv = new Canvas(b);
            d.setBounds(0, 0, 24, 24); d.draw(cv);
            long r = 0, g = 0, bl = 0; int n = 0;
            for (int x = 0; x < 24; x++) for (int y = 0; y < 24; y++) {
                int c = b.getPixel(x, y);
                if (Color.alpha(c) > 200) { r += Color.red(c); g += Color.green(c); bl += Color.blue(c); n++; }
            }
            if (n == 0) return 0;
            return Color.argb(70, (int) (r / n), (int) (g / n), (int) (bl / n));
        } catch (Exception e) { return 0; }
    }

    void greet() {
        int h = Calendar.getInstance().get(Calendar.HOUR_OF_DAY);
        String g = h < 6 ? "Buenas noches" : h < 12 ? "Buenos días" : h < 20 ? "Buenas tardes" : "Buenas noches";
        if (heroSub != null && heroName != null && "ALLInicio".equals(heroName.getText().toString()))
            heroSub.setText(g + ", Luismi · " + prefs.getString("weather", "Mérida"));
    }

    void nightMode() {
        int h = Calendar.getInstance().get(Calendar.HOUR_OF_DAY);
        if ((h >= 22 || h < 6) && prefs.getInt("filter", 0) == 0) {
            prefs.edit().putInt("filter", 3).apply();
            applyFilter();
            toast("Modo noche: filtro ámbar activado");
        }
    }

    void resetIdle() {
        idle.removeCallbacks(showSaver);
        if (saver != null) { saver.setVisibility(View.GONE); }
        idle.postDelayed(showSaver, 180000);
    }

    void showSaver() {
        if (saver == null) {
            FrameLayout f = new FrameLayout(this);
            f.setBackgroundColor(0xE6000000);
            TextClock c = new TextClock(this);
            c.setFormat12Hour("h:mm"); c.setFormat24Hour("HH:mm");
            c.setTextSize(90); c.setTextColor(Color.WHITE);
            c.setTypeface(Typeface.create("sans-serif-light", Typeface.NORMAL));
            c.setGravity(Gravity.CENTER);
            LinearLayout col = column(); col.setGravity(Gravity.CENTER);
            col.addView(c);
            TextView info = text("", 18); info.setTextColor(0xFFAEAEB2); info.setGravity(Gravity.CENTER); info.setPadding(dp(40), dp(10), dp(40), 0);
            info.setTag("saverInfo"); col.addView(info);
            f.addView(col, new FrameLayout.LayoutParams(-1, -1));
            saver = f;
            ((FrameLayout) getWindow().getDecorView()).addView(saver, new FrameLayout.LayoutParams(-1, -1));
        }
        TextView info = saver.findViewWithTag("saverInfo");
        if (info != null) {
            String saved = prefs.getString("reminders", "");
            String[] ideas = {"¿Vemos un capítulo de tu serie?", "Modo cine: pídeselo a Muse en el chat", "Revisa tus recordatorios al despertar", "Un rato de Xbox Cloud no cae mal", "Pídele a Muse que te ponga un recordatorio"};
            String idea = ideas[(int)(System.currentTimeMillis() / 3600000 % ideas.length)];
            info.setText(saved.isEmpty() ? idea : "🔔 " + saved.replace(";;", "\n🔔 ") + "\n\n" + idea);
        }
        saver.setVisibility(View.VISIBLE);
        saver.bringToFront();
    }

    @Override public boolean dispatchKeyEvent(KeyEvent e) {
        boolean wasSaver = saver != null && saver.getVisibility() == View.VISIBLE;
        resetIdle();
        if (cat != null) { cat.wake(); if (e.getAction() == KeyEvent.ACTION_DOWN) { int k = e.getKeyCode(); if (k == KeyEvent.KEYCODE_DPAD_CENTER || k == KeyEvent.KEYCODE_ENTER) cat.push(); else if (k == KeyEvent.KEYCODE_DPAD_UP || k == KeyEvent.KEYCODE_DPAD_DOWN) cat.ball(); else if (k == KeyEvent.KEYCODE_VOLUME_UP || k == KeyEvent.KEYCODE_VOLUME_DOWN) cat.meow(prefs.getBoolean("catSound", true)); } }
        if (wasSaver) return true;
        return super.dispatchKeyEvent(e);
    }

    void backup() {
        try {
            JSONObject o = new JSONObject();
            o.put("favorites", new JSONArray(prefs.getStringSet("favorites", new HashSet<>())));
            o.put("recents", prefs.getString("recents", ""));
            o.put("color", prefs.getInt("color", 0));
            o.put("filter", prefs.getInt("filter", 0));
            File dir = new File(android.os.Environment.getExternalStoragePublicDirectory(
                android.os.Environment.DIRECTORY_DOWNLOADS), "ALLInicio-respaldo.json");
            try (FileOutputStream out = new FileOutputStream(dir)) { out.write(o.toString().getBytes("UTF-8")); }
            toast("Respaldo guardado en Descargas");
        } catch (Exception e) { toast("No se pudo guardar el respaldo"); }
    }

    void checkUpdate() {
        toast("Buscando actualización en GitHub…");
        new Thread(() -> {
            try {
                HttpURLConnection c = (HttpURLConnection) new URL(
                    "https://api.github.com/repos/MRSXO/ALLInicio/releases/latest").openConnection();
                c.setRequestProperty("Accept", "application/vnd.github+json");
                StringBuilder sb = new StringBuilder();
                try (BufferedReader r = new BufferedReader(new InputStreamReader(c.getInputStream()))) {
                    for (String line; (line = r.readLine()) != null; ) sb.append(line);
                }
                JSONArray assets = new JSONObject(sb.toString()).getJSONArray("assets");
                String url = null;
                for (int i = 0; i < assets.length(); i++) {
                    JSONObject a = assets.getJSONObject(i);
                    if (a.getString("name").endsWith(".apk")) url = a.getString("browser_download_url");
                }
                if (url == null) { runOnUiThread(() -> toast("Aún no hay APK publicado en GitHub")); return; }
                DownloadManager dm = getSystemService(DownloadManager.class);
                DownloadManager.Request req = new DownloadManager.Request(Uri.parse(url));
                req.setTitle("ALLInicio actualización");
                req.setDestinationInExternalPublicDir(android.os.Environment.DIRECTORY_DOWNLOADS, "ALLInicio-nuevo.apk");
                req.setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED);
                long id = dm.enqueue(req);
                runOnUiThread(() -> {
                    toast("Descargando actualización… se instalará sola");
                    registerReceiver(new android.content.BroadcastReceiver() {
                        @Override public void onReceive(android.content.Context c, Intent i) {
                            if (i.getLongExtra(DownloadManager.EXTRA_DOWNLOAD_ID, -1) == id) {
                                try { unregisterReceiver(this); } catch (Exception ignored) {}
                                instalarApk("ALLInicio-nuevo.apk");
                            }
                        }
                    }, new android.content.IntentFilter(DownloadManager.ACTION_DOWNLOAD_COMPLETE));
                });
            } catch (Exception e) {
                runOnUiThread(() -> toast("Sin actualización: crea primero el repo ALLInicio en GitHub"));
            }
        }).start();
    }

    void silentUpdateCheck() {
        if (System.currentTimeMillis() - prefs.getLong("lastUpdateCheck", 0) < 3600000) return;
        prefs.edit().putLong("lastUpdateCheck", System.currentTimeMillis()).apply();
        new Thread(() -> {
            try {
                HttpURLConnection c = (HttpURLConnection) new URL(
                    "https://api.github.com/repos/MRSXO/ALLInicio/releases/latest").openConnection();
                c.setRequestProperty("Accept", "application/vnd.github+json");
                StringBuilder sb = new StringBuilder();
                try (BufferedReader r = new BufferedReader(new InputStreamReader(c.getInputStream()))) {
                    for (String line; (line = r.readLine()) != null; ) sb.append(line);
                }
                String tag = new JSONObject(sb.toString()).optString("tag_name", "");
                int remote = Integer.parseInt(tag.replaceAll("[^0-9]", ""));
                int local = getPackageManager().getPackageInfo(getPackageName(), 0).versionCode;
                if (remote > local) runOnUiThread(() -> {
                    updateBanner.setText("Nueva versión de ALLInicio disponible · Pulsa para actualizar");
                    updateBanner.setVisibility(View.VISIBLE);
                });
            } catch (Exception e) { }
        }).start();
    }

    boolean controlOn;
    void startControl() {
        if (controlOn) return;
        controlOn = true;
        new Thread(() -> {
            try (DatagramSocket udp = new DatagramSocket(8791)) {
                byte[] buf = new byte[256];
                while (true) {
                    DatagramPacket pk = new DatagramPacket(buf, buf.length);
                    udp.receive(pk);
                    byte[] reply = "ALLINICIO".getBytes("UTF-8");
                    udp.send(new DatagramPacket(reply, reply.length, pk.getAddress(), pk.getPort()));
                }
            } catch (Exception e) { }
        }).start();
        new Thread(() -> {
            long since = System.currentTimeMillis() / 1000;
            while (true) {
                try {
                    java.net.HttpURLConnection c = (java.net.HttpURLConnection) new java.net.URL("https://ntfy.sh/" + museTopic() + "/json?poll=1&since=" + since).openConnection();
                    c.setConnectTimeout(10000); c.setReadTimeout(30000);
                    BufferedReader br = new BufferedReader(new InputStreamReader(c.getInputStream()));
                    String line;
                    while ((line = br.readLine()) != null) {
                        try {
                            JSONObject o = new JSONObject(line);
                            if (o.optLong("time", 0) >= since) since = o.optLong("time", since) + 1;
                            String msg = o.optString("message", "").trim();
                            if (!msg.isEmpty()) executeCommand(msg);
                        } catch (Exception ignored) { }
                    }
                    br.close();
                } catch (Exception e) { try { Thread.sleep(15000); } catch (Exception ignored) { } }
                try { Thread.sleep(8000); } catch (Exception ignored) { }
            }
        }).start();
        new Thread(() -> {
            try (ServerSocket server = new ServerSocket(8790)) {
                while (true) {
                    Socket client = server.accept();
                    new Thread(() -> handleControl(client)).start();
                }
            } catch (Exception e) { }
        }).start();
    }

    void handleControl(Socket client) {
        try (BufferedReader in = new BufferedReader(new InputStreamReader(client.getInputStream()));
             OutputStream out = client.getOutputStream()) {
            String cmd = in.readLine();
            if (cmd == null) return;
            if (cmd.equals("LIST")) {
                loadApps();
                StringBuilder sb = new StringBuilder();
                for (App a : apps) sb.append(a.pkg).append("\t").append(a.name).append("\n");
                out.write(sb.toString().getBytes("UTF-8"));
            } else executeCommand(cmd);
            out.write("OK\n".getBytes("UTF-8"));
            out.flush();
        } catch (Exception e) { }
    }

    void executeCommand(String cmd) {
        try {
            AudioManager am = getSystemService(AudioManager.class);
            if (cmd.equals("VOL_UP")) am.adjustStreamVolume(AudioManager.STREAM_MUSIC, AudioManager.ADJUST_RAISE, AudioManager.FLAG_SHOW_UI);
            else if (cmd.equals("VOL_DOWN")) am.adjustStreamVolume(AudioManager.STREAM_MUSIC, AudioManager.ADJUST_LOWER, AudioManager.FLAG_SHOW_UI);
            else if (cmd.equals("MUTE")) am.adjustStreamVolume(AudioManager.STREAM_MUSIC, AudioManager.ADJUST_TOGGLE_MUTE, AudioManager.FLAG_SHOW_UI);
            else if (cmd.startsWith("KEY ")) {
                int code = Integer.parseInt(cmd.substring(4).trim());
                runOnUiThread(() -> {
                    long now = android.os.SystemClock.uptimeMillis();
                    dispatchKeyEvent(new KeyEvent(now, now, KeyEvent.ACTION_DOWN, code, 0));
                    dispatchKeyEvent(new KeyEvent(now, now, KeyEvent.ACTION_UP, code, 0));
                });
            }
            else if (cmd.equals("UPDATE")) runOnUiThread(this::checkUpdate);
            else if (cmd.startsWith("REMIND ")) { String m = cmd.substring(7).trim(); String cur = prefs.getString("reminders", ""); prefs.edit().putString("reminders", cur.isEmpty() ? m : cur + ";;" + m).apply(); runOnUiThread(() -> { toast("Recordatorio guardado"); render(); }); }
            else if (cmd.equals("REMIND_CLEAR")) { prefs.edit().remove("reminders").apply(); runOnUiThread(this::render); }
            else if (cmd.startsWith("MSG ")) { String m = cmd.substring(4); runOnUiThread(() -> showBanner(m)); }
            else if (cmd.startsWith("SLEEP ")) { int min = Integer.parseInt(cmd.substring(6).trim()); runOnUiThread(() -> { toast("ALLInicio se duerme en " + min + " min"); new android.os.Handler(getMainLooper()).postDelayed(this::showSaver, min * 60000L); }); }
            else if (cmd.equals("HOME")) runOnUiThread(() ->
                startActivity(new Intent(this, MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)));
            else if (cmd.startsWith("OPEN ")) {
                String pkg = cmd.substring(5).trim();
                runOnUiThread(() -> {
                    Intent i = getPackageManager().getLaunchIntentForPackage(pkg);
                    if (i == null) i = getPackageManager().getLeanbackLaunchIntentForPackage(pkg);
                    if (i != null) start(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
                });
            }
        } catch (Exception e) { }
    }


    // ===== Burnice dentro de ALLInicio (gadget sin placa) =====
    android.speech.tts.TextToSpeech burniceTts;
    void burniceSay(String msg) {
        showBanner(msg);
        String key = prefs.getString("elevenKey", "");
        if (!key.isEmpty()) { elevenSay(msg, key); return; }
        try {
            if (burniceTts == null) burniceTts = new android.speech.tts.TextToSpeech(this, st -> {
                if (st == android.speech.tts.TextToSpeech.SUCCESS) {
                    burniceTts.setLanguage(new Locale("es", "MX"));
                    burniceTts.setPitch(1.35f); burniceTts.setSpeechRate(1.08f);
                    burniceTts.speak(msg, android.speech.tts.TextToSpeech.QUEUE_FLUSH, null, "burnice");
                }
            });
            else burniceTts.speak(msg, android.speech.tts.TextToSpeech.QUEUE_FLUSH, null, "burnice");
        } catch (Exception e) { }
    }

    void elevenSay(String msg, String key) {
        new Thread(() -> {
            try {
                HttpURLConnection c = (HttpURLConnection) new URL("https://api.elevenlabs.io/v1/text-to-speech/JAtgSdn6UFZBhsYnHlgk").openConnection();
                c.setRequestMethod("POST");
                c.setRequestProperty("xi-api-key", key);
                c.setRequestProperty("Content-Type", "application/json");
                c.setConnectTimeout(15000); c.setReadTimeout(30000);
                c.setDoOutput(true);
                JSONObject body = new JSONObject();
                body.put("text", msg);
                body.put("model_id", "eleven_multilingual_v2");
                try (OutputStream os = c.getOutputStream()) { os.write(body.toString().getBytes("UTF-8")); }
                if (c.getResponseCode() != 200) { runOnUiThread(() -> toast("ElevenLabs rechazó la clave o se acabaron los créditos")); return; }
                File f = new File(getCacheDir(), "burnice.mp3");
                try (InputStream in = c.getInputStream(); OutputStream out = new FileOutputStream(f)) {
                    byte[] buf = new byte[16384];
                    for (int n; (n = in.read(buf)) > 0; ) out.write(buf, 0, n);
                }
                runOnUiThread(() -> {
                    try {
                        android.media.MediaPlayer mp = new android.media.MediaPlayer();
                        mp.setDataSource(f.getPath());
                        mp.setOnCompletionListener(android.media.MediaPlayer::release);
                        mp.prepare(); mp.start();
                    } catch (Exception e) { }
                });
            } catch (Exception e) { }
        }).start();
    }
    void elevenKey() {
        EditText input = new EditText(this);
        input.setHint("Pega tu clave de ElevenLabs");
        input.setSingleLine();
        String cur = prefs.getString("elevenKey", "");
        if (!cur.isEmpty()) input.setText(cur);
        new AlertDialog.Builder(this).setTitle("🔑 Clave de ElevenLabs")
            .setMessage("Se guarda solo en este aparato. Con ella Burnice habla con su voz de ElevenLabs.")
            .setView(input)
            .setPositiveButton("Guardar", (d, w) -> {
                prefs.edit().putString("elevenKey", input.getText().toString().trim()).apply();
                burniceSay("¡Hola, Luismi! Ya tengo mi voz de verdad. Three, two, one... fire!");
            })
            .setNeutralButton("Quitar clave", (d, w) -> prefs.edit().remove("elevenKey").apply())
            .setNegativeButton("Cancelar", null).show();
        input.requestFocus();
    }
    int burniceStat(String key, int def) {
        long last = prefs.getLong("burniceLast", 0);
        long now = System.currentTimeMillis();
        int hunger = prefs.getInt("burniceHunger", 80);
        int happy = prefs.getInt("burniceHappy", 80);
        if (last > 0) {
            int hours = (int) ((now - last) / 3600000L);
            if (hours > 0) {
                hunger = Math.max(0, hunger - hours * 3);
                happy = Math.max(0, happy - hours * 2);
                prefs.edit().putInt("burniceHunger", hunger).putInt("burniceHappy", happy).putLong("burniceLast", now).apply();
            }
        } else prefs.edit().putLong("burniceLast", now).apply();
        return key.equals("hunger") ? hunger : happy;
    }
    String burniceFace() {
        int h = Calendar.getInstance().get(Calendar.HOUR_OF_DAY);
        if (h >= 23 || h < 6) return "( -_-) zzz";
        if (burniceStat("hunger", 80) < 30) return "( >_< ) ¡tengo hambre!";
        if (burniceStat("happy", 80) < 30) return "( ._. ) juega conmigo";
        return "( ^o^ ) ¡Three, two, one... fire!";
    }
    void burnicePanel() {
        long born = prefs.getLong("burniceBorn", 0);
        if (born == 0) { born = System.currentTimeMillis(); prefs.edit().putLong("burniceBorn", born).apply(); }
        int days = (int) ((System.currentTimeMillis() - born) / 86400000L);
        String stage = days < 1 ? "bebé" : days < 3 ? "chiquita" : days < 7 ? "creciendo" : "grande";
        String msg = burniceFace() + "\n\nEtapa: " + stage + " · Día " + (days + 1)
            + "\n🍗 Hambre: " + burniceStat("hunger", 80) + "/100"
            + "\n💗 Felicidad: " + burniceStat("happy", 80) + "/100"
            + "\n\nDime: «abre YouTube», «sube el volumen», «clima», «recordatorio comprar pilas»…";
        new AlertDialog.Builder(this).setTitle("🔥 Burnice")
            .setMessage(msg)
            .setItems(new String[]{"🎤 Hablarle", "🍗 Darle de comer", "🎮 Jugar con ella", "✍️ Escribirle", "🔑 Clave de ElevenLabs"}, (d, i) -> {
                if (i == 0) {
                    Intent rec = new Intent(android.speech.RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
                    rec.putExtra(android.speech.RecognizerIntent.EXTRA_LANGUAGE_MODEL, android.speech.RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
                    rec.putExtra(android.speech.RecognizerIntent.EXTRA_LANGUAGE, "es-MX");
                    rec.putExtra(android.speech.RecognizerIntent.EXTRA_PROMPT, "Dile algo a Burnice");
                    try { startActivityForResult(rec, 77); }
                    catch (Exception e) { toast("Este aparato no tiene reconocimiento de voz; escríbele"); burniceWrite(); }
                } else if (i == 1) {
                    prefs.edit().putInt("burniceHunger", Math.min(100, burniceStat("hunger", 80) + 30))
                        .putInt("burniceHappy", Math.min(100, burniceStat("happy", 80) + 10)).apply();
                    burniceSay("¡Ñam ñam! Gracias, Luismi.");
                } else if (i == 2) {
                    prefs.edit().putInt("burniceHappy", Math.min(100, burniceStat("happy", 80) + 30))
                        .putInt("burniceHunger", Math.max(0, burniceStat("hunger", 80) - 5)).apply();
                    burniceSay("¡Three, two, one... fire! ¡Eso fue divertido!");
                } else if (i == 3) burniceWrite();
                else elevenKey();
            })
            .setNegativeButton("Cerrar", null).show();
    }
    void burniceWrite() {
        EditText input = new EditText(this);
        input.setHint("Ej.: abre Netflix / sube el volumen / clima");
        new AlertDialog.Builder(this).setTitle("🔥 Dile a Burnice").setView(input)
            .setPositiveButton("Enviar", (d, w) -> burniceCommand(input.getText().toString()))
            .setNegativeButton("Cancelar", null).show();
        input.requestFocus();
    }
    void burniceCommand(String raw) {
        String cmd = raw == null ? "" : raw.trim().toLowerCase(new Locale("es", "MX"));
        if (cmd.isEmpty()) return;
        prefs.edit().putInt("burniceHappy", Math.min(100, burniceStat("happy", 80) + 3)).apply();
        if (cmd.contains("volumen") && (cmd.contains("sube") || cmd.contains("más") || cmd.contains("mas"))) { executeCommand("VOL_UP"); burniceSay("¡Volumen arriba!"); return; }
        if (cmd.contains("volumen") && (cmd.contains("baja") || cmd.contains("menos"))) { executeCommand("VOL_DOWN"); burniceSay("Volumen abajo."); return; }
        if (cmd.contains("silencio") || cmd.contains("mute")) { executeCommand("MUTE"); burniceSay("Silencio."); return; }
        if (cmd.contains("clima") || cmd.contains("tiempo")) { burniceSay(prefs.getString("weather", "Mérida")); return; }
        if (cmd.contains("hora")) { burniceSay("Son las " + new java.text.SimpleDateFormat("h:mm a", new Locale("es", "MX")).format(new Date())); return; }
        if (cmd.startsWith("recordatorio")) {
            String m = raw.trim().substring(Math.min(raw.trim().length(), 12)).trim();
            if (!m.isEmpty()) { executeCommand("REMIND " + m); burniceSay("Recordatorio guardado: " + m); return; }
        }
        if (cmd.contains("optimiza")) { burniceSay("RAM liberada: " + freeMemory() + " MB"); return; }
        if (cmd.contains("cine")) { cinemaMode(); burniceSay("Modo Cine, ¡a ver pelis!"); return; }
        if (cmd.contains("inicio") || cmd.contains("home")) { render(); burniceSay("¡De vuelta al inicio!"); return; }
        // Abrir app por nombre
        String target = cmd.replace("abre ", "").replace("abrir ", "").replace("pon ", "").trim();
        if (apps != null) for (App a : apps) {
            if (a.name.toLowerCase(new Locale("es", "MX")).contains(target) && target.length() >= 3) {
                burniceSay("Abriendo " + a.name + ". ¡Fire!");
                openApp(a);
                return;
            }
        }
        burniceSay("Escuché: «" + raw.trim() + "». Para eso pregúntame en el chat, Luismi.");
    }

    void showBanner(String m) {
        TextView b = text("🤖  " + m, 18);
        b.setTextColor(Color.WHITE); b.setTypeface(Typeface.DEFAULT_BOLD);
        b.setPadding(dp(22), dp(16), dp(22), dp(16));
        GradientDrawable bg = new GradientDrawable(); bg.setColor(0xE61C1C1E); bg.setStroke(dp(1), 0x66FFFFFF); bg.setCornerRadius(dp(20));
        b.setBackground(bg); b.setElevation(dp(16));
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(-1, -2, Gravity.TOP);
        lp.setMargins(dp(40), dp(28), dp(40), 0);
        ((FrameLayout) getWindow().getDecorView()).addView(b, lp);
        b.setAlpha(0f); b.animate().alpha(1f).setDuration(300).start();
        new android.os.Handler(getMainLooper()).postDelayed(() -> b.animate().alpha(0f).setDuration(400).withEndAction(() -> ((FrameLayout) getWindow().getDecorView()).removeView(b)).start(), 8000);
    }

    void remindersSection() {
        String saved = prefs.getString("reminders", "");
        TextView h = text("🔔 RECORDATORIOS", 13);
        h.setTextColor(0xFFAEAEB2); h.setTypeface(Typeface.DEFAULT_BOLD); h.setLetterSpacing(0.14f);
        h.setPadding(dp(8), dp(26), 0, dp(8));
        content.addView(h);
        if (saved.isEmpty()) {
            TextView e = text("Pídele a Muse en el chat: «ponme un recordatorio de…» y aparecerá aquí.", 14);
            e.setTextColor(0xFF8E8E93); e.setPadding(dp(8), 0, dp(8), dp(8)); content.addView(e);
            return;
        }
        for (String r : saved.split(";;")) {
            TextView card = text("🔔  " + r, 16);
            card.setTextColor(Color.WHITE); card.setPadding(dp(18), dp(14), dp(18), dp(14)); style(card);
            card.setOnClickListener(v -> new AlertDialog.Builder(this).setTitle("Recordatorio").setMessage(r)
                .setPositiveButton("Ya lo hice, borrar", (d, w) -> {
                    StringBuilder sb = new StringBuilder();
                    for (String x : prefs.getString("reminders", "").split(";;")) if (!x.equals(r)) { if (sb.length() > 0) sb.append(";;"); sb.append(x); }
                    prefs.edit().putString("reminders", sb.toString()).apply(); render();
                }).setNegativeButton("Dejarlo", null).show());
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
            lp.setMargins(dp(6), dp(4), dp(6), dp(4));
            content.addView(card, lp);
        }
    }

    void seriesRow() {
        String saved = prefs.getString("series", "");
        if (saved.isEmpty()) return;
        TextView h = text("Mis series", 20);
        h.setTextColor(0xCCFFFFFF); h.setTypeface(Typeface.DEFAULT_BOLD);
        h.setPadding(dp(4), dp(22), 0, dp(10));
        content.addView(h);
        HorizontalScrollView hs = new HorizontalScrollView(this);
        hs.setHorizontalScrollBarEnabled(false);
        LinearLayout row = new LinearLayout(this);
        for (String entry : saved.split(";;")) {
            String[] parts = entry.split("\\|", 2);
            if (parts.length < 2) continue;
            String name = parts[0], platform = parts[1];
            LinearLayout tile = column();
            tile.setGravity(Gravity.CENTER);
            style(tile);
            TextView t = text(name, 17);
            t.setTypeface(Typeface.DEFAULT_BOLD);
            t.setGravity(Gravity.CENTER);
            tile.addView(t);
            TextView sub = text(platform, 13);
            sub.setTextColor(0xFFAEAEB2);
            sub.setGravity(Gravity.CENTER);
            tile.addView(sub);
            tile.setPadding(dp(22), dp(16), dp(22), dp(16));
            tile.setOnClickListener(v -> openSeries(name, platform));
            tile.setOnLongClickListener(v -> { editSeries(); return true; });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(220), dp(92));
            lp.setMargins(dp(6), 0, dp(6), 0);
            row.addView(tile, lp);
        }
        hs.addView(row);
        content.addView(hs);
    }

    void openSeries(String name, String platform) {
        String q = Uri.encode(name);
        String url, pkg;
        switch (platform) {
            case "Crunchyroll": url = "https://www.crunchyroll.com/es/search?q=" + q; pkg = "com.crunchyroll.crunchyroid"; break;
            case "Netflix": url = "https://www.netflix.com/search?q=" + q; pkg = "com.netflix.ninja"; break;
            case "Disney+": url = "https://www.disneyplus.com/search?q=" + q; pkg = "com.disney.disneyplus"; break;
            case "Max": url = "https://play.max.com/search?q=" + q; pkg = "com.wbd.stream"; break;
            case "Prime Video": url = "https://www.primevideo.com/search/?phrase=" + q; pkg = "com.amazon.avod.thirdpartyclient"; break;
            default: url = "https://www.youtube.com/results?search_query=" + q; pkg = "com.google.android.youtube.tv";
        }
        Intent i = new Intent(Intent.ACTION_VIEW, Uri.parse(url)).setPackage(pkg)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        if (!start(i)) {
            Intent launch = getPackageManager().getLaunchIntentForPackage(pkg);
            if (launch == null) launch = getPackageManager().getLeanbackLaunchIntentForPackage(pkg);
            if (launch == null || !start(launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)))
                toast("No encontré " + platform + " en el proyector");
            else toast("Busca «" + name + "» en " + platform);
        }
    }

    void editSeries() {
        String[] platforms = {"Crunchyroll", "Netflix", "Disney+", "Max", "Prime Video", "YouTube"};
        EditText input = new EditText(this);
        input.setHint("Nombre de la serie o anime");
        input.setSingleLine();
        new AlertDialog.Builder(this).setTitle("Agregar serie")
            .setView(input)
            .setItems(platforms, (d, i) -> {
                String name = input.getText().toString().trim();
                if (name.isEmpty()) { toast("Escribe primero el nombre"); return; }
                String saved = prefs.getString("series", "");
                String entry = name + "|" + platforms[i];
                prefs.edit().putString("series", saved.isEmpty() ? entry : saved + ";;" + entry).apply();
                render();
                toast("«" + name + "» agregada a Mis series");
            })
            .setNegativeButton("Cancelar", null)
            .setNeutralButton("Borrar todas", (d, w) -> {
                prefs.edit().remove("series").apply(); render();
            }).show();
        input.requestFocus();
    }

    void dockRow(List<App> list) {
        if (list.isEmpty()) return;
        TextView h = text("RUEDA DE APLICACIONES", 13);
        h.setTextColor(0xFFAEAEB2); h.setTypeface(Typeface.DEFAULT_BOLD);
        h.setLetterSpacing(0.14f);
        h.setPadding(dp(8), dp(18), 0, dp(6));
        content.addView(h);
        HorizontalScrollView hs = new HorizontalScrollView(this);
        hs.setHorizontalScrollBarEnabled(false);
        hs.setClipChildren(false);
        hs.setPadding(dp(14), dp(18), dp(14), dp(18));
        LinearLayout row = new LinearLayout(this);
        row.setClipChildren(false);
        int max = Math.min(list.size(), 12);
        for (int i = 0; i < max; i++) {
            App a = list.get(i);
            LinearLayout tile = column();
            tile.setGravity(Gravity.CENTER);
            tile.setTag(a);
            style(tile);
            ImageView icon = new ImageView(this);
            icon.setImageDrawable(a.icon.getConstantState() == null ? a.icon
                : a.icon.getConstantState().newDrawable());
            tile.addView(icon, new LinearLayout.LayoutParams(dp(66), dp(66)));
            TextView name = text(a.name, 14);
            name.setTypeface(Typeface.DEFAULT_BOLD);
            name.setSingleLine();
            name.setGravity(Gravity.CENTER);
            name.setPadding(0, dp(10), 0, 0);
            tile.addView(name, new LinearLayout.LayoutParams(-1, -2));
            tile.setPadding(dp(12), dp(16), dp(12), dp(14));
            tile.setOnClickListener(v -> openApp(a));
            final int index = i;
            tile.setRotationY((index - 2) * 10f);
            tile.setAlpha(0f); tile.setTranslationY(dp(26));
            tile.animate().alpha(1f).translationY(0).setDuration(420)
                .setStartDelay(Math.min(40 * index, 400)).start();
            View.OnFocusChangeListener base = tile.getOnFocusChangeListener();
            tile.setOnFocusChangeListener((view, focused) -> {
                if (base != null) base.onFocusChange(view, focused);
                view.animate().rotationY(focused ? 0f : (index - 2) * 10f)
                    .scaleX(focused ? 1.14f : 1f).scaleY(focused ? 1.14f : 1f)
                    .setDuration(240).start();
                if (focused) {
                    int center = view.getLeft() - (hs.getWidth() - view.getWidth()) / 2;
                    hs.smoothScrollTo(Math.max(0, center), 0);
                }
            });
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(dp(158), dp(158));
            p.setMargins(dp(8), dp(8), dp(8), dp(8));
            row.addView(tile, p);
        }
        hs.addView(row);
        LinearLayout.LayoutParams hp = new LinearLayout.LayoutParams(-1, -2);
        hp.setMargins(0, dp(2), 0, dp(4));
        content.addView(hs, hp);
    }

    static class CatView extends View {
        float x = 120, y = 300, tx = 120, ty = 300, speed = 0;
        long lastMove = System.currentTimeMillis(), pawAt = 0, ballAt = 0, dizzyAt = 0, pushAt = 0;
        int colorIdx = 0, sizeIdx = 1;
        CatView(Context c) { super(c); setClickable(false); setFocusable(false); }
        int d(int v) { return (int)(v * getResources().getDisplayMetrics().density); }
        void applyPrefs(SharedPreferences p) { colorIdx = p.getInt("catColor", 0); sizeIdx = p.getInt("catSize", 1); invalidate(); }
        void moveTo(float nx, float ny) { float dist = (float)Math.hypot(nx - tx, ny - ty); if (dist > d(260)) dizzyAt = System.currentTimeMillis(); tx = nx; ty = ny; lastMove = System.currentTimeMillis(); invalidate(); }
        void wake() { lastMove = System.currentTimeMillis(); invalidate(); }
        void paw() { pawAt = System.currentTimeMillis(); invalidate(); }
        void push() { pushAt = System.currentTimeMillis(); paw(); }
        void ball() { ballAt = System.currentTimeMillis(); invalidate(); }
        void meow(boolean sound) { paw(); if (!sound) return; try { android.media.ToneGenerator tg = new android.media.ToneGenerator(android.media.AudioManager.STREAM_MUSIC, 40); tg.startTone(android.media.ToneGenerator.TONE_PROP_BEEP, 180); postDelayed(tg::release, 300); } catch (Exception ignored) {} }
        @Override protected void onDraw(Canvas cv) {
            float px = x, py = y;
            x += (tx - x) * 0.16f; y += (ty - y) * 0.16f;
            speed = (float)Math.hypot(x - px, y - py);
            long now = System.currentTimeMillis();
            boolean sleeping = now - lastMove > 20000;
            boolean pawing = now - pawAt < 450;
            boolean balling = now - ballAt < 700;
            boolean dizzy = now - dizzyAt < 1600;
            boolean pushing = now - pushAt < 800;
            float scale = sizeIdx == 0 ? 0.75f : sizeIdx == 2 ? 1.35f : 1f;
            float r = d(17) * scale;
            int[][] cols = {{0xFF9AA0A6, 0xFF5F6368, 0xFFE8EAED}, {0xFFF5A623, 0xFFB96A00, 0xFFFFF3E0}, {0xFF3C4043, 0xFF202124, 0xFF80868B}, {0xFFF8F9FA, 0xFFDADCE0, 0xFFFFFFFF}};
            int body = cols[colorIdx][0], dark = cols[colorIdx][1], cream = cols[colorIdx][2];
            float bob = sleeping ? 0 : (float)Math.sin(now / 260.0) * d(2) * scale;
            float cx = x, cy = y + bob;
            Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
            // sombra
            p.setColor(0x55000000); cv.drawOval(new RectF(cx - r * 1.5f, cy + r * 1.55f, cx + r * 1.5f, cy + r * 1.95f), p);
            cv.save();
            if (dizzy) cv.rotate(160, cx, cy + r * 0.6f);
            if (balling) cv.rotate((now - ballAt) / 700f * 360f, cx, cy + r * 0.6f);
            if (pushing) cv.translate(r * 0.35f, 0);
            // cola
            p.setColor(body); p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(r * 0.42f); p.setStrokeCap(Paint.Cap.ROUND);
            float wag = (float)Math.sin(now / 300.0) * r * 0.5f;
            Path tail = new Path(); tail.moveTo(cx - r * 1.1f, cy + r * 1.15f); tail.quadTo(cx - r * 2.1f, cy + r * 0.9f, cx - r * 1.9f + wag, cy - r * 0.1f); cv.drawPath(tail, p);
            p.setStyle(Paint.Style.FILL);
            // cuerpo
            cv.drawOval(new RectF(cx - r * 1.25f, cy + r * 0.35f, cx + r * 1.25f, cy + r * 1.75f), p);
            p.setColor(cream); cv.drawOval(new RectF(cx - r * 0.65f, cy + r * 0.75f, cx + r * 0.65f, cy + r * 1.7f), p);
            // patas
            p.setColor(body);
            float step = speed > 2 && !sleeping ? (float)Math.sin(now / 90.0) * r * 0.22f : 0;
            cv.drawOval(new RectF(cx - r * 1.05f, cy + r * 1.45f + step, cx - r * 0.35f, cy + r * 1.95f + step), p);
            cv.drawOval(new RectF(cx + r * 0.35f, cy + r * 1.45f - step, cx + r * 1.05f, cy + r * 1.95f - step), p);
            // orejas
            Path earL = new Path(); earL.moveTo(cx - r * 0.8f, cy - r * 0.55f); earL.lineTo(cx - r * 0.95f, cy - r * 1.35f); earL.lineTo(cx - r * 0.15f, cy - r * 0.95f); earL.close(); cv.drawPath(earL, p);
            Path earR = new Path(); earR.moveTo(cx + r * 0.8f, cy - r * 0.55f); earR.lineTo(cx + r * 0.95f, cy - r * 1.35f); earR.lineTo(cx + r * 0.15f, cy - r * 0.95f); earR.close(); cv.drawPath(earR, p);
            p.setColor(0xFFFFB3C1);
            Path inL = new Path(); inL.moveTo(cx - r * 0.68f, cy - r * 0.68f); inL.lineTo(cx - r * 0.78f, cy - r * 1.12f); inL.lineTo(cx - r * 0.32f, cy - r * 0.88f); inL.close(); cv.drawPath(inL, p);
            Path inR = new Path(); inR.moveTo(cx + r * 0.68f, cy - r * 0.68f); inR.lineTo(cx + r * 0.78f, cy - r * 1.12f); inR.lineTo(cx + r * 0.32f, cy - r * 0.88f); inR.close(); cv.drawPath(inR, p);
            // cabeza con volumen
            p.setColor(body); cv.drawCircle(cx, cy, r, p);
            p.setColor(0x33FFFFFF); cv.drawCircle(cx - r * 0.35f, cy - r * 0.4f, r * 0.55f, p);
            p.setColor(cream); cv.drawOval(new RectF(cx - r * 0.55f, cy + r * 0.15f, cx + r * 0.55f, cy + r * 0.95f), p);
            p.setColor(dark); p.setStrokeWidth(d(2)); p.setStyle(Paint.Style.STROKE);
            cv.drawLine(cx - r * 0.3f, cy - r * 0.95f, cx - r * 0.3f, cy - r * 0.65f, p);
            cv.drawLine(cx, cy - r, cx, cy - r * 0.7f, p);
            cv.drawLine(cx + r * 0.3f, cy - r * 0.95f, cx + r * 0.3f, cy - r * 0.65f, p);
            p.setStyle(Paint.Style.FILL); p.setColor(0xFF1C1C1E);
            if (sleeping || dizzy) {
                p.setStrokeWidth(d(2)); p.setStyle(Paint.Style.STROKE);
                if (dizzy) {
                    cv.drawLine(cx - r * 0.55f, cy - r * 0.3f, cx - r * 0.2f, cy + r * 0.05f, p); cv.drawLine(cx - r * 0.55f, cy + r * 0.05f, cx - r * 0.2f, cy - r * 0.3f, p);
                    cv.drawLine(cx + r * 0.2f, cy - r * 0.3f, cx + r * 0.55f, cy + r * 0.05f, p); cv.drawLine(cx + r * 0.2f, cy + r * 0.05f, cx + r * 0.55f, cy - r * 0.3f, p);
                } else {
                    cv.drawLine(cx - r * 0.55f, cy - r * 0.1f, cx - r * 0.2f, cy - r * 0.1f, p);
                    cv.drawLine(cx + r * 0.2f, cy - r * 0.1f, cx + r * 0.55f, cy - r * 0.1f, p);
                }
                p.setStyle(Paint.Style.FILL);
                if (sleeping) { p.setColor(Color.WHITE); p.setTextSize(d(15)); p.setTypeface(Typeface.DEFAULT_BOLD); cv.drawText("z", cx + r * 0.9f, cy - r * 0.9f, p); p.setTextSize(d(20)); cv.drawText("Z", cx + r * 1.25f, cy - r * 1.35f, p); }
            } else {
                cv.drawCircle(cx - r * 0.38f, cy - r * 0.12f, d(3) * scale, p);
                cv.drawCircle(cx + r * 0.38f, cy - r * 0.12f, d(3) * scale, p);
                p.setColor(Color.WHITE); cv.drawCircle(cx - r * 0.38f + d(1), cy - r * 0.12f - d(1), d(1), p); cv.drawCircle(cx + r * 0.38f + d(1), cy - r * 0.12f - d(1), d(1), p);
            }
            p.setColor(0xFFFF7B93); Path nose = new Path(); nose.moveTo(cx - d(4) * scale, cy + r * 0.28f); nose.lineTo(cx + d(4) * scale, cy + r * 0.28f); nose.lineTo(cx, cy + r * 0.48f); nose.close(); cv.drawPath(nose, p);
            p.setColor(0xFF8E8E93); p.setStrokeWidth(d(1));
            cv.drawLine(cx - r * 1.15f, cy + r * 0.25f, cx - r * 0.55f, cy + r * 0.35f, p);
            cv.drawLine(cx + r * 0.55f, cy + r * 0.35f, cx + r * 1.15f, cy + r * 0.25f, p);
            if (pawing || pushing) { p.setColor(body); float px2 = cx + r * (pushing ? 1.5f : 1.05f), py2 = cy + r * 0.75f; cv.drawCircle(px2, py2, d(9) * scale, p); p.setColor(0xFFFF7B93); cv.drawCircle(px2, py2, d(4) * scale, p); }
            cv.restore();
            postInvalidateDelayed(50);
        }
    }

    static class AbstractBg extends View {
        int tintColor;
        AbstractBg(Context c) { super(c); }
        void tint(int c) { tintColor = c; invalidate(); }
        @Override protected void onDraw(Canvas cv) {
            int w = getWidth(), h = getHeight();
            double t = System.currentTimeMillis() / 9000.0;
            Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
            p.setColor(0xFF0A0A0C); cv.drawRect(0, 0, w, h, p);
            orb(cv, p, 0xFF0E7C86, w * (0.06f + 0.05f * (float) Math.sin(t)),
                h * (0.18f + 0.06f * (float) Math.cos(t * 0.8)), h * 0.34f);
            orb(cv, p, 0xFFFFD60A, w * (0.62f + 0.06f * (float) Math.cos(t * 0.7)),
                h * (-0.10f + 0.05f * (float) Math.sin(t * 0.9)), h * 0.30f);
            orb(cv, p, 0xFF64D2FF, w * (0.98f + 0.04f * (float) Math.sin(t * 0.6 + 2)),
                h * (0.30f + 0.07f * (float) Math.cos(t * 0.75 + 1)), h * 0.38f);
            orb(cv, p, 0xFFFF9F0A, w * (0.30f + 0.07f * (float) Math.cos(t * 0.85 + 3)),
                h * (1.02f + 0.04f * (float) Math.sin(t * 0.65)), h * 0.34f);
            orb(cv, p, 0xFFBF5AF2, w * (0.82f + 0.05f * (float) Math.sin(t * 0.72 + 4)),
                h * (1.05f + 0.05f * (float) Math.cos(t * 0.8 + 2)), h * 0.30f);
            p.setColor(0x66000000); cv.drawRect(0, 0, w, h, p);
            postInvalidateDelayed(50);
        }
        void orb(Canvas cv, Paint p, int color, float x, float y, float r) {
            p.setColor(color); cv.drawCircle(x, y, r, p);
        }
    }
    private void instalarApk(String nombre) {
        try {
            java.io.File f = new java.io.File(
                android.os.Environment.getExternalStoragePublicDirectory(
                    android.os.Environment.DIRECTORY_DOWNLOADS), nombre);
            if (!f.exists()) { toast("No encontré el archivo descargado"); return; }
            if (android.os.Build.VERSION.SDK_INT >= 26
                    && !getPackageManager().canRequestPackageInstalls()) {
                toast("Permite instalar apps desde ALLInicio y toca Actualizar otra vez");
                startActivity(new Intent(android.provider.Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                    android.net.Uri.parse("package:" + getPackageName())));
                return;
            }
            android.net.Uri uri = android.net.Uri.parse(
                "content://" + getPackageName() + ".files/" + nombre);
            Intent i = new Intent(Intent.ACTION_VIEW);
            i.setDataAndType(uri, "application/vnd.android.package-archive");
            i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(i);
        } catch (Exception e) {
            toast("Abre Descargas e instala " + nombre);
        }
    }

    void fileBrowser() {
        new Thread(() -> {
            java.util.List<java.io.File> apks = new java.util.ArrayList<>();
            java.util.List<java.io.File> otros = new java.util.ArrayList<>();
            java.io.File[] bases = {
                android.os.Environment.getExternalStoragePublicDirectory(
                    android.os.Environment.DIRECTORY_DOWNLOADS),
                android.os.Environment.getExternalStorageDirectory(),
                new java.io.File(android.os.Environment.getExternalStorageDirectory(), "Documents"),
                new java.io.File(android.os.Environment.getExternalStorageDirectory(), "PasaRapido"),
                new java.io.File(android.os.Environment.getExternalStoragePublicDirectory(
                    android.os.Environment.DIRECTORY_DOWNLOADS), "PasaRapido")
            };
            java.util.Set<String> vistos = new java.util.HashSet<>();
            for (java.io.File base : bases) scanFiles(base, 2, apks, otros, vistos);
            java.util.Collections.sort(apks, (a, b) -> Long.compare(b.lastModified(), a.lastModified()));
            java.util.Collections.sort(otros, (a, b) -> Long.compare(b.lastModified(), a.lastModified()));
            runOnUiThread(() -> showFiles(apks, otros));
        }).start();
        toast("Buscando archivos…");
    }

    void scanFiles(java.io.File dir, int depth, java.util.List<java.io.File> apks,
                   java.util.List<java.io.File> otros, java.util.Set<String> vistos) {
        if (dir == null || depth < 0) return;
        java.io.File[] files;
        try { files = dir.listFiles(); } catch (Exception e) { return; }
        if (files == null) return;
        for (java.io.File f : files) {
            if (f.isDirectory()) {
                String n = f.getName();
                if (!n.startsWith(".") && !n.equals("Android")) scanFiles(f, depth - 1, apks, otros, vistos);
            } else if (vistos.add(f.getAbsolutePath())) {
                if (f.getName().toLowerCase().endsWith(".apk")) apks.add(f);
                else if (otros.size() < 80) otros.add(f);
            }
        }
    }

    String fileSize(long bytes) {
        if (bytes < 1024) return bytes + " B";
        if (bytes < 1024 * 1024) return (bytes / 1024) + " KB";
        return String.format(java.util.Locale.US, "%.1f MB", bytes / 1048576.0);
    }

    void showFiles(java.util.List<java.io.File> apks, java.util.List<java.io.File> otros) {
        LinearLayout page = column();
        page.setPadding(dp(28), dp(20), dp(28), dp(20));
        page.setBackgroundColor(0xFF101014);
        TextView h1 = text("Mis APKs (" + apks.size() + ")", 22);
        h1.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
        page.addView(h1);
        if (apks.isEmpty()) page.addView(text("No hay APKs en Descargas todavía.", 15));
        for (java.io.File f : apks) {
            TextView row = text("⬇  " + f.getName() + "   ·   " + fileSize(f.length()), 16);
            row.setPadding(dp(16), dp(12), dp(16), dp(12));
            style(row);
            row.setOnClickListener(v -> installFile(f));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
            lp.setMargins(0, dp(4), 0, dp(4));
            page.addView(row, lp);
        }
        TextView h2 = text("Archivos recientes", 22);
        h2.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
        h2.setPadding(0, dp(22), 0, dp(6));
        page.addView(h2);
        if (otros.isEmpty()) page.addView(text("Sin archivos.", 15));
        for (java.io.File f : otros) {
            TextView row = text(f.getName() + "   ·   " + fileSize(f.length()), 15);
            row.setPadding(dp(16), dp(10), dp(16), dp(10));
            style(row);
            row.setOnClickListener(v -> openFile(f));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
            lp.setMargins(0, dp(3), 0, dp(3));
            page.addView(row, lp);
        }
        android.widget.ScrollView scroll = new android.widget.ScrollView(this);
        scroll.addView(page);
        new AlertDialog.Builder(this).setView(scroll)
            .setNegativeButton("Cerrar", null).show();
    }

    void installFile(java.io.File f) {
        try {
            if (android.os.Build.VERSION.SDK_INT >= 26
                    && !getPackageManager().canRequestPackageInstalls()) {
                toast("Permite instalar apps desde ALLInicio y toca el APK otra vez");
                startActivity(new Intent(android.provider.Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                    android.net.Uri.parse("package:" + getPackageName())));
                return;
            }
            android.net.Uri uri = android.net.Uri.parse(
                "content://" + getPackageName() + ".files/" + f.getName());
            Intent i = new Intent(Intent.ACTION_VIEW);
            i.setDataAndType(uri, "application/vnd.android.package-archive");
            i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(i);
        } catch (Exception e) {
            toast("No se pudo abrir el instalador");
        }
    }

    void openFile(java.io.File f) {
        String name = f.getName().toLowerCase();
        String type = name.endsWith(".mp4") || name.endsWith(".mkv") ? "video/*"
            : name.endsWith(".mp3") ? "audio/*"
            : name.endsWith(".jpg") || name.endsWith(".png") || name.endsWith(".webp") ? "image/*"
            : name.endsWith(".pdf") ? "application/pdf" : "*/*";
        try {
            android.net.Uri uri = android.net.Uri.parse(
                "content://" + getPackageName() + ".files/" + f.getName());
            Intent i = new Intent(Intent.ACTION_VIEW);
            i.setDataAndType(uri, type);
            i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(i);
        } catch (Exception e) {
            toast("Ninguna app puede abrir este archivo");
        }
    }

}
