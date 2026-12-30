package com.example.mdpa_app;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Intent;
import android.graphics.Typeface;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Button;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class DiagramActivity extends AppCompatActivity implements ProjectAdapter.OnItemAction {

    private String mode;
    private String genLanguage = "Java";   // language of the generated code
    private boolean isClasses;
    private DatabaseHelper db;
    private ProjectAdapter adapter;
    private UseCaseDiagramView useCaseView;
    private ClassDiagramView classView;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_diagram);

        mode = getIntent().getStringExtra("mode");
        if (mode == null) mode = "usecases";
        isClasses = mode.equals("classes");

        db = new DatabaseHelper(this);

        TextView tvTitle = findViewById(R.id.tvScreenTitle);
        TextView tvSub = findViewById(R.id.tvScreenSub);
        useCaseView = findViewById(R.id.useCaseView);
        classView = findViewById(R.id.classView);
        Button btnAdd = findViewById(R.id.btnAdd);
        Button btnGenerate = findViewById(R.id.btnGenerate);
        RecyclerView rv = findViewById(R.id.rvItems);

        if (isClasses) {
            tvTitle.setText("Class Diagram");
            tvSub.setText("Add classes and generate code in your language");
            btnGenerate.setText("Generate code");
            classView.setVisibility(View.VISIBLE);
            useCaseView.setVisibility(View.GONE);
            btnAdd.setText("Add class");
        } else {
            tvTitle.setText("Use Cases");
            tvSub.setText("Add use cases and see the diagram");
            useCaseView.setVisibility(View.VISIBLE);
            classView.setVisibility(View.GONE);
            btnAdd.setText("Add use case");
            btnGenerate.setVisibility(View.GONE);
        }

        adapter = new ProjectAdapter(this, this);
        rv.setLayoutManager(new LinearLayoutManager(this));
        rv.setAdapter(adapter);

        btnAdd.setOnClickListener(v -> showItemDialog(null));

        btnGenerate.setOnClickListener(v -> {
            List<Project> list = db.getProjects("classes");
            if (list.isEmpty()) {
                Toast.makeText(this, "Add a class first", Toast.LENGTH_SHORT).show();
                return;
            }
            int checked = Arrays.asList(CodeGenerator.LANGUAGES).indexOf(genLanguage);
            new MaterialAlertDialogBuilder(this)
                    .setTitle("Choose a language")
                    .setSingleChoiceItems(CodeGenerator.LANGUAGES, checked, (d, which) -> {
                        genLanguage = CodeGenerator.LANGUAGES[which];
                        d.dismiss();
                        showAllCode(list);
                    })
                    .setNegativeButton("Cancel", null)
                    .show();
        });
    }

    // one file per class, oldest class first
    private void showAllCode(List<Project> list) {
        String ext = CodeGenerator.extensionOf(genLanguage);
        String comment = genLanguage.equals("Python") ? "# " : "// ";
        StringBuilder sb = new StringBuilder();
        for (int i = list.size() - 1; i >= 0; i--) {
            sb.append(comment).append("===== File: ").append(list.get(i).getTitle())
                    .append(ext).append(" =====\n");
            sb.append(generateClass(list.get(i))).append("\n");
        }
        showCode("Generated " + genLanguage + " code", sb.toString());
    }

    @Override
    protected void onResume() {
        super.onResume();
        refresh();
    }

    private void refresh() {
        List<Project> list = db.getProjects(mode);
        adapter.setData(list);
        if (isClasses) {
            classView.setData(list);
        } else {
            useCaseView.setData(list);
        }
    }

    // ---------- add / edit ----------

    private void showItemDialog(Project existing) {
        View view = LayoutInflater.from(this).inflate(R.layout.dialog_project, null);
        TextInputLayout tilTitle = view.findViewById(R.id.tilDialogTitle);
        TextInputLayout tilContent = view.findViewById(R.id.tilDialogContent);
        TextInputEditText etTitle = view.findViewById(R.id.etDialogTitle);
        TextInputEditText etContent = view.findViewById(R.id.etDialogContent);

        if (isClasses) {
            tilTitle.setHint("Class name");
            tilContent.setHint("Details");
            tilContent.setHelperText("Line 1: fields (int id, name)\n"
                    + "Line 2: methods (getName, double add(int a, int b))\n"
                    + "Line 3: extends Person");
        } else {
            tilTitle.setHint("Use case name");
            tilContent.setHint("Actor");
            tilContent.setHelperText("Who uses it? e.g. Student");
        }

        if (existing != null) {
            etTitle.setText(existing.getTitle());
            etContent.setText(existing.getContent());
        }

        AlertDialog dialog = new MaterialAlertDialogBuilder(this)
                .setTitle(existing == null ? "New item" : "Edit item")
                .setView(view)
                .setPositiveButton("Save", null)
                .setNegativeButton("Cancel", null)
                .create();

        dialog.setOnShowListener(d ->
                dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(b -> {
                    String title = String.valueOf(etTitle.getText()).trim();
                    String content = String.valueOf(etContent.getText()).trim();

                    tilTitle.setError(null);
                    if (title.isEmpty()) {
                        tilTitle.setError("Enter a name");
                        return;
                    }
                    if (isClasses && !title.matches("[A-Za-z_][A-Za-z0-9_]*")) {
                        tilTitle.setError("Use letters, numbers and _ only (no spaces)");
                        return;
                    }
                    if (isClasses && JAVA_WORDS.contains(title)) {
                        tilTitle.setError("This is a Java keyword, choose another name");
                        return;
                    }
                    if (!isClasses && content.isEmpty()) {
                        content = "User";
                    }

                    if (existing == null) {
                        db.addProject(title, mode, content);
                        Toast.makeText(this, "Saved", Toast.LENGTH_SHORT).show();
                    } else {
                        db.updateProject(existing.getId(), title, content);
                        Toast.makeText(this, "Updated", Toast.LENGTH_SHORT).show();
                    }
                    refresh();
                    dialog.dismiss();
                }));

        dialog.show();
    }

    // ---------- adapter actions ----------

    @Override
    public void onView(Project p) {
        if (isClasses) {
            showCode(p.getTitle() + CodeGenerator.extensionOf(genLanguage), generateClass(p));
        } else {
            new MaterialAlertDialogBuilder(this)
                    .setTitle(p.getTitle())
                    .setMessage("Actor: " + actorOf(p))
                    .setPositiveButton("Close", null)
                    .show();
        }
    }

    @Override
    public void onEdit(Project p) {
        showItemDialog(p);
    }

    @Override
    public void onDelete(Project p) {
        new MaterialAlertDialogBuilder(this)
                .setTitle("Delete")
                .setMessage("Delete \"" + p.getTitle() + "\"?")
                .setPositiveButton("Delete", (d, w) -> {
                    db.deleteProject(p.getId());
                    refresh();
                    Toast.makeText(this, "Deleted", Toast.LENGTH_SHORT).show();
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    @Override
    public void onShare(Project p) {
        String text = isClasses
                ? generateClass(p)
                : "Use case: " + p.getTitle() + "\nActor: " + actorOf(p);
        shareText(p.getTitle(), text);
    }

    private void shareText(String subject, String text) {
        Intent send = new Intent(Intent.ACTION_SEND);
        send.setType("text/plain");
        send.putExtra(Intent.EXTRA_SUBJECT, subject);
        send.putExtra(Intent.EXTRA_TEXT, text);
        startActivity(Intent.createChooser(send, "Share via"));
    }

    // ---------- code dialog ----------

    private void showCode(String title, String code) {
        TextView tv = new TextView(this);
        tv.setText(code);
        tv.setTypeface(Typeface.MONOSPACE);
        tv.setTextSize(12);
        tv.setTextIsSelectable(true);
        int pad = (int) (20 * getResources().getDisplayMetrics().density);
        tv.setPadding(pad, pad / 2, pad, pad / 2);

        ScrollView sv = new ScrollView(this);
        sv.addView(tv);

        new MaterialAlertDialogBuilder(this)
                .setTitle(title)
                .setView(sv)
                .setPositiveButton("Copy", (d, w) -> {
                    ClipboardManager cm = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
                    cm.setPrimaryClip(ClipData.newPlainText("Code", code));
                    Toast.makeText(this, "Copied", Toast.LENGTH_SHORT).show();
                })
                .setNeutralButton("Share", (d, w) -> shareText(title, code))
                .setNegativeButton("Close", null)
                .show();
    }

    // ---------- Java code generation ----------

    private static final Set<String> JAVA_WORDS = new HashSet<>(Arrays.asList(
            "abstract", "assert", "boolean", "break", "byte", "case", "catch", "char",
            "class", "const", "continue", "default", "do", "double", "else", "enum",
            "extends", "final", "finally", "float", "for", "goto", "if", "implements",
            "import", "instanceof", "int", "interface", "long", "native", "new",
            "package", "private", "protected", "public", "return", "short", "static",
            "strictfp", "super", "switch", "synchronized", "this", "throw", "throws",
            "transient", "try", "void", "volatile", "while", "true", "false", "null"));

    private String generateClass(Project p) {
        Map<String, Project> map = classMap();
        Set<String> seen = new HashSet<>();
        seen.add(p.getTitle().toLowerCase());

        List<String[]> inherited = parentFields(p, map, seen);
        List<String[]> own = ownFields(p, inherited);
        String parent = parentOf(p);

        // every language except Java is written by CodeGenerator
        if (!genLanguage.equals("Java")) {
            return CodeGenerator.generate(genLanguage, p.getTitle(), parent, inherited, own,
                    collectMethods(p, own), hasChildren(p, map));
        }

        StringBuilder sb = new StringBuilder();
        sb.append("public class ").append(p.getTitle());
        if (parent != null) {
            sb.append(" extends ").append(parent);
        }
        sb.append(" {\n\n");

        // fields
        for (String[] f : own) {
            sb.append("    private ").append(f[0]).append(" ").append(f[1]).append(";\n");
        }
        if (!own.isEmpty()) sb.append("\n");

        // constructor (parent fields first, then own fields)
        if (!inherited.isEmpty() || !own.isEmpty()) {
            List<String[]> all = new ArrayList<>(inherited);
            all.addAll(own);

            sb.append("    public ").append(p.getTitle()).append("(");
            for (int i = 0; i < all.size(); i++) {
                if (i > 0) sb.append(", ");
                sb.append(all.get(i)[0]).append(" ").append(all.get(i)[1]);
            }
            sb.append(") {\n");

            if (!inherited.isEmpty()) {
                sb.append("        super(");
                for (int i = 0; i < inherited.size(); i++) {
                    if (i > 0) sb.append(", ");
                    sb.append(inherited.get(i)[1]);
                }
                sb.append(");\n");
            }
            for (String[] f : own) {
                sb.append("        this.").append(f[1]).append(" = ").append(f[1]).append(";\n");
            }
            sb.append("    }\n\n");
        }

        // getters and setters
        Set<String> accessors = new HashSet<>();
        for (String[] f : own) {
            String c = cap(f[1]);
            sb.append("    public ").append(f[0]).append(" get").append(c).append("() {\n")
                    .append("        return ").append(f[1]).append(";\n    }\n\n");
            sb.append("    public void set").append(c).append("(").append(f[0]).append(" ")
                    .append(f[1]).append(") {\n")
                    .append("        this.").append(f[1]).append(" = ").append(f[1])
                    .append(";\n    }\n\n");
            accessors.add("get" + c);
            accessors.add("set" + c);
        }

        // methods
        String[] lines = linesOf(p);
        List<String> methods = lines.length > 1 ? splitTopLevel(lines[1]) : new ArrayList<>();
        Set<String> done = new HashSet<>();
        for (String m : methods) {
            String head = m;
            String params = "";
            int open = m.indexOf('(');
            if (open >= 0) {
                head = m.substring(0, open).trim();
                int close = m.lastIndexOf(')');
                params = close > open ? m.substring(open + 1, close) : m.substring(open + 1);
                params = cleanParams(params);
            }
            if (head.isEmpty()) continue;

            String[] t = compactGenerics(head).split("\\s+");
            String ret = t.length >= 2 ? t[0] : "void";
            String name = t[t.length - 1];
            if (accessors.contains(name)) continue;
            if (!done.add(name + "(" + params + ")")) continue;

            sb.append("    public ").append(ret).append(" ").append(name)
                    .append("(").append(params).append(") {\n");
            sb.append("        // TODO: implement\n");
            if (!ret.equals("void")) {
                sb.append("        return ").append(defaultValue(ret)).append(";\n");
            }
            sb.append("    }\n\n");
        }

        sb.append("}\n");
        return sb.toString();
    }

    // ---- small helpers for the generator ----

    private boolean hasChildren(Project p, Map<String, Project> map) {
        for (Project c : map.values()) {
            String parent = parentOf(c);
            if (parent != null && parent.equalsIgnoreCase(p.getTitle())) return true;
        }
        return false;
    }

    // {returnType, name, "type a, type b"} for the methods written on line 2
    private List<String[]> collectMethods(Project p, List<String[]> own) {
        Set<String> accessors = new HashSet<>();
        for (String[] f : own) {
            accessors.add("get" + cap(f[1]));
            accessors.add("set" + cap(f[1]));
        }

        String[] lines = linesOf(p);
        List<String> raw = lines.length > 1 ? splitTopLevel(lines[1]) : new ArrayList<>();
        List<String[]> out = new ArrayList<>();
        Set<String> done = new HashSet<>();
        for (String m : raw) {
            String head = m;
            String params = "";
            int open = m.indexOf('(');
            if (open >= 0) {
                head = m.substring(0, open).trim();
                int close = m.lastIndexOf(')');
                params = close > open ? m.substring(open + 1, close) : m.substring(open + 1);
                params = cleanParams(params);
            }
            if (head.isEmpty()) continue;

            String[] t = compactGenerics(head).split("\\s+");
            String ret = t.length >= 2 ? t[0] : "void";
            String name = t[t.length - 1];
            if (accessors.contains(name)) continue;
            if (!done.add(name + "(" + params + ")")) continue;
            out.add(new String[]{ret, name, params});
        }
        return out;
    }

    private Map<String, Project> classMap() {
        Map<String, Project> map = new HashMap<>();
        for (Project c : db.getProjects("classes")) {
            map.put(c.getTitle().toLowerCase(), c);
        }
        return map;
    }

    private String[] linesOf(Project p) {
        String c = p.getContent() == null ? "" : p.getContent();
        return c.split("\n");
    }

    private String parentOf(Project p) {
        String[] lines = linesOf(p);
        if (lines.length > 2 && lines[2].trim().toLowerCase().startsWith("extends")) {
            String parent = lines[2].trim().substring(7).trim();
            if (parent.isEmpty() || parent.equalsIgnoreCase(p.getTitle())) return null;
            return parent;
        }
        return null;
    }

    // {type, name} for every field written on line 1
    private List<String[]> parseFields(Project p) {
        List<String[]> out = new ArrayList<>();
        String[] lines = linesOf(p);
        if (lines.length == 0) return out;
        for (String f : splitTopLevel(lines[0])) {
            String[] t = compactGenerics(f.trim()).split("\\s+");
            if (t.length >= 2) {
                out.add(new String[]{t[0], t[t.length - 1]});
            } else {
                out.add(new String[]{"String", t[0]});
            }
        }
        return out;
    }

    // own fields, leaving out names the parent already has or that repeat
    private List<String[]> ownFields(Project p, List<String[]> taken) {
        Set<String> names = new HashSet<>();
        for (String[] f : taken) names.add(f[1]);
        List<String[]> out = new ArrayList<>();
        for (String[] f : parseFields(p)) {
            if (names.add(f[1])) out.add(f);
        }
        return out;
    }

    // what the parent constructor needs (its parent's fields first, then its own)
    private List<String[]> parentFields(Project p, Map<String, Project> map, Set<String> seen) {
        List<String[]> out = new ArrayList<>();
        String parent = parentOf(p);
        if (parent == null) return out;

        String key = parent.toLowerCase();
        Project pp = map.get(key);
        if (pp == null || seen.contains(key)) return out;
        seen.add(key);

        List<String[]> up = parentFields(pp, map, seen);
        out.addAll(up);
        out.addAll(ownFields(pp, up));
        return out;
    }

    // splits on commas, but not commas inside ( ) or < >
    private List<String> splitTopLevel(String s) {
        List<String> out = new ArrayList<>();
        StringBuilder cur = new StringBuilder();
        int depth = 0;
        for (char c : s.toCharArray()) {
            if (c == '(' || c == '<') {
                depth++;
            } else if ((c == ')' || c == '>') && depth > 0) {
                depth--;
            }
            if (c == ',' && depth == 0) {
                addPiece(out, cur);
                cur.setLength(0);
            } else {
                cur.append(c);
            }
        }
        addPiece(out, cur);
        return out;
    }

    private void addPiece(List<String> out, StringBuilder cur) {
        String piece = cur.toString().trim();
        if (!piece.isEmpty()) out.add(piece);
    }

    // "Map<String, Integer> m" -> "Map<String,Integer> m" so splitting by spaces works
    private String compactGenerics(String s) {
        StringBuilder sb = new StringBuilder();
        int depth = 0;
        for (char c : s.toCharArray()) {
            if (c == '<') {
                depth++;
            } else if (c == '>' && depth > 0) {
                sb.append(c);
                depth--;
                continue;
            }
            if (depth > 0 && Character.isWhitespace(c)) continue;
            sb.append(c);
        }
        return sb.toString();
    }

    // adds the missing type when only a name is given (a becomes String a)
    private String cleanParams(String params) {
        StringBuilder sb = new StringBuilder();
        for (String part : splitTopLevel(params)) {
            String[] t = part.trim().split("\\s+");
            if (sb.length() > 0) sb.append(", ");
            sb.append(t.length == 1 ? "String " + t[0] : part.trim());
        }
        return sb.toString();
    }

    private String cap(String s) {
        return s.substring(0, 1).toUpperCase() + s.substring(1);
    }

    private String defaultValue(String type) {
        switch (type) {
            case "int":
            case "long":
            case "short":
            case "byte":
                return "0";
            case "double":
            case "float":
                return "0.0";
            case "boolean":
                return "false";
            default:
                return "null";
        }
    }

    private String actorOf(Project p) {
        String c = p.getContent() == null ? "" : p.getContent().trim();
        if (c.isEmpty()) return "User";
        int nl = c.indexOf('\n');
        return nl > 0 ? c.substring(0, nl).trim() : c;
    }
}