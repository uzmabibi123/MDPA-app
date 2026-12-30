package com.example.mdpa_app;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.util.AttributeSet;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;

import java.util.ArrayList;
import java.util.List;

public class ClassDiagramView extends View {

    private static class Box {
        String name;
        List<String> fields = new ArrayList<>();
        List<String> methods = new ArrayList<>();
        String parent;
        float x, y, w, h;
    }

    private final List<Box> boxes = new ArrayList<>();
    private float d = 1f;
    private float lineH;
    private Paint fillPaint, headerPaint, strokePaint, headerText, textPaint, hintText, arrowFill;

    public ClassDiagramView(Context context) {
        super(context);
        init(context);
    }

    public ClassDiagramView(Context context, AttributeSet attrs) {
        super(context, attrs);
        init(context);
    }

    private void init(Context c) {
        d = getResources().getDisplayMetrics().density;
        lineH = 18 * d;

        int primary = ContextCompat.getColor(c, R.color.primary);
        int card = ContextCompat.getColor(c, R.color.card_bg);
        int text = ContextCompat.getColor(c, R.color.text_primary);
        int white = ContextCompat.getColor(c, R.color.white);

        fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        fillPaint.setColor(card);
        fillPaint.setStyle(Paint.Style.FILL);

        arrowFill = new Paint(fillPaint);

        headerPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        headerPaint.setColor(primary);
        headerPaint.setStyle(Paint.Style.FILL);

        strokePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        strokePaint.setColor(primary);
        strokePaint.setStyle(Paint.Style.STROKE);
        strokePaint.setStrokeWidth(2 * d);

        headerText = new Paint(Paint.ANTI_ALIAS_FLAG);
        headerText.setColor(white);
        headerText.setTextSize(14 * d);
        headerText.setFakeBoldText(true);
        headerText.setTextAlign(Paint.Align.CENTER);

        textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        textPaint.setColor(text);
        textPaint.setTextSize(12 * d);

        hintText = new Paint(textPaint);
        hintText.setTextSize(13 * d);
        hintText.setTextAlign(Paint.Align.CENTER);
    }

    // content format:
    // line 1: fields separated by commas
    // line 2: methods separated by commas
    // line 3 (optional): extends ParentClass
    public void setData(List<Project> list) {
        boxes.clear();
        for (Project p : list) {
            Box b = new Box();
            b.name = p.getTitle();
            String content = p.getContent() == null ? "" : p.getContent();
            String[] lines = content.split("\n");
            if (lines.length > 0) b.fields = splitList(lines[0]);
            if (lines.length > 1) b.methods = splitList(lines[1]);
            if (lines.length > 2) {
                String l = lines[2].trim();
                if (l.toLowerCase().startsWith("extends")) {
                    b.parent = l.substring(7).trim();
                }
            }
            boxes.add(b);
        }
        requestLayout();
        invalidate();
    }

    // splits on commas, but not commas inside ( ) or < >
    private List<String> splitList(String s) {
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

    private float boxHeight(Box b) {
        int f = Math.max(b.fields.size(), 1);
        int m = Math.max(b.methods.size(), 1);
        return 32 * d + f * lineH + 10 * d + m * lineH + 10 * d;
    }

    private float layoutBoxes(int width) {
        float gap = 16 * d;
        float bw = (width - 3 * gap) / 2f;
        float y = gap;

        for (int i = 0; i < boxes.size(); i += 2) {
            float rowH = 0;
            for (int j = i; j < Math.min(i + 2, boxes.size()); j++) {
                Box b = boxes.get(j);
                b.w = bw;
                b.x = gap + (j - i) * (bw + gap);
                b.y = y;
                b.h = boxHeight(b);
                rowH = Math.max(rowH, b.h);
            }
            y += rowH + gap * 1.8f;
        }
        return Math.max(y, 200 * d);
    }

    @Override
    protected void onMeasure(int widthSpec, int heightSpec) {
        int width = MeasureSpec.getSize(widthSpec);
        float total = layoutBoxes(width);
        setMeasuredDimension(width, (int) total);
    }

    private String fit(String s, float maxW, Paint p) {
        if (p.measureText(s) <= maxW) return s;
        while (s.length() > 1 && p.measureText(s + "...") > maxW) {
            s = s.substring(0, s.length() - 1);
        }
        return s + "...";
    }

    private Box findBox(String name) {
        for (Box b : boxes) {
            if (b.name.equalsIgnoreCase(name)) return b;
        }
        return null;
    }

    private void arrow(Canvas c, float x1, float y1, float x2, float y2) {
        c.drawLine(x1, y1, x2, y2, strokePaint);
        double ang = Math.atan2(y2 - y1, x2 - x1);
        float s = 12 * d;
        Path p = new Path();
        p.moveTo(x2, y2);
        p.lineTo((float) (x2 - s * Math.cos(ang - Math.PI / 6)),
                (float) (y2 - s * Math.sin(ang - Math.PI / 6)));
        p.lineTo((float) (x2 - s * Math.cos(ang + Math.PI / 6)),
                (float) (y2 - s * Math.sin(ang + Math.PI / 6)));
        p.close();
        c.drawPath(p, arrowFill);
        c.drawPath(p, strokePaint);
    }

    private void drawInheritance(Canvas canvas, Box child, Box parent) {
        boolean sameRow = Math.abs(child.y - parent.y) < 1f;
        if (sameRow) {
            float cy = child.y + child.h / 2f;
            float py = parent.y + parent.h / 2f;
            if (child.x > parent.x) {
                arrow(canvas, child.x, cy, parent.x + parent.w, py);
            } else {
                arrow(canvas, child.x + child.w, cy, parent.x, py);
            }
        } else if (parent.y > child.y) {
            arrow(canvas, child.x + child.w / 2f, child.y + child.h,
                    parent.x + parent.w / 2f, parent.y);
        } else {
            arrow(canvas, child.x + child.w / 2f, child.y,
                    parent.x + parent.w / 2f, parent.y + parent.h);
        }
    }

    @Override
    protected void onDraw(@NonNull Canvas canvas) {
        super.onDraw(canvas);

        if (boxes.isEmpty()) {
            canvas.drawText("Add classes to see the diagram", getWidth() / 2f, 80 * d, hintText);
            return;
        }

        // inheritance arrows
        for (Box b : boxes) {
            if (b.parent != null) {
                Box p = findBox(b.parent);
                if (p != null && p != b) drawInheritance(canvas, b, p);
            }
        }

        // class boxes
        for (Box b : boxes) {
            canvas.drawRect(b.x, b.y, b.x + b.w, b.y + b.h, fillPaint);
            canvas.drawRect(b.x, b.y, b.x + b.w, b.y + 32 * d, headerPaint);
            canvas.drawRect(b.x, b.y, b.x + b.w, b.y + b.h, strokePaint);

            canvas.drawText(fit(b.name, b.w - 12 * d, headerText),
                    b.x + b.w / 2f, b.y + 21 * d, headerText);

            float maxW = b.w - 16 * d;
            float ty = b.y + 32 * d + lineH - 4 * d;
            for (String f : b.fields) {
                canvas.drawText(fit("- " + f, maxW, textPaint), b.x + 8 * d, ty, textPaint);
                ty += lineH;
            }

            float divY = b.y + 32 * d + Math.max(b.fields.size(), 1) * lineH + 5 * d;
            canvas.drawLine(b.x, divY, b.x + b.w, divY, strokePaint);

            ty = divY + lineH - 2 * d;
            for (String m : b.methods) {
                String shown = m.contains("(") ? m : m + "()";
                canvas.drawText(fit("+ " + shown, maxW, textPaint), b.x + 8 * d, ty, textPaint);
                ty += lineH;
            }
        }
    }
}