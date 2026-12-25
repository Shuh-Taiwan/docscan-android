import com.js.docscan.Core;
import com.js.docscan.UpdateLogic;
import com.js.docscan.Str;
import java.util.Locale;

/** Host test: synthetic tilted white document on dark background.
 *  Checks quad detection accuracy and perspective warp output. */
public class TestMain {
    static boolean inside(double x, double y, double[][] q) {
        // Same-side test for convex quad TL,TR,BR,BL.
        int sign = 0;
        for (int i = 0; i < 4; i++) {
            double[] a = q[i], b = q[(i + 1) % 4];
            double cross = (b[0] - a[0]) * (y - a[1]) - (b[1] - a[1]) * (x - a[0]);
            int s = cross > 0 ? 1 : cross < 0 ? -1 : 0;
            if (s != 0) { if (sign == 0) sign = s; else if (s != sign) return false; }
        }
        return true;
    }

    public static void main(String[] args) {
        int w = 800, h = 1000;
        double[][] doc = {{150, 120}, {680, 200}, {620, 880}, {100, 780}};
        int[] argb = new int[w * h];
        int[] gray = new int[w * h];
        for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) {
            boolean in = inside(x, y, doc);
            // Dark desk, white paper with a dark text block in the middle.
            int v = in ? 235 : 40;
            if (in && x > 250 && x < 520 && y > 400 && y < 600) v = 30;
            gray[y * w + x] = v;
            argb[y * w + x] = 0xFF000000 | (v << 16) | (v << 8) | v;
        }
        float[] q = Core.detectQuad(gray, w, h);
        System.out.println("detected quad:");
        double maxErr = 0;
        for (int i = 0; i < 4; i++) {
            double err = Math.hypot(q[i * 2] - doc[i][0], q[i * 2 + 1] - doc[i][1]);
            maxErr = Math.max(maxErr, err);
            System.out.printf("  corner %d: (%.0f,%.0f) true (%.0f,%.0f) err %.1fpx%n",
                    i, q[i * 2], q[i * 2 + 1], doc[i][0], doc[i][1], err);
        }
        int[] size = Core.warpSize(q, 2480);
        int[] out = Core.warp(argb, w, h, q, size[0], size[1]);
        int center = out[(size[1] / 2) * size[0] + size[0] / 2] & 0xFF;
        int cornerPx = out[5 * size[0] + 5] & 0xFF;
        System.out.printf("warp size %dx%d, center(dark text)=%d, corner(paper)=%d%n",
                size[0], size[1], center, cornerPx);

        // Fallback: uniform image must return inset rectangle, not crash.
        int[] flat = new int[400 * 400];
        java.util.Arrays.fill(flat, 200);
        float[] fq = Core.detectQuad(flat, 400, 400);
        System.out.printf("uniform-image fallback quad TL=(%.0f,%.0f) BR=(%.0f,%.0f)%n",
                fq[0], fq[1], fq[4], fq[5]);

        boolean pass = maxErr < 30 && center < 100 && cornerPx > 180
                && size[0] > 300 && size[1] > 300;

        // --- Scene 2: screenshot-like geometry (v1 failure case) ---
        // Target page center-right, partial page at left edge, bright area
        // on top, dark desk right/bottom. v1 merged left page + bright top
        // into the quad (TL/BL went to image edges). v1.1 must not.
        int w2 = 800, h2 = 1000;
        double[][] doc2 = {{150, 280}, {650, 330}, {620, 900}, {120, 850}};
        double[][] leftPage = {{-60, 300}, {105, 285}, {85, 880}, {-60, 900}};
        int[] gray2 = new int[w2 * h2];
        for (int y = 0; y < h2; y++) for (int x = 0; x < w2; x++) {
            int v = 45;                                   // dark desk
            if (y < 225 && x < 540) v = 252;              // bright area on top
            if (inside(x, y, leftPage)) v = 228;          // partial left page
            if (inside(x, y, doc2)) {                     // target page
                v = 235 - y / 40;                         // slight shading
                // text lines
                if (x > 210 && x < 580 && y > 380 && y < 800 && (y % 36) < 7) v = 60;
            }
            gray2[y * w2 + x] = v;
        }
        float[] q2 = Core.detectQuadPlausible(gray2, w2, h2);
        System.out.println("scene2 (left partial page + bright top):");
        double maxErr2 = 1e9;
        if (q2 == null) {
            System.out.println("  NO DETECTION (null)");
        } else {
            maxErr2 = 0;
            for (int i = 0; i < 4; i++) {
                double err = Math.hypot(q2[i * 2] - doc2[i][0], q2[i * 2 + 1] - doc2[i][1]);
                maxErr2 = Math.max(maxErr2, err);
                System.out.printf("  corner %d: (%.0f,%.0f) true (%.0f,%.0f) err %.1fpx%n",
                        i, q2[i * 2], q2[i * 2 + 1], doc2[i][0], doc2[i][1], err);
            }
            System.out.printf("  quad score %.2f%n", Core.quadScore(gray2, w2, h2, q2));
        }
        boolean scene2Pass = q2 != null && maxErr2 < 28
                && q2[0] > 80 && q2[6] > 60; // TL/BL not merged to left image edge
        System.out.println(scene2Pass ? "  SCENE2 PASS" : "  SCENE2 FAIL");

        // Uniform image: plausible detection must be null (overlay hides),
        // while detectQuad still returns the inset fallback.
        float[] uq = Core.detectQuadPlausible(flat, 400, 400);
        System.out.println("uniform plausible=" + (uq == null ? "null (good)" : "non-null (bad)"));
        boolean uniformPass = uq == null && fq[0] > 0 && fq[1] > 0;

        // --- Scene 3: dark narrow brochure on wood slats (v1.3 failure) ---
        // Narrow tall dark-teal brochure (aspect ~1:2.8, ~17% of frame,
        // slight tilt, busy interior: white circles + photo block) on a
        // light-brown wooden slat table whose long dark gap lines run
        // diagonally across the whole frame. v1.3 showed no quad at all.
        int w3 = 480, h3 = 640;
        double[][] doc3 = {{150, 110}, {285, 135}, {255, 520}, {120, 495}};
        int[] argb3 = new int[w3 * h3];
        int[] gray3 = new int[w3 * h3];
        for (int y = 0; y < h3; y++) for (int x = 0; x < w3; x++) {
            // Wood slats: bands along u = y - 0.35x, dark gap lines.
            double u = y - 0.35 * x;
            int band = (int) Math.floor(u / 64.0);
            double frac = u - band * 64.0;
            int r = 205 + (band % 3) * 8, g = 165 + (band % 3) * 6, b = 112;
            int grain = ((x * 31 + y * 17) % 13) - 6;
            r += grain; g += grain;
            if (frac < 5) { r = 78; g = 58; b = 40; }        // gap line
            else if (frac < 9) { r -= 45; g -= 38; b -= 25; } // gap shadow
            if (inside(x, y, doc3)) {
                r = 18; g = 105; b = 105;                    // dark teal
                // Photo-like block across the middle-lower area.
                if (y > 330 && y < 430) {
                    r = 120 + (x % 50); g = 130; b = 120;
                    if ((y % 22) < 8) { r = 70; g = 90; b = 95; }
                }
                // Two large white circles.
                if (Math.hypot(x - 175, y - 255) < 42
                        || Math.hypot(x - 245, y - 262) < 42) {
                    r = 242; g = 242; b = 240;
                    if ((x % 9) < 4 && (y % 9) < 4) { r = 40; g = 40; b = 40; }
                }
                // Light text lines near top and bottom.
                if (((y > 150 && y < 205) || (y > 445 && y < 490))
                        && (y % 16) < 5 && x > 145 && x < 265) {
                    r = 225; g = 235; b = 230;
                }
            }
            int idx = y * w3 + x;
            argb3[idx] = 0xFF000000 | (r << 16) | (g << 8) | b;
            gray3[idx] = (int) (0.299 * r + 0.587 * g + 0.114 * b);
        }
        float[] q3 = Core.detectQuadPlausibleColor(gray3, argb3, w3, h3);
        System.out.println("scene3 (dark narrow brochure on wood slats):");
        double maxErr3 = 1e9;
        if (q3 == null) {
            System.out.println("  NO DETECTION (null)");
        } else {
            maxErr3 = 0;
            for (int i = 0; i < 4; i++) {
                double err = Math.hypot(q3[i * 2] - doc3[i][0], q3[i * 2 + 1] - doc3[i][1]);
                maxErr3 = Math.max(maxErr3, err);
                System.out.printf("  corner %d: (%.0f,%.0f) true (%.0f,%.0f) err %.1fpx%n",
                        i, q3[i * 2], q3[i * 2 + 1], doc3[i][0], doc3[i][1], err);
            }
            System.out.printf("  quad score %.2f%n",
                    Core.quadScoreColor(gray3, argb3, w3, h3, q3));
        }
        boolean scene3Pass = q3 != null && maxErr3 < 22;
        System.out.println(scene3Pass ? "  SCENE3 PASS" : "  SCENE3 FAIL");

        // --- Loupe placement (v1.2): above finger, flip at top, clamp ---
        // View 1080x2000, radius 216 (72dp @3x), gap 90 (30dp @3x).
        float[] mid = Core.loupeCenter(540, 1000, 1080, 2000, 216, 90);
        float[] top = Core.loupeCenter(540, 150, 1080, 2000, 216, 90);
        float[] cornerTL = Core.loupeCenter(10, 10, 1080, 2000, 216, 90);
        float[] cornerBR = Core.loupeCenter(1070, 1990, 1080, 2000, 216, 90);
        float[] tiny = Core.loupeCenter(50, 50, 200, 200, 216, 90);
        System.out.printf("loupe mid=(%.0f,%.0f) top-flip=(%.0f,%.0f) "
                + "TL=(%.0f,%.0f) BR=(%.0f,%.0f) tiny=(%.0f,%.0f)%n",
                mid[0], mid[1], top[0], top[1],
                cornerTL[0], cornerTL[1], cornerBR[0], cornerBR[1],
                tiny[0], tiny[1]);
        boolean loupePass =
                mid[0] == 540 && mid[1] == 1000 - 216 - 90      // above finger
                && top[1] == 150 + 216 + 90                     // flipped below
                && cornerTL[0] == 220 && cornerTL[1] == 10 + 216 + 90
                && cornerBR[0] == 1080 - 220 && cornerBR[1] == 1990 - 216 - 90
                && tiny[0] == 100 && tiny[1] == 100;            // centred
        // Whole circle inside view for all in-view finger positions.
        for (float fx = 0; fx <= 1080; fx += 60)
            for (float fy = 0; fy <= 2000; fy += 60) {
                float[] c = Core.loupeCenter(fx, fy, 1080, 2000, 216, 90);
                if (c[0] - 216 < 0 || c[0] + 216 > 1080
                        || c[1] - 216 < 0 || c[1] + 216 > 2000)
                    loupePass = false;
            }
        System.out.println(loupePass ? "  LOUPE PASS" : "  LOUPE FAIL");

        // --- Language selection (v1.2): auto rules + manual override ---
        boolean langPass = Str.tableComplete()
            && Str.autoLang(Locale.forLanguageTag("zh-TW")) == Str.ZH_TW
            && Str.autoLang(Locale.forLanguageTag("zh-HK")) == Str.ZH_TW
            && Str.autoLang(Locale.forLanguageTag("zh-MO")) == Str.ZH_TW
            && Str.autoLang(Locale.forLanguageTag("zh-Hant")) == Str.ZH_TW
            && Str.autoLang(Locale.forLanguageTag("zh-CN")) == Str.EN
            && Str.autoLang(Locale.forLanguageTag("zh-Hans")) == Str.EN
            && Str.autoLang(Locale.forLanguageTag("zh-SG")) == Str.EN
            && Str.autoLang(Locale.forLanguageTag("zh")) == Str.EN
            && Str.autoLang(Locale.forLanguageTag("en-US")) == Str.EN
            && Str.autoLang(Locale.forLanguageTag("ja-JP")) == Str.JA
            && Str.autoLang(Locale.forLanguageTag("pt-BR")) == Str.PT_BR
            && Str.autoLang(Locale.forLanguageTag("pt-PT")) == Str.PT_BR
            && Str.autoLang(Locale.forLanguageTag("ko-KR")) == Str.KO
            && Str.autoLang(Locale.forLanguageTag("es-ES")) == Str.ES
            && Str.autoLang(Locale.forLanguageTag("fr-FR")) == Str.FR
            && Str.autoLang(Locale.forLanguageTag("de-DE")) == Str.DE
            && Str.autoLang(Locale.forLanguageTag("it-IT")) == Str.EN
            && Str.autoLang(Locale.forLanguageTag("ru-RU")) == Str.EN
            && Str.resolve(Locale.forLanguageTag("zh-CN"), Str.JA) == Str.JA
            && Str.resolve(Locale.forLanguageTag("ja-JP"), Str.PREF_AUTO) == Str.JA
            && Str.resolve(Locale.forLanguageTag("ja-JP"), 99) == Str.JA;
        System.out.println(langPass ? "  LANG PASS (table "
            + Str.KEY_COUNT + " keys x " + Str.LANG_COUNT + " langs)"
            : "  LANG FAIL");

        // --- Preset save locations (v1.3): RELATIVE_PATH mapping ---
        boolean locPass =
                "Pictures/DocScan".equals(Core.presetRelativePath(Core.LOC_DEFAULT, false))
                && "Documents/DocScan".equals(Core.presetRelativePath(Core.LOC_DEFAULT, true))
                && "Download".equals(Core.presetRelativePath(Core.LOC_DOWNLOAD, false))
                && "Download".equals(Core.presetRelativePath(Core.LOC_DOWNLOAD, true))
                && "Download/DocScan".equals(Core.presetRelativePath(Core.LOC_DOWNLOAD_DOCSCAN, false))
                && "Download/DocScan".equals(Core.presetRelativePath(Core.LOC_DOWNLOAD_DOCSCAN, true))
                && "Pictures/DocScan".equals(Core.presetRelativePath(Core.LOC_PICTURES_DOCSCAN, true))
                && "Documents/DocScan".equals(Core.presetRelativePath(Core.LOC_DOCUMENTS_DOCSCAN, false))
                && Core.presetRelativePath(Core.LOC_CUSTOM, false) == null
                && Core.presetRelativePath(Core.LOC_CUSTOM, true) == null
                && Core.validLoc(Core.LOC_DEFAULT) && Core.validLoc(Core.LOC_CUSTOM)
                && !Core.validLoc(-1) && !Core.validLoc(99)
                && "Pictures/DocScan".equals(Core.presetRelativePath(99, false));
        System.out.println(locPass ? "  LOC PASS" : "  LOC FAIL");

        // --- Perspective aspect (v1.5): synthetic projections ---
        // Rectangles of known aspect, tilted about X and/or Y, projected
        // with known focal. Estimator must recover aspect within a few
        // percent and beat the edge-length method at larger tilts.
        boolean aspectPass = true;
        double[] trueAspects = {0.707, 0.35, 1.414};
        double[][] tilts = {{0, 0}, {25, 0}, {45, 0}, {0, 40}, {35, 25}, {55, 0}};
        int iw = 1000, ih = 1400;
        double focal = 1200;
        for (double ta : trueAspects) {
            for (double[] tilt : tilts) {
                double W = ta, H = 1.0;
                double[][] corners = {{-W/2,-H/2},{W/2,-H/2},{W/2,H/2},{-W/2,H/2}};
                double th = Math.toRadians(tilt[0]), ph = Math.toRadians(tilt[1]);
                float[] qq = new float[8];
                for (int i = 0; i < 4; i++) {
                    double x = corners[i][0], y = corners[i][1], z = 0;
                    // rotate about X, then about Y, translate away
                    double y1 = y * Math.cos(th), z1 = y * Math.sin(th);
                    double x2 = x * Math.cos(ph) + z1 * Math.sin(ph);
                    double z2 = -x * Math.sin(ph) + z1 * Math.cos(ph) + 2.4;
                    qq[i*2]   = (float) (iw/2.0 + focal * x2 / z2);
                    qq[i*2+1] = (float) (ih/2.0 + focal * y1 / z2);
                }
                double est = Core.perspectiveAspect(qq, iw, ih, focal);
                double edge = Core.edgeAspect(qq);
                double errPct = Math.abs(est - ta) / ta * 100;
                double edgeErrPct = Math.abs(edge - ta) / ta * 100;
                System.out.printf("aspect true=%.3f tilt=(%.0f,%.0f) est=%.3f "
                        + "(err %.2f%%) edge=%.3f (err %.1f%%)%n",
                        ta, tilt[0], tilt[1], est, errPct, edge, edgeErrPct);
                if (Double.isNaN(est) || errPct > 3.0) aspectPass = false;
                if ((tilt[0] >= 45 || tilt[1] >= 40) && errPct >= edgeErrPct)
                    aspectPass = false;
            }
        }
        // Fallbacks: no focal, absurd focal, degenerate quad -> NaN.
        float[] goodQ = {200, 200, 800, 200, 800, 1100, 200, 1100};
        float[] degenQ = {500, 500, 500, 500, 500, 500, 500, 500};
        boolean aspectFallbackPass =
                Double.isNaN(Core.perspectiveAspect(goodQ, iw, ih, 0))
                && Double.isNaN(Core.perspectiveAspect(goodQ, iw, ih, 10))
                && Double.isNaN(Core.perspectiveAspect(degenQ, iw, ih, focal))
                && Math.abs(Core.perspectiveAspect(goodQ, iw, ih, focal)
                        - 600.0/900.0) < 0.01;
        int[] aspSize = Core.warpSizeAspect(goodQ, 2480, 0.35);
        boolean aspSizePass = Math.max(aspSize[0], aspSize[1]) <= 2480
                && Math.abs((double) aspSize[0] / aspSize[1] - 0.35) < 0.02;
        System.out.printf("aspect fallback=%s size(0.35)=%dx%d%n",
                aspectFallbackPass ? "ok" : "BAD", aspSize[0], aspSize[1]);
        aspectPass = aspectPass && aspectFallbackPass && aspSizePass;
        System.out.println(aspectPass ? "  ASPECT PASS" : "  ASPECT FAIL");

        // --- Sharpen (v1.5): soft edge, flat area, clamping ---
        int sw2 = 64, sh2 = 64;
        int[] soft = new int[sw2 * sh2];
        for (int y = 0; y < sh2; y++) for (int x = 0; x < sw2; x++) {
            // Blurred step edge (logistic), not a linear ramp: unsharp
            // correctly leaves a linear ramp unchanged.
            int v = 80 + (int) Math.round(100.0
                    / (1.0 + Math.exp(-(x - 32) / 1.2)));
            soft[y * sw2 + x] = 0xFF000000 | (v << 16) | (v << 8) | v;
        }
        boolean sharpPass = true;
        int[] prev = null;
        double prevSlope = -1;
        for (int level = 0; level <= 3; level++) {
            int[] outS = Core.sharpen(soft, sw2, sh2, level);
            int flatL = outS[32 * sw2 + 5] & 0xFF;
            int flatR = outS[32 * sw2 + 58] & 0xFF;
            double slope = (outS[32 * sw2 + 34] & 0xFF)
                    - (outS[32 * sw2 + 30] & 0xFF);
            System.out.printf("sharpen level=%d flatL=%d flatR=%d "
                    + "edgeSlope(30->34)=%.0f%n", level, flatL, flatR, slope);
            if (flatL != 80 || flatR != 180) sharpPass = false;
            if (level == 0 && !java.util.Arrays.equals(outS, soft))
                sharpPass = false;
            if (slope <= prevSlope) sharpPass = false;
            for (int c : outS) {
                int r = (c >> 16) & 0xFF, g = (c >> 8) & 0xFF, b = c & 0xFF;
                if (r != g || g != b) sharpPass = false; // gray stays gray
            }
            prevSlope = slope;
            prev = outS;
        }
        System.out.println(sharpPass ? "  SHARPEN PASS" : "  SHARPEN FAIL");

        // --- v1.6: round capture sizing + settings strings/help ---
        boolean uiPass = Core.captureButtonDp(800) == 88
                && Core.captureButtonDp(680) == 88
                && Core.captureButtonDp(679) == 80
                && Core.captureButtonDp(560) == 80
                && Core.captureButtonDp(559) == 72
                && Core.captureButtonDp(0) == 88;
        // Help body complete in all 8 languages: substantial text with
        // multiple sections (blank-line separated), never fallback-empty.
        for (int i = 0; i < Str.LANG_COUNT; i++) {
            String help = Str.get(i, Str.HELP_BODY);
            if (help == null || help.length() < 400
                    || help.split("\\n\\n").length < 6) uiPass = false;
            if (Str.get(i, Str.SETTINGS).isEmpty()
                    || Str.get(i, Str.UPDATE_NOT_CONNECTED).isEmpty()
                    || Str.get(i, Str.CAPTURE_CD).isEmpty()) uiPass = false;
        }
        System.out.println(uiPass ? "  UI16 PASS (captureDp 72/80/88, help 8/8)"
                : "  UI16 FAIL");

        // --- v1.8: update version logic + new strings ---
        boolean updPass = UpdateLogic.isNewer("1.8", "v1.9")
                && UpdateLogic.isNewer("1.8", "1.8.1")
                && !UpdateLogic.isNewer("1.8", "v1.8")
                && !UpdateLogic.isNewer("1.10", "v1.9")
                && UpdateLogic.isNewer("1.9", "v1.10")
                && !UpdateLogic.isNewer("1.8", "")
                && UpdateLogic.normalize("v1.9-beta").equals("1.9");
        for (int i = 0; i < Str.LANG_COUNT; i++) {
            if (Str.get(i, Str.SUPPORT_KOFI).isEmpty()
                    || Str.get(i, Str.UPDATE_MANUAL).isEmpty()
                    || Str.get(i, Str.UPDATE_NO_RELEASE).isEmpty()
                    || Str.get(i, Str.UPDATE_INSTALL_PERM_MSG).isEmpty())
                updPass = false;
        }
        System.out.println(updPass ? "  UPDATE18 PASS (version cmp, strings 8/8)"
                : "  UPDATE18 FAIL");

        pass = pass && scene2Pass && scene3Pass && uniformPass && loupePass && langPass && locPass
                && aspectPass && sharpPass && uiPass && updPass;
        System.out.println(pass ? "HOST TEST PASS" : "HOST TEST FAIL");
        if (!pass) System.exit(1);
    }
}
