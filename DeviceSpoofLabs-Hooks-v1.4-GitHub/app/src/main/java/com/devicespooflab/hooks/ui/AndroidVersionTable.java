package com.devicespooflab.hooks.ui;

import com.devicespooflab.hooks.utils.ConfigManager;
import java.util.LinkedHashMap;
import java.util.Map;

/* JADX INFO: loaded from: classes4.dex */
public final class AndroidVersionTable {
    public static final int DEFAULT_INDEX = 10;
    private static final Entry[] ENTRIES = {new Entry(26, "8.0.0", "Android 8 (SDK 26)", "OPR6.170623.013", "2017-08-05"), new Entry(27, "8.1.0", "Android 8.1 (SDK 27)", "OPM7.181205.001", "2018-12-05"), new Entry(28, "9", "Android 9 (SDK 28)", "PQ3A.190801.002", "2019-08-01"), new Entry(29, "10", "Android 10 (SDK 29)", "QQ3A.200805.001", "2020-08-05"), new Entry(30, "11", "Android 11 (SDK 30)", "RQ3A.211001.001", "2021-10-01"), new Entry(31, "12", "Android 12 (SDK 31)", "SQ1A.220205.002", "2022-02-05"), new Entry(32, "12", "Android 12L (SDK 32)", "SQ3A.220705.004", "2022-07-05"), new Entry(33, "13", "Android 13 (SDK 33)", "TQ3A.230901.001", "2023-09-01"), new Entry(34, "14", "Android 14 (SDK 34)", "UQ1A.240205.004", "2024-02-05"), new Entry(35, "15", "Android 15 (SDK 35)", "AP4A.250205.002", "2025-02-05"), new Entry(36, "16", "Android 16 (SDK 36)", "BP4A.251205.006", "2025-12-05"), new Entry(37, "17", "Android 17 (SDK 37)", "CP3A.260905.009", "2026-09-05")};
    static final String[] FINGERPRINT_KEYS = {"ro.build.fingerprint", "ro.product.build.fingerprint", "ro.system.build.fingerprint", "ro.system_ext.build.fingerprint", "ro.vendor.build.fingerprint", "ro.odm.build.fingerprint", "ro.bootimage.build.fingerprint", "ro.system_dlkm.build.fingerprint", "ro.vendor_dlkm.build.fingerprint"};
    static final String[] BUILD_DATE_KEYS = {"ro.build.date", "ro.build.date.utc", "ro.vendor.build.date.utc"};

    public static final class Entry {
        public final String buildId;
        public final String displayName;
        public final String release;
        public final int sdk;
        public final String securityPatch;

        Entry(int sdk, String release, String displayName, String buildId, String securityPatch) {
            this.sdk = sdk;
            this.release = release;
            this.displayName = displayName;
            this.buildId = buildId;
            this.securityPatch = securityPatch;
        }
    }

    public static int size() {
        return ENTRIES.length;
    }

    public static Entry get(int index) {
        if (index < 0) {
            return ENTRIES[0];
        }
        return index >= ENTRIES.length ? ENTRIES[ENTRIES.length - 1] : ENTRIES[index];
    }

    public static int currentIndex() {
        String sdkStr = ConfigManager.getRawProperty("ro.build.version.sdk");
        try {
            int sdk = Integer.parseInt(sdkStr.trim());
            for (int i = 0; i < ENTRIES.length; i++) {
                if (ENTRIES[i].sdk == sdk) {
                    return i;
                }
            }
            return 10;
        } catch (NumberFormatException e) {
            return 10;
        }
    }

    public static Map<String, String> buildUpdates(Entry entry) {
        Map<String, String> out = new LinkedHashMap<>();
        String release = entry.release;
        putVersion(out, release, entry.sdk);
        out.put("ro.build.id", entry.buildId);
        out.put("ro.build.display.id", entry.buildId);
        out.put("ro.product.build.id", entry.buildId);
        out.put("build.id.prefix", buildIdPrefix(entry.buildId));
        out.put("ro.build.version.security_patch", entry.securityPatch);
        for (String key : BUILD_DATE_KEYS) {
            out.put(key, "");
        }
        for (String key2 : FINGERPRINT_KEYS) {
            rewriteFingerprintKey(out, key2, release, entry.buildId);
        }
        rewriteDescription(out, release, entry.buildId);
        return out;
    }

    static void putVersion(Map<String, String> out, String release, int sdkInt) {
        String sdk = Integer.toString(sdkInt);
        out.put("ro.build.version.release", release);
        out.put("ro.build.version.release_or_codename", release);
        out.put("ro.build.version.release_or_preview_display", release);
        out.put("ro.build.version.sdk", sdk);
        out.put("ro.build.version.sdk_full", "");
        out.put("ro.product.build.version.release", release);
        out.put("ro.product.build.version.release_or_codename", release);
        out.put("ro.product.build.version.sdk", sdk);
        String[] strArr = {"vendor", "vendor_dlkm", "odm", "bootimage", "system_dlkm"};
        for (int i = 0; i < 5; i++) {
            String partition = strArr[i];
            out.put("ro.%s.build.version.release".replace("%s", partition), release);
            out.put("ro.%s.build.version.release_or_codename".replace("%s", partition), release);
        }
    }

    static String buildIdPrefix(String buildId) {
        return buildId.length() > 4 ? buildId.substring(0, 4) : buildId;
    }

    private static void rewriteFingerprintKey(Map<String, String> out, String key, String release, String buildId) {
        String fp = ConfigManager.getRawProperty(key);
        String updated = rewriteFingerprint(fp, release, buildId);
        if (updated != null && !updated.isEmpty()) {
            out.put(key, updated);
        }
    }

    static String rewriteFingerprint(String fp, String newRelease, String newBuildId) {
        int colonIdx;
        if (fp == null || fp.isEmpty() || (colonIdx = fp.indexOf(58)) < 0) {
            return fp;
        }
        int releaseEnd = fp.indexOf(47, colonIdx + 1);
        if (releaseEnd < 0) {
            return fp.substring(0, colonIdx + 1) + newRelease;
        }
        int buildIdEnd = fp.indexOf(47, releaseEnd + 1);
        return buildIdEnd < 0 ? fp.substring(0, colonIdx + 1) + newRelease + "/" + newBuildId : fp.substring(0, colonIdx + 1) + newRelease + "/" + newBuildId + fp.substring(buildIdEnd);
    }

    private static void rewriteDescription(Map<String, String> out, String release, String buildId) {
        String desc = ConfigManager.getRawProperty("ro.build.description");
        if (desc == null || desc.isEmpty()) {
            return;
        }
        String[] parts = desc.split(" ");
        if (parts.length >= 2) {
            parts[1] = release;
            if (parts.length >= 3) {
                parts[2] = buildId;
            }
            StringBuilder rebuilt = new StringBuilder(desc.length());
            for (int i = 0; i < parts.length; i++) {
                if (i > 0) {
                    rebuilt.append(' ');
                }
                rebuilt.append(parts[i]);
            }
            out.put("ro.build.description", rebuilt.toString());
        }
    }

    private AndroidVersionTable() {
    }
}
