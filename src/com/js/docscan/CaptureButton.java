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
        // Camera glyph: body, top bump, lens. Dark outline, crisp lines.
        glyph.setColor(Color.rgb(40, 40, 40));
        glyph.setStrokeWidth(3.2f * d);
        float bw = r * 0.92f, bh = r * 0.66f;      // body half-extents
        RectF body = new RectF(cx - bw, cy - bh + 4f * d,
                cx + bw, cy + bh + 4f * d);
        canvas.drawRoundRect(body, 7f * d, 7f * d, glyph);
        // Top bump (viewfinder hump).
        float bumpW = r * 0.34f;
        canvas.drawLine(cx - bumpW, body.top, cx - bumpW * 0.55f,
                body.top - 7f * d, glyph);
        canvas.drawLine(cx - bumpW * 0.55f, body.top - 7f * d,
                cx + bumpW * 0.55f, body.top - 7f * d, glyph);
        canvas.drawLine(cx + bumpW * 0.55f, body.top - 7f * d,
                cx + bumpW, body.top, glyph);
        // Lens: outer ring + filled centre dot.
        float lensCy = cy + 4f * d;
        canvas.drawCircle(cx, lensCy, r * 0.34f, glyph);
        glyphFill.setColor(Color.rgb(40, 40, 40));
        canvas.drawCircle(cx, lensCy, r * 0.13f, glyphFill);
        // Small flash dot, top-right of the body.
        canvas.drawCircle(cx + bw * 0.68f, body.top + 8f * d, 2.2f * d,
                glyphFill);
    }
}
