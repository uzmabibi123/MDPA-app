package com.example.mdpa_app;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.PopupMenu;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

public class ProjectAdapter extends RecyclerView.Adapter<ProjectAdapter.ViewHolder> {

    public interface OnItemAction {
        void onView(Project p);
        void onEdit(Project p);
        void onDelete(Project p);
        void onShare(Project p);
    }

    private final Context context;
    private List<Project> projects = new ArrayList<>();
    private final OnItemAction listener;

    public ProjectAdapter(Context context, OnItemAction listener) {
        this.context = context;
        this.listener = listener;
    }

    public void setData(List<Project> list) {
        this.projects = list;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(context).inflate(R.layout.item_project, parent, false);
        return new ViewHolder(v);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Project p = projects.get(position);

        holder.tvTitle.setText(p.getTitle());
        holder.tvType.setText(p.getType().toUpperCase());
        holder.tvPreview.setText(p.getContent());

        holder.itemView.setOnClickListener(v -> listener.onView(p));

        // Popup menu (three dots)
        holder.btnMore.setOnClickListener(v -> {
            PopupMenu popup = new PopupMenu(context, v);
            popup.getMenu().add("View");
            popup.getMenu().add("Share");
            popup.setOnMenuItemClickListener(item -> {
                String title = item.getTitle().toString();
                if (title.equals("View")) {
                    listener.onView(p);
                } else if (title.equals("Share")) {
                    listener.onShare(p);
                }
                return true;
            });
            popup.show();
        });

        // Context menu (long press)
        holder.itemView.setOnCreateContextMenuListener((menu, v, info) -> {
            menu.setHeaderTitle(p.getTitle());
            menu.add("Edit").setOnMenuItemClickListener(i -> {
                listener.onEdit(p);
                return true;
            });
            menu.add("Delete").setOnMenuItemClickListener(i -> {
                listener.onDelete(p);
                return true;
            });
        });
    }

    @Override
    public int getItemCount() {
        return projects.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        TextView tvTitle, tvType, tvPreview;
        ImageButton btnMore;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            tvTitle = itemView.findViewById(R.id.tvTitle);
            tvType = itemView.findViewById(R.id.tvType);
            tvPreview = itemView.findViewById(R.id.tvPreview);
            btnMore = itemView.findViewById(R.id.btnMore);
        }
    }
}