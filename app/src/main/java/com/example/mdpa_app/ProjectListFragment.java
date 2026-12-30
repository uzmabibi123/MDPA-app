package com.example.mdpa_app;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import java.util.List;

public class ProjectListFragment extends Fragment implements ProjectAdapter.OnItemAction {

    private static final String ARG_TYPE = "type";

    private String type;
    private DatabaseHelper db;
    private ProjectAdapter adapter;
    private TextView tvEmpty;

    public static ProjectListFragment newInstance(String type) {
        ProjectListFragment f = new ProjectListFragment();
        Bundle b = new Bundle();
        b.putString(ARG_TYPE, type);
        f.setArguments(b);
        return f;
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Bundle args = getArguments();
        type = args != null ? args.getString(ARG_TYPE, "requirements") : "requirements";
        db = new DatabaseHelper(requireContext());
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        View v = inflater.inflate(R.layout.fragment_project_list, container, false);

        RecyclerView rv = v.findViewById(R.id.rvProjects);
        tvEmpty = v.findViewById(R.id.tvEmpty);
        FloatingActionButton fab = v.findViewById(R.id.fabAdd);

        adapter = new ProjectAdapter(requireContext(), this);
        rv.setLayoutManager(new LinearLayoutManager(requireContext()));
        rv.setAdapter(adapter);

        fab.setOnClickListener(x -> showProjectDialog(null));
        return v;
    }

    @Override
    public void onResume() {
        super.onResume();
        loadData();
    }

    private void loadData() {
        List<Project> list = db.getProjects(type);
        adapter.setData(list);
        tvEmpty.setVisibility(list.isEmpty() ? View.VISIBLE : View.GONE);
    }

    // Called from the options menu in HomeActivity
    public void addProject() {
        showProjectDialog(null);
    }

    private void showProjectDialog(Project existing) {
        View view = LayoutInflater.from(requireContext()).inflate(R.layout.dialog_project, null);
        TextInputLayout tilTitle = view.findViewById(R.id.tilDialogTitle);
        TextInputEditText etTitle = view.findViewById(R.id.etDialogTitle);
        TextInputEditText etContent = view.findViewById(R.id.etDialogContent);

        if (existing != null) {
            etTitle.setText(existing.getTitle());
            etContent.setText(existing.getContent());
        }

        AlertDialog dialog = new MaterialAlertDialogBuilder(requireContext())
                .setTitle(existing == null ? "New item" : "Edit item")
                .setView(view)
                .setPositiveButton("Save", null)
                .setNegativeButton("Cancel", null)
                .create();

        dialog.setOnShowListener(d ->
                dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(b -> {
                    String title = etTitle.getText().toString().trim();
                    String content = etContent.getText().toString().trim();

                    tilTitle.setError(null);
                    if (title.isEmpty()) {
                        tilTitle.setError("Enter a title");
                        return;
                    }

                    if (existing == null) {
                        db.addProject(title, type, content);
                        Toast.makeText(requireContext(), "Saved", Toast.LENGTH_SHORT).show();
                    } else {
                        db.updateProject(existing.getId(), title, content);
                        Toast.makeText(requireContext(), "Updated", Toast.LENGTH_SHORT).show();
                    }
                    loadData();
                    dialog.dismiss();
                }));

        dialog.show();
    }

    @Override
    public void onView(Project p) {
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(p.getTitle())
                .setMessage(p.getContent())
                .setPositiveButton("Close", null)
                .show();
    }

    @Override
    public void onEdit(Project p) {
        showProjectDialog(p);
    }

    @Override
    public void onDelete(Project p) {
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle("Delete")
                .setMessage("Delete \"" + p.getTitle() + "\"?")
                .setPositiveButton("Delete", (d, w) -> {
                    db.deleteProject(p.getId());
                    loadData();
                    Toast.makeText(requireContext(), "Deleted", Toast.LENGTH_SHORT).show();
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    @Override
    public void onShare(Project p) {
        Intent send = new Intent(Intent.ACTION_SEND);
        send.setType("text/plain");
        send.putExtra(Intent.EXTRA_SUBJECT, p.getTitle());
        send.putExtra(Intent.EXTRA_TEXT, p.getTitle() + "\n\n" + p.getContent());
        startActivity(Intent.createChooser(send, "Share via"));
    }
}