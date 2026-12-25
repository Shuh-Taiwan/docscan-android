package com.js.docscan;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.view.MotionEvent;
import android.view.View;

/** Shows the photo fit-to-view with 4 draggable corner handles.
 *  While a corner is being dragged, a magnifier loupe (v1.2) shows the
 *  photo region around that corner zoomed in, offset from the finger,
 *  with a crosshair marking the exact corner point. */
public class CropView extends View {
    private Bitmap bmp;
    private final float[] quad = new float[8]; // image coords TL,TR,BR,BL
    private float scale = 1f, offX = 0f, offY = 0f;
    private int dragIdx = -1;
    private float touchX = 0f, touchY = 0f;    // last finger position (view coords)

    private final float density;
    private static final float LOUPE_ZOOM = 2.8f;

    private final Paint imgPaint = new Paint(Paint.FILTER_BITMAP_FLAG);
    private final Paint linePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint handlePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint handleInnerPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint shadePaint = new Paint();
    private final Paint loupeBgPaint = new Paint();
    private final Paint loupeBorderPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint loupeBorderInnerPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint crossDarkPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint crossPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint loupeLinePaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    // Reused every frame; no per-frame allocation in onDraw.
    private final RectF dstRect = new RectF();
    private final Path quadPath = new Path();
    private final Path outsidePath = new Path();
    private final Path clipPath = new Path();

    public CropView(Context c) {
        super(c);
        density = c.getResources().getDisplayMetrics().density;
        linePaint.setColor(Color.rgb(0, 200, 120));
        linePaint.setStyle(Paint.Style.STROKE);
        linePaint.setStrokeWidth(4f);
        handlePaint.setColor(Color.rgb(0, 200, 120));
        handlePaint.setStyle(Paint.Style.FILL);
        handleInnerPaint.setColor(Color.WHITE);
        handleInnerPaint.setStyle(Paint.Style.FILL);
        shadePaint.setColor(Color.argb(110, 0, 0, 0));
        loupeBgPaint.setColor(Color.rgb(24, 24, 24));
        loupeBgPaint.setStyle(Paint.Style.FILL);
        loupeBorderPaint.setColor(Color.WHITE);
        loupeBorderPaint.setStyle(Paint.Style.STROKE);
        loupeBorderPaint.setStrokeWidth(3f * density);
        loupeBorderInnerPaint.setColor(Color.rgb(0, 200, 120));
        loupeBorderInnerPaint.setStyle(Paint.Style.STROKE);
        loupeBorderInnerPaint.setStrokeWidth(1.5f * density);
        crossDarkPaint.setColor(Color.argb(200, 0, 0, 0));
        crossDarkPaint.setStyle(Paint.Style.STROKE);
        crossDarkPaint.setStrokeWidth(3.5f * density);
        crossPaint.setColor(Color.WHITE);
        crossPaint.setStyle(Paint.Style.STROKE);
        crossPaint.setStrokeWidth(1.8f * density);
        loupeLinePaint.setColor(Color.rgb(0, 200, 120));
        loupeLinePaint.setStyle(Paint.Style.STROKE);
        setBackgroundColor(Color.rgb(24, 24, 24));
    }

    public void setImage(Bitmap b, float[] q) {
        bmp = b;
        dragIdx = -1;
        System.arraycopy(q, 0, quad, 0, 8);
        requestLayout(); invalidate();
    }

    public float[] getQuad() { return quad.clone(); }
    public void setQuad(float[] q) { System.arraycopy(q, 0, quad, 0, 8); invalidate(); }

    private void computeFit() {
        if (bmp == null || getWidth() == 0) return;
        scale = Math.min((float) getWidth() / bmp.getWidth(),
                         (float) getHeight() / bmp.getHeight());
        offX = (getWidth() - bmp.getWidth() * scale) / 2f;
        offY = (getHeight() - bmp.getHeight() * scale) / 2f;
    }

    private void buildQuadPath() {
        quadPath.reset();
        for (int i = 0; i < 4; i++) {
            float x = offX + quad[i * 2] * scale, y = offY + quad[i * 2 + 1] * scale;
            if (i == 0) quadPath.moveTo(x, y); else quadPath.lineTo(x, y);
        }
        quadPath.close();
    }

    @Override protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        if (bmp == null) return;
        computeFit();
        dstRect.set(offX, offY,
                offX + bmp.getWidth() * scale, offY + bmp.getHeight() * scale);
        canvas.drawBitmap(bmp, null, dstRect, imgPaint);
        // Shade outside quad.
        buildQuadPath();
        outsidePath.reset();
        outsidePath.addRect(dstRect, Path.Direction.CW);
        outsidePath.op(quadPath, Path.Op.DIFFERENCE);
        canvas.drawPath(outsidePath, shadePaint);
        canvas.drawPath(quadPath, linePaint);
        for (int i = 0; i < 4; i++) {
            float x = offX + quad[i * 2] * scale, y = offY + quad[i * 2 + 1] * scale;
            canvas.drawCircle(x, y, 26f, handlePaint);
            canvas.drawCircle(x, y, 11f, handleInnerPaint);
        }
        if (dragIdx >= 0) drawLoupe(canvas);
    }

    /** Magnifier bubble following the dragged corner. The corner point is
     *  the centre of the loupe; the bubble itself sits offset from the
     *  finger (above by default, flipped/clamped at view edges). */
    private void drawLoupe(Canvas canvas) {
        float radius = 72f * density;
        float gap = 30f * density;
        float[] centre = Core.loupeCenter(touchX, touchY,
                getWidth(), getHeight(), radius, gap);
        float lx = centre[0], ly = centre[1];
        // Dragged corner in view coordinates = what the loupe centres on.
        float cx = offX + quad[dragIdx * 2] * scale;
        float cy = offY + quad[dragIdx * 2 + 1] * scale;

        canvas.save();
        clipPath.reset();
        clipPath.addCircle(lx, ly, radius, Path.Direction.CW);
        canvas.clipPath(clipPath);
        canvas.drawCircle(lx, ly, radius, loupeBgPaint);
        // Map view coords -> loupe coords: corner lands on loupe centre,
        // everything else zoomed around it. Same bitmap/quad, no copies.
        canvas.translate(lx, ly);
        canvas.scale(LOUPE_ZOOM, LOUPE_ZOOM);
        canvas.translate(-cx, -cy);
        canvas.drawBitmap(bmp, null, dstRect, imgPaint);
        canvas.drawPath(outsidePath, shadePaint);
        loupeLinePaint.setStrokeWidth(4f / LOUPE_ZOOM);
        canvas.drawPath(quadPath, loupeLinePaint);
        for (int i = 0; i < 4; i++) {
            float x = offX + quad[i * 2] * scale, y = offY + quad[i * 2 + 1] * scale;
            canvas.drawCircle(x, y, 26f / LOUPE_ZOOM, handlePaint);
            canvas.drawCircle(x, y, 11f / LOUPE_ZOOM, handleInnerPaint);
        }
        canvas.restore();

        // Border: white outer ring + green inner ring.
        canvas.drawCircle(lx, ly, radius - 1.5f * density, loupeBorderPaint);
        canvas.drawCircle(lx, ly, radius - 3.5f * density, loupeBorderInnerPaint);

        // Crosshair on the exact corner point (loupe centre), with a gap
        // in the middle so the point itself stays visible.
        float arm = 18f * density, hole = 4f * density;
        for (int pass = 0; pass < 2; pass++) {
            Paint p = pass == 0 ? crossDarkPaint : crossPaint;
            canvas.drawLine(lx - arm, ly, lx - hole, ly, p);
            canvas.drawLine(lx + hole, ly, lx + arm, ly, p);
            canvas.drawLine(lx, ly - arm, lx, ly - hole, p);
            canvas.drawLine(lx, ly + hole, lx, ly + arm, p);
        }
        canvas.drawCircle(lx, ly, 2f * density, handlePaint);
    }

    @Override public boolean onTouchEvent(MotionEvent e) {
        if (bmp == null) return false;
        computeFit();
        float x = e.getX(), y = e.getY();
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN: {
                dragIdx = -1; double best = 90; // px touch radius
                for (int i = 0; i < 4; i++) {
                    double d = Math.hypot(x - (offX + quad[i * 2] * scale),
                                          y - (offY + quad[i * 2 + 1] * scale));
                    if (d < best) { best = d; dragIdx = i; }
                }
                if (dragIdx >= 0) { touchX = x; touchY = y; moveTo(x, y); return true; }
                return false;
            }
            case MotionEvent.ACTION_MOVE:
                if (dragIdx >= 0) { touchX = x; touchY = y; moveTo(x, y); return true; }
                return false;
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL:
                if (dragIdx >= 0) { dragIdx = -1; invalidate(); }
                return true;
        }
        return false;
    }

    private void moveTo(float x, float y) {
        float ix = (x - offX) / scale, iy = (y - offY) / scale;
        ix = Math.max(0, Math.min(bmp.getWidth() - 1, ix));
        iy = Math.max(0, Math.min(bmp.getHeight() - 1, iy));
        quad[dragIdx * 2] = ix; quad[dragIdx * 2 + 1] = iy;
        invalidate();
    }
}
