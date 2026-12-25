package com.js.docscan;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.MotionEvent;
import android.view.View;

/** Large round capture button (v1.6): white perfect circle, thick green
 *  ring, camera glyph only in the centre, no text. Pressed feedback:
 *  ring darkens, fill tints, and the button scales down slightly. */
public class CaptureButton extends View {
    private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint ring = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint glyph = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint glyphFill = new Paint(Paint.ANTI_ALIAS_FLAG);

    public CaptureButton(Context ctx) {
        super(ctx);
        setClickable(true);
        setFocusable(true);
        fill.setStyle(Paint.Style.FILL);
        ring.setStyle(Paint.Style.STROKE);
        glyph.setStyle(Paint.Style.STROKE);
        glyph.setStrokeCap(Paint.Cap.ROUND);
        glyph.setStrokeJoin(Paint.Join.ROUND);
        glyphFill.setStyle(Paint.Style.FILL);
        setElevation(4f * getResources().getDisplayMetrics().density);
    }

    @Override protected void onMeasure(int wSpec, int hSpec) {
        // Perfect circle: width == height, from the larger suggestion.
        int size = Math.max(MeasureSpec.getSize(wSpec),
                MeasureSpec.getSize(hSpec));
        if (size <= 0) size = (int) (88 * getResources()
                .getDisplayMetrics().density);
        setMeasuredDimension(size, size);
    }

    @Override public boolean onTouchEvent(MotionEvent e) {
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                setPressed(true);
                animate().scaleX(0.94f).scaleY(0.94f).setDuration(80).start();
                invalidate();
                return true;
            case MotionEvent.ACTION_UP: {
                boolean inside = e.getX() >= 0 && e.getX() <= getWidth()
                        && e.getY() >= 0 && e.getY() <= getHeight();
                setPressed(false);
                animate().scaleX(1f).scaleY(1f).setDuration(120).start();
                invalidate();
                if (inside) performClick();
                return true;
            }
            case MotionEvent.ACTION_CANCEL:
                setPressed(false);
                animate().scaleX(1f).scaleY(1f).setDuration(120).start();
                invalidate();
                return true;
            default:
                return super.onTouchEvent(e);
        }
    }

    @Override protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float d = getResources().getDisplayMetrics().density;
        float cx = getWidth() / 2f, cy = getHeight() / 2f;
        float r = Math.min(getWidth(), getHeight()) / 2f - 3f * d;
        boolean pressed = isPressed();
        // White fill (light green tint while pressed).
        fill.setColor(pressed ? Color.rgb(205, 240, 220) : Color.WHITE);
        canvas.drawCircle(cx, cy, r, fill);
        // Thick green ring (darker while pressed).
        ring.setColor(pressed ? Color.rgb(0, 130, 75) : Color.rgb(0, 170, 100));
        ring.setStrokeWidth(6f * d);
        canvas.drawCircle(cx, cy, r - 3f * d, ring);
        // Camera glyph (v1.7, after JS's reference): solid silhouette
        // centred inside the circle — trapezoid top bump, rounded body,
        // white lens ring with dark centre, small flash dot top-right.
        float bw = r * 0.56f, bh = r * 0.40f;      // body half-extents
        float bodyCy = cy + r * 0.06f;
        RectF body = new RectF(cx - bw, bodyCy - bh, cx + bw, bodyCy + bh);
        glyphFill.setColor(Color.rgb(45, 45, 45));
        // Top bump first, so the body overlaps its base seamlessly.
        android.graphics.Path bump = new android.graphics.Path();
        float bumpBase = r * 0.30f, bumpTop = r * 0.19f;
        float bumpY = body.top - r * 0.17f;
        bump.moveTo(cx - bumpBase, body.top + 2f * d);
        bump.lineTo(cx - bumpTop, bumpY);
        bump.lineTo(cx + bumpTop, bumpY);
        bump.lineTo(cx + bumpBase, body.top + 2f * d);
        bump.close();
        canvas.drawPath(bump, glyphFill);
        canvas.drawRoundRect(body, r * 0.14f, r * 0.14f, glyphFill);
        // Lens: white ring, dark centre.
        glyphFill.setColor(Color.WHITE);
        canvas.drawCircle(cx, bodyCy, r * 0.27f, glyphFill);
        glyphFill.setColor(Color.rgb(45, 45, 45));
        canvas.drawCircle(cx, bodyCy, r * 0.16f, glyphFill);
        // Small flash dot, top-right of the body.
        glyphFill.setColor(Color.WHITE);
        canvas.drawCircle(cx + bw * 0.72f, body.top + bh * 0.38f,
                r * 0.045f, glyphFill);
    }
}
