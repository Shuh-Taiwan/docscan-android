package com.js.docscan;

/** Reserved GitHub update route (v1.6). NOT connected yet.
 *
 *  TODO (when JS's GitHub space is ready):
 *  1. Fill in GITHUB_OWNER and GITHUB_REPO below.
 *  2. Add the INTERNET permission to AndroidManifest.xml (deliberately
 *     absent now — the app is fully offline in v1.6).
 *  3. Implement the check: GET
 *     https://api.github.com/repos/{owner}/{repo}/releases/latest
 *     compare tag_name with the installed versionName, and offer the
 *     release APK asset download. No network code exists yet; the
 *     update screen only reports "not connected". */
public final class UpdateConfig {
    private UpdateConfig() {}

    // TODO: fill in when the GitHub space is ready (owner / repo name).
    public static final String GITHUB_OWNER = "";
    public static final String GITHUB_REPO = "";

    /** True only once both coordinates are filled in. */
    public static boolean isConfigured() {
        return GITHUB_OWNER.length() > 0 && GITHUB_REPO.length() > 0;
    }
}
