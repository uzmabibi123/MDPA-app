package com.example.mdpa_app;

import android.os.Bundle;
import android.text.TextUtils;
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

import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

// Lists the OOP concepts that the user's own classes really use.
// Tap a concept to read a simple explanation and where the project uses it.
public class ConceptsActivity extends AppCompatActivity {

    static class Concept {
        String name;     // e.g. Inheritance
        String meaning;  // simple English
        String badge;    // short line shown on the card
        String usage;    // how this project uses it

        Concept(String name, String meaning, String badge, String usage) {
            this.name = name;
            this.meaning = meaning;
            this.badge = badge;
            this.usage = usage;
        }
    }

    private DatabaseHelper db;
    private final List<Concept> concepts = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        db = new DatabaseHelper(this);
        concepts.addAll(findConcepts());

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
        title.setText("OOP Concepts");
        title.setTextSize(28);
        title.setTypeface(null, android.graphics.Typeface.BOLD);
        title.setTextColor(ContextCompat.getColor(this, R.color.primary));
        root.addView(title);

        TextView sub = new TextView(this);
        sub.setTextColor(ContextCompat.getColor(this, R.color.text_primary));
        sub.setPadding(0, (int) (4 * d), 0, (int) (16 * d));
        if (concepts.isEmpty()) {
            sub.setText("No classes yet. Add classes or a template, then come back to see "
                    + "which OOP concepts your project uses.");
        } else {
            sub.setText(concepts.size() + " concepts found in your project. "
                    + "Tap one to see what it means.");
        }
        root.addView(sub);

        RecyclerView rv = new RecyclerView(this);
        rv.setLayoutManager(new LinearLayoutManager(this));
        rv.setAdapter(new ConceptAdapter());
        root.addView(rv, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        setContentView(root);
    }

    // ------------------------------------------------------------------
    // Finding the concepts
    // ------------------------------------------------------------------

    private List<Concept> findConcepts() {
        List<Concept> out = new ArrayList<>();
        List<Project> classes = db.getProjects("classes");
        if (classes.isEmpty()) return out;

        Map<String, Project> byName = new HashMap<>();
        List<String> names = new ArrayList<>();
        for (Project c : classes) {
            names.add(c.getTitle());
            byName.put(c.getTitle().toLowerCase(), c);
        }

        // 1. Class and Object
        out.add(new Concept("Class and Object",
                "A class is a blueprint, like the plan of a house. An object is a real thing "
                        + "made from that blueprint, like one actual house built from the plan.",
                classes.size() + (classes.size() == 1 ? " CLASS" : " CLASSES"),
                "Your project has these classes: " + TextUtils.join(", ", names) + "."));

        // 2. Encapsulation and 3. Constructor (classes that have fields)
        List<String> withFields = new ArrayList<>();
        for (Project c : classes) {
            List<String> f = fieldNames(c);
            if (!f.isEmpty()) {
                withFields.add(c.getTitle() + " (" + TextUtils.join(", ", f) + ")");
            }
        }
        if (!withFields.isEmpty()) {
            out.add(new Concept("Encapsulation",
                    "Keeping data safe inside a class. The data is private, so other code "
                            + "cannot touch it directly. It can only be read or changed through "
                            + "public methods called getters and setters, like a bank counter "
                            + "where you ask the cashier instead of opening the vault.",
                    withFields.size() + (withFields.size() == 1 ? " CLASS" : " CLASSES"),
                    "These classes hold data: " + TextUtils.join("; ", withFields)
                            + ". The generated Java keeps each field private and adds a "
                            + "getter and a setter for it."));

            out.add(new Concept("Constructor",
                    "A special method that runs the moment an object is created. It gives the "
                            + "new object its first values, like filling in a form when you "
                            + "join a library.",
                    withFields.size() + (withFields.size() == 1 ? " CLASS" : " CLASSES"),
                    "The generated Java gives these classes a constructor: "
                            + TextUtils.join("; ", withFields) + "."));
        }

        // 4. Inheritance and 5. Polymorphism (classes with a parent)
        List<String> inheritance = new ArrayList<>();
        List<String> overrides = new ArrayList<>();
        for (Project c : classes) {
            String parent = parentOf(c);
            if (parent == null) continue;
            inheritance.add(c.getTitle() + " extends " + parent);

            Project pp = byName.get(parent.toLowerCase());
            if (pp != null) {
                Set<String> parentMethods = methodNames(pp);
                for (String m : methodNames(c)) {
                    if (parentMethods.contains(m)) {
                        overrides.add(m + " (in " + c.getTitle() + " and " + pp.getTitle() + ")");
                    }
                }
            }
        }
        if (!inheritance.isEmpty()) {
            out.add(new Concept("Inheritance",
                    "A child class gets everything its parent class has, and can add more of "
                            + "its own. Like a child who has the family surname but also has "
                            + "their own skills.",
                    inheritance.size() + (inheritance.size() == 1 ? " LINK" : " LINKS"),
                    TextUtils.join("; ", inheritance) + ". So the child class reuses the "
                            + "parent's fields and methods and only adds what is new."));
        }
        if (!overrides.isEmpty()) {
            out.add(new Concept("Polymorphism",
                    "One method name that behaves differently depending on the object. "
                            + "Like the word \"speak\": a dog barks and a cat meows, but you "
                            + "give both the same command.",
                    overrides.size() + (overrides.size() == 1 ? " METHOD" : " METHODS"),
                    "The same method name is used by a parent and its child: "
                            + TextUtils.join("; ", overrides) + "."));
        }

        // 6. Abstraction (found when a requirement mentions it, e.g. from Reverse)
        List<String> abstraction = new ArrayList<>();
        for (Project r : db.getProjects("requirements")) {
            String text = r.getContent() == null ? "" : r.getContent();
            if (text.contains("(abstraction)")) abstraction.add(r.getTitle());
        }
        if (!abstraction.isEmpty()) {
            out.add(new Concept("Abstraction",
                    "Showing only what is needed and hiding the rest. An interface says what "
                            + "must be done but not how, like a car pedal: you press it to go "
                            + "faster without knowing how the engine works.",
                    abstraction.size() + (abstraction.size() == 1 ? " ITEM" : " ITEMS"),
                    "Found in these requirements: " + TextUtils.join("; ", abstraction) + "."));
        }

        return out;
    }

    // ---- reading the class content (line 1 fields, line 2 methods, line 3 extends) ----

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

    private List<String> fieldNames(Project p) {
        List<String> out = new ArrayList<>();
        String[] lines = linesOf(p);
        if (lines.length == 0) return out;
        for (String f : splitTopLevel(lines[0])) {
            String[] t = f.split("\\s+");
            out.add(t[t.length - 1]);
        }
        return out;
    }

    private Set<String> methodNames(Project p) {
        Set<String> out = new HashSet<>();
        String[] lines = linesOf(p);
        if (lines.length < 2) return out;
        for (String m : splitTopLevel(lines[1])) {
            int open = m.indexOf('(');
            String head = (open >= 0 ? m.substring(0, open) : m).trim();
            if (head.isEmpty()) continue;
            String[] t = head.split("\\s+");
            out.add(t[t.length - 1]);
        }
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

    // ------------------------------------------------------------------
    // List on screen (reuses the item_project card layout)
    // ------------------------------------------------------------------

    private class ConceptAdapter extends RecyclerView.Adapter<ConceptAdapter.Holder> {

        @NonNull
        @Override
        public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View v = LayoutInflater.from(ConceptsActivity.this)
                    .inflate(R.layout.item_project, parent, false);
            return new Holder(v);
        }

        @Override
        public void onBindViewHolder(@NonNull Holder h, int position) {
            Concept c = concepts.get(position);
            h.tvTitle.setText(c.name);
            h.tvType.setText(c.badge);
            h.tvPreview.setText(c.meaning);
            h.btnMore.setVisibility(View.GONE);

            h.itemView.setOnClickListener(v ->
                    new MaterialAlertDialogBuilder(ConceptsActivity.this)
                            .setTitle(c.name)
                            .setMessage("WHAT IT MEANS\n" + c.meaning
                                    + "\n\nIN YOUR PROJECT\n" + c.usage)
                            .setPositiveButton("Got it", null)
                            .show());
        }

        @Override
        public int getItemCount() {
            return concepts.size();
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