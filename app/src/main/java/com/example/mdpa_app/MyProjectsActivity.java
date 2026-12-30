package com.example.mdpa_app;

import android.annotation.SuppressLint;
import android.database.Cursor;
import android.net.Uri;
import android.os.Bundle;
import android.provider.OpenableColumns;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.PopupMenu;
import android.widget.TextView;
import android.widget.Toast;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;

import androidx.activity.result.contract.ActivityResultContract;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import java.io.BufferedInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.text.DateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

// My Projects: projects made from scratch, and projects imported from a ZIP.
public class MyProjectsActivity extends AppCompatActivity {

    private static final String TYPE = "myprojects";
    private static final int MAX_FILE = 300_000;   // bigger files are skipped
    private static final int MAX_TOTAL = 2_000_000;

    private DatabaseHelper db;
    private final List<Project> projects = new ArrayList<>();
    private ProjectsAdapter adapter;
    private TextView tvSub;

    private final ActivityResultLauncher<String[]> zipPicker =
            registerForActivityResult(new ActivityResultContracts.OpenDocument(), uri -> {
                if (uri != null) importZip(uri);
            });

    // asks the user where to save the PDF
    private final ActivityResultLauncher<String> pdfCreator = registerForActivityResult(
            new ActivityResultContract<String, Uri>() {
                @NonNull
                @Override
                public Intent createIntent(@NonNull Context context, String fileName) {
                    Intent i = new Intent(Intent.ACTION_CREATE_DOCUMENT);
                    i.addCategory(Intent.CATEGORY_OPENABLE);
                    i.setType("application/pdf");
                    i.putExtra(Intent.EXTRA_TITLE, fileName);
                    return i;
                }

                @Override
                public Uri parseResult(int resultCode, Intent intent) {
                    return resultCode == RESULT_OK && intent != null ? intent.getData() : null;
                }
            },
            uri -> {
                if (uri != null) savePdf(uri);
            });

    @SuppressLint("SetTextI18n")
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
        title.setText("My Projects");
        title.setTextSize(28);
        title.setTypeface(null, android.graphics.Typeface.BOLD);
        title.setTextColor(ContextCompat.getColor(this, R.color.primary));
        root.addView(title);

        tvSub = new TextView(this);
        tvSub.setTextColor(ContextCompat.getColor(this, R.color.text_primary));
        tvSub.setPadding(0, (int) (4 * d), 0, (int) (12 * d));
        root.addView(tvSub);

        LinearLayout buttons = new LinearLayout(this);
        buttons.setOrientation(LinearLayout.HORIZONTAL);

        MaterialButton btnNew = new MaterialButton(this);
        btnNew.setText("New project");
        btnNew.setOnClickListener(v -> showProjectDialog(null));
        LinearLayout.LayoutParams lp1 = new LinearLayout.LayoutParams(0,
                (int) (52 * d), 1f);
        lp1.setMarginEnd((int) (6 * d));
        buttons.addView(btnNew, lp1);

        MaterialButton btnZip = new MaterialButton(this);
        btnZip.setText("Import ZIP");
        btnZip.setOnClickListener(v -> zipPicker.launch(new String[]{
                "application/zip", "application/x-zip-compressed",
                "application/octet-stream", "*/*"}));
        LinearLayout.LayoutParams lp2 = new LinearLayout.LayoutParams(0,
                (int) (52 * d), 1f);
        lp2.setMarginStart((int) (6 * d));
        buttons.addView(btnZip, lp2);

        root.addView(buttons);

        MaterialButton btnPdf = new MaterialButton(this);
        btnPdf.setText("Export PDF report");
        btnPdf.setOnClickListener(v -> exportPdf());
        LinearLayout.LayoutParams lp3 = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, (int) (52 * d));
        lp3.topMargin = (int) (8 * d);
        root.addView(btnPdf, lp3);

        RecyclerView rv = new RecyclerView(this);
        rv.setLayoutManager(new LinearLayoutManager(this));
        adapter = new ProjectsAdapter();
        rv.setAdapter(adapter);
        LinearLayout.LayoutParams rvLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT);
        rvLp.topMargin = (int) (12 * d);
        root.addView(rv, rvLp);

        setContentView(root);
    }

    @Override
    protected void onResume() {
        super.onResume();
        refresh();
    }

    @SuppressLint("NotifyDataSetChanged")
    private void refresh() {
        projects.clear();
        projects.addAll(db.getProjects(TYPE));   // the database gives newest first
        adapter.notifyDataSetChanged();

        tvSub.setText(projects.isEmpty()
                ? "No projects yet. Tap New project, or import a ZIP of your code."
                : projects.size() + (projects.size() == 1 ? " project" : " projects"));
    }

    // ------------------------------------------------------------------
    // Content format: first line "Source: Scratch" or "Source: ZIP", then the details
    // ------------------------------------------------------------------

    private String sourceOf(Project p) {
        String c = p.getContent() == null ? "" : p.getContent();
        String first = c.split("\n")[0];
        return first.startsWith("Source:") ? first.substring(7).trim().toUpperCase() : "PROJECT";
    }

    private String detailsOf(Project p) {
        String c = p.getContent() == null ? "" : p.getContent();
        int nl = c.indexOf('\n');
        if (!c.startsWith("Source:")) return c;
        return nl < 0 ? "" : c.substring(nl + 1).trim();
    }

    // ------------------------------------------------------------------
    // New / edit
    // ------------------------------------------------------------------

    private void showProjectDialog(Project existing) {
        View view = LayoutInflater.from(this).inflate(R.layout.dialog_project, null);
        TextInputLayout tilTitle = view.findViewById(R.id.tilDialogTitle);
        TextInputLayout tilContent = view.findViewById(R.id.tilDialogContent);
        TextInputEditText etTitle = view.findViewById(R.id.etDialogTitle);
        TextInputEditText etContent = view.findViewById(R.id.etDialogContent);

        tilTitle.setHint("Project title");
        tilContent.setHint("Short description (optional)");

        boolean zipProject = existing != null && sourceOf(existing).equals("ZIP");
        if (zipProject) tilContent.setVisibility(View.GONE);

        if (existing != null) {
            etTitle.setText(existing.getTitle());
            etContent.setText(detailsOf(existing));
        }

        AlertDialog dialog = new MaterialAlertDialogBuilder(this)
                .setTitle(existing == null ? "New project" : "Edit project")
                .setView(view)
                .setPositiveButton("Save", null)
                .setNegativeButton("Cancel", null)
                .create();

        dialog.setOnShowListener(x ->
                dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(b -> {
                    String title = String.valueOf(etTitle.getText()).trim();
                    String desc = String.valueOf(etContent.getText()).trim();

                    tilTitle.setError(null);
                    if (title.isEmpty()) {
                        tilTitle.setError("Enter a project title");
                        return;
                    }
                    if (isTitleTaken(title, existing)) {
                        tilTitle.setError("You already have a project with this title");
                        return;
                    }

                    if (existing == null) {
                        db.addProject(title, TYPE, "Source: Scratch\n" + desc);
                        Toast.makeText(this, "Project added", Toast.LENGTH_SHORT).show();
                    } else if (zipProject) {
                        db.updateProject(existing.getId(), title, existing.getContent());
                    } else {
                        db.updateProject(existing.getId(), title, "Source: Scratch\n" + desc);
                    }
                    refresh();
                    dialog.dismiss();
                }));
        dialog.show();
    }

    private boolean isTitleTaken(String title, Project except) {
        for (Project p : db.getProjects(TYPE)) {
            if (except != null && p.getId() == except.getId()) continue;
            if (p.getTitle().equalsIgnoreCase(title)) return true;
        }
        return false;
    }

    private void confirmDelete(Project p) {
        new MaterialAlertDialogBuilder(this)
                .setTitle("Delete project?")
                .setMessage("\"" + p.getTitle() + "\" will be removed from My Projects.")
                .setPositiveButton("Delete", (d, w) -> {
                    db.deleteProject(p.getId());
                    refresh();
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void showDetails(Project p) {
        String details = detailsOf(p);
        new MaterialAlertDialogBuilder(this)
                .setTitle(p.getTitle())
                .setMessage(sourceOf(p) + (details.isEmpty() ? "" : "\n\n" + details))
                .setPositiveButton("Close", null)
                .show();
    }

    // ------------------------------------------------------------------
    // PDF report of everything in the app
    // ------------------------------------------------------------------

    private void exportPdf() {
        boolean empty = true;
        for (String type : new String[]{"myprojects", "requirements", "usecases",
                "classes", "reverse"}) {
            if (!db.getProjects(type).isEmpty()) empty = false;
        }
        if (empty) {
            Toast.makeText(this, "Nothing to export yet. Add a project, requirement or class.",
                    Toast.LENGTH_LONG).show();
            return;
        }
        pdfCreator.launch("MDPA_Report.pdf");
    }

    private void savePdf(Uri uri) {
        try (OutputStream out = getContentResolver().openOutputStream(uri)) {
            if (out == null) throw new IOException("no output");
            buildReport().writeTo(out);
        } catch (IOException | RuntimeException e) {
            Toast.makeText(this, "Could not save the PDF. Please try again.",
                    Toast.LENGTH_LONG).show();
            return;
        }

        new MaterialAlertDialogBuilder(this)
                .setTitle("PDF saved")
                .setMessage("Your project report is ready.")
                .setPositiveButton("Open", (d, w) -> {
                    Intent view = new Intent(Intent.ACTION_VIEW);
                    view.setDataAndType(uri, "application/pdf");
                    view.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                    try {
                        startActivity(Intent.createChooser(view, "Open PDF with"));
                    } catch (RuntimeException e) {
                        Toast.makeText(this, "No PDF viewer found on this phone",
                                Toast.LENGTH_LONG).show();
                    }
                })
                .setNegativeButton("Close", null)
                .show();
    }

    private PdfReport buildReport() {
        SharedPreferences sp = getSharedPreferences("mdpa_prefs", MODE_PRIVATE);
        String name = sp.getString("logged_name", "");

        PdfReport pdf = new PdfReport();
        pdf.title("MDPA Project Report");
        pdf.subtitle((name.isEmpty() ? "" : name + "   |   ")
                + DateFormat.getDateInstance().format(new Date()));

        // My Projects
        List<Project> mine = db.getProjects("myprojects");
        if (!mine.isEmpty()) {
            pdf.heading("My Projects (" + mine.size() + ")");
            for (Project p : mine) {
                pdf.bold(p.getTitle() + "   [" + sourceOf(p) + "]");
                String details = detailsOf(p);
                if (!details.isEmpty()) pdf.text(details);
                pdf.space(4);
            }
        }

        // Requirements: functional first, then non-functional
        List<Project> reqs = db.getProjects("requirements");
        if (!reqs.isEmpty()) {
            pdf.heading("Requirements (" + reqs.size() + ")");
            for (int pass = 0; pass < 2; pass++) {
                boolean wantNfr = pass == 1;
                int n = 0;
                for (Project r : reqs) {
                    if (isNonFunctional(r) != wantNfr) continue;
                    if (n == 0) {
                        pdf.bold(wantNfr ? "Non-Functional requirements"
                                : "Functional requirements");
                    }
                    n++;
                    pdf.text(n + ". " + r.getTitle() + ": " + requirementText(r));
                }
                if (n > 0) pdf.space(4);
            }
        }

        // Use cases
        List<Project> cases = db.getProjects("usecases");
        if (!cases.isEmpty()) {
            pdf.heading("Use Cases (" + cases.size() + ")");
            for (Project u : cases) {
                String c = u.getContent() == null ? "" : u.getContent().trim();
                String actor = c.isEmpty() ? "User" : c.split("\n")[0].trim();
                        pdf.text("- " + u.getTitle() + "   (Actor: " + actor + ")");
            }
        }

        // Classes
        List<Project> classes = db.getProjects("classes");
        if (!classes.isEmpty()) {
            pdf.heading("Class Diagram (" + classes.size() + " classes)");
            for (Project c : classes) {
                String content = c.getContent() == null ? "" : c.getContent();
                String[] lines = content.split("\n");
                        String fields = lines.length > 0 ? lines[0].trim() : "";
                String methods = lines.length > 1 ? lines[1].trim() : "";
                String parent = lines.length > 2 && lines[2].trim().toLowerCase()
                        .startsWith("extends") ? lines[2].trim() : "";

                pdf.bold(c.getTitle() + (parent.isEmpty() ? "" : "   (" + parent + ")"));
                pdf.text("Fields: " + (fields.isEmpty() ? "none" : fields));
                pdf.text("Methods: " + (methods.isEmpty() ? "none" : methods));
                pdf.space(2);
            }
        }

        // Reverse engineering results
        List<Project> reverse = db.getProjects("reverse");
        if (!reverse.isEmpty()) {
            pdf.heading("Reverse Engineering (" + reverse.size() + ")");
            for (Project r : reverse) {
                pdf.bold(r.getTitle());
                pdf.code(r.getContent() == null ? "" : r.getContent());
                pdf.space(4);
            }
        }
        return pdf;
    }

    // requirements keep "Category: Non-Functional" in their first line
    private boolean isNonFunctional(Project p) {
        String c = p.getContent() == null ? "" : p.getContent();
        return c.startsWith("Category: Non-Functional");
    }

    private String requirementText(Project p) {
        String c = p.getContent() == null ? "" : p.getContent();
        if (!c.startsWith("Category:")) return c;
        int nl = c.indexOf('\n');
        return nl < 0 ? "" : c.substring(nl + 1);
    }

    // ------------------------------------------------------------------
    // ZIP import: read the code in the zip, then Reverse Engineer saves it
    // ------------------------------------------------------------------

    static class ScanResult {
        Map<String, StringBuilder> code = new HashMap<>();
        Map<String, Integer> counts = new HashMap<>();
    }

    private void importZip(Uri uri) {
        String name = displayName(uri);
        Toast.makeText(this, "Reading " + name + "...", Toast.LENGTH_SHORT).show();

        new Thread(() -> {
            ScanResult result = null;
            try (InputStream in = getContentResolver().openInputStream(uri)) {
                if (in != null) result = scanZip(in);
            } catch (IOException | RuntimeException e) {
                result = null;
            }

            final ScanResult r = result;
            runOnUiThread(() -> finishImport(name, r));
        }).start();
    }

    private void finishImport(String name, ScanResult r) {
        if (r == null) {
            Toast.makeText(this, "Could not read this file. Is it a ZIP?",
                    Toast.LENGTH_LONG).show();
            return;
        }

        String best = null;
        int bestCount = 0;
        for (Map.Entry<String, Integer> e : r.counts.entrySet()) {
            if (e.getValue() > bestCount) {
                best = e.getKey();
                bestCount = e.getValue();
            }
        }
        if (best == null) {
            Toast.makeText(this,
                    "No Java, C++, C#, Python or JavaScript files found in this ZIP",
                    Toast.LENGTH_LONG).show();
            return;
        }

        if (r.counts.size() > 1) {
            Toast.makeText(this, "Several languages found. Importing " + best
                    + " (" + bestCount + " files)", Toast.LENGTH_LONG).show();
        }

        ReverseActivity.pendingCode = r.code.get(best).toString();
        ReverseActivity.pendingLanguage = best;
        ReverseActivity.pendingName = name;
        startActivity(new Intent(this, ReverseActivity.class));
    }

    private String displayName(Uri uri) {
        String name = "Imported project";
        try (Cursor c = getContentResolver().query(uri, null, null, null, null)) {
            if (c != null && c.moveToFirst()) {
                int at = c.getColumnIndex(OpenableColumns.DISPLAY_NAME);
                if (at >= 0 && c.getString(at) != null) name = c.getString(at);
            }
        } catch (RuntimeException ignored) {
            // keep the default name
        }
        if (name.toLowerCase().endsWith(".zip")) name = name.substring(0, name.length() - 4);
        return name;
    }

    // reads every source file in the zip and groups the code by language
    ScanResult scanZip(InputStream raw) throws IOException {
        ScanResult r = new ScanResult();
        long total = 0;
        try (ZipInputStream zis = new ZipInputStream(new BufferedInputStream(raw))) {
            ZipEntry e;
            while ((e = zis.getNextEntry()) != null) {
                if (e.isDirectory()) continue;
                String path = "/" + e.getName().replace('\\', '/');
                String lang = languageOf(path);
                if (lang == null || shouldSkip(path)) continue;

                ByteArrayOutputStream bos = new ByteArrayOutputStream();
                byte[] buf = new byte[8192];
                boolean tooBig = false;
                int n;
                while ((n = zis.read(buf)) > 0) {
                    if (bos.size() + n > MAX_FILE) tooBig = true;
                    if (!tooBig) bos.write(buf, 0, n);
                }
                if (tooBig) continue;

                total += bos.size();
                if (total > MAX_TOTAL) break;

                StringBuilder sb = r.code.get(lang);
                if (sb == null) {
                    sb = new StringBuilder();
                    r.code.put(lang, sb);
                }
                sb.append(new String(bos.toByteArray(), StandardCharsets.UTF_8)).append("\n");

                Integer old = r.counts.get(lang);
                r.counts.put(lang, old == null ? 1 : old + 1);
            }
        }
        return r;
    }

    String languageOf(String path) {
        String p = path.toLowerCase();
        if (p.endsWith(".min.js")) return null;
        if (p.endsWith(".java")) return "Java";
        if (p.endsWith(".cpp") || p.endsWith(".cc") || p.endsWith(".cxx")
                || p.endsWith(".hpp") || p.endsWith(".hh") || p.endsWith(".h")) return "C++";
        if (p.endsWith(".cs")) return "C#";
        if (p.endsWith(".py")) return "Python";
        if (p.endsWith(".js") || p.endsWith(".mjs")) return "JavaScript";
        return null;
    }

    boolean shouldSkip(String path) {
        String p = path.toLowerCase();
        return p.contains("/node_modules/") || p.contains("/build/") || p.contains("/.git/")
                || p.contains("/__pycache__/") || p.contains("/venv/")
                || p.contains("/.venv/") || p.contains("/.gradle/") || p.contains("/__macosx/");
    }

    // ------------------------------------------------------------------
    // List on screen
    // ------------------------------------------------------------------

    private class ProjectsAdapter extends RecyclerView.Adapter<ProjectsAdapter.Holder> {

        @NonNull
        @Override
        public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View v = LayoutInflater.from(MyProjectsActivity.this)
                    .inflate(R.layout.item_project, parent, false);
            return new Holder(v);
        }

        @Override
        public void onBindViewHolder(@NonNull Holder h, int position) {
            Project p = projects.get(position);
            h.tvTitle.setText(p.getTitle());
            h.tvType.setText(sourceOf(p));
            String details = detailsOf(p);
            h.tvPreview.setText(details.isEmpty() ? "No description" : details);

            h.itemView.setOnClickListener(v -> showDetails(p));

            // three dots: popup menu
            h.btnMore.setOnClickListener(v -> {
                PopupMenu popup = new PopupMenu(MyProjectsActivity.this, v);
                popup.getMenu().add("View");
                popup.getMenu().add("Edit");
                popup.getMenu().add("Delete");
                popup.setOnMenuItemClickListener(item -> {
                    String t = item.getTitle().toString();
                    if (t.equals("View")) showDetails(p);
                    else if (t.equals("Edit")) showProjectDialog(p);
                    else confirmDelete(p);
                    return true;
                });
                popup.show();
            });

            // long press: context menu
            h.itemView.setOnCreateContextMenuListener((menu, v, info) -> {
                menu.setHeaderTitle(p.getTitle());
                menu.add("Edit").setOnMenuItemClickListener(i -> {
                    showProjectDialog(p);
                    return true;
                });
                menu.add("Delete").setOnMenuItemClickListener(i -> {
                    confirmDelete(p);
                    return true;
                });
            });
        }

        @Override
        public int getItemCount() {
            return projects.size();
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
