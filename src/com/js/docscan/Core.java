package com.js.docscan;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;

/** Pure-Java image core: document quad detection + perspective warp.
 *  No Android imports, so it can be host-tested on a desktop JVM. */
public final class Core {
    private Core() {}

    // ---------- quad detection (v1.4: polarity/colour aware) ----------
    /** Minimum quad score to accept a detection as a real document.
     *  Lowered from 2.0 in v1.4: a marginal-but-plausible quad shown live
     *  gives JS a starting frame to adjust; showing nothing does not. */
    static final double ACCEPT_SCORE = 1.75;

    /** gray: 0..255 per pixel, row-major w*h. Returns 8 floats:
     *  TL,TR,BR,BL in source pixel coordinates. Never null (fallback inset). */
    public static float[] detectQuad(int[] gray, int w, int h) {
        return detectQuadColor(gray, null, w, h);
    }

    /** Colour-aware variant: argb (may be null) lets scoring use
     *  inside/outside colour difference, so a dark saturated document on
     *  a lighter warm background is not penalised for not being bright. */
    public static float[] detectQuadColor(int[] gray, int[] argb, int w, int h) {
        float[] q = detectQuadPlausibleColor(gray, argb, w, h);
        return q != null ? q : inset(w, h, 0.08f);
    }

    /** Like detectQuad but returns null when no plausible document is found
     *  (used by the live preview overlay so it can hide instead of lying). */
    public static float[] detectQuadPlausible(int[] gray, int w, int h) {
        return detectQuadPlausibleColor(gray, null, w, h);
    }

    public static float[] detectQuadPlausibleColor(int[] gray, int[] argb,
                                                   int w, int h) {
        if (gray == null || w < 20 || h < 20) return null;
        Ctx ctx = new Ctx(gray, argb, w, h);
        float[] best = null; double bestScore = -1e9;
        // Candidate source 1: Hough lines -> quads. This finds the actual
        // paper boundary even when bright regions (neighbouring page, bright
        // area above) are threshold-connected to the target page.
        for (float[] q : houghQuads(ctx)) {
            double s = scoreQuad(ctx, q);
            if (s > bestScore) { bestScore = s; best = q; }
        }
        // Candidate source 2: threshold components with strong-gradient
        // pixels removed as barriers, so adjacent pages split apart.
        // Skipped only when Hough found a strong, large document (live
        // speed). A small high-scoring quad may be a sub-region bounded by
        // a text line, so components still get to compete then.
        // Skip the component scan when Hough already found a strong quad:
        // either large (v1.1 rule) or very high scoring at any size
        // (v1.4 narrow brochure; component scan is the slowest stage and
        // live analysis must stay responsive).
        boolean houghStrong = best != null && (bestScore >= 3.6
                || (bestScore >= 3.2
                    && quadArea(best) / (w * (double) h) >= 0.32));
        if (!houghStrong) for (float[] q : componentQuads(ctx)) {
            double s = scoreQuad(ctx, q) + q[8]; // q[8] = fill/bright bonus
            if (s > bestScore) { bestScore = s; best = q; }
        }
        if (best == null || bestScore < ACCEPT_SCORE) return null;
        float[] quad = new float[8];
        System.arraycopy(best, 0, quad, 0, 8);
        float[] snapped = snapQuad(ctx, quad);
        if (snapped != null && isPlausibleQuad(snapped, w, h)
                && scoreQuad(ctx, snapped) >= bestScore - 0.6) return snapped;
        return quad;
    }

    /** Snap a seed quad (e.g. last live-preview quad scaled to the captured
     *  image) onto the strongest local edges. Null if seed is implausible. */
    public static float[] refineQuad(int[] gray, int w, int h, float[] seed) {
        return refineQuadColor(gray, null, w, h, seed);
    }

    public static float[] refineQuadColor(int[] gray, int[] argb, int w, int h,
                                          float[] seed) {
        if (gray == null || seed == null || !isPlausibleQuad(seed, w, h)) return null;
        Ctx ctx = new Ctx(gray, argb, w, h);
        float[] snapped = snapQuad(ctx, seed.clone());
        return (snapped != null && isPlausibleQuad(snapped, w, h)) ? snapped : seed.clone();
    }

    /** Score a quad on this image (higher = more document-like). */
    public static double quadScore(int[] gray, int w, int h, float[] q) {
        return quadScoreColor(gray, null, w, h, q);
    }

    public static double quadScoreColor(int[] gray, int[] argb, int w, int h,
                                        float[] q) {
        if (gray == null || q == null) return -1e9;
        return scoreQuad(new Ctx(gray, argb, w, h), q);
    }

    /** Geometry sanity: convex, plausible angles/area/edges, inside frame. */
    public static boolean isPlausibleQuad(float[] q, int w, int h) {
        if (q == null || q.length < 8) return false;
        double areaRatio = quadArea(q) / (w * (double) h);
        // v1.4: narrow brochures/receipts can be ~16% of frame or less.
        if (areaRatio < 0.06 || areaRatio > 0.94) return false;
        // Aspect: allow short/long down to ~0.22 (long brochure/receipt);
        // hard-reject only absurd slivers below 0.16.
        double qw = (dist(q[0], q[1], q[2], q[3]) + dist(q[6], q[7], q[4], q[5])) / 2;
        double qh = (dist(q[0], q[1], q[6], q[7]) + dist(q[2], q[3], q[4], q[5])) / 2;
        double shortLong = Math.min(qw, qh) / Math.max(1, Math.max(qw, qh));
        if (shortLong < 0.16) return false;
        int borderCorners = 0;
        for (int i = 0; i < 4; i++) {
            float x = q[i * 2], y = q[i * 2 + 1];
            if (x < -0.03f * w || x > 1.03f * w || y < -0.03f * h || y > 1.03f * h)
                return false;
            if (x <= 3 || x >= w - 4 || y <= 3 || y >= h - 4) borderCorners++;
            int j = (i + 1) % 4, k = (i + 3) % 4;
            double ex = q[j * 2] - x, ey = q[j * 2 + 1] - y;
            double fx = q[k * 2] - x, fy = q[k * 2 + 1] - y;
            double el = Math.hypot(ex, ey), fl = Math.hypot(fx, fy);
            if (el < 0.08 * Math.min(w, h) || fl < 0.08 * Math.min(w, h)) return false;
            double cos = (ex * fx + ey * fy) / (el * fl);
            if (cos < -0.72 || cos > 0.72) return false; // angle 44..136 deg
        }
        // Convex: all turn cross products same sign.
        int sign = 0;
        for (int i = 0; i < 4; i++) {
            int j = (i + 1) % 4, k = (i + 2) % 4;
            double cross = (q[j * 2] - q[i * 2]) * (double) (q[k * 2 + 1] - q[j * 2 + 1])
                    - (q[j * 2 + 1] - q[i * 2 + 1]) * (double) (q[k * 2] - q[j * 2]);
            int s = cross > 0 ? 1 : cross < 0 ? -1 : 0;
            if (s == 0) return false;
            if (sign == 0) sign = s; else if (s != sign) return false;
        }
        if (borderCorners >= 3 && areaRatio > 0.82) return false;
        return true;
    }

    // ----- detection context: blurred gray + Sobel gradient -----
    static final class Ctx {
        final int w, h;
        final int[] blur;
        final int[] blurR, blurG, blurB; // null when no colour input
        final float[] gx, gy, mag;
        final double edgeThr;
        Ctx(int[] gray, int w, int h) { this(gray, null, w, h); }
        Ctx(int[] gray, int[] argb, int w, int h) {
            this.w = w; this.h = h;
            int[] b = blur(gray, w, h);
            this.blur = blur(b, w, h);
            if (argb != null && argb.length >= w * h) {
                int[] r = new int[w * h], g = new int[w * h], bl = new int[w * h];
                for (int i = 0; i < w * h; i++) {
                    r[i] = (argb[i] >> 16) & 0xFF;
                    g[i] = (argb[i] >> 8) & 0xFF;
                    bl[i] = argb[i] & 0xFF;
                }
                blurR = blur(blur(r, w, h), w, h);
                blurG = blur(blur(g, w, h), w, h);
                blurB = blur(blur(bl, w, h), w, h);
            } else {
                blurR = blurG = blurB = null;
            }
            gx = new float[w * h]; gy = new float[w * h]; mag = new float[w * h];
            int[] hist = new int[256];
            for (int y = 1; y < h - 1; y++) for (int x = 1; x < w - 1; x++) {
                int i = y * w + x;
                int sx = (blur[i - w + 1] + 2 * blur[i + 1] + blur[i + w + 1])
                        - (blur[i - w - 1] + 2 * blur[i - 1] + blur[i + w - 1]);
                int sy = (blur[i + w - 1] + 2 * blur[i + w] + blur[i + w + 1])
                        - (blur[i - w - 1] + 2 * blur[i - w] + blur[i - w + 1]);
                gx[i] = sx / 4f; gy[i] = sy / 4f;
                mag[i] = (float) Math.hypot(gx[i], gy[i]);
                if (blurR != null) {
                    // Colour gradient: an edge between equal-luminance
                    // colours (e.g. teal on warm wood) still registers.
                    // Direction follows the strongest channel.
                    int[][] ch = {blurR, blurG, blurB};
                    for (int[] c : ch) {
                        int cx = (c[i - w + 1] + 2 * c[i + 1] + c[i + w + 1])
                                - (c[i - w - 1] + 2 * c[i - 1] + c[i + w - 1]);
                        int cy = (c[i + w - 1] + 2 * c[i + w] + c[i + w + 1])
                                - (c[i - w - 1] + 2 * c[i - w] + c[i - w + 1]);
                        float cm = (float) Math.hypot(cx / 4f, cy / 4f);
                        if (cm > mag[i]) {
                            mag[i] = cm; gx[i] = cx / 4f; gy[i] = cy / 4f;
                        }
                    }
                }
                hist[Math.min(255, (int) mag[i])]++;
            }
            // Adaptive edge threshold: ~92nd percentile of gradient magnitude.
            long target = (long) (w * (double) h * 0.92), acc = 0; int p92 = 30;
            for (int i = 0; i < 256; i++) { acc += hist[i]; if (acc >= target) { p92 = i; break; } }
            edgeThr = Math.max(24, Math.min(75, p92));
        }
        int grayAt(double x, double y) {
            int xi = Math.max(0, Math.min(w - 1, (int) Math.round(x)));
            int yi = Math.max(0, Math.min(h - 1, (int) Math.round(y)));
            return blur[yi * w + xi];
        }
        /** Colour distance between two points, 0..1 (0 without colour). */
        double colorDist(double x1, double y1, double x2, double y2) {
            if (blurR == null) return 0;
            int ax = Math.max(0, Math.min(w - 1, (int) Math.round(x1)));
            int ay = Math.max(0, Math.min(h - 1, (int) Math.round(y1)));
            int bx = Math.max(0, Math.min(w - 1, (int) Math.round(x2)));
            int by = Math.max(0, Math.min(h - 1, (int) Math.round(y2)));
            int ia = ay * w + ax, ib = by * w + bx;
            double dr = blurR[ia] - blurR[ib];
            double dg = blurG[ia] - blurG[ib];
            double db = blurB[ia] - blurB[ib];
            return Math.min(1.0, Math.sqrt(dr * dr + dg * dg + db * db) / 200.0);
        }
    }

    /** Document-likeness: edge support + inside/outside contrast +
     *  center preference - border-touching/overshoot penalties. */
    static double scoreQuad(Ctx c, float[] q) {
        if (!isPlausibleQuad(q, c.w, c.h)) return -1e9;
        double cx = 0, cy = 0;
        for (int i = 0; i < 4; i++) { cx += q[i * 2]; cy += q[i * 2 + 1]; }
        cx /= 4; cy /= 4;
        double areaRatio = quadArea(q) / (c.w * (double) c.h);
        double dNorm = Math.hypot(cx - c.w / 2.0, cy - c.h / 2.0)
                / (0.5 * Math.hypot(c.w, c.h));
        double score = 0;
        // Prefer the document containing / near the image center. A narrow
        // document centred slightly off-axis may not contain the exact
        // centre point, so that alone is only a mild penalty (v1.4).
        score += pointInQuad(c.w / 2.0, c.h / 2.0, q) ? 1.0 : -1.1 * dNorm;
        score -= 0.6 * dNorm;
        // Area: sqrt curve so a ~16%-of-frame brochure is not starved
        // next to a full-page document.
        score += 0.9 * Math.sqrt(Math.min(areaRatio / 0.70, 1.0));
        if (areaRatio > 0.88) score -= (areaRatio - 0.88) * 8.0;
        // Aspect plausibility: A4 short/long 0.71, long brochure/receipt
        // down to ~0.22 with no penalty; only slivers below that suffer.
        double qw = (dist(q[0], q[1], q[2], q[3]) + dist(q[6], q[7], q[4], q[5])) / 2;
        double qh = (dist(q[0], q[1], q[6], q[7]) + dist(q[2], q[3], q[4], q[5])) / 2;
        double shortLong = Math.min(qw, qh) / Math.max(1, Math.max(qw, qh));
        if (shortLong < 0.22) score -= 3.0 * (0.22 - shortLong);
        // Border-touching corners suggest overshoot into the frame edge.
        for (int i = 0; i < 4; i++) {
            float x = q[i * 2], y = q[i * 2 + 1];
            if (x <= 3 || x >= c.w - 4 || y <= 3 || y >= c.h - 4) score -= 0.4;
        }
        double[] sup = new double[4], con = new double[4];
        double[] col = new double[4], ext = new double[4];
        double d = Math.max(4, 0.016 * Math.min(c.w, c.h));
        for (int e = 0; e < 4; e++) {
            int j = (e + 1) % 4;
            double ax = q[e * 2], ay = q[e * 2 + 1], bx = q[j * 2], by = q[j * 2 + 1];
            double len = Math.hypot(bx - ax, by - ay);
            double nx = -(by - ay) / len, ny = (bx - ax) / len; // one normal
            if ((cx - (ax + bx) / 2) * nx + (cy - (ay + by) / 2) * ny < 0) { nx = -nx; ny = -ny; }
            // (nx,ny) now points inward.
            double sSum = 0, cSum = 0, colSum = 0; int n = 28;
            for (int s = 0; s < n; s++) {
                double t = 0.08 + 0.84 * s / (n - 1.0);
                double px = ax + (bx - ax) * t, py = ay + (by - ay) * t;
                int xi = Math.max(0, Math.min(c.w - 1, (int) Math.round(px)));
                int yi = Math.max(0, Math.min(c.h - 1, (int) Math.round(py)));
                int idx = yi * c.w + xi;
                double m = c.mag[idx];
                double align = m > 1 ? Math.abs((c.gx[idx] * nx + c.gy[idx] * ny) / m) : 0;
                sSum += Math.min(m, 120) / 120.0 * (0.35 + 0.65 * align);
                // Signed luminance step: positive = inside brighter.
                // Polarity is resolved after the loop, so a dark document
                // on a light table scores as well as the reverse.
                cSum += c.grayAt(px + nx * d, py + ny * d)
                        - c.grayAt(px - nx * d, py - ny * d);
                colSum += c.colorDist(px + nx * d, py + ny * d,
                                      px - nx * d, py - ny * d);
            }
            sup[e] = sSum / n;
            con[e] = Math.max(-1, Math.min(1, (cSum / n) / 85.0));
            col[e] = colSum / n;
            // Edge-extension support: does this edge's line keep going
            // past the corners? Table gap lines span the whole frame, so
            // a quad built from them has strong support beyond its
            // corners; a real document edge terminates at the corner.
            double eSum = 0; int eN = 0;
            double[] extT = {-0.30, -0.18, -0.08, 1.08, 1.18, 1.30};
            for (double t : extT) {
                double px = ax + (bx - ax) * t, py = ay + (by - ay) * t;
                if (px < 2 || px > c.w - 3 || py < 2 || py > c.h - 3) continue;
                int idx = (int) Math.round(py) * c.w + (int) Math.round(px);
                double m = c.mag[idx];
                double align = m > 1 ? Math.abs((c.gx[idx] * nx + c.gy[idx] * ny) / m) : 0;
                eSum += Math.min(m, 120) / 120.0 * align;
                eN++;
            }
            ext[e] = eN > 0 ? eSum / eN : 0;
        }
        double supMean = (sup[0] + sup[1] + sup[2] + sup[3]) / 4;
        double supMin = Math.min(Math.min(sup[0], sup[1]), Math.min(sup[2], sup[3]));
        double conMean = (con[0] + con[1] + con[2] + con[3]) / 4;
        // Contrast step must point the same way around the perimeter:
        // align each edge to the majority polarity; an edge stepping the
        // wrong way (typical of a quad assembled from background lines)
        // drags the minimum down.
        double pol = conMean >= 0 ? 1 : -1;
        double conMin = Math.min(Math.min(pol * con[0], pol * con[1]),
                                 Math.min(pol * con[2], pol * con[3]));
        double colMean = (col[0] + col[1] + col[2] + col[3]) / 4;
        double colMin = Math.min(Math.min(col[0], col[1]), Math.min(col[2], col[3]));
        double extMean = (ext[0] + ext[1] + ext[2] + ext[3]) / 4;
        score += 3.0 * (0.6 * supMean + 0.4 * supMin);
        score += 1.15 * (0.55 * Math.abs(conMean) + 0.45 * conMin);
        score += 0.85 * (0.6 * colMean + 0.4 * colMin);
        score -= 0.9 * Math.max(0, extMean - 0.22);
        return score;
    }

    static boolean pointInQuad(double x, double y, float[] q) {
        int sign = 0;
        for (int i = 0; i < 4; i++) {
            int j = (i + 1) % 4;
            double cross = (q[j * 2] - q[i * 2]) * (y - q[i * 2 + 1])
                    - (q[j * 2 + 1] - q[i * 2 + 1]) * (x - q[i * 2]);
            int s = cross > 0 ? 1 : cross < 0 ? -1 : 0;
            if (s != 0) { if (sign == 0) sign = s; else if (s != sign) return false; }
        }
        return true;
    }

    // ----- Hough line candidates -----
    static final class Line {
        double theta, rho; int votes; // normal angle (rad, 0..pi), rho = n.p
        Line(double t, double r, int v) { theta = t; rho = r; votes = v; }
    }

    static List<float[]> houghQuads(Ctx c) {
        List<float[]> out = new ArrayList<float[]>();
        int w = c.w, h = c.h;
        double diag = Math.hypot(w, h);
        int rhoBins = (int) (diag) + 1; // rho step 2 over [-diag, diag]
        int[][] acc = new int[180][rhoBins];
        double[] cosT = new double[180], sinT = new double[180];
        for (int i = 0; i < 180; i++) {
            cosT[i] = Math.cos(i * Math.PI / 180);
            sinT[i] = Math.sin(i * Math.PI / 180);
        }
        for (int y = 1; y < h - 1; y++) for (int x = 1; x < w - 1; x++) {
            int i = y * w + x;
            if (c.mag[i] < c.edgeThr) continue;
            double ang = Math.atan2(c.gy[i], c.gx[i]);
            if (ang < 0) ang += Math.PI;
            int center = (int) Math.round(ang * 180 / Math.PI) % 180;
            for (int d = -2; d <= 2; d++) {
                int bin = (center + d + 180) % 180;
                double rho = x * cosT[bin] + y * sinT[bin];
                int rb = (int) Math.round((rho + diag) / 2);
                if (rb >= 0 && rb < rhoBins) acc[bin][rb]++;
            }
        }
        // Short top/bottom edges of a narrow brochure are ~30% of frame
        // width; keep the vote floor low enough for them to register.
        int minVotes = Math.max(16, (int) (0.07 * Math.min(w, h)));
        List<int[]> cells = new ArrayList<int[]>();
        for (int t = 0; t < 180; t++) for (int r = 0; r < rhoBins; r++)
            if (acc[t][r] >= minVotes) cells.add(new int[]{acc[t][r], t, r});
        cells.sort(new Comparator<int[]>() {
            public int compare(int[] a, int[] b) { return b[0] - a[0]; }
        });
        // Line selection with orientation diversity (v1.4): long parallel
        // background lines (table gaps) plus interior text/photo lines
        // otherwise fill the whole list and the document's own edges
        // never become candidates. First pass caps each 5-degree normal
        // bucket (fine buckets, so a slightly tilted document edge is not
        // crowded out by exactly-horizontal interior lines); second pass
        // fills any remaining slots by votes.
        List<Line> lines = new ArrayList<Line>();
        int[] bucketCount = new int[36];
        for (int pass = 0; pass < 2 && lines.size() < 64; pass++) {
            for (int[] cell : cells) {
                if (lines.size() >= 64) break;
                int bucket = (cell[1] / 5) % 36;
                if (pass == 0 && bucketCount[bucket] >= 5) continue;
                double theta = cell[1] * Math.PI / 180;
                double rho = cell[2] * 2 - diag;
                boolean dup = false;
                for (Line l : lines) {
                    double dTheta = Math.abs(theta - l.theta);
                    double rho2 = rho;
                    if (dTheta > Math.PI / 2) { dTheta = Math.PI - dTheta; rho2 = -rho; }
                    if (dTheta <= 5 * Math.PI / 180 && Math.abs(rho2 - l.rho) <= 8) {
                        dup = true; break;
                    }
                }
                if (!dup) {
                    lines.add(new Line(theta, rho, cell[0]));
                    bucketCount[bucket]++;
                }
            }
        }
        double cx = w / 2.0, cy = h / 2.0;
        List<Line> left = new ArrayList<Line>(), right = new ArrayList<Line>();
        List<Line> top = new ArrayList<Line>(), bottom = new ArrayList<Line>();
        for (Line l : lines) {
            double cos = Math.cos(l.theta), sin = Math.sin(l.theta);
            if (Math.abs(cos) >= 0.5) { // near-vertical line
                double xAtCy = (l.rho - sin * cy) / cos;
                if (xAtCy > -0.1 * w && xAtCy < cx + 0.15 * w && left.size() < 16) left.add(l);
                if (xAtCy < 1.1 * w && xAtCy > cx - 0.15 * w && right.size() < 16) right.add(l);
            }
            if (Math.abs(sin) >= 0.5) { // near-horizontal line
                double yAtCx = (l.rho - cos * cx) / sin;
                if (yAtCx > -0.1 * h && yAtCx < cy + 0.15 * h && top.size() < 16) top.add(l);
                if (yAtCx < 1.1 * h && yAtCx > cy - 0.15 * h && bottom.size() < 16) bottom.add(l);
            }
        }
        for (Line L : left) for (Line R : right) {
            // Prune: left/right lines must be ordered and separated.
            double lx = (L.rho - Math.sin(L.theta) * cy) / Math.cos(L.theta);
            double rx = (R.rho - Math.sin(R.theta) * cy) / Math.cos(R.theta);
            if (rx - lx < 0.10 * w) continue;
            for (Line T : top) for (Line B : bottom) {
                double ty = (T.rho - Math.cos(T.theta) * cx) / Math.sin(T.theta);
                double by = (B.rho - Math.cos(B.theta) * cx) / Math.sin(B.theta);
                if (by - ty < 0.10 * h) continue;
                double[] tl = intersect(L, T), tr = intersect(R, T);
                double[] br = intersect(R, B), bl = intersect(L, B);
                if (tl == null || tr == null || br == null || bl == null) continue;
                float[] q = new float[]{(float) tl[0], (float) tl[1], (float) tr[0],
                        (float) tr[1], (float) br[0], (float) br[1], (float) bl[0],
                        (float) bl[1], 0f};
                if (isPlausibleQuad(q, w, h)) out.add(q);
            }
        }
        return out;
    }

    static double[] intersect(Line a, Line b) {
        double ca = Math.cos(a.theta), sa = Math.sin(a.theta);
        double cb = Math.cos(b.theta), sb = Math.sin(b.theta);
        double det = ca * sb - cb * sa;
        if (Math.abs(det) < 0.2) return null;
        return new double[]{(a.rho * sb - b.rho * sa) / det,
                            (ca * b.rho - cb * a.rho) / det};
    }

    // ----- threshold-component candidates (gradient-barrier split) -----
    static List<float[]> componentQuads(Ctx c) {
        List<float[]> out = new ArrayList<float[]>();
        int w = c.w, h = c.h;
        double barrier = Math.max(40, c.edgeThr * 1.4);
        boolean[] mask = new boolean[w * h];
        int[] stack = new int[w * h];
        // Value channels to segment on. Luminance both polarities covers
        // bright-on-dark and dark-on-light; colour opponent channels
        // (R-G, B-G) and saturation additionally separate a saturated
        // document from a warm background of similar brightness.
        List<int[]> channels = new ArrayList<int[]>();
        List<int[]> channelThr = new ArrayList<int[]>();
        int otsu = otsu(c.blur);
        channels.add(c.blur);
        channelThr.add(new int[]{otsu, Math.min(245, otsu + 35),
                Math.max(10, otsu - 35)});
        if (c.blurR != null) {
            int[] rg = new int[w * h], bg = new int[w * h], sat = new int[w * h];
            for (int i = 0; i < w * h; i++) {
                rg[i] = clamp(c.blurR[i] - c.blurG[i] + 128);
                bg[i] = clamp(c.blurB[i] - c.blurG[i] + 128);
                sat[i] = Math.max(c.blurR[i], Math.max(c.blurG[i], c.blurB[i]))
                        - Math.min(c.blurR[i], Math.min(c.blurG[i], c.blurB[i]));
            }
            channels.add(rg);  channelThr.add(new int[]{otsu(rg)});
            channels.add(bg);  channelThr.add(new int[]{otsu(bg)});
            channels.add(sat); channelThr.add(new int[]{otsu(sat)});
        }
        for (int ch = 0; ch < channels.size(); ch++) {
            int[] vals = channels.get(ch);
            for (int thr : channelThr.get(ch)) for (int side = 0; side < 2; side++) {
                for (int i = 0; i < mask.length; i++) {
                    boolean in = side == 0 ? vals[i] > thr : vals[i] <= thr;
                    mask[i] = in && c.mag[i] < barrier;
                }
                for (Comp comp : components(mask, w, h, stack)) {
                    double areaRatio = (double) comp.size / (w * h);
                    if (areaRatio < 0.05 || areaRatio > 0.92) continue;
                    float[] quad = comp.quad();
                    if (quad == null || !isPlausibleQuad(quad, w, h)) continue;
                    double qa = quadArea(quad) / (w * (double) h);
                    double fill = Math.min(1.0, areaRatio / Math.max(qa, 0.01));
                    float[] q9 = new float[9];
                    System.arraycopy(quad, 0, q9, 0, 8);
                    // Fill bonus only; no bright-side bonus (v1.4), a dark
                    // document component is worth as much as a bright one.
                    q9[8] = (float) (0.7 * fill);
                    out.add(q9);
                }
            }
        }
        return out;
    }

    /** +1 if the quad interior is brighter than its surround, else -1. */
    static double quadPolarity(Ctx c, float[] q) {
        double cx = 0, cy = 0;
        for (int i = 0; i < 4; i++) { cx += q[i * 2]; cy += q[i * 2 + 1]; }
        cx /= 4; cy /= 4;
        double d = Math.max(4, 0.016 * Math.min(c.w, c.h));
        double sum = 0;
        for (int e = 0; e < 4; e++) {
            int j = (e + 1) % 4;
            double ax = q[e * 2], ay = q[e * 2 + 1];
            double bx = q[j * 2], by = q[j * 2 + 1];
            double len = Math.hypot(bx - ax, by - ay);
            if (len < 1) continue;
            double nx = -(by - ay) / len, ny = (bx - ax) / len;
            if ((cx - (ax + bx) / 2) * nx + (cy - (ay + by) / 2) * ny < 0) {
                nx = -nx; ny = -ny; // inward
            }
            for (int s = 0; s < 12; s++) {
                double t = 0.15 + 0.7 * s / 11.0;
                double px = ax + (bx - ax) * t, py = ay + (by - ay) * t;
                sum += c.grayAt(px + nx * d, py + ny * d)
                        - c.grayAt(px - nx * d, py - ny * d);
            }
        }
        return sum >= 0 ? 1 : -1;
    }

    // ----- edge-snap refinement -----
    /** Move each edge along its normal to the strongest local gradient +
     *  contrast ridge, then bias ~1.2px inward. Null if it goes implausible. */
    static float[] snapQuad(Ctx c, float[] q) {
        float[] cur = q.clone();
        // Document polarity from the seed quad: +1 inside brighter,
        // -1 inside darker. Snapping rewards the step in this direction.
        double pol = quadPolarity(c, q);
        int R = Math.max(6, Math.min(16, (int) Math.round(0.035 * Math.min(c.w, c.h))));
        for (int iter = 0; iter < 2; iter++) {
            double cx = 0, cy = 0;
            for (int i = 0; i < 4; i++) { cx += cur[i * 2]; cy += cur[i * 2 + 1]; }
            cx /= 4; cy /= 4;
            Line[] edges = new Line[4];
            double d = Math.max(4, 0.016 * Math.min(c.w, c.h));
            for (int e = 0; e < 4; e++) {
                int j = (e + 1) % 4;
                double ax = cur[e * 2], ay = cur[e * 2 + 1];
                double bx = cur[j * 2], by = cur[j * 2 + 1];
                double len = Math.hypot(bx - ax, by - ay);
                double nx = -(by - ay) / len, ny = (bx - ax) / len;
                if ((cx - (ax + bx) / 2) * nx + (cy - (ay + by) / 2) * ny > 0) {
                    nx = -nx; ny = -ny; // (nx,ny) now points outward
                }
                double bestVal = -1e9, val0 = 0; int bestS = 0;
                for (int s = -R; s <= R; s++) {
                    double sum = 0; int n = 28;
                    for (int k = 0; k < n; k++) {
                        double t = 0.12 + 0.76 * k / (n - 1.0);
                        double px = ax + (bx - ax) * t + nx * s;
                        double py = ay + (by - ay) * t + ny * s;
                        int xi = Math.max(0, Math.min(c.w - 1, (int) Math.round(px)));
                        int yi = Math.max(0, Math.min(c.h - 1, (int) Math.round(py)));
                        int idx = yi * c.w + xi;
                        double m = c.mag[idx];
                        double align = m > 1
                                ? Math.abs((c.gx[idx] * nx + c.gy[idx] * ny) / m) : 0;
                        // Inside-minus-outside step, rewarded in the
                        // document's own polarity (dark doc: negative),
                        // plus colour distance either way (v1.4).
                        double diff = c.grayAt(px - nx * d, py - ny * d)
                                - c.grayAt(px + nx * d, py + ny * d);
                        sum += Math.min(m, 120) / 120.0 * (0.35 + 0.65 * align)
                                + 0.45 * Math.max(-1, Math.min(1, pol * diff / 90.0))
                                + 0.35 * c.colorDist(px - nx * d, py - ny * d,
                                                     px + nx * d, py + ny * d);
                    }
                    double val = sum / n;
                    if (s == 0) val0 = val;
                    if (val > bestVal) { bestVal = val; bestS = s; }
                }
                if (bestVal < val0 + 0.02) bestS = 0; // don't drift on weak gain
                double theta = Math.atan2(ny, nx);
                if (theta < 0) theta += Math.PI;
                // Line normal must match (nx,ny) direction for rho sign:
                // use raw normal in rho, store theta of the same direction
                // (intersect() only needs a consistent (cos,sin,rho) triple,
                //  and cos/sin of theta in [0,pi) may be the negated normal).
                double cn = Math.cos(theta), sn = Math.sin(theta);
                double sign = (cn * nx + sn * ny) >= 0 ? 1 : -1;
                double rho = sign * (nx * ax + ny * ay + bestS);
                edges[e] = new Line(theta, rho, 0);
            }
            // Slight inward bias: shrink each edge toward the centroid.
            // Edge order TL->TR (top), TR->BR (right), BR->BL, BL->TL;
            // intersections: TL = left(top? no) -> use edge lines:
            // TL = e3^e0, TR = e0^e1, BR = e1^e2, BL = e2^e3.
            float[] next = new float[8];
            int[][] pairs = {{3, 0}, {0, 1}, {1, 2}, {2, 3}};
            for (int i = 0; i < 4; i++) {
                double[] p = intersect(edges[pairs[i][0]], edges[pairs[i][1]]);
                if (p == null) return null;
                // bias corner 1.2px toward centroid (final iteration only)
                if (iter == 1) {
                    double vx = cx - p[0], vy = cy - p[1];
                    double vl = Math.hypot(vx, vy);
                    if (vl > 1) { p[0] += vx / vl * 1.2; p[1] += vy / vl * 1.2; }
                }
                next[i * 2] = (float) p[0]; next[i * 2 + 1] = (float) p[1];
            }
            if (!isPlausibleQuad(next, c.w, c.h)) return iter == 0 ? null : cur;
            cur = next;
            R = Math.max(3, R / 2);
        }
        return cur;
    }

    static float[] inset(int w, int h, float f) {
        float mx = w * f, my = h * f;
        return new float[]{mx, my, w - mx, my, w - mx, h - my, mx, h - my};
    }

    /** Separable 3-tap box blur (horizontal then vertical). */
    static int[] blur(int[] g, int w, int h) {
        int[] tmp = new int[w * h];
        int[] out = new int[w * h];
        for (int y = 0; y < h; y++) {
            int row = y * w;
            for (int x = 0; x < w; x++) {
                int s = g[row + x], n = 1;
                if (x > 0) { s += g[row + x - 1]; n++; }
                if (x < w - 1) { s += g[row + x + 1]; n++; }
                tmp[row + x] = s / n;
            }
        }
        for (int y = 0; y < h; y++) {
            int row = y * w;
            for (int x = 0; x < w; x++) {
                int s = tmp[row + x], n = 1;
                if (y > 0) { s += tmp[row - w + x]; n++; }
                if (y < h - 1) { s += tmp[row + w + x]; n++; }
                out[row + x] = s / n;
            }
        }
        return out;
    }

    static int otsu(int[] g) {
        int[] hist = new int[256];
        for (int v : g) hist[Math.max(0, Math.min(255, v))]++;
        long total = g.length; long sum = 0;
        for (int i = 0; i < 256; i++) sum += (long) i * hist[i];
        long sumB = 0, wB = 0; double best = -1; int thr = 127;
        for (int i = 0; i < 256; i++) {
            wB += hist[i]; if (wB == 0) continue;
            long wF = total - wB; if (wF == 0) break;
            sumB += (long) i * hist[i];
            double mB = (double) sumB / wB, mF = (double) (sum - sumB) / wF;
            double between = (double) wB * wF * (mB - mF) * (mB - mF);
            if (between > best) { best = between; thr = i; }
        }
        return thr;
    }

    static final class Comp {
        int size = 0;
        // Extreme corners only: the quad from a component is its
        // TL/TR/BR/BL extremes, so storing every pixel (the v1.3 way)
        // was pure allocation cost on the live-analysis path.
        int tlX, tlY, trX, trY, brX, brY, blX, blY;
        void add(int x, int y) {
            if (size == 0) {
                tlX = trX = brX = blX = x;
                tlY = trY = brY = blY = y;
            } else {
                if (x + y < tlX + tlY) { tlX = x; tlY = y; }
                if (x + y > brX + brY) { brX = x; brY = y; }
                if (x - y > trX - trY) { trX = x; trY = y; }
                if (x - y < blX - blY) { blX = x; blY = y; }
            }
            size++;
        }
        float[] quad() {
            // Degenerate when extremes coincide (thin diagonal component).
            if ((tlX == trX && tlY == trY) || (trX == brX && trY == brY)
                    || (brX == blX && brY == blY) || (blX == tlX && blY == tlY))
                return null;
            return new float[]{tlX, tlY, trX, trY, brX, brY, blX, blY};
        }
    }

    /** All 4-connected components above a minimum size. */
    static List<Comp> components(boolean[] mask, int w, int h, int[] stack) {
        List<Comp> out = new ArrayList<Comp>();
        boolean[] seen = new boolean[w * h];
        int minSize = Math.max(100, w * h / 200);
        for (int start = 0; start < mask.length; start++) {
            if (!mask[start] || seen[start]) continue;
            Comp comp = new Comp();
            int sp = 0;
            stack[sp++] = start; seen[start] = true;
            while (sp > 0) {
                int cur = stack[--sp];
                int x = cur % w, y = cur / w;
                comp.add(x, y);
                if (x > 0 && mask[cur - 1] && !seen[cur - 1]) { seen[cur - 1] = true; stack[sp++] = cur - 1; }
                if (x < w - 1 && mask[cur + 1] && !seen[cur + 1]) { seen[cur + 1] = true; stack[sp++] = cur + 1; }
                if (y > 0 && mask[cur - w] && !seen[cur - w]) { seen[cur - w] = true; stack[sp++] = cur - w; }
                if (y < h - 1 && mask[cur + w] && !seen[cur + w]) { seen[cur + w] = true; stack[sp++] = cur + w; }
            }
            if (comp.size >= minSize) out.add(comp);
        }
        return out;
    }

    public static double quadArea(float[] q) {
        double a = 0;
        for (int i = 0; i < 4; i++) {
            int j = (i + 1) % 4;
            a += (double) q[i * 2] * q[j * 2 + 1] - (double) q[j * 2] * q[i * 2 + 1];
        }
        return Math.abs(a) / 2.0;
    }

    public static double dist(float x1, float y1, float x2, float y2) {
        return Math.hypot(x2 - x1, y2 - y1);
    }

    // ---------- perspective warp ----------
    /** Output size from edge lengths, long side capped. Returns {w,h}. */
    public static int[] warpSize(float[] q, int maxLong) {
        double wTop = dist(q[0], q[1], q[2], q[3]);
        double wBot = dist(q[6], q[7], q[4], q[5]);
        double hLeft = dist(q[0], q[1], q[6], q[7]);
        double hRight = dist(q[2], q[3], q[4], q[5]);
        int w = (int) Math.round(Math.max(wTop, wBot));
        int h = (int) Math.round(Math.max(hLeft, hRight));
        w = Math.max(50, w); h = Math.max(50, h);
        int longest = Math.max(w, h);
        if (longest > maxLong) {
            double s = (double) maxLong / longest;
            w = Math.max(50, (int) Math.round(w * s));
            h = Math.max(50, (int) Math.round(h * s));
        }
        return new int[]{w, h};
    }

    /** Warp ARGB pixels src(sw*sh) from quad q to a dw*dh rectangle. */
    public static int[] warp(int[] src, int sw, int sh, float[] q, int dw, int dh) {
        // Homography mapping dst corners -> src quad.
        double[] dst = {0, 0, dw - 1, 0, dw - 1, dh - 1, 0, dh - 1};
        double[] H = homography(dst, q);
        int[] out = new int[dw * dh];
        if (H == null) { Arrays.fill(out, 0xFFFFFFFF); return out; }
        for (int y = 0; y < dh; y++) for (int x = 0; x < dw; x++) {
            double den = H[6] * x + H[7] * y + 1.0;
            double sx = (H[0] * x + H[1] * y + H[2]) / den;
            double sy = (H[3] * x + H[4] * y + H[5]) / den;
            out[y * dw + x] = bilinear(src, sw, sh, sx, sy);
        }
        return out;
    }

    static int bilinear(int[] src, int sw, int sh, double sx, double sy) {
        if (sx < 0) sx = 0; if (sy < 0) sy = 0;
        if (sx > sw - 1) sx = sw - 1; if (sy > sh - 1) sy = sh - 1;
        int x0 = (int) sx, y0 = (int) sy;
        int x1 = Math.min(sw - 1, x0 + 1), y1 = Math.min(sh - 1, y0 + 1);
        double fx = sx - x0, fy = sy - y0;
        int c00 = src[y0 * sw + x0], c10 = src[y0 * sw + x1];
        int c01 = src[y1 * sw + x0], c11 = src[y1 * sw + x1];
        int r = 0, g = 0, b = 0;
        int[] cs = {c00, c10, c01, c11};
        double[] ws = {(1 - fx) * (1 - fy), fx * (1 - fy), (1 - fx) * fy, fx * fy};
        for (int i = 0; i < 4; i++) {
            r += (int) (((cs[i] >> 16) & 0xFF) * ws[i]);
            g += (int) (((cs[i] >> 8) & 0xFF) * ws[i]);
            b += (int) ((cs[i] & 0xFF) * ws[i]);
        }
        return 0xFF000000 | (clamp(r) << 16) | (clamp(g) << 8) | clamp(b);
    }

    static int clamp(int v) { return v < 0 ? 0 : v > 255 ? 255 : v; }

    // ---------- sharpening (v1.5, pure logic) ----------
    /** Unsharp-mask amounts for levels 0..3 （關/弱/中/強）. */
    public static final double[] SHARPEN_AMOUNTS = {0.0, 0.6, 1.2, 2.0};

    /** Unsharp mask on ARGB pixels: out = src + amount * (src - blur),
     *  blur = separable [1,4,6,4,1]/16 kernel (radius 2). Level 0 (or an
     *  out-of-range level) returns a copy unchanged. Flat areas are
     *  unchanged at any level; results are clamped to 0..255. Input is
     *  never modified. */
    public static int[] sharpen(int[] src, int w, int h, int level) {
        int[] out = src.clone();
        if (level <= 0 || level >= SHARPEN_AMOUNTS.length || w < 3 || h < 3)
            return out;
        double amount = SHARPEN_AMOUNTS[level];
        int[] chan = new int[w * h];
        int[] tmp = new int[w * h];
        int[] blur = new int[w * h];
        for (int shift = 16; shift >= 0; shift -= 8) {
            for (int i = 0; i < src.length; i++)
                chan[i] = (src[i] >> shift) & 0xFF;
            // Horizontal pass.
            for (int y = 0; y < h; y++) {
                int row = y * w;
                for (int x = 0; x < w; x++) {
                    int xm2 = Math.max(0, x - 2), xm1 = Math.max(0, x - 1);
                    int xp1 = Math.min(w - 1, x + 1), xp2 = Math.min(w - 1, x + 2);
                    tmp[row + x] = (chan[row + xm2] + 4 * chan[row + xm1]
                            + 6 * chan[row + x] + 4 * chan[row + xp1]
                            + chan[row + xp2] + 8) >> 4;
                }
            }
            // Vertical pass.
            for (int y = 0; y < h; y++) {
                int ym2 = Math.max(0, y - 2) * w, ym1 = Math.max(0, y - 1) * w;
                int yp1 = Math.min(h - 1, y + 1) * w, yp2 = Math.min(h - 1, y + 2) * w;
                int row = y * w;
                for (int x = 0; x < w; x++) {
                    blur[row + x] = (tmp[ym2 + x] + 4 * tmp[ym1 + x]
                            + 6 * tmp[row + x] + 4 * tmp[yp1 + x]
                            + tmp[yp2 + x] + 8) >> 4;
                }
            }
            for (int i = 0; i < src.length; i++) {
                int v = chan[i] + (int) Math.round(amount * (chan[i] - blur[i]));
                out[i] = (out[i] & ~(0xFF << shift)) | (clamp(v) << shift);
            }
        }
        return out;
    }

    // ---------- perspective aspect estimation (v1.5, pure logic) ----------
    /** Aspect (W/H) implied by image edge lengths, as warpSize uses:
     *  longest horizontal edge / longest vertical edge. Foreshortening
     *  biases this when the document is shot at an angle. */
    public static double edgeAspect(float[] q) {
        double w = Math.max(dist(q[0], q[1], q[2], q[3]),
                dist(q[6], q[7], q[4], q[5]));
        double h = Math.max(dist(q[0], q[1], q[6], q[7]),
                dist(q[2], q[3], q[4], q[5]));
        return h > 0 ? w / h : Double.NaN;
    }

    /** Metric aspect (W/H) of the rectangle behind quad q, estimated
     *  from perspective geometry. H maps the unit square to q; with
     *  camera matrix K (focalPx, principal point assumed at the image
     *  centre), the rectangle's true aspect is |K^-1 h1| / |K^-1 h2|
     *  for the first two columns h1, h2 of H. Returns NaN when the
     *  estimate is unavailable or fails confidence gates (implausible
     *  focal, aspect outside 0.15..6, edges not orthogonal in camera
     *  space, or wild divergence from the edge-length aspect) — the
     *  caller then falls back to edgeAspect/warpSize. This estimates
     *  the ratio only, never the physical size. */
    public static double perspectiveAspect(float[] q, int imgW, int imgH,
                                           double focalPx) {
        if (q == null || imgW <= 0 || imgH <= 0
                || !(focalPx > 0) || Double.isNaN(focalPx)
                || Double.isInfinite(focalPx))
            return Double.NaN;
        double diag = Math.hypot(imgW, imgH);
        if (focalPx < 0.25 * diag || focalPx > 3.0 * diag)
            return Double.NaN;
        double[] unit = {0, 0, 1, 0, 1, 1, 0, 1};
        double[] H = homography(unit, q);
        if (H == null) return Double.NaN;
        double cx = imgW / 2.0, cy = imgH / 2.0;
        // K^-1 h = ((hx - cx*hz)/f, (hy - cy*hz)/f, hz)
        double[] a = {(H[0] - cx * H[6]) / focalPx,
                      (H[3] - cy * H[6]) / focalPx, H[6]};
        double[] b = {(H[1] - cx * H[7]) / focalPx,
                      (H[4] - cy * H[7]) / focalPx, H[7]};
        double na = Math.sqrt(a[0] * a[0] + a[1] * a[1] + a[2] * a[2]);
        double nb = Math.sqrt(b[0] * b[0] + b[1] * b[1] + b[2] * b[2]);
        if (!(na > 0) || !(nb > 0)) return Double.NaN;
        // Rectangle edges are orthogonal in camera space; a large
        // residual means bad corners / focal / non-rectangle.
        double ortho = Math.abs(a[0] * b[0] + a[1] * b[1] + a[2] * b[2])
                / (na * nb);
        if (ortho > 0.40) return Double.NaN;
        double aspect = na / nb;
        if (!(aspect >= 0.15 && aspect <= 6.0)) return Double.NaN;
        double edge = edgeAspect(q);
        if (!(edge > 0)) return Double.NaN;
        double ratio = aspect / edge;
        if (ratio > 2.5 || ratio < 1.0 / 2.5) return Double.NaN;
        return aspect;
    }

    /** Output size for a known aspect: total pixels anchored to the
     *  quad's image area (no invented resolution), long side capped. */
    public static int[] warpSizeAspect(float[] q, int maxLong, double aspect) {
        double area = Math.max(2500.0, quadArea(q));
        double w = Math.sqrt(area * aspect);
        double h = Math.sqrt(area / aspect);
        double longest = Math.max(w, h);
        if (longest > maxLong) {
            double s = maxLong / longest;
            w *= s; h *= s;
        }
        return new int[]{Math.max(50, (int) Math.round(w)),
                         Math.max(50, (int) Math.round(h))};
    }

    // ---------- preset save locations (v1.3, pure logic) ----------
    // Presets are written via MediaStore RELATIVE_PATH, so they need no
    // SAF grant. This matters for the Download root: Android 11+ blocks
    // ACTION_OPEN_DOCUMENT_TREE from granting Download root / storage
    // root / Android/data / Android/obb, but MediaStore can still write
    // there. CUSTOM means a user-picked SAF tree folder instead.
    public static final int LOC_DEFAULT = 0, LOC_DOWNLOAD = 1,
            LOC_DOWNLOAD_DOCSCAN = 2, LOC_PICTURES_DOCSCAN = 3,
            LOC_DOCUMENTS_DOCSCAN = 4, LOC_CUSTOM = 5;

    public static boolean validLoc(int loc) {
        return loc >= LOC_DEFAULT && loc <= LOC_CUSTOM;
    }

    /** MediaStore RELATIVE_PATH for a preset, or null for CUSTOM.
     *  DEFAULT resolves per file type: images Pictures/DocScan,
     *  PDF Documents/DocScan. */
    public static String presetRelativePath(int loc, boolean isPdf) {
        switch (loc) {
            case LOC_DOWNLOAD: return "Download";
            case LOC_DOWNLOAD_DOCSCAN: return "Download/DocScan";
            case LOC_PICTURES_DOCSCAN: return "Pictures/DocScan";
            case LOC_DOCUMENTS_DOCSCAN: return "Documents/DocScan";
            case LOC_CUSTOM: return null;
            case LOC_DEFAULT:
            default:
                return isPdf ? "Documents/DocScan" : "Pictures/DocScan";
        }
    }

    // ---------- round capture button sizing (v1.6, pure logic) ----------
    /** Diameter (dp) for the large round capture button: 88dp normally,
     *  shrinking on short screens so the control area does not squeeze
     *  the preview excessively. Always a perfect circle (w == h). */
    public static int captureButtonDp(int screenHeightDp) {
        if (screenHeightDp <= 0) return 88;
        if (screenHeightDp < 560) return 72;
        if (screenHeightDp < 680) return 80;
        return 88;
    }

    // ---------- magnifier loupe placement (v1.2, pure logic) ----------
    /** Centre for the corner-drag magnifier loupe, in view coordinates.
     *  Default: above the finger so the finger does not cover it; flips
     *  below the finger when there is not enough room above. The result is
     *  clamped so the whole loupe circle stays inside the view (centred
     *  when the view is smaller than the loupe). Returns {cx, cy}. */
    public static float[] loupeCenter(float fingerX, float fingerY,
                                      float viewW, float viewH,
                                      float radius, float gap) {
        float margin = 4f;
        float cx = clampF(fingerX, radius + margin, viewW - radius - margin);
        float cy = fingerY - radius - gap;              // above the finger
        if (cy - radius < margin)                       // no room above:
            cy = fingerY + radius + gap;                // flip below
        cy = clampF(cy, radius + margin, viewH - radius - margin);
        return new float[]{cx, cy};
    }

    private static float clampF(float v, float lo, float hi) {
        if (hi < lo) return (lo + hi) / 2f;             // view too small: centre
        return v < lo ? lo : v > hi ? hi : v;
    }

    /** Solve homography from 4 point correspondences (from -> to). */
    static double[] homography(double[] from, float[] to) {
        double[][] a = new double[8][9];
        for (int i = 0; i < 4; i++) {
            double x = from[i * 2], y = from[i * 2 + 1];
            double u = to[i * 2], v = to[i * 2 + 1];
            a[i * 2]     = new double[]{x, y, 1, 0, 0, 0, -u * x, -u * y, u};
            a[i * 2 + 1] = new double[]{0, 0, 0, x, y, 1, -v * x, -v * y, v};
        }
        // Gaussian elimination with partial pivoting.
        for (int col = 0; col < 8; col++) {
            int piv = col;
            for (int r = col + 1; r < 8; r++)
                if (Math.abs(a[r][col]) > Math.abs(a[piv][col])) piv = r;
            if (Math.abs(a[piv][col]) < 1e-12) return null;
            double[] tmp = a[col]; a[col] = a[piv]; a[piv] = tmp;
            for (int r = 0; r < 8; r++) {
                if (r == col) continue;
                double f = a[r][col] / a[col][col];
                for (int c = col; c < 9; c++) a[r][c] -= f * a[col][c];
            }
        }
        double[] H = new double[8];
        for (int i = 0; i < 8; i++) H[i] = a[i][8] / a[i][i];
        return H;
    }
}
