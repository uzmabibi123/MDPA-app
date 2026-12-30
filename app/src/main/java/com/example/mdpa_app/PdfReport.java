package com.example.mdpa_app;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.graphics.pdf.PdfDocument;

import java.io.IOException;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.List;

// A very small PDF writer: headings, text and code lines on A4 pages.
// It starts a new page by itself when the page is full.
class PdfReport {

    private static final int PAGE_W = 595;   // A4 in points
    private static final int PAGE_H = 842;
    private static final int MARGIN = 40;

    private final PdfDocument doc = new PdfDocument();
    private PdfDocument.Page page;
    private Canvas canvas;
    private int pageNo = 0;
    private float y;

    private final Paint titlePaint = paint(24, Typeface.DEFAULT_BOLD, 0xFF14181F);
    private final Paint headingPaint = paint(15, Typeface.DEFAULT_BOLD, 0xFF1F3A6E);
    private final Paint boldPaint = paint(11, Typeface.DEFAULT_BOLD, 0xFF1C2430);
    private final Paint bodyPaint = paint(11, Typeface.DEFAULT, 0xFF1C2430);
    private final Paint softPaint = paint(10, Typeface.DEFAULT, 0xFF5A6675);
    private final Paint codePaint = paint(9, Typeface.MONOSPACE, 0xFF1C2430);
    private final Paint footPaint = paint(9, Typeface.DEFAULT, 0xFF8A94A0);

    private static Paint paint(float size, Typeface face, int color) {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setTextSize(size);
        p.setTypeface(face);
        p.setColor(color);
        return p;
    }

    PdfReport() {
        newPage();
    }

    void title(String text) {
        write(text, titlePaint, 6);
    }

    void subtitle(String text) {
        write(text, softPaint, 14);
    }

    void heading(String text) {
        space(10);
        write(text, headingPaint, 6);
    }

    void bold(String text) {
        write(text, boldPaint, 2);
    }

    void text(String text) {
        write(text, bodyPaint, 6);
    }

    void code(String text) {
        write(text, codePaint, 8);
    }

    void space(float height) {
        if (y + height > PAGE_H - MARGIN) newPage();
        else y += height;
    }

    void writeTo(OutputStream out) throws IOException {
        if (page != null) finishPage();
        doc.writeTo(out);
        doc.close();
    }

    // ------------------------------------------------------------------

    private void write(String text, Paint p, float gapAfter) {
        float lineHeight = p.getTextSize() * 1.35f;
        float maxWidth = PAGE_W - 2 * MARGIN;

        for (String paragraph : text.split("\n", -1)) {
            for (String line : wrap(paragraph, p, maxWidth)) {
                if (y + lineHeight > PAGE_H - MARGIN) newPage();
                y += lineHeight;
                canvas.drawText(line, MARGIN, y, p);
            }
        }
        y += gapAfter;
    }

    // cuts one line of text into lines that fit the page width
    private List<String> wrap(String text, Paint p, float maxWidth) {
        List<String> lines = new ArrayList<>();
        if (text.isEmpty()) {
            lines.add("");
            return lines;
        }

        StringBuilder cur = new StringBuilder();
        for (String word : text.split(" ", -1)) {
            String tryLine = cur.length() == 0 ? word : cur + " " + word;
            if (p.measureText(tryLine) <= maxWidth) {
                cur.setLength(0);
                cur.append(tryLine);
                continue;
            }
            if (cur.length() > 0) {
                lines.add(cur.toString());
                cur.setLength(0);
            }
            // a very long word is broken by letters
            String rest = word;
            while (p.measureText(rest) > maxWidth) {
                int cut = p.breakText(rest, true, maxWidth, null);
                if (cut <= 0) break;
                lines.add(rest.substring(0, cut));
                rest = rest.substring(cut);
            }
            cur.append(rest);
        }
        lines.add(cur.toString());
        return lines;
    }

    private void newPage() {
        if (page != null) finishPage();
        pageNo++;
        page = doc.startPage(new PdfDocument.PageInfo.Builder(PAGE_W, PAGE_H, pageNo).create());
        canvas = page.getCanvas();
        y = MARGIN;
    }

    private void finishPage() {
        canvas.drawText("MDPA project report  -  page " + pageNo, MARGIN, PAGE_H - 20, footPaint);
        doc.finishPage(page);
        page = null;
    }
}