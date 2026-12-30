package com.example.mdpa_app;

import android.content.SharedPreferences;
import android.os.Bundle;
import android.text.InputType;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.text.DateFormat;
import java.util.Date;
import java.util.List;

// Cloud sync with a Firebase Realtime Database (through its REST address).
// 1. downloads what is in the cloud and adds anything missing to the phone (SQLite)
// 2. uploads everything on the phone back to the cloud
// The data stays on the phone, so the app still works offline.
public class CloudSyncActivity extends AppCompatActivity {

    private static final String[] TYPES = {
            "requirements", "usecases", "classes", "reverse", "myprojects"};

    private DatabaseHelper db;
    private SharedPreferences cloudPrefs;
    private TextInputEditText etUrl;
    private MaterialButton btnSync;
    private TextView tvStatus;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        db = new DatabaseHelper(this);
        cloudPrefs = getSharedPreferences("cloud_prefs", MODE_PRIVATE);

        float d = getResources().getDisplayMetrics().density;
        int pad = (int) (20 * d);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(ContextCompat.getColor(this, R.color.background));
        root.setPadding(pad, pad, pad, pad);

        ViewCompat.setOnApplyWindowInsetsListener(root, (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(pad, bars.top + pad, pad, bars.bottom + pad);
            return insets;
        });

        TextView title = new TextView(this);
        title.setText("Cloud Sync");
        title.setTextSize(28);
        title.setTypeface(null, android.graphics.Typeface.BOLD);
        title.setTextColor(ContextCompat.getColor(this, R.color.primary));
        root.addView(title);

        TextView sub = new TextView(this);
        sub.setText("Keep a copy of your projects in the cloud (Firebase Realtime Database). "
                + "Paste your database address below, then tap Sync.");
        sub.setTextColor(ContextCompat.getColor(this, R.color.text_primary));
        sub.setPadding(0, (int) (4 * d), 0, (int) (16 * d));
        root.addView(sub);

        TextInputLayout til = new TextInputLayout(this);
        til.setBoxBackgroundMode(TextInputLayout.BOX_BACKGROUND_OUTLINE);
        til.setHint("Database address (https://...)");
        etUrl = new TextInputEditText(til.getContext());
        etUrl.setSingleLine(true);
        etUrl.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_URI);
        etUrl.setText(cloudPrefs.getString("url", ""));
        til.addView(etUrl);
        root.addView(til);

        btnSync = new MaterialButton(this);
        btnSync.setText("Save and sync now");
        btnSync.setOnClickListener(v -> startSync());
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, (int) (56 * d));
        lp.topMargin = (int) (16 * d);
        root.addView(btnSync, lp);

        tvStatus = new TextView(this);
        tvStatus.setTextColor(ContextCompat.getColor(this, R.color.text_primary));
        tvStatus.setPadding(0, (int) (16 * d), 0, 0);
        root.addView(tvStatus);

        showLastSync();
        setContentView(root);
    }

    private void showLastSync() {
        String last = cloudPrefs.getString("last_sync", null);
        tvStatus.setText(last == null ? "Not synced yet." : "Last synced: " + last);
    }

    // ------------------------------------------------------------------

    private void startSync() {
        String address = normalizeUrl(String.valueOf(etUrl.getText()));
        if (address == null) {
            tvStatus.setText("Enter your database address first. It starts with https://");
            return;
        }
        cloudPrefs.edit().putString("url", address).apply();

        String node = address + "/mdpa/" + userKey() + ".json";

        btnSync.setEnabled(false);
        tvStatus.setText("Syncing...");

        new Thread(() -> {
            try {
                // 1. download and merge
                String cloud = request("GET", node, null);
                int added = mergeFromCloud(cloud);

                // 2. upload everything from the phone
                JSONArray items = new JSONArray();
                for (String type : TYPES) {
                    for (Project p : db.getProjects(type)) {
                        JSONObject o = new JSONObject();
                        o.put("type", type);
                        o.put("title", p.getTitle());
                        o.put("content", p.getContent() == null ? "" : p.getContent());
                        items.put(o);
                    }
                }
                JSONObject body = new JSONObject();
                body.put("items", items);
                request("PUT", node, body.toString());

                String when = DateFormat.getDateTimeInstance().format(new Date());
                cloudPrefs.edit().putString("last_sync", when).apply();

                int sent = items.length();
                runOnUiThread(() -> {
                    btnSync.setEnabled(true);
                    tvStatus.setText("Done. " + added + " new items came from the cloud, "
                            + sent + " items are now saved in the cloud.\nLast synced: " + when);
                });
            } catch (IOException | JSONException e) {
                runOnUiThread(() -> {
                    btnSync.setEnabled(true);
                    tvStatus.setText("Sync failed. Check the address, your internet and that "
                            + "the database rules allow reading and writing.");
                });
            }
        }).start();
    }

    // adds items that are in the cloud but not on the phone; returns how many were added
    private int mergeFromCloud(String json) throws JSONException {
        if (json == null || json.trim().isEmpty() || json.trim().equals("null")) return 0;

        JSONObject root = new JSONObject(json);
        JSONArray items = root.optJSONArray("items");
        if (items == null) {
            // Firebase can return a list as an object with keys 0, 1, 2...
            JSONObject asObject = root.optJSONObject("items");
            if (asObject != null && asObject.names() != null) {
                items = asObject.toJSONArray(asObject.names());
            }
        }
        if (items == null) return 0;

        int added = 0;
        for (int i = 0; i < items.length(); i++) {
            JSONObject o = items.getJSONObject(i);
            String type = o.optString("type");
            String title = o.optString("title");
            if (type.isEmpty() || title.isEmpty()) continue;
            if (existsLocally(type, title)) continue;
            db.addProject(title, type, o.optString("content", ""));
            added++;
        }
        return added;
    }

    private boolean existsLocally(String type, String title) {
        List<Project> list = db.getProjects(type);
        for (Project p : list) {
            if (p.getTitle().equalsIgnoreCase(title)) return true;
        }
        return false;
    }

    // each logged-in user gets a folder of their own in the cloud
    private String userKey() {
        String email = getSharedPreferences("mdpa_prefs", MODE_PRIVATE)
                .getString("logged_email", "guest");
        String key = email == null ? "guest" : email.replaceAll("[^A-Za-z0-9]", "_");
        return key.isEmpty() ? "guest" : key;
    }

    private String normalizeUrl(String input) {
        String u = input.trim();
        if (u.isEmpty()) return null;
        if (!u.startsWith("http://") && !u.startsWith("https://")) u = "https://" + u;
        while (u.endsWith("/")) u = u.substring(0, u.length() - 1);
        return u.length() > 8 ? u : null;
    }

    private String request(String method, String address, String json) throws IOException {
        HttpURLConnection c = (HttpURLConnection) new URL(address).openConnection();
        try {
            c.setRequestMethod(method);
            c.setConnectTimeout(10000);
            c.setReadTimeout(10000);
            c.setRequestProperty("Accept", "application/json");

            if (json != null) {
                c.setDoOutput(true);
                c.setRequestProperty("Content-Type", "application/json; charset=UTF-8");
                try (OutputStream os = c.getOutputStream()) {
                    os.write(json.getBytes(StandardCharsets.UTF_8));
                }
            }

            int code = c.getResponseCode();
            if (code >= 400) throw new IOException("Server said " + code);

            try (InputStream in = c.getInputStream()) {
                ByteArrayOutputStream bos = new ByteArrayOutputStream();
                byte[] buf = new byte[4096];
                int n;
                while ((n = in.read(buf)) > 0) bos.write(buf, 0, n);
                return new String(bos.toByteArray(), StandardCharsets.UTF_8);
            }
        } finally {
            c.disconnect();
        }
    }
}