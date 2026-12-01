package com.devicespooflab.hooks.ui;

import com.devicespooflab.hooks.utils.ConfigManager;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

/* JADX INFO: loaded from: classes4.dex */
public final class DeviceProfile {
    private static final String[] PARTITIONS = {"product", "system", "system_ext", "vendor", "vendor_dlkm", "odm", "bootimage", "system_dlkm"};
    private static final String[] PRESET_ONLY_KEYS = {"ro.build.host", "ro.build.user", "ro.build.version.base_os", "ro.product.first_api_level", "gsm.version.baseband", "ro.product.cpu.abilist", "ro.product.cpu.abilist64", "ro.product.cpu.abilist32", "ro.strongbox.manufacturer", "ro.strongbox.model", "kernel.osrelease", "kernel.version"};
    public int cpuCores;
    public int density;
    public long memoryKb;
    public int screenH;
    public int screenW;
    public int sdk;
    public String brand = "";
    public String manufacturer = "";
    public String model = "";
    public String marketName = "";
    public String name = "";
    public String device = "";
    public String board = "";
    public String hardware = "";
    public String platform = "";
    public String socManufacturer = "";
    public String socModel = "";
    public String buildId = "";
    public String incremental = "";
    public String securityPatch = "";
    public String release = "";
    public String fingerprint = "";
    public String characteristics = "";
    public String bootloaderPrefix = "";
    public String gpuVendor = "";
    public String gpuRenderer = "";
    public String egl = "";
    public String vulkan = "";
    public final Map<String, String> props = new LinkedHashMap();

    public Map<String, String> toProperties() {
        String str;
        Map<String, String> out = new LinkedHashMap<>();
        out.put("ro.product.brand", this.brand);
        out.put("ro.product.manufacturer", this.manufacturer);
        out.put("ro.product.model", this.model);
        out.put("ro.product.name", this.name);
        out.put("ro.product.device", this.device);
        out.put("ro.product.board", this.board);
        for (String partition : PARTITIONS) {
            out.put("ro.product." + partition + ".brand", this.brand);
            out.put("ro.product." + partition + ".manufacturer", this.manufacturer);
            out.put("ro.product." + partition + ".model", this.model);
            out.put("ro.product." + partition + ".name", this.name);
            out.put("ro.product." + partition + ".device", this.device);
        }
        out.put("ro.hardware", this.hardware);
        out.put("ro.boot.hardware", this.hardware);
        out.put("ro.board.platform", this.platform);
        out.put("ro.soc.manufacturer", this.socManufacturer);
        out.put("ro.soc.model", this.socModel);
        out.put("ro.hardware.gralloc", "");
        out.put("ro.hardware.power", "");
        out.put("ro.build.id", this.buildId);
        out.put("ro.build.display.id", this.buildId);
        out.put("ro.product.build.id", this.buildId);
        out.put("build.id.prefix", AndroidVersionTable.buildIdPrefix(this.buildId));
        out.put("ro.build.version.incremental", this.incremental);
        out.put("ro.product.build.version.incremental", this.incremental);
        out.put("ro.build.version.security_patch", this.securityPatch);
        AndroidVersionTable.putVersion(out, this.release, this.sdk);
        if (allSet(this.name, this.release, this.buildId, this.incremental)) {
            str = this.name + "-user " + this.release + " " + this.buildId + " " + this.incremental + " release-keys";
        } else {
            str = "";
        }
        out.put("ro.build.description", str);
        out.put("ro.build.flavor", this.name.isEmpty() ? "" : this.name + "-user");
        out.put("ro.build.product", this.device);
        out.put("ro.build.device", this.device);
        out.put("ro.build.characteristics", this.characteristics);
        String fp = fingerprint();
        for (String key : AndroidVersionTable.FINGERPRINT_KEYS) {
            out.put(key, fp);
        }
        out.put("bootloader.prefix", this.bootloaderPrefix);
        out.put("ro.bootloader", "");
        out.put("gpu.vendor", this.gpuVendor);
        out.put("gpu.renderer", this.gpuRenderer);
        out.put("gpu.unmasked_vendor", this.gpuVendor);
        out.put("gpu.unmasked_renderer", this.gpuRenderer);
        String vulkanName = this.vulkan.isEmpty() ? this.egl : this.vulkan;
        out.put("ro.hardware.egl", this.egl);
        out.put("ro.hardware.vulkan", vulkanName);
        out.put("ro.boot.hardware.vulkan", vulkanName);
        out.put("screen.width", number(this.screenW));
        out.put("screen.height", number(this.screenH));
        out.put("screen.density", number(this.density));
        out.put("ro.sf.lcd_density", number(this.density));
        out.put("memory.total_kb", number(this.memoryKb));
        out.put("memory.available_kb", "");
        out.put("hardware.cpu.cores", number(this.cpuCores));
        for (String key2 : AndroidVersionTable.BUILD_DATE_KEYS) {
            out.put(key2, "");
        }
        for (String key3 : PRESET_ONLY_KEYS) {
            out.put(key3, "");
        }
        out.putAll(this.props);
        return out;
    }

    public static Map<String, String> changedProperties(DeviceProfile before, DeviceProfile after) {
        Map<String, String> old = before.toProperties();
        Map<String, String> out = new LinkedHashMap<>();
        for (Map.Entry<String, String> e : after.toProperties().entrySet()) {
            if (!e.getValue().equals(old.get(e.getKey()))) {
                out.put(e.getKey(), e.getValue());
            }
        }
        if (out.containsKey("ro.build.id") || out.containsKey("ro.build.version.security_patch")) {
            for (String key : AndroidVersionTable.BUILD_DATE_KEYS) {
                if (!raw(key).isEmpty()) {
                    out.put(key, "");
                }
            }
        }
        return out;
    }

    public static DeviceProfile fromConfig() {
        DeviceProfile p = new DeviceProfile();
        p.brand = raw("ro.product.brand");
        p.manufacturer = raw("ro.product.manufacturer");
        p.model = raw("ro.product.model");
        p.name = raw("ro.product.name");
        p.device = raw("ro.product.device");
        p.board = raw("ro.product.board");
        p.hardware = raw("ro.hardware");
        p.platform = raw("ro.board.platform");
        p.socManufacturer = raw("ro.soc.manufacturer");
        p.socModel = raw("ro.soc.model");
        p.buildId = raw("ro.build.id");
        p.incremental = raw("ro.build.version.incremental");
        p.securityPatch = raw("ro.build.version.security_patch");
        p.release = raw("ro.build.version.release");
        p.sdk = (int) parse(raw("ro.build.version.sdk"));
        p.characteristics = raw("ro.build.characteristics");
        p.bootloaderPrefix = raw("bootloader.prefix");
        p.gpuVendor = raw("gpu.vendor");
        p.gpuRenderer = raw("gpu.renderer");
        p.egl = raw("ro.hardware.egl");
        String vulkanName = raw("ro.hardware.vulkan");
        p.vulkan = vulkanName.equals(p.egl) ? "" : vulkanName;
        p.screenW = (int) parse(raw("screen.width"));
        p.screenH = (int) parse(raw("screen.height"));
        p.density = (int) parse(raw("screen.density"));
        p.memoryKb = parse(raw("memory.total_kb"));
        p.cpuCores = (int) parse(raw("hardware.cpu.cores"));
        String fp = raw("ro.build.fingerprint");
        p.fingerprint = fp.equals(p.derivedFingerprint()) ? "" : fp;
        return p;
    }

    public String fingerprint() {
        return this.fingerprint.isEmpty() ? derivedFingerprint() : this.fingerprint;
    }

    public String label() {
        String product = (this.marketName.isEmpty() || this.marketName.equals(this.model)) ? this.model : this.marketName + " (" + this.model + ")";
        return displayBrand() + " · " + product + " · Android " + this.release;
    }

    public String displayName() {
        if (this.model.toLowerCase(Locale.ROOT).startsWith(this.brand.toLowerCase(Locale.ROOT))) {
            return this.model;
        }
        return (displayBrand() + " " + this.model).trim();
    }

    private String derivedFingerprint() {
        return !allSet(this.brand, this.name, this.device, this.release, this.buildId, this.incremental) ? "" : this.brand + "/" + this.name + "/" + this.device + ":" + this.release + "/" + this.buildId + "/" + this.incremental + ":user/release-keys";
    }

    private String displayBrand() {
        return this.brand.isEmpty() ? "" : this.brand.substring(0, 1).toUpperCase(Locale.ROOT) + this.brand.substring(1);
    }

    private static boolean allSet(String... values) {
        for (String v : values) {
            if (v.isEmpty()) {
                return false;
            }
        }
        return true;
    }

    private static String raw(String key) {
        return ConfigManager.getRawProperty(key);
    }

    private static long parse(String value) {
        try {
            return Long.parseLong(value.trim());
        } catch (NumberFormatException e) {
            return 0L;
        }
    }

    private static String number(long value) {
        return value > 0 ? Long.toString(value) : "";
    }
}
