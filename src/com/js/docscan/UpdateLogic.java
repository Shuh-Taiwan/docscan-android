package com.js.docscan;

/**
 * Pure version-comparison rules for the online update check
 * (GitHub Release tags such as "v1.1.4"). No Android dependencies,
 * so the host test can compile it directly.
 */
public final class UpdateLogic {
    private UpdateLogic() {
    }

    /** Strips a leading v/V and any pre-release/build suffix. */
    public static String normalize(String version) {
        if (version == null) {
            return "";
        }
        String v = version.trim();
        if (v.startsWith("v") || v.startsWith("V")) {
            v = v.substring(1).trim();
        }
        int cut = v.length();
        int dash = v.indexOf('-');
        if (dash >= 0) {
            cut = Math.min(cut, dash);
        }
        int plus = v.indexOf('+');
        if (plus >= 0) {
            cut = Math.min(cut, plus);
        }
        return v.substring(0, cut).trim();
    }

    private static int[] parts(String version) {
        String v = normalize(version);
        if (v.isEmpty()) {
            return new int[0];
        }
        String[] split = v.split("\\.");
        int[] out = new int[split.length];
        for (int i = 0; i < split.length; i++) {
            String digits = split[i].replaceAll("[^0-9].*$", "");
            try {
                out[i] = digits.isEmpty() ? 0 : Integer.parseInt(digits);
            } catch (NumberFormatException e) {
                out[i] = 0;
            }
        }
        return out;
    }

    /** Negative / zero / positive like Comparable.compareTo. */
    public static int compare(String a, String b) {
        int[] pa = parts(a);
        int[] pb = parts(b);
        int n = Math.max(pa.length, pb.length);
        for (int i = 0; i < n; i++) {
            int va = i < pa.length ? pa[i] : 0;
            int vb = i < pb.length ? pb[i] : 0;
            if (va != vb) {
                return va < vb ? -1 : 1;
            }
        }
        return 0;
    }

    /** True only when latest is a strictly newer version. */
    public static boolean isNewer(String current, String latest) {
        if (normalize(latest).isEmpty()) {
            return false;
        }
        return compare(latest, current) > 0;
    }
}
