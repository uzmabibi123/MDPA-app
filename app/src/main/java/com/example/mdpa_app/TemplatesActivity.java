package com.example.mdpa_app;

import android.graphics.Color;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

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
import java.util.List;

public class TemplatesActivity extends AppCompatActivity {

    static class Template {
        String name, description;
        String[][] requirements; // {title, text}
        String[][] useCases;     // {name, actor}
        String[][] classes;      // {name, fields, methods, parent}

        Template(String name, String description, String[][] requirements,
                 String[][] useCases, String[][] classes) {
            this.name = name;
            this.description = description;
            this.requirements = requirements;
            this.useCases = useCases;
            this.classes = classes;
        }
    }

    private DatabaseHelper db;
    private final List<Template> templates = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        db = new DatabaseHelper(this);
        buildTemplates();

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
        title.setText("Templates");
        title.setTextSize(28);
        title.setTypeface(null, android.graphics.Typeface.BOLD);
        title.setTextColor(ContextCompat.getColor(this, R.color.primary));
        root.addView(title);

        TextView sub = new TextView(this);
        sub.setText("Tap a template to add its requirements, use cases and classes");
        sub.setTextColor(ContextCompat.getColor(this, R.color.text_primary));
        sub.setPadding(0, (int) (4 * d), 0, (int) (16 * d));
        root.addView(sub);

        RecyclerView rv = new RecyclerView(this);
        rv.setLayoutManager(new LinearLayoutManager(this));
        rv.setAdapter(new TemplateAdapter());
        root.addView(rv, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        setContentView(root);
    }

    private void buildTemplates() {
        templates.add(new Template(
                "To-Do App",
                "Simple task manager with categories and due dates",
                new String[][]{
                        {"Add task", "The system shall allow the user to add a new task."},
                        {"Edit task", "The system shall allow the user to edit an existing task."},
                        {"Delete task", "The system shall allow the user to delete a task."},
                        {"Mark complete", "The system shall allow the user to mark a task as done."},
                        {"Set due date", "The system shall let the user set a due date for a task."}
                },
                new String[][]{
                        {"Add Task", "User"},
                        {"Complete Task", "User"},
                        {"Delete Task", "User"},
                        {"Manage Categories", "Admin"}
                },
                new String[][]{
                        {"User", "int id, String name, String email", "login, logout", ""},
                        {"Task", "int id, String title, boolean done, String dueDate", "markDone, reschedule", ""},
                        {"Category", "int id, String name", "", ""}
                }));

        templates.add(new Template(
                "Library System",
                "Books, members, issuing and returning",
                new String[][]{
                        {"Add book", "The system shall allow the librarian to add a new book."},
                        {"Search book", "The system shall allow a member to search books by title or author."},
                        {"Issue book", "The system shall allow the librarian to issue a book to a member."},
                        {"Return book", "The system shall allow the librarian to record a returned book."},
                        {"Calculate fine", "The system shall calculate a fine for late returns."}
                },
                new String[][]{
                        {"Search Book", "Member"},
                        {"Issue Book", "Librarian"},
                        {"Return Book", "Librarian"},
                        {"Pay Fine", "Member"}
                },
                new String[][]{
                        {"Person", "int id, String name", "String getDetails", ""},
                        {"Member", "String membershipNo, int booksIssued", "borrowBook, returnBook", "Person"},
                        {"Librarian", "String employeeId", "issueBook, addBook", "Person"},
                        {"Book", "int id, String title, String author, boolean available", "String getInfo", ""}
                }));

        templates.add(new Template(
                "Student Management",
                "Students, teachers, marks and attendance",
                new String[][]{
                        {"Register student", "The system shall allow the admin to register a new student."},
                        {"Update record", "The system shall allow the admin to update a student record."},
                        {"Record marks", "The system shall allow a teacher to enter marks for a course."},
                        {"Mark attendance", "The system shall allow a teacher to mark daily attendance."},
                        {"Generate result", "The system shall generate a result card for each student."}
                },
                new String[][]{
                        {"Register Student", "Admin"},
                        {"Enter Marks", "Teacher"},
                        {"Mark Attendance", "Teacher"},
                        {"View Result", "Student"}
                },
                new String[][]{
                        {"Person", "int id, String name", "String getDetails", ""},
                        {"Student", "String rollNo, double gpa", "double calculateGpa, String getReport", "Person"},
                        {"Teacher", "String subject", "enterMarks, markAttendance", "Person"},
                        {"Course", "String code, String title, int credits", "", ""}
                }));

        templates.add(new Template(
                "Online Store",
                "Products, cart, orders and payments",
                new String[][]{
                        {"Browse products", "The system shall allow the customer to browse products."},
                        {"Add to cart", "The system shall allow the customer to add products to a cart."},
                        {"Place order", "The system shall allow the customer to place an order."},
                        {"Make payment", "The system shall allow the customer to pay for an order."},
                        {"Track order", "The system shall allow the customer to track order status."}
                },
                new String[][]{
                        {"Browse Products", "Customer"},
                        {"Place Order", "Customer"},
                        {"Make Payment", "Customer"},
                        {"Manage Products", "Admin"}
                },
                new String[][]{
                        {"Customer", "int id, String name, String address", "placeOrder, trackOrder", ""},
                        {"Product", "int id, String name, double price, int stock", "boolean isInStock", ""},
                        {"Order", "int orderId, String status, double total", "double calculateTotal, cancel", ""},
                        {"Payment", "int id, double amount, String method", "boolean process", ""}
                }));
    }

    private boolean alreadyThere(String type, String title) {
        for (Project p : db.getProjects(type)) {
            if (p.getTitle().equalsIgnoreCase(title)) return true;
        }
        return false;
    }

    private void applyTemplate(Template t) {
        int r = 0, u = 0, c = 0;

        for (String[] req : t.requirements) {
            if (!alreadyThere("requirements", req[0])) {
                db.addProject(req[0], "requirements", req[1]);
                r++;
            }
        }

        for (String[] uc : t.useCases) {
            if (!alreadyThere("usecases", uc[0])) {
                db.addProject(uc[0], "usecases", uc[1]);
                u++;
            }
        }

        for (String[] cl : t.classes) {
            if (!alreadyThere("classes", cl[0])) {
                String content = cl[1] + "\n" + cl[2];
                if (!cl[3].isEmpty()) content += "\nextends " + cl[3];
                db.addProject(cl[0], "classes", content);
                c++;
            }
        }

        // the Reverse tab gets a summary of the template too
        boolean rev = false;
        if (!alreadyThere("reverse", t.name)) {
            db.addProject(t.name, "reverse", buildReverseSummary(t));
            rev = true;
        }

        Toast.makeText(this,
                "Added " + r + " requirements, " + u + " use cases, " + c + " classes"
                        + (rev ? " and a Reverse entry" : ""),
                Toast.LENGTH_LONG).show();
    }

    // same style as the summary the Reverse screen saves
    private String buildReverseSummary(Template t) {
        List<String> names = new ArrayList<>();
        for (String[] cl : t.classes) names.add(cl[0]);

        StringBuilder sb = new StringBuilder();
        sb.append("Classes found (").append(names.size()).append("): ")
                .append(TextUtils.join(", ", names)).append("\n\n");

        sb.append("REQUIREMENTS (").append(t.requirements.length).append(")\n");
        for (int i = 0; i < t.requirements.length; i++) {
            sb.append(i + 1).append(". ").append(t.requirements[i][1]).append("\n");
        }

        sb.append("\nUSE CASES (").append(t.useCases.length).append(")\n");
        for (String[] uc : t.useCases) {
            sb.append("- ").append(uc[0]).append("  [actor: ").append(uc[1]).append("]\n");
        }

        sb.append("\nCLASS DIAGRAM\n");
        for (String[] cl : t.classes) {
            sb.append("- ").append(cl[0]);
            if (!cl[3].isEmpty()) sb.append(" extends ").append(cl[3]);
            sb.append(" (").append(countItems(cl[1])).append(" fields, ")
                    .append(countItems(cl[2])).append(" methods)\n");
        }
        return sb.toString().trim();
    }

    private int countItems(String list) {
        return list.trim().isEmpty() ? 0 : list.split(",").length;
    }

    // Reuses the item_project card layout that already exists
    private class TemplateAdapter extends RecyclerView.Adapter<TemplateAdapter.Holder> {

        @NonNull
        @Override
        public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View v = LayoutInflater.from(TemplatesActivity.this)
                    .inflate(R.layout.item_project, parent, false);
            return new Holder(v);
        }

        @Override
        public void onBindViewHolder(@NonNull Holder h, int position) {
            Template t = templates.get(position);
            h.tvTitle.setText(t.name);
            h.tvType.setText(t.requirements.length + " REQUIREMENTS  |  "
                    + t.useCases.length + " USE CASES  |  "
                    + t.classes.length + " CLASSES");
            h.tvPreview.setText(t.description);
            h.btnMore.setVisibility(View.GONE);

            h.itemView.setOnClickListener(v ->
                    new MaterialAlertDialogBuilder(TemplatesActivity.this)
                            .setTitle(t.name)
                            .setMessage("Add this template's requirements, use cases and classes to your project?")
                            .setPositiveButton("Add", (d, w) -> applyTemplate(t))
                            .setNegativeButton("Cancel", null)
                            .show());
        }

        @Override
        public int getItemCount() {
            return templates.size();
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