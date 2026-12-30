package com.example.mdpa_app;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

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
import java.util.ArrayList;
import java.util.List;

// Talks to a REST web service (JSONPlaceholder, a free test API).
// GET  /users            -> list of sample ideas (English text)
// POST /posts            -> sends one of your projects, the server replies with an id
// The same two requests can be tested in Postman.
public class WebServiceActivity extends AppCompatActivity {

    private static final String BASE_URL = "https://jsonplaceholder.typicode.com/posts";
    private static final String USERS_URL = "https://jsonplaceholder.typicode.com/users";

    static class Idea {
        int id;
        String title;
        String body;
    }

    private DatabaseHelper db;
    private final List<Idea> ideas = new ArrayList<>();
    private IdeaAdapter adapter;
    private TextView tvStatus;
    private MaterialButton btnGet, btnPost;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        db = new DatabaseHelper(this);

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
        title.setText("Web Service");
        title.setTextSize(28);
        title.setTypeface(null, android.graphics.Typeface.BOLD);
        title.setTextColor(ContextCompat.getColor(this, R.color.primary));
        root.addView(title);

        TextView sub = new TextView(this);
        sub.setText("Get sample ideas from a server, or send one of your projects to it. "
                + "Needs internet.");
        sub.setTextColor(ContextCompat.getColor(this, R.color.text_primary));
        sub.setPadding(0, (int) (4 * d), 0, (int) (12 * d));
        root.addView(sub);

        LinearLayout buttons = new LinearLayout(this);
        buttons.setOrientation(LinearLayout.HORIZONTAL);

        btnGet = new MaterialButton(this);
        btnGet.setText("Get ideas");
        btnGet.setOnClickListener(v -> fetchIdeas());
        LinearLayout.LayoutParams lp1 = new LinearLayout.LayoutParams(0, (int) (52 * d), 1f);
        lp1.setMarginEnd((int) (6 * d));
        buttons.addView(btnGet, lp1);

        btnPost = new MaterialButton(this);
        btnPost.setText("Send my project");
        btnPost.setOnClickListener(v -> sendProject());
        LinearLayout.LayoutParams lp2 = new LinearLayout.LayoutParams(0, (int) (52 * d), 1f);
        lp2.setMarginStart((int) (6 * d));
        buttons.addView(btnPost, lp2);
        root.addView(buttons);

        tvStatus = new TextView(this);
        tvStatus.setTextColor(ContextCompat.getColor(this, R.color.text_primary));
        tvStatus.setPadding(0, (int) (12 * d), 0, (int) (4 * d));
        root.addView(tvStatus);

        RecyclerView rv = new RecyclerView(this);
        rv.setLayoutManager(new LinearLayoutManager(this));
        adapter = new IdeaAdapter();
        rv.setAdapter(adapter);
        root.addView(rv, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        setContentView(root);
    }

    // ------------------------------------------------------------------
    // GET
    // ------------------------------------------------------------------

    private void fetchIdeas() {
        setBusy(true, "Getting ideas...");
        new Thread(() -> {
            try {
                String json = request("GET", USERS_URL, null);
                JSONArray arr = new JSONArray(json);
                List<Idea> found = new ArrayList<>();
                for (int i = 0; i < arr.length(); i++) {
                    JSONObject o = arr.getJSONObject(i);
                    JSONObject company = o.optJSONObject("company");
                    if (company == null) continue;

                    // the company slogan makes a readable English idea
                    Idea idea = new Idea();
                    idea.id = o.optInt("id");
                    idea.title = company.optString("catchPhrase", "").trim();
                    idea.body = "Idea from " + o.optString("name", "a user") + " ("
                            + company.optString("name", "") + "): "
                            + company.optString("bs", "").trim();
                    if (!idea.title.isEmpty()) found.add(idea);
                }
                runOnUiThread(() -> {
                    ideas.clear();
                    ideas.addAll(found);
                    adapter.notifyDataSetChanged();
                    setBusy(false, found.size() + " ideas received. Tap one to add it to "
                            + "My Projects.");
                });
            } catch (IOException | JSONException e) {
                runOnUiThread(() -> setBusy(false, "Could not get ideas. Check your "
                        + "internet and try again."));
            }
        }).start();
    }

    // ------------------------------------------------------------------
    // POST
    // ------------------------------------------------------------------

    private void sendProject() {
        List<Project> mine = db.getProjects("myprojects");
        if (mine.isEmpty()) {
            setBusy(false, "Add a project in My Projects first, then send it.");
            return;
        }
        Project p = mine.get(0);   // the newest one (the database gives newest first)

        JSONObject body = new JSONObject();
        try {
            body.put("title", p.getTitle());
            body.put("body", p.getContent() == null ? "" : p.getContent());
            body.put("userId", 1);
        } catch (JSONException e) {
            setBusy(false, "Could not prepare the project.");
            return;
        }

        setBusy(true, "Sending \"" + p.getTitle() + "\"...");
        new Thread(() -> {
            try {
                String reply = request("POST", BASE_URL, body.toString());
                int newId = new JSONObject(reply).optInt("id");
                runOnUiThread(() -> {
                    setBusy(false, "Project sent.");
                    new MaterialAlertDialogBuilder(this)
                            .setTitle("Server replied")
                            .setMessage("The server received \"" + p.getTitle()
                                    + "\" and gave it the id " + newId + ".\n\n"
                                    + "Full reply:\n" + reply)
                            .setPositiveButton("Close", null)
                            .show();
                });
            } catch (IOException | JSONException e) {
                runOnUiThread(() -> setBusy(false, "Could not send the project. "
                        + "Check your internet and try again."));
            }
        }).start();
    }

    // ------------------------------------------------------------------
    // One simple HTTP request
    // ------------------------------------------------------------------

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

    private void setBusy(boolean busy, String message) {
        btnGet.setEnabled(!busy);
        btnPost.setEnabled(!busy);
        tvStatus.setText(message);
    }

    // ------------------------------------------------------------------
    // List on screen
    // ------------------------------------------------------------------

    private void addToMyProjects(Idea idea) {
        for (Project p : db.getProjects("myprojects")) {
            if (p.getTitle().equalsIgnoreCase(idea.title)) {
                setBusy(false, "That idea is already in My Projects.");
                return;
            }
        }
        db.addProject(idea.title, "myprojects", "Source: Web\n" + idea.body);
        setBusy(false, "Added to My Projects.");
    }

    private class IdeaAdapter extends RecyclerView.Adapter<IdeaAdapter.Holder> {

        @NonNull
        @Override
        public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View v = LayoutInflater.from(WebServiceActivity.this)
                    .inflate(R.layout.item_project, parent, false);
            return new Holder(v);
        }

        @Override
        public void onBindViewHolder(@NonNull Holder h, int position) {
            Idea idea = ideas.get(position);
            h.tvTitle.setText(idea.title);
            h.tvType.setText("IDEA #" + idea.id);
            h.tvPreview.setText(idea.body);
            h.btnMore.setVisibility(View.GONE);

            h.itemView.setOnClickListener(v ->
                    new MaterialAlertDialogBuilder(WebServiceActivity.this)
                            .setTitle("Add to My Projects?")
                            .setMessage(idea.title)
                            .setPositiveButton("Add", (dlg, w) -> addToMyProjects(idea))
                            .setNegativeButton("Cancel", null)
                            .show());
        }

        @Override
        public int getItemCount() {
            return ideas.size();
        }

        class Holder extends RecyclerView.ViewHolder {
            TextView tvTitle, tvType, tvPreview;
            View btnMore;

            Holder(@NonNull View itemView) {
                super(itemView);
                tvTitle = itemView.findViewById(R.id.tvTitle);
                tvType = itemView.findViewById(R.id.tvType);
                tvPreview = itemView.findViewById(R.id.tvPreview);
                btnMore = itemView.findViewById(R.id.btnMore);
            }
        }
    }
}