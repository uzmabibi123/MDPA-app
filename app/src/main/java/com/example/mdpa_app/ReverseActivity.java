package com.example.mdpa_app;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.widget.ArrayAdapter;
import android.widget.AutoCompleteTextView;
import android.widget.Button;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class ReverseActivity extends AppCompatActivity {

    private static final Set<String> MODIFIERS = new HashSet<>(Arrays.asList(
            "public", "private", "protected", "static", "final", "abstract",
            "synchronized", "native", "default", "transient", "volatile",
            "internal", "readonly", "override", "virtual", "sealed", "partial",
            "async", "const", "unsafe", "extern", "inline", "explicit", "mutable",
            "constexpr", "get", "set"));

    private static final Set<String> SKIP_START = new HashSet<>(Arrays.asList(
            "using", "typedef", "friend", "import", "namespace"));

    private static final String[] LANGUAGES = {"Java", "C++", "C#", "Python", "JavaScript"};

    private static class ParsedClass {
        String name;
        String parent;
        String interfaces;
        boolean isInterface;
        List<String[]> fields = new ArrayList<>();  // type, name, visibility
        List<String[]> methods = new ArrayList<>(); // return, name, params, visibility
        List<String> ctors = new ArrayList<>();     // parameter names
    }

    TextInputLayout tilCode;
    TextInputEditText etCode;
    TextView tvResult;
    Button btnConvert, btnSave;

    private final List<String[]> reqs = new ArrayList<>();       // title, text
    private final List<String[]> useCases = new ArrayList<>();   // name, actor
    private final List<String[]> classRows = new ArrayList<>();  // name, content
    private String summaryTitle = "";

    private String language = "Java";

    // set by My Projects when a ZIP was imported
    static String pendingCode = null;
    static String pendingLanguage = null;
    static String pendingName = null;
    private String importName = null;
    AutoCompleteTextView acLanguage;
    TextView tvReverseSub;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_reverse);

        tilCode = findViewById(R.id.tilCode);
        etCode = findViewById(R.id.etCode);
        tvResult = findViewById(R.id.tvResult);
        btnConvert = findViewById(R.id.btnConvert);
        btnSave = findViewById(R.id.btnSave);

        btnConvert.setText("Reverse engineer");
        btnSave.setText("Save to all modules");
        btnSave.setEnabled(false);

        btnConvert.setOnClickListener(v -> convert());
        btnSave.setOnClickListener(v -> save());

        acLanguage = findViewById(R.id.acLanguage);
        tvReverseSub = findViewById(R.id.tvReverseSub);
        acLanguage.setAdapter(new ArrayAdapter<>(this,
                android.R.layout.simple_list_item_1, LANGUAGES));
        acLanguage.setText(language, false);
        acLanguage.setOnItemClickListener((parent, view, pos, id) -> {
            language = LANGUAGES[pos];
            applyLanguage();
        });
        applyLanguage();

        // a ZIP was imported from My Projects: convert and save it straight away
        if (pendingCode != null) {
            String code = pendingCode;
            language = pendingLanguage;
            importName = pendingName;
            pendingCode = null;
            pendingLanguage = null;
            pendingName = null;

            acLanguage.setText(language, false);
            applyLanguage();
            etCode.setText("Imported from " + importName + ".zip (" + language + " files)");
            convertCode(code);
            if (btnSave.isEnabled()) save();
        }
    }

    private void applyLanguage() {
        tilCode.setHint(language + " code");
        tilCode.setError(null);
        tvReverseSub.setText("Paste a " + language + " class, get its requirements");
    }

    // ------------------------------------------------------------------
    // Convert
    // ------------------------------------------------------------------

    private void convert() {
        convertCode(etCode.getText().toString());
    }

    private void convertCode(String code) {
        tilCode.setError(null);

        if (code.trim().isEmpty()) {
            tilCode.setError("Paste some " + language + " code first");
            return;
        }

        List<ParsedClass> classes = parseCode(code);
        if (classes.isEmpty()) {
            tilCode.setError("No class found in this code");
            btnSave.setEnabled(false);
            return;
        }

        reqs.clear();
        useCases.clear();
        classRows.clear();

        List<String> names = new ArrayList<>();
        for (ParsedClass pc : classes) {
            names.add(pc.name);
            buildFor(pc);
        }

        summaryTitle = "Reverse: " + TextUtils.join(", ", names);
        tvResult.setText(buildPreview(classes, names));
        btnSave.setEnabled(true);
    }

    private void buildFor(ParsedClass pc) {
        String kind = pc.isInterface ? "interface" : "class";
        reqs.add(new String[]{"Define " + pc.name,
                "The system shall define a " + pc.name + " " + kind + "."});

        if (pc.parent != null) {
            reqs.add(new String[]{pc.name + " inheritance",
                    "The system shall make " + pc.name + " a specialization of "
                            + pc.parent + " (inheritance)."});
        }
        if (pc.interfaces != null) {
            reqs.add(new String[]{pc.name + " abstraction",
                    "The system shall make " + pc.name + " implement "
                            + pc.interfaces + " (abstraction)."});
        }

        for (String c : pc.ctors) {
            reqs.add(new String[]{"Create " + pc.name + (c.isEmpty() ? "" : " with " + c),
                    "The system shall allow creating a " + pc.name
                            + (c.isEmpty() ? "" : " with " + c) + "."});
        }

        if (!pc.fields.isEmpty()) {
            List<String> parts = new ArrayList<>();
            boolean hasPrivate = false;
            for (String[] f : pc.fields) {
                parts.add(f[1] + " (" + f[0] + ")");
                if (f[2].equals("private")) hasPrivate = true;
            }
            reqs.add(new String[]{pc.name + " data",
                    "The system shall store the following data for a " + pc.name + ": "
                            + TextUtils.join(", ", parts) + "."});
            if (hasPrivate) {
                reqs.add(new String[]{pc.name + " encapsulation",
                        "The system shall hide the internal data of " + pc.name
                                + " using private fields (encapsulation)."});
            }
        }

        List<String> accessors = new ArrayList<>();
        for (String[] m : pc.methods) {
            String name = m[1];
            String attr = accessorAttr(name);
            if (attr != null) {
                if (!accessors.contains(attr)) accessors.add(attr);
                continue;
            }

            String action = words(name);
            reqs.add(new String[]{cap(action) + " (" + pc.name + ")",
                    "The system shall allow a " + pc.name + " to " + action
                            + (m[2].isEmpty() ? "" : " using " + m[2])
                            + (m[0].equals("void") ? "" : " and return the result (" + m[0] + ")")
                            + "."});

            boolean visible = !m[3].equals("private") && !m[3].equals("protected");
            if (visible && !isObjectMethod(name)) {
                useCases.add(new String[]{cap(action), pc.name});
            }
        }
        if (!accessors.isEmpty()) {
            reqs.add(new String[]{"Access " + pc.name + " data",
                    "The system shall allow reading and updating the "
                            + TextUtils.join(", ", accessors) + " of a " + pc.name + "."});
        }

        // class diagram row (same format the Class Diagram screen uses)
        List<String> f = new ArrayList<>();
        List<String> mm = new ArrayList<>();
        for (String[] x : pc.fields) {
            f.add(x[0].replaceAll("<.*>", "") + " " + x[1]);
        }
        for (String[] x : pc.methods) {
            mm.add(x[0].equals("void") ? x[1] : x[0].replaceAll("<.*>", "") + " " + x[1]);
        }
        String content = TextUtils.join(", ", f) + "\n" + TextUtils.join(", ", mm);
        if (pc.parent != null) content += "\nextends " + pc.parent;
        classRows.add(new String[]{pc.name, content});
    }

    private String buildPreview(List<ParsedClass> classes, List<String> names) {
        StringBuilder sb = new StringBuilder();
        sb.append("Language: ").append(language).append("\n");
        sb.append("Classes found (").append(names.size()).append("): ")
                .append(TextUtils.join(", ", names)).append("\n\n");

        sb.append("REQUIREMENTS (").append(reqs.size()).append(")\n");
        int n = 1;
        for (String[] r : reqs) {
            sb.append(n++).append(". ").append(r[1]).append("\n");
        }

        sb.append("\nUSE CASES (").append(useCases.size()).append(")\n");
        if (useCases.isEmpty()) {
            sb.append("None (no public behaviour methods found)\n");
        }
        for (String[] u : useCases) {
            sb.append("- ").append(u[0]).append("  [actor: ").append(u[1]).append("]\n");
        }

        sb.append("\nCLASS DIAGRAM\n");
        for (ParsedClass pc : classes) {
            sb.append("- ").append(pc.name);
            if (pc.parent != null) sb.append(" extends ").append(pc.parent);
            sb.append(" (").append(pc.fields.size()).append(" fields, ")
                    .append(pc.methods.size()).append(" methods)\n");
        }
        return sb.toString().trim();
    }

    // ------------------------------------------------------------------
    // Save to all modules
    // ------------------------------------------------------------------

    private Project find(DatabaseHelper db, String type, String title) {
        for (Project p : db.getProjects(type)) {
            if (p.getTitle().equalsIgnoreCase(title)) return p;
        }
        return null;
    }

    private void save() {
        DatabaseHelper db = new DatabaseHelper(this);
        int r = 0, u = 0, c = 0;

        for (String[] x : reqs) {
            if (find(db, "requirements", x[0]) == null) {
                db.addProject(x[0], "requirements", x[1]);
                r++;
            }
        }
        for (String[] x : useCases) {
            if (find(db, "usecases", x[0]) == null) {
                db.addProject(x[0], "usecases", x[1]);
                u++;
            }
        }
        for (String[] x : classRows) {
            Project ex = find(db, "classes", x[0]);
            if (ex == null) {
                db.addProject(x[0], "classes", x[1]);
            } else {
                db.updateProject(ex.getId(), x[0], x[1]);
            }
            c++;
        }
        if (find(db, "reverse", summaryTitle) == null) {
            db.addProject(summaryTitle, "reverse", tvResult.getText().toString());
        }

        btnSave.setEnabled(false);

        // a ZIP import also becomes a project in My Projects
        if (importName != null) {
            List<String> classNames = new ArrayList<>();
            for (String[] x : classRows) classNames.add(x[0]);
            if (find(db, "myprojects", importName) == null) {
                db.addProject(importName, "myprojects", "Source: ZIP\nLanguage: " + language
                        + "\nClasses (" + classNames.size() + "): "
                        + TextUtils.join(", ", classNames));
            }
            importName = null;
        }

        new MaterialAlertDialogBuilder(this)
                .setTitle("Saved")
                .setMessage("Added " + r + " requirements, " + u + " use cases and "
                        + c + " classes.")
                .setPositiveButton("Class diagram", (d, w) -> openDiagram("classes"))
                .setNeutralButton("Use cases", (d, w) -> openDiagram("usecases"))
                .setNegativeButton("Close", null)
                .show();
    }

    private void openDiagram(String mode) {
        Intent i = new Intent(this, DiagramActivity.class);
        i.putExtra("mode", mode);
        startActivity(i);
    }

    // ------------------------------------------------------------------
    // Parsing code (Java, C++, C#, Python, JavaScript)
    // ------------------------------------------------------------------

    private List<ParsedClass> parseCode(String code) {
        if (language.equals("Python")) {
            return parsePython(stripPython(code));
        }
        String cleaned = stripComments(code);
        if (language.equals("C++") || language.equals("C#")) {
            cleaned = cleaned.replaceAll("(?m)^\\s*#.*$", "");
        }
        return parseClasses(cleaned);
    }

    // removes comments and empties text inside quotes, so a // or brace inside a string cannot confuse the parser
    private String stripComments(String code) {
        boolean js = language.equals("JavaScript");
        StringBuilder out = new StringBuilder();
        int n = code.length();
        int i = 0;
        while (i < n) {
            char c = code.charAt(i);
            if (c == '"' || c == '\'' || (js && c == '`')) {
                char quote = c;
                i++;
                while (i < n && code.charAt(i) != quote
                        && (quote == '`' || code.charAt(i) != '\n')) {
                    if (code.charAt(i) == '\\') i++;
                    i++;
                }
                i++;
                out.append(quote).append(quote);
            } else if (c == '/' && i + 1 < n && code.charAt(i + 1) == '/') {
                while (i < n && code.charAt(i) != '\n') i++;
            } else if (c == '/' && i + 1 < n && code.charAt(i + 1) == '*') {
                int end = code.indexOf("*/", i + 2);
                i = end < 0 ? n : end + 2;
                out.append(' ');
            } else {
                out.append(c);
                i++;
            }
        }
        return out.toString();
    }

    private Pattern classPattern() {
        switch (language) {
            case "C#":
                return Pattern.compile(
                        "(?:(?:public|private|protected|internal|abstract|sealed|static|partial|unsafe)\\s+)*"
                                + "\\b(class|interface|struct)\\s+(\\w+)(?:\\s*<[^>{]*>)?"
                                + "(?:\\s*:\\s*([\\w.<>,\\s]+?))?"
                                + "(?:\\s+where\\s+[^{]+?)?\\s*\\{");
            case "C++":
                return Pattern.compile(
                        "\\b(class|struct)\\s+(\\w+)(?:\\s+final)?"
                                + "(?:\\s*:\\s*([\\w:<>,\\s]+?))?\\s*\\{");
            case "JavaScript":
                return Pattern.compile(
                        "\\b(class)\\s+(\\w+)(?:\\s+extends\\s+([\\w.]+))?\\s*\\{");
            default:
                return Pattern.compile(
                        "(?:(?:public|abstract|final|static)\\s+)*\\b(class|interface)\\s+(\\w+)"
                                + "(?:\\s*<[^>{]*>)?"
                                + "(?:\\s+extends\\s+([\\w.<>,\\s]+?))?"
                                + "(?:\\s+implements\\s+([\\w.<>,\\s]+?))?\\s*\\{");
        }
    }

    private List<ParsedClass> parseClasses(String code) {
        List<ParsedClass> out = new ArrayList<>();
        Matcher m = classPattern().matcher(code);

        int pos = 0;
        while (pos <= code.length() && m.find(pos)) {
            int open = m.end() - 1;
            int close = matchingBrace(code, open);
            if (close < 0) close = code.length();

            // "enum class Color {" is not a class
            String before = code.substring(0, m.start()).trim();
            if (language.equals("C++") && before.endsWith("enum")) {
                pos = close + 1;
                continue;
            }

            String kind = m.group(1);
            ParsedClass pc = new ParsedClass();
            pc.isInterface = kind.equals("interface");
            pc.name = m.group(2);

            if (language.equals("Java")) {
                String ext = clean(m.group(3));
                String impl = clean(m.group(4));
                if (pc.isInterface) {
                    pc.interfaces = ext;
                } else {
                    pc.parent = ext;
                    pc.interfaces = impl;
                }
            } else if (language.equals("JavaScript")) {
                pc.parent = clean(m.group(3));
            } else {
                assignBases(pc, kind, m.group(3));
            }

            String defaultVis = "";
            if (language.equals("C++")) defaultVis = kind.equals("struct") ? "public" : "private";
            if (language.equals("C#")) defaultVis = pc.isInterface ? "public" : "private";

            String body = code.substring(open + 1, Math.min(close, code.length()));
            parseBody(pc, body, defaultVis);
            if (language.equals("JavaScript")) addThisFields(pc, body);
            out.add(pc);
            pos = close + 1;
        }
        return out;
    }

    // C# and C++ base lists: the first one is the parent, the rest count as interfaces
    private void assignBases(ParsedClass pc, String kind, String text) {
        String c = clean(text);
        if (c == null) return;
        c = c.replaceAll("\\b(public|private|protected|virtual)\\b", " ");

        List<String> bases = new ArrayList<>();
        for (String b : c.split(",")) {
            b = b.trim();
            if (!b.isEmpty()) bases.add(b);
        }
        List<String> ifaces = new ArrayList<>();
        for (int idx = 0; idx < bases.size(); idx++) {
            String b = bases.get(idx);
            boolean csharpInterface = language.equals("C#") && b.matches("I[A-Z]\\w*");
            boolean csharpStruct = language.equals("C#") && kind.equals("struct");
            if (idx == 0 && !pc.isInterface && !csharpInterface && !csharpStruct) {
                pc.parent = b;
            } else {
                ifaces.add(b);
            }
        }
        pc.interfaces = ifaces.isEmpty() ? null : TextUtils.join(", ", ifaces);
    }

    // JavaScript: this.name = ... inside the class makes a field
    private void addThisFields(ParsedClass pc, String body) {
        Matcher fm = Pattern.compile("\\bthis\\.(#?\\w+)\\s*=(?!=)").matcher(body);
        while (fm.find()) {
            String name = fm.group(1);
            boolean exists = false;
            for (String[] f : pc.fields) {
                if (f[1].equals(name)) exists = true;
            }
            if (!exists) {
                pc.fields.add(new String[]{"any", name, jsVis(name)});
            }
        }
    }

    private String jsVis(String name) {
        return (name.startsWith("#") || name.startsWith("_")) ? "private" : "public";
    }

    private String clean(String s) {
        if (s == null) return null;
        s = s.replaceAll("<[^>]*>", "").replaceAll("\\s+", " ").trim();
        return s.isEmpty() ? null : s;
    }

    private int matchingBrace(String code, int open) {
        int depth = 0;
        for (int i = open; i < code.length(); i++) {
            char c = code.charAt(i);
            if (c == '{') depth++;
            else if (c == '}') {
                depth--;
                if (depth == 0) return i;
            }
        }
        return -1;
    }

    private int matchingParen(String s, int open) {
        int depth = 0;
        for (int i = open; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c == '(') depth++;
            else if (c == ')') {
                depth--;
                if (depth == 0) return i;
            }
        }
        return -1;
    }

    private void parseBody(ParsedClass pc, String body, String defaultVis) {
        // keep only the top level of the class: method bodies become ';'
        StringBuilder top = new StringBuilder();
        int depth = 0;
        for (char c : body.toCharArray()) {
            if (c == '{') {
                if (depth == 0) top.append(' ');
                depth++;
            } else if (c == '}') {
                depth--;
                if (depth == 0) top.append(';');
            } else if (depth == 0) {
                top.append(c);
            }
        }

        boolean js = language.equals("JavaScript");
        String curVis = defaultVis; // C++ keeps the last "public:" / "private:" label

        for (String raw : top.toString().split(";")) {
            String s = raw.replaceAll("@\\w+(\\([^)]*\\))?", " ").trim();
            if (language.equals("C#")) s = s.replaceFirst("^(\\[[^\\]]*\\]\\s*)+", "");

            if (language.equals("C++")) {
                Matcher lm = Pattern.compile("^(public|private|protected)\\s*:(?!:)\\s*(.*)$",
                        Pattern.DOTALL).matcher(s);
                while (lm.matches()) {
                    curVis = lm.group(1);
                    s = lm.group(2).trim();
                    lm = Pattern.compile("^(public|private|protected)\\s*:(?!:)\\s*(.*)$",
                            Pattern.DOTALL).matcher(s);
                }
            }
            if (s.isEmpty()) continue;
            s = compactGenerics(s).replaceAll("\\s+", " ").trim();
            if (SKIP_START.contains(s.split(" ")[0])) continue;

            int paren = s.indexOf('(');
            int eq0 = s.indexOf('=');
            // "= new ArrayList<>()" is a field value, not a method
            if (eq0 >= 0 && (paren < 0 || eq0 < paren)) paren = -1;
            if (paren >= 0) {
                String head = s.substring(0, paren).trim();
                int close = matchingParen(s, paren);
                String params = close > paren ? s.substring(paren + 1, close).trim()
                        : s.substring(paren + 1).trim();
                if (head.isEmpty()) continue;

                String[] tokens = head.split(" ");
                String name = tokens[tokens.length - 1];
                if (name.startsWith("~") || name.startsWith("operator")) continue;
                if (js) name = name.replaceFirst("^\\*", "");

                String vis = visibilityOf(tokens);
                if (vis.isEmpty()) vis = js ? jsVis(name) : curVis;

                boolean isCtor = name.equals(pc.name) || (js && name.equals("constructor"));
                if (isCtor) {
                    pc.ctors.add(paramNames(params));
                } else {
                    String ret = "void";
                    if (!js) {
                        for (int i = tokens.length - 2; i >= 0; i--) {
                            if (!MODIFIERS.contains(tokens[i])) {
                                ret = tokens[i];
                                break;
                            }
                        }
                    }
                    pc.methods.add(new String[]{ret, name, paramNames(params), vis});
                }
            } else {
                int eq = s.indexOf('=');
                if (eq >= 0) s = s.substring(0, eq).trim();

                String[] tokens = s.split(" ");
                if (js) {
                    String name = tokens[tokens.length - 1];
                    if (name.isEmpty() || MODIFIERS.contains(name)) continue;
                    pc.fields.add(new String[]{"any", name, jsVis(name)});
                    continue;
                }
                if (tokens.length < 2) continue;
                List<String> tk = Arrays.asList(tokens);
                if (tk.contains("class") || tk.contains("interface") || tk.contains("enum")
                        || tk.contains("struct")) {
                    continue;
                }

                String name = tokens[tokens.length - 1];
                String type = null;
                for (int i = tokens.length - 2; i >= 0; i--) {
                    if (!MODIFIERS.contains(tokens[i])) {
                        type = tokens[i];
                        break;
                    }
                }
                if (type == null) continue;
                String vis = visibilityOf(tokens);
                if (vis.isEmpty()) vis = curVis;
                pc.fields.add(new String[]{type, name, vis});
            }
        }
    }

    // ---- Python (indentation based) ----

    private String stripPython(String code) {
        StringBuilder out = new StringBuilder();
        int n = code.length();
        int i = 0;
        while (i < n) {
            char c = code.charAt(i);
            if (code.startsWith("\"\"\"", i) || code.startsWith("\'\'\'", i)) {
                String q = code.substring(i, i + 3);
                int end = code.indexOf(q, i + 3);
                i = end < 0 ? n : end + 3;
                out.append("\"\"");
            } else if (c == '"' || c == '\'') {
                char quote = c;
                i++;
                while (i < n && code.charAt(i) != quote && code.charAt(i) != '\n') {
                    if (code.charAt(i) == '\\') i++;
                    i++;
                }
                i++;
                out.append(quote).append(quote);
            } else if (c == '#') {
                while (i < n && code.charAt(i) != '\n') i++;
            } else {
                out.append(c);
                i++;
            }
        }
        return out.toString();
    }

    private int indentOf(String line) {
        int n = 0;
        for (char c : line.toCharArray()) {
            if (c == ' ') n++;
            else if (c == '\t') n += 4;
            else break;
        }
        return n;
    }

    private List<ParsedClass> parsePython(String code) {
        List<ParsedClass> out = new ArrayList<>();
        String[] lines = code.split("\n", -1);
        Pattern cls = Pattern.compile("^\\s*class\\s+(\\w+)\\s*(?:\\(([^)]*)\\))?\\s*:.*$");

        int i = 0;
        while (i < lines.length) {
            Matcher m = cls.matcher(lines[i]);
            if (!m.matches()) {
                i++;
                continue;
            }
            int base = indentOf(lines[i]);
            int end = i + 1;
            while (end < lines.length
                    && (lines[end].trim().isEmpty() || indentOf(lines[end]) > base)) {
                end++;
            }

            ParsedClass pc = new ParsedClass();
            pc.name = m.group(1);

            List<String> others = new ArrayList<>();
            if (m.group(2) != null) {
                for (String b : m.group(2).split(",")) {
                    b = b.trim();
                    if (b.isEmpty() || b.contains("=") || b.equals("object") || b.equals("ABC")) {
                        continue;
                    }
                    if (pc.parent == null) pc.parent = b;
                    else others.add(b);
                }
            }
            if (!others.isEmpty()) pc.interfaces = TextUtils.join(", ", others);

            parsePythonBody(pc, lines, i + 1, end);
            out.add(pc);
            i = end;
        }
        return out;
    }

    private void parsePythonBody(ParsedClass pc, String[] lines, int from, int to) {
        Pattern def = Pattern.compile(
                "^(?:async\\s+)?def\\s+(\\w+)\\s*\\((.*)\\)\\s*(?:->\\s*([^:]+))?:.*$");
        Pattern field = Pattern.compile("^(\\w+)\\s*(?::\\s*([^=]+?))?\\s*(?:=.*)?$");
        Pattern selfField = Pattern.compile(
                "^self\\.(\\w+)\\s*(?::\\s*([\\w\\[\\], .]+?))?\\s*=(?!=).*$");

        int b = -1;
        for (int k = from; k < to; k++) {
            String line = lines[k];
            if (line.trim().isEmpty()) continue;
            int ind = indentOf(line);
            if (b < 0) b = ind;
            if (ind != b) continue;

            String t = line.trim();
            Matcher dm = def.matcher(t);
            if (dm.matches()) {
                String name = dm.group(1);
                String params = pyParamNames(dm.group(2));
                String ret = dm.group(3) == null ? "void" : dm.group(3).trim();
                if (name.equals("__init__")) {
                    pc.ctors.add(params);
                } else if (!(name.startsWith("__") && name.endsWith("__"))) {
                    pc.methods.add(new String[]{ret, name, params, pyVis(name)});
                }
                // fields are created with self.name = ... inside methods
                for (int q = k + 1; q < to; q++) {
                    if (lines[q].trim().isEmpty()) continue;
                    if (indentOf(lines[q]) <= b) break;
                    Matcher sm = selfField.matcher(lines[q].trim());
                    if (sm.matches()) {
                        addPyField(pc, sm.group(1), sm.group(2));
                    }
                }
                continue;
            }

            if (t.startsWith("@") || t.startsWith("class ") || t.equals("pass")) continue;
            Matcher fm = field.matcher(t);
            if (fm.matches() && (t.contains("=") || t.contains(":"))) {
                addPyField(pc, fm.group(1), fm.group(2));
            }
        }
    }

    private void addPyField(ParsedClass pc, String name, String type) {
        for (String[] f : pc.fields) {
            if (f[1].equals(name)) return;
        }
        String t = (type == null || type.trim().isEmpty()) ? "any" : type.trim();
        pc.fields.add(new String[]{t, name, pyVis(name)});
    }

    private String pyVis(String name) {
        if (name.startsWith("__")) return "private";
        if (name.startsWith("_")) return "protected";
        return "public";
    }

    // "self, name: str, age=3, *args" -> "name, age, args"
    private String pyParamNames(String params) {
        List<String> names = new ArrayList<>();
        int depth = 0;
        StringBuilder cur = new StringBuilder();
        List<String> parts = new ArrayList<>();
        for (char c : params.toCharArray()) {
            if (c == '[' || c == '(') depth++;
            if ((c == ']' || c == ')') && depth > 0) depth--;
            if (c == ',' && depth == 0) {
                parts.add(cur.toString());
                cur.setLength(0);
            } else {
                cur.append(c);
            }
        }
        parts.add(cur.toString());
        for (String part : parts) {
            String n = part.trim().replaceAll("^\\*+", "");
            int cut = n.length();
            for (char stop : new char[]{':', '='}) {
                int at = n.indexOf(stop);
                if (at >= 0 && at < cut) cut = at;
            }
            n = n.substring(0, cut).trim();
            if (n.isEmpty() || n.equals("self") || n.equals("cls") || n.equals("/")) continue;
            names.add(n);
        }
        return TextUtils.join(", ", names);
    }

    private String visibilityOf(String[] tokens) {
        for (String t : tokens) {
            if (t.equals("public") || t.equals("private") || t.equals("protected")) return t;
        }
        return "";
    }

    // "Map<String, Integer>" -> "Map<String,Integer>" so splitting stays simple
    private String compactGenerics(String s) {
        StringBuilder sb = new StringBuilder();
        int depth = 0;
        for (char c : s.toCharArray()) {
            if (c == '<') {
                depth++;
                sb.append(c);
            } else if (c == '>') {
                sb.append(c);
                if (depth > 0) depth--;
            } else if (depth > 0 && Character.isWhitespace(c)) {
                // skip spaces inside generics
            } else {
                sb.append(c);
            }
        }
        return sb.toString();
    }

    // "int id, String name" -> "id, name"
    private String paramNames(String params) {
        if (params.trim().isEmpty()) return "";
        List<String> parts = new ArrayList<>();
        StringBuilder cur = new StringBuilder();
        int depth = 0;
        for (char c : params.toCharArray()) {
            if (c == '<') depth++;
            if (c == '>' && depth > 0) depth--;
            if (c == ',' && depth == 0) {
                parts.add(cur.toString());
                cur.setLength(0);
            } else {
                cur.append(c);
            }
        }
        parts.add(cur.toString());

        List<String> names = new ArrayList<>();
        for (String p : parts) {
            String[] t = p.trim().split("\\s+");
            if (t.length > 0 && !t[t.length - 1].isEmpty()) names.add(t[t.length - 1]);
        }
        return TextUtils.join(", ", names);
    }

    // ------------------------------------------------------------------
    // Small text helpers
    // ------------------------------------------------------------------

    // "calculateGpa" -> "calculate gpa"
    private String words(String name) {
        return name.replaceAll("([a-z0-9])([A-Z])", "$1 $2").toLowerCase();
    }

    // "calculate gpa" -> "Calculate Gpa"
    private String cap(String text) {
        StringBuilder sb = new StringBuilder();
        for (String w : text.split(" ")) {
            if (w.isEmpty()) continue;
            if (sb.length() > 0) sb.append(" ");
            sb.append(Character.toUpperCase(w.charAt(0))).append(w.substring(1));
        }
        return sb.toString();
    }

    private String accessorAttr(String name) {
        if (name.length() > 3 && (name.startsWith("get") || name.startsWith("set"))
                && Character.isUpperCase(name.charAt(3))) {
            return words(name.substring(3));
        }
        if (name.length() > 2 && name.startsWith("is")
                && Character.isUpperCase(name.charAt(2))) {
            return words(name.substring(2));
        }
        return null;
    }

    private boolean isObjectMethod(String name) {
        return name.equals("toString") || name.equals("equals")
                || name.equals("hashCode") || name.equals("main");
    }
}