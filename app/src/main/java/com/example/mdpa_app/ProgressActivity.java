package com.example.mdpa_app;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.material.card.MaterialCardView;

public class ProgressActivity extends AppCompatActivity {

    private static final int GOAL = 5; // items needed per module for 100%
    private static final int PLUM = 0xFF5B8DEF;   // blue
    private static final int GOLD = 0xFF3FB6A8;   // teal

    private DatabaseHelper db;
    private LinearLayout root;
    private float d;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        db = new DatabaseHelper(this);
        d = getResources().getDisplayMetrics().density;

        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(ContextCompat.getColor(this, R.color.background));

        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        scroll.addView(root, new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        setContentView(scroll);
    }

    @Override
    protected void onResume() {
        super.onResume();
        render();
    }

    private void render() {
        root.removeAllViews();

        int req = db.getProjects("requirements").size();
        int uc = db.getProjects("usecases").size();
        int cls = db.getProjects("classes").size();
        int rev = db.getProjects("reverse").size();

        int done = Math.min(req, GOAL) + Math.min(uc, GOAL)
                + Math.min(cls, GOAL) + Math.min(rev, GOAL);
        int overall = done * 100 / (GOAL * 4);

        buildHeader(overall);

        addModule("Requirements", req, android.R.drawable.ic_menu_edit, PLUM);
        addModule("Use Cases", uc, android.R.drawable.ic_menu_share, GOLD);
        addModule("Classes", cls, android.R.drawable.ic_menu_sort_by_size, PLUM);
        addModule("Reverse Engineered", rev, android.R.drawable.ic_menu_revert, GOLD);

        View space = new View(this);
        root.addView(space, new LinearLayout.LayoutParams(1, (int) (48 * d)));
    }

    // ---------- header ----------

    private void buildHeader(int overall) {
        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.VERTICAL);
        header.setGravity(Gravity.CENTER_HORIZONTAL);

        GradientDrawable bg = new GradientDrawable(
                GradientDrawable.Orientation.TL_BR, new int[]{PLUM, 0xFF1F3A6E});
        float r = 32 * d;
        bg.setCornerRadii(new float[]{0, 0, 0, 0, r, r, r, r});
        header.setBackground(bg);

        int side = (int) (24 * d);
        header.setPadding(side, (int) (48 * d), side, (int) (32 * d));

        ViewCompat.setOnApplyWindowInsetsListener(header, (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(side, bars.top + (int) (28 * d), side, (int) (32 * d));
            return insets;
        });

        TextView title = new TextView(this);
        title.setText("Your Progress");
        title.setTextSize(26);
        title.setTypeface(null, Typeface.BOLD);
        title.setTextColor(Color.WHITE);
        header.addView(title);

        TextView sub = new TextView(this);
        sub.setText(message(overall));
        sub.setTextSize(14);
        sub.setTextColor(Color.parseColor("#E3EDF5"));
        LinearLayout.LayoutParams sp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        sp.topMargin = (int) (4 * d);
        header.addView(sub, sp);

        RingView ring = new RingView(this, d);
        LinearLayout.LayoutParams rp = new LinearLayout.LayoutParams(
                (int) (170 * d), (int) (170 * d));
        rp.topMargin = (int) (24 * d);
        header.addView(ring, rp);
        ring.setTarget(overall);

        TextView goal = new TextView(this);
        goal.setText("Goal: " + GOAL + " items in each module");
        goal.setTextSize(12);
        goal.setTextColor(Color.parseColor("#E3EDF5"));
        LinearLayout.LayoutParams gp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        gp.topMargin = (int) (18 * d);
        header.addView(goal, gp);

        root.addView(header, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        ViewCompat.requestApplyInsets(header);
    }

    private String message(int pct) {
        if (pct == 0) return "Start by adding a template";
        if (pct < 50) return "Good start, keep building";
        if (pct < 100) return "Great work, almost there";
        return "Excellent, every goal is complete";
    }

    // ---------- module card ----------

    private void addModule(String name, int count, int iconRes, int color) {
        int pct = Math.min(count, GOAL) * 100 / GOAL;
        int side = (int) (20 * d);

        MaterialCardView card = new MaterialCardView(this);
        card.setCardBackgroundColor(ContextCompat.getColor(this, R.color.card_bg));
        card.setRadius(24 * d);
        card.setCardElevation(6 * d);

        LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        cp.setMargins(side, (int) (16 * d), side, 0);
        card.setLayoutParams(cp);

        LinearLayout inner = new LinearLayout(this);
        inner.setOrientation(LinearLayout.VERTICAL);
        int p = (int) (18 * d);
        inner.setPadding(p, p, p, p);
        card.addView(inner);

        // top row: icon, name + count, percent
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);

        ImageView icon = new ImageView(this);
        GradientDrawable circle = new GradientDrawable();
        circle.setShape(GradientDrawable.OVAL);
        circle.setColor(color);
        icon.setBackground(circle);
        icon.setImageResource(iconRes);
        icon.setColorFilter(Color.WHITE);
        int ip = (int) (12 * d);
        icon.setPadding(ip, ip, ip, ip);
        row.addView(icon, new LinearLayout.LayoutParams((int) (48 * d), (int) (48 * d)));

        LinearLayout texts = new LinearLayout(this);
        texts.setOrientation(LinearLayout.VERTICAL);

        TextView tvName = new TextView(this);
        tvName.setText(name);
        tvName.setTextSize(17);
        tvName.setTypeface(null, Typeface.BOLD);
        tvName.setTextColor(ContextCompat.getColor(this, R.color.primary));
        texts.addView(tvName);

        TextView tvCount = new TextView(this);
        tvCount.setText(count + (count == 1 ? " item saved" : " items saved"));
        tvCount.setTextSize(13);
        tvCount.setTextColor(ContextCompat.getColor(this, R.color.text_primary));
        texts.addView(tvCount);

        LinearLayout.LayoutParams tp = new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        tp.leftMargin = (int) (14 * d);
        row.addView(texts, tp);

        TextView tvPct = new TextView(this);
        tvPct.setText(pct + "%");
        tvPct.setTextSize(20);
        tvPct.setTypeface(null, Typeface.BOLD);
        tvPct.setTextColor(color == GOLD
                ? ContextCompat.getColor(this, R.color.accent)
                : ContextCompat.getColor(this, R.color.primary));
        row.addView(tvPct);

        inner.addView(row);

        // rounded bar
        LinearLayout track = new LinearLayout(this);
        track.setWeightSum(100);
        GradientDrawable tb = new GradientDrawable();
        tb.setCornerRadius(10 * d);
        tb.setColor(ContextCompat.getColor(this, R.color.background));
        track.setBackground(tb);

        View fill = new View(this);
        GradientDrawable fb = new GradientDrawable();
        fb.setCornerRadius(10 * d);
        fb.setColor(color);
        fill.setBackground(fb);
        track.addView(fill, new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.MATCH_PARENT, pct));

        LinearLayout.LayoutParams bp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, (int) (10 * d));
        bp.topMargin = (int) (16 * d);
        inner.addView(track, bp);

        root.addView(card);
    }

    // ---------- circular ring ----------

    private static class RingView extends View {

        private final Paint track = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint arc = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint big = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint small = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final float density;
        private float shown = 0f;

        RingView(Context context, float density) {
            super(context);
            this.density = density;

            track.setStyle(Paint.Style.STROKE);
            track.setStrokeWidth(14 * density);
            track.setColor(0x33FFFFFF);

            arc.setStyle(Paint.Style.STROKE);
            arc.setStrokeWidth(14 * density);
            arc.setStrokeCap(Paint.Cap.ROUND);
            arc.setColor(GOLD);

            big.setColor(Color.WHITE);
            big.setTextSize(40 * density);
            big.setTextAlign(Paint.Align.CENTER);
            big.setFakeBoldText(true);

            small.setColor(Color.parseColor("#E3EDF5"));
            small.setTextSize(13 * density);
            small.setTextAlign(Paint.Align.CENTER);
        }

        void setTarget(int percent) {
            ValueAnimator a = ValueAnimator.ofFloat(0f, percent);
            a.setDuration(900);
            a.addUpdateListener(an -> {
                shown = (float) an.getAnimatedValue();
                invalidate();
            });
            a.start();
        }

        @Override
        protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            float stroke = 14 * density;
            RectF rect = new RectF(stroke, stroke, getWidth() - stroke, getHeight() - stroke);

            canvas.drawArc(rect, 0, 360, false, track);
            canvas.drawArc(rect, -90, 360f * shown / 100f, false, arc);

            float cx = getWidth() / 2f;
            float cy = getHeight() / 2f;
            canvas.drawText((int) shown + "%", cx, cy + 10 * density, big);
            canvas.drawText("complete", cx, cy + 32 * density, small);
        }
    }
}