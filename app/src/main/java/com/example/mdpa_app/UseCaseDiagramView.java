package com.example.mdpa_app;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.View;

import androidx.core.content.ContextCompat;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class UseCaseDiagramView extends View {

    private List<Project> items = new ArrayList<>();
    private float d = 1f;
    private float rowH;

    private Paint linePaint, boundaryPaint, ovalFill, textPaint, actorText, hintText;

    public UseCaseDiagramView(Context context) {
        super(context);
        init(context);
    }

    public UseCaseDiagramView(Context context, AttributeSet attrs) {
        super(context, attrs);
        init(context);
    }

    private void init(Context c) {
        d = getResources().getDisplayMetrics().density;
        rowH = 84 * d;

        int primary = ContextCompat.getColor(c, R.color.primary);
        int accent = ContextCompat.getColor(c, R.color.accent);
        int card = ContextCompat.getColor(c, R.color.card_bg);
        int text = ContextCompat.getColor(c, R.color.text_primary);

        linePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        linePaint.setColor(primary);
        linePaint.setStyle(Paint.Style.STROKE);
        linePaint.setStrokeWidth(2 * d);

        boundaryPaint = new Paint(linePaint);
        boundaryPaint.setColor(accent);
        boundaryPaint.setStrokeWidth(2.5f * d);

        ovalFill = new Paint(Paint.ANTI_ALIAS_FLAG);
        ovalFill.setColor(card);
        ovalFill.setStyle(Paint.Style.FILL);

        textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        textPaint.setColor(text);
        textPaint.setTextSize(13 * d);
        textPaint.setTextAlign(Paint.Align.CENTER);

        actorText = new Paint(textPaint);
        actorText.setFakeBoldText(true);

        hintText = new Paint(textPaint);
    }

    public void setData(List<Project> list) {
        items = list;
        requestLayout();
        invalidate();
    }

    @Override
    protected void onMeasure(int widthSpec, int heightSpec) {
        int rows = Math.max(items.size(), 1);
        int height = (int) (rowH * rows + 84 * d);
        setMeasuredDimension(MeasureSpec.getSize(widthSpec), height);
    }

    private String actorOf(Project p) {
        String c = p.getContent() == null ? "" : p.getContent().trim();
        if (c.isEmpty()) return "User";
        int nl = c.indexOf('\n');
        return nl > 0 ? c.substring(0, nl).trim() : c;
    }

    private float average(List<Float> list) {
        float sum = 0;
        for (float f : list) sum += f;
        return sum / list.size();
    }

    private String fit(String s, float maxW, Paint p) {
        if (p.measureText(s) <= maxW) return s;
        while (s.length() > 1 && p.measureText(s + "...") > maxW) {
            s = s.substring(0, s.length() - 1);
        }
        return s + "...";
    }

    private void drawActor(Canvas canvas, float x, float y, String name, float maxW) {
        canvas.drawCircle(x, y - 30 * d, 9 * d, linePaint);
        canvas.drawLine(x, y - 21 * d, x, y + 8 * d, linePaint);
        canvas.drawLine(x - 14 * d, y - 12 * d, x + 14 * d, y - 12 * d, linePaint);
        canvas.drawLine(x, y + 8 * d, x - 12 * d, y + 30 * d, linePaint);
        canvas.drawLine(x, y + 8 * d, x + 12 * d, y + 30 * d, linePaint);
        canvas.drawText(fit(name, maxW, actorText), x, y + 48 * d, actorText);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float w = getWidth();

        if (items.isEmpty()) {
            canvas.drawText("Add use cases to see the diagram", w / 2f, 80 * d, hintText);
            return;
        }

        float boxLeft = w * 0.40f;
        float boxRight = w - 12 * d;
        float boxTop = 12 * d;
        float boxBottom = getHeight() - 12 * d;

        canvas.drawRoundRect(new RectF(boxLeft, boxTop, boxRight, boxBottom),
                16 * d, 16 * d, boundaryPaint);
        canvas.drawText("System", (boxLeft + boxRight) / 2f, boxTop + 24 * d, actorText);

        float firstY = boxTop + 36 * d;
        float ovalL = boxLeft + 12 * d;
        float ovalR = boxRight - 12 * d;

        Map<String, List<Float>> actors = new LinkedHashMap<>();
        float[] cys = new float[items.size()];

        for (int i = 0; i < items.size(); i++) {
            cys[i] = firstY + rowH * (i + 0.5f);
            String a = actorOf(items.get(i));
            List<Float> l = actors.get(a);
            if (l == null) {
                l = new ArrayList<>();
                actors.put(a, l);
            }
            l.add(cys[i]);
        }

        float ax = w * 0.13f;

        // lines actor -> use case
        for (int i = 0; i < items.size(); i++) {
            float ay = average(actors.get(actorOf(items.get(i))));
            canvas.drawLine(ax, ay, ovalL, cys[i], linePaint);
        }

        // use case ovals
        for (int i = 0; i < items.size(); i++) {
            RectF r = new RectF(ovalL, cys[i] - 26 * d, ovalR, cys[i] + 26 * d);
            canvas.drawOval(r, ovalFill);
            canvas.drawOval(r, linePaint);
            String title = fit(items.get(i).getTitle(), r.width() - 24 * d, textPaint);
            canvas.drawText(title, r.centerX(), cys[i] + 5 * d, textPaint);
        }

        // actors
        for (Map.Entry<String, List<Float>> e : actors.entrySet()) {
            drawActor(canvas, ax, average(e.getValue()), e.getKey(), w * 0.26f);
        }
    }
}