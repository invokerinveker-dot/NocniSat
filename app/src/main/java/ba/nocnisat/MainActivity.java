package ba.nocnisat;

import android.app.*;
import android.os.*;
import android.Manifest;
import android.content.*;
import android.content.pm.*;
import android.graphics.Color;
import android.location.*;
import android.view.*;
import android.widget.*;
import org.json.*;
import java.net.*;
import java.io.*;
import java.text.*;
import java.util.*;

public class MainActivity extends Activity {

    Handler h = new Handler(Looper.getMainLooper());

    TextView date, clock, temp, condition, updated;
    TextView weatherIcon;
    TextView[] days = new TextView[3];

    LinearLayout content, weatherRow, dayRow;

    boolean full = true;
    boolean active = false;
    boolean automatic = true;

    int color = 0xffffad65;
    float brightness = .18f;

    double lat = 43.8563;
    double lon = 18.4131;

    String city = "Sarajevo";
    String source = "Početna lokacija";

    int tick = 0;
    int revision = 0;

    LocationManager lm;
    LocationListener listener;
    Location bestLocation;
    SharedPreferences prefs;

    @Override
    public void onCreate(Bundle b) {
        super.onCreate(b);

        prefs = getSharedPreferences("nocnisat", MODE_PRIVATE);

        color = prefs.getInt("color", 0xffffad65);
        brightness = prefs.getFloat("brightness", .18f);
        automatic = prefs.getBoolean("automatic", true);
        city = prefs.getString("city", "Sarajevo");
        source = prefs.getString("source", "Početna lokacija");

        lat = Double.longBitsToDouble(
            prefs.getLong("lat",
                Double.doubleToLongBits(43.8563)));

        lon = Double.longBitsToDouble(
            prefs.getLong("lon",
                Double.doubleToLongBits(18.4131)));

        lm = (LocationManager)
            getSystemService(LOCATION_SERVICE);

        getWindow().addFlags(
            WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);

        setRequestedOrientation(
            ActivityInfo.SCREEN_ORIENTATION_FULL_SENSOR);

        getWindow().setStatusBarColor(Color.BLACK);
        getWindow().setNavigationBarColor(Color.BLACK);

        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(Color.BLACK);

        content = new LinearLayout(this);
        content.setOrientation(1);
        content.setGravity(Gravity.CENTER);

        root.addView(content,
            new FrameLayout.LayoutParams(-1, -1));

        date = label();
        clock = label();
        temp = label();
        condition = label();
        updated = label();

        temp.setTypeface(null, 1);
        temp.setShadowLayer(3, 2, 3, 0xff704020);

        content.addView(date);
        content.addView(clock);

        weatherRow = new LinearLayout(this);
        weatherRow.setGravity(Gravity.CENTER);

        weatherIcon = label();
        weatherIcon.setShadowLayer(
            4, 2, 3, 0xff777777);

        weatherRow.addView(temp);
        weatherRow.addView(weatherIcon);

        content.addView(weatherRow,
            new LinearLayout.LayoutParams(-1, -2));

        content.addView(condition);

        dayRow = new LinearLayout(this);
        dayRow.setGravity(Gravity.CENTER);

        for (int i = 0; i < 3; i++) {
            days[i] = label();
            days[i].setMaxLines(3);

            dayRow.addView(days[i],
                new LinearLayout.LayoutParams(0, -2, 1));
        }

        content.addView(dayRow,
            new LinearLayout.LayoutParams(-1, -2));

        content.addView(updated);

        temp.setText("--°C");
        condition.setText("Učitavanje prognoze...");
        updated.setText("Čekam podatke");

        TextView fs = button("⛶");

        root.addView(fs,
            new FrameLayout.LayoutParams(
                60, 60, Gravity.TOP | Gravity.LEFT));

        fs.setOnClickListener(v -> {
            full = !full;
            screen();
        });

        TextView settings = button("⚙");

        root.addView(settings,
            new FrameLayout.LayoutParams(
                60, 60, Gravity.TOP | Gravity.RIGHT));

        settings.setOnClickListener(v -> settings());

        setContentView(root);

        root.addOnLayoutChangeListener(
            (v,l,t,r,bt,ol,ot,or,ob) ->
                resize(r-l, bt-t));

        screen();
        apply();

        if (automatic && !locationPermission()) {
            askLocation();
        }
    }

    TextView label() {
        TextView t = new TextView(this);
        t.setGravity(Gravity.CENTER);
        t.setIncludeFontPadding(false);
        t.setTextColor(color);
        return t;
    }

    TextView button(String s) {
        TextView t = label();
        t.setText(s);
        t.setTextSize(26);
        return t;
    }

    void resize(int w, int ht) {
        if (w <= 0 || ht <= 0) return;

        float scale = Math.min(
            w / 4.0f, ht / 3.35f);

        clock.setTextSize(0, scale);
        temp.setTextSize(0, scale * .62f);
        date.setTextSize(0, scale * .14f);
        condition.setTextSize(0, scale * .15f);
        updated.setTextSize(0, scale * .085f);

        weatherIcon.setTextSize(0, scale * .48f);

        weatherIcon.setPadding(
            (int)(scale * .10f), 0, 0, 0);

        for (TextView t : days)
            t.setTextSize(0, scale * .12f);
    }

    void screen() {
        getWindow().getDecorView()
            .setSystemUiVisibility(full ? 5894 : 0);

        getWindow().addFlags(
            WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
    }

    void apply() {
        WindowManager.LayoutParams p =
            getWindow().getAttributes();

        p.screenBrightness = brightness;
        getWindow().setAttributes(p);

        for (TextView t : new TextView[]{
            date, clock, temp, condition, updated})
            t.setTextColor(color);

        for (TextView t : days)
            t.setTextColor(color);
    }

    void save() {
        prefs.edit()
            .putInt("color", color)
            .putFloat("brightness", brightness)
            .putBoolean("automatic", automatic)
            .putString("city", city)
            .putString("source", source)
            .putLong("lat",
                Double.doubleToLongBits(lat))
            .putLong("lon",
                Double.doubleToLongBits(lon))
            .apply();
    }

    boolean precisePermission() {
        return checkSelfPermission(
            Manifest.permission.ACCESS_FINE_LOCATION)
            == PackageManager.PERMISSION_GRANTED;
    }

    boolean locationPermission() {
        return precisePermission() ||
            checkSelfPermission(
                Manifest.permission.ACCESS_COARSE_LOCATION)
                == PackageManager.PERMISSION_GRANTED;
    }

    void askLocation() {
        if (!precisePermission()) {

            requestPermissions(new String[]{
                Manifest.permission.ACCESS_FINE_LOCATION,
                Manifest.permission.ACCESS_COARSE_LOCATION
            }, 101);

        } else if (active) {
            locate();
        }
    }

    void stopLocation() {
        if (listener != null && lm != null) {
            try {
                lm.removeUpdates(listener);
            } catch (Exception ignored) {}

            listener = null;
        }

        h.removeCallbacks(locationTimeout);
    }

    Runnable locationTimeout = () -> {
        stopLocation();

        if (!active || !automatic) return;

        if (bestLocation != null) {
            useLocation(bestLocation);
        } else {
            source = "GPS nedostupan - zadnja lokacija";
            fetch();
        }
    };

    void locate() {

        stopLocation();

        if (!automatic || !active) return;

        if (!locationPermission() || lm == null) {
            source = "Lokacija nije odobrena";
            fetch();
            return;
        }

        bestLocation = null;
        condition.setText("Tražim lokaciju...");

        listener = new LocationListener() {

            @Override
            public void onLocationChanged(Location l) {

                if (!automatic || !active) return;

                if (!l.hasAccuracy()) return;

                if (bestLocation == null ||
                    l.getAccuracy() <
                    bestLocation.getAccuracy()) {

                    bestLocation = l;
                }

                if (precisePermission() &&
                    l.getAccuracy() <= 50) {

                    stopLocation();
                    useLocation(l);
                }
            }

            public void onProviderEnabled(String p) {}

            public void onProviderDisabled(String p) {}

            public void onStatusChanged(
                String p, int s, Bundle b) {}
        };

        boolean started = false;

        try {

            if (precisePermission() &&
                lm.isProviderEnabled(
                    LocationManager.GPS_PROVIDER)) {

                lm.requestLocationUpdates(
                    LocationManager.GPS_PROVIDER,
                    1000, 0, listener);

                started = true;
            }

        } catch (Exception ignored) {}

        try {

            if (lm.isProviderEnabled(
                LocationManager.NETWORK_PROVIDER)) {

                lm.requestLocationUpdates(
                    LocationManager.NETWORK_PROVIDER,
                    1000, 0, listener);

                started = true;
            }

        } catch (Exception ignored) {}

        if (started) {
            h.postDelayed(locationTimeout, 30000);
        } else {
            source = "GPS isključen - zadnja lokacija";
            fetch();
        }
    }

    void useLocation(Location l) {

        if (!automatic || !active) return;

        lat = l.getLatitude();
        lon = l.getLongitude();

        source = (precisePermission()
            ? "Lokacija" : "Približna lokacija")
            + " ±" + Math.round(l.getAccuracy()) + " m";

        city = "Moja lokacija";

        revision++;
        save();
        fetch();
    }

    @Override
    public void onRequestPermissionsResult(
        int requestCode, String[] permissions,
        int[] results) {

        super.onRequestPermissionsResult(
            requestCode, permissions, results);

        if (requestCode == 101 && active) {
            locate();
        }
    }

    Runnable time = new Runnable() {

        public void run() {

            Date d = new Date();

            date.setText(new SimpleDateFormat(
                "EEEE, d. MMMM yyyy.",
                new Locale("bs", "BA")).format(d));

            clock.setText(new SimpleDateFormat(
                "HH:mm", Locale.US).format(d));

            if (++tick % 60 == 0) {

                content.setTranslationX(
                    (tick / 60 % 3 - 1) * 4);

                content.setTranslationY(
                    (tick / 180 % 3 - 1) * 4);
            }

            h.postDelayed(this,
                1000 - System.currentTimeMillis() % 1000);
        }
    };

    Runnable weather = new Runnable() {

        public void run() {

            if (automatic) {
                locate();
            } else {
                source = "Ručna lokacija";
                fetch();
            }

            h.postDelayed(this, 900000);
        }
    };

    @Override
    protected void onResume() {

        super.onResume();

        active = true;
        screen();

        h.removeCallbacks(time);
        h.removeCallbacks(weather);

        h.post(time);
        h.post(weather);
    }

    @Override
    protected void onPause() {

        active = false;
        revision++;

        h.removeCallbacks(time);
        h.removeCallbacks(weather);

        stopLocation();

        super.onPause();
    }

    @Override
    public void onWindowFocusChanged(boolean f) {

        super.onWindowFocusChanged(f);

        if (f) screen();
    }

    JSONObject get(String u) throws Exception {

        HttpURLConnection c =
            (HttpURLConnection)new URL(u)
                .openConnection();

        c.setConnectTimeout(12000);
        c.setReadTimeout(12000);
        c.setUseCaches(false);

        try (InputStream in = c.getInputStream();
             ByteArrayOutputStream out =
                new ByteArrayOutputStream()) {

            byte[] b = new byte[4096];
            int n;

            while ((n = in.read(b)) != -1)
                out.write(b, 0, n);

            return new JSONObject(
                out.toString("UTF-8"));

        } finally {
            c.disconnect();
        }
    }

    String desc(int c) {

        if (c == 0) return "Vedro";
        if (c == 1) return "Pretežno vedro";
        if (c == 2) return "Djelimično oblačno";
        if (c == 3) return "Oblačno";
        if (c <= 48) return "Magla";
        if (c <= 57) return "Rosulja";
        if (c <= 67) return "Kiša";
        if (c <= 77) return "Snijeg";
        if (c <= 82) return "Pljuskovi";
        if (c <= 86) return "Snježni pljuskovi";

        return "Grmljavina";
    }

    String icon(int c, boolean day) {

        return c == 0 ? (day ? "☀️" : "🌙") :
            c <= 2 ? (day ? "🌤️" : "☁️") :
            c == 3 ? "☁️" :
            c <= 48 ? "🌫️" :
            c <= 67 ? "🌧️" :
            c <= 77 ? "🌨️" :
            c <= 82 ? "🌧️" :
            c <= 86 ? "🌨️" : "⛈️";
    }

    void fetch() {

        if (!active) return;

        final int token = ++revision;

        final double a = lat;
        final double b = lon;

        final String name = city;
        final String locationSource = source;

        new Thread(() -> {

            try {

                JSONObject j = get(
                    "https://api.open-meteo.com/v1/forecast"
                    + "?latitude=" + a
                    + "&longitude=" + b
                    + "&current=temperature_2m,weather_code,is_day"
                    + "&daily=weather_code,temperature_2m_max,"
                    + "temperature_2m_min"
                    + "&timezone=auto&forecast_days=4");

                JSONObject cur =
                    j.getJSONObject("current");

                JSONObject daily =
                    j.getJSONObject("daily");

                String[] labels = new String[3];

                for (int i = 1; i < 4; i++) {

                    Date day = new SimpleDateFormat(
                        "yyyy-MM-dd", Locale.US).parse(
                            daily.getJSONArray("time")
                                .getString(i));

                    labels[i-1] = new SimpleDateFormat(
                        "EEEE", new Locale("bs","BA"))
                        .format(day)
                        + "\n"
                        + icon(daily.getJSONArray(
                            "weather_code").getInt(i), true)
                        + "\n"
                        + Math.round(daily.getJSONArray(
                            "temperature_2m_min").getDouble(i))
                        + "° / "
                        + Math.round(daily.getJSONArray(
                            "temperature_2m_max").getDouble(i))
                        + "°";
                }

                double currentTemp =
                    cur.getDouble("temperature_2m");

                runOnUiThread(() -> {

                    if (!active || token != revision)
                        return;

                    temp.setText(
                        Math.round(currentTemp) + "°C");

                    condition.setText(
                        name + " · "
                        + desc(cur.optInt("weather_code")));

                    weatherIcon.setText(
                        icon(cur.optInt("weather_code"),
                            cur.optInt("is_day",1) == 1));

                    for (int i = 0; i < 3; i++)
                        days[i].setText(labels[i]);

                    updated.setText(
                        "Osvježeno "
                        + new SimpleDateFormat(
                            "HH:mm", Locale.US)
                            .format(new Date())
                        + " · " + locationSource);
                });

            } catch (Exception e) {

                runOnUiThread(() -> {

                    if (active && token == revision) {

                        condition.setText(
                            name + " · Prognoza nije osvježena");
                    }
                });
            }

        }).start();
    }

    void settings() {

        LinearLayout l = new LinearLayout(this);
        l.setOrientation(1);

        Switch gps = new Switch(this);

        gps.setText("Automatska GPS lokacija");
        gps.setChecked(automatic);

        l.addView(gps);

        EditText input = new EditText(this);

        input.setHint("Grad");
        input.setText(
            city.equals("Moja lokacija") ? "" : city);

        input.setEnabled(!automatic);
        l.addView(input);

        gps.setOnCheckedChangeListener(
            (v, checked) ->
                input.setEnabled(!checked));

        TextView brightnessLabel = new TextView(this);

        brightnessLabel.setText("Svjetlina");
        l.addView(brightnessLabel);

        SeekBar bar = new SeekBar(this);

        bar.setMax(100);
        bar.setProgress((int)(brightness * 100));

        l.addView(bar);

        Spinner sp = new Spinner(this);

        int[] colors = {
            0xffffad65,
            0xffff4444,
            0xff55cc77,
            0xffffffff
        };

        sp.setAdapter(new ArrayAdapter<String>(
            this,
            android.R.layout.simple_spinner_dropdown_item,
            new String[]{
                "Narandžasta",
                "Crvena",
                "Zelena",
                "Bijela"
            }));

        for (int i = 0; i < colors.length; i++)
            if (colors[i] == color)
                sp.setSelection(i);

        l.addView(sp);

        new AlertDialog.Builder(this)

            .setTitle("Postavke noćnog sata")

            .setView(l)

            .setNegativeButton("Odustani", null)

            .setNeutralButton("Osvježi sada", (d,w) -> {

                h.removeCallbacks(weather);
                h.post(weather);
            })

            .setPositiveButton("Sačuvaj", (d,w) -> {

                brightness = Math.max(
                    .01f, bar.getProgress() / 100f);

                color = colors[
                    sp.getSelectedItemPosition()];

                automatic = gps.isChecked();

                revision++;

                stopLocation();
                apply();
                save();

                if (automatic) {

                    askLocation();
                    return;
                }

                String q =
                    input.getText().toString().trim();

                if (q.isEmpty()) {

                    source = "Zadnja lokacija";
                    fetch();
                    return;
                }

                final int token = ++revision;

                new Thread(() -> {

                    try {

                        JSONObject r = get(
                            "https://geocoding-api.open-meteo.com"
                            + "/v1/search?count=1&name="
                            + URLEncoder.encode(q,"UTF-8"))
                            .getJSONArray("results")
                            .getJSONObject(0);

                        double newLat =
                            r.getDouble("latitude");

                        double newLon =
                            r.getDouble("longitude");

                        String newCity =
                            r.optString("name", q);

                        runOnUiThread(() -> {

                            if (automatic ||
                                token != revision ||
                                !active) return;

                            lat = newLat;
                            lon = newLon;
                            city = newCity;

                            source = "Ručna lokacija";

                            save();
                            fetch();
                        });

                    } catch (Exception e) {

                        runOnUiThread(() -> {

                            if (active && token == revision) {

                                Toast.makeText(
                                    this,
                                    "Grad nije pronađen",
                                    Toast.LENGTH_LONG).show();
                            }
                        });
                    }

                }).start();

            }).show();
    }
}
