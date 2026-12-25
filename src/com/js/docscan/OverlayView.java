package com.js.docscan;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.view.View;

/** Live document-edge overlay drawn on top of the camera preview.
 *  The quad is stored normalized (0..1) in upright preview coordinates;
 *  this view is sized exactly to the aspect-fit preview area, so mapping
 *  is a plain scale by view width/height. */
public class OverlayView extends View {
    private float[] quadNorm; // TL,TR,BR,BL normalized, or null = hidden
    private int alpha = 255;
    private final Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint linePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint dotPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint dotInnerPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    public OverlayView(Context c) {
        super(c);
        fillPaint.setColor(Color.rgb(0, 200, 120));
        fillPaint.setStyle(Paint.Style.FILL);
        linePaint.setColor(Color.rgb(0, 220, 130));
        linePaint.setStyle(Paint.Style.STROKE);
        linePaint.setStrokeWidth(5f);
        linePaint.setStrokeJoin(Paint.Join.ROUND);
        dotPaint.setColor(Color.rgb(0, 220, 130));
        dotPaint.setStyle(Paint.Style.FILL);
        dotInnerPaint.setColor(Color.WHITE);
        dotInnerPaint.setStyle(Paint.Style.FILL);
        setClickable(false);
        setFocusable(false);
    }

    /** q: normalized quad clone or null to hide. a: 0..255 opacity. */
    public void setQuad(float[] q, int a) {
        quadNorm = q;
        alpha = a;
        invalidate();
    }

    @Override protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        if (quadNorm == null || getWidth() == 0) return;
        float w = getWidth(), h = getHeight();
        Path path = new Path();
        for (int i = 0; i < 4; i++) {
            float x = quadNorm[i * 2] * w, y = quadNorm[i * 2 + 1] * h;
            if (i == 0) path.moveTo(x, y); else path.lineTo(x, y);
        }
        path.close();
        fillPaint.setAlpha(alpha / 6);
        canvas.drawPath(path, fillPaint);
        linePaint.setAlpha(alpha);
        canvas.drawPath(path, linePaint);
        dotPaint.setAlpha(alpha);
        dotInnerPaint.setAlpha(alpha);
        for (int i = 0; i < 4; i++) {
            float x = quadNorm[i * 2] * w, y = quadNorm[i * 2 + 1] * h;
            canvas.drawCircle(x, y, 16f, dotPaint);
            canvas.drawCircle(x, y, 7f, dotInnerPaint);
        }
    }
}
