package com.js.docscan;

import android.graphics.Bitmap;

/** Page enhancement modes. Input is never modified. */
public final class Enhance {
    public static final int MODE_COLOR = 0;
    public static final int MODE_GRAY = 1;
    public static final int MODE_BW = 2;

    private Enhance() {}

    public static Bitmap apply(Bitmap src, int mode) {
        return apply(src, mode, 0);
    }

    /** Sharpening (v1.5, level 0..3) runs first, on the warped colour
     *  pixels, before the colour/gray adjustment or the B/W adaptive
     *  threshold — sharpening after thresholding would only add grey
     *  halos around already-binary edges. */
    public static Bitmap apply(Bitmap src, int mode, int sharpenLevel) {
        int w = src.getWidth(), h = src.getHeight();
        int[] px = new int[w * h];
        src.getPixels(px, 0, w, 0, 0, w, h);
        if (sharpenLevel > 0) px = Core.sharpen(px, w, h, sharpenLevel);
        if (mode == MODE_COLOR) {
            for (int i = 0; i < px.length; i++) {
                int c = px[i];
                int r = adj((c >> 16) & 0xFF), g = adj((c >> 8) & 0xFF), b = adj(c & 0xFF);
                px[i] = 0xFF000000 | (r << 16) | (g << 8) | b;
            }
        } else if (mode == MODE_GRAY) {
            for (int i = 0; i < px.length; i++) {
                int v = gray(px[i]);
                v = adj(v);
                px[i] = 0xFF000000 | (v << 16) | (v << 8) | v;
            }
        } else { // adaptive threshold via integral image
            int[] g = new int[w * h];
            for (int i = 0; i < px.length; i++) g[i] = gray(px[i]);
            long[] integral = new long[(w + 1) * (h + 1)];
            for (int y = 0; y < h; y++) {
                long rowSum = 0;
                for (int x = 0; x < w; x++) {
                    rowSum += g[y * w + x];
                    integral[(y + 1) * (w + 1) + x + 1] =
                            integral[y * (w + 1) + x + 1] + rowSum;
                }
            }
            int radius = Math.max(12, Math.min(w, h) / 40);
            for (int y = 0; y < h; y++) {
                int y0 = Math.max(0, y - radius), y1 = Math.min(h - 1, y + radius);
                for (int x = 0; x < w; x++) {
                    int x0 = Math.max(0, x - radius), x1 = Math.min(w - 1, x + radius);
                    long sum = integral[(y1 + 1) * (w + 1) + x1 + 1]
                             - integral[y0 * (w + 1) + x1 + 1]
                             - integral[(y1 + 1) * (w + 1) + x0]
                             + integral[y0 * (w + 1) + x0];
                    long count = (long) (x1 - x0 + 1) * (y1 - y0 + 1);
                    double mean = (double) sum / count;
                    int v = g[y * w + x] < mean - 12 ? 0 : 255;
                    px[y * w + x] = 0xFF000000 | (v << 16) | (v << 8) | v;
                }
            }
        }
        Bitmap out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        out.setPixels(px, 0, w, 0, 0, w, h);
        return out;
    }

    private static int gray(int c) {
        return (int) (0.299 * ((c >> 16) & 0xFF)
                    + 0.587 * ((c >> 8) & 0xFF)
                    + 0.114 * (c & 0xFF));
    }

    /** Mild contrast + brightness lift, paper-friendly. */
    private static int adj(int v) {
        int r = (int) ((v - 128) * 1.18 + 128 + 10);
        return r < 0 ? 0 : r > 255 ? 255 : r;
    }
}
