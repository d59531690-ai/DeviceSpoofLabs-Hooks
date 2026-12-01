package com.devicespooflab.hooks.hooks;

import android.os.Process;
import androidx.core.os.EnvironmentCompat;
import com.devicespooflab.hooks.utils.ConfigManager;
import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XposedBridge;
import de.robv.android.xposed.XposedHelpers;
import de.robv.android.xposed.callbacks.XC_LoadPackage;
import java.io.IOException;
import java.lang.reflect.Field;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/* JADX INFO: loaded from: classes5.dex */
public class BuildHooks {
    private static final Pattern HTTP_AGENT = Pattern.compile("(Dalvik/\\S+ \\(Linux; U; Android )[^;)]*?(?:; (.*?))?( Build/[^)]*)?\\)");
    private static final String TAG = "DeviceSpoofLab-Build";
    private static volatile Method sFieldGetOffset;
    private static volatile String sRealHttpAgent;
    private static volatile String sSpoofedHttpAgent;
    private static volatile Object sUnsafe;
    private static volatile boolean sUnsafeLogged;

    public static void hook(XC_LoadPackage.LoadPackageParam lpparam) {
        try {
            Class<?> buildClass = findBuildClass(lpparam.classLoader);
            if (buildClass == null) {
                XposedBridge.log("DeviceSpoofLab-Build: Build class not found");
                return;
            }
            spoofBuildFields(buildClass);
            hookGetSerial(buildClass);
            hookGetRadioVersion(buildClass);
            hookBuildGetString(buildClass);
            hookBuildGetLong(buildClass);
            hookPartitionMethods(lpparam.classLoader);
            spoofVersionFields(lpparam.classLoader);
            spoofHttpAgent();
            if (ConfigManager.isVerboseLoggingEnabled()) {
                XposedBridge.log("DeviceSpoofLab-Build: Successfully spoofed Build static fields and methods");
            }
        } catch (Exception e) {
            XposedBridge.log("DeviceSpoofLab-Build: Failed to hook Build methods: " + e.getMessage());
        }
    }

    public static void refreshStaticFields(ClassLoader classLoader) {
        try {
            Class<?> buildClass = findBuildClass(classLoader);
            if (buildClass == null) {
                XposedBridge.log("DeviceSpoofLab-Build: Build class not found during refresh");
                return;
            }
            spoofBuildFields(buildClass);
            spoofVersionFields(classLoader);
            spoofHttpAgent();
            if (ConfigManager.isVerboseLoggingEnabled()) {
                XposedBridge.log("DeviceSpoofLab-Build: Refreshed Build static fields");
            }
        } catch (Throwable t) {
            XposedBridge.log("DeviceSpoofLab-Build: Failed to refresh Build static fields: " + t.getMessage());
        }
    }

    private static Class<?> findBuildClass(ClassLoader classLoader) {
        Class<?> buildClass = XposedHelpers.findClassIfExists("android.os.Build", classLoader);
        if (buildClass == null) {
            return XposedHelpers.findClassIfExists("android.os.Build", ClassLoader.getSystemClassLoader());
        }
        return buildClass;
    }

    private static void spoofBuildFields(Class<?> buildClass) throws IllegalAccessException, NoSuchMethodException, InstantiationException, ClassNotFoundException, IOException, InvocationTargetException {
        setStringField(buildClass, "BOARD", ConfigManager.getBuildBoard());
        setStringField(buildClass, "BOOTLOADER", ConfigManager.getBuildBootloader());
        setStringField(buildClass, "BRAND", ConfigManager.getBuildBrand());
        setStringField(buildClass, "DEVICE", ConfigManager.getBuildDevice());
        setStringField(buildClass, "DISPLAY", ConfigManager.getBuildDisplay());
        setStringField(buildClass, "FINGERPRINT", ConfigManager.getBuildFingerprint());
        setStringField(buildClass, "HARDWARE", ConfigManager.getBuildHardware());
        setStringField(buildClass, "HOST", prop("ro.build.host", "android-build"));
        setStringField(buildClass, "ID", ConfigManager.getBuildId());
        setStringField(buildClass, "MANUFACTURER", ConfigManager.getBuildManufacturer());
        setStringField(buildClass, "MODEL", ConfigManager.getBuildModel());
        setStringField(buildClass, "ODM_SKU", prop("ro.boot.product.hardware.sku", EnvironmentCompat.MEDIA_UNKNOWN));
        setStringField(buildClass, "PRODUCT", ConfigManager.getBuildProduct());
        setStringField(buildClass, "RADIO", EnvironmentCompat.MEDIA_UNKNOWN);
        setStringField(buildClass, "SERIAL", ConfigManager.getSerial());
        setStringField(buildClass, "SKU", prop("ro.boot.hardware.sku", EnvironmentCompat.MEDIA_UNKNOWN));
        setStringField(buildClass, "SOC_MANUFACTURER", prop("ro.soc.manufacturer", ConfigManager.getBuildManufacturer()));
        setStringField(buildClass, "SOC_MODEL", prop("ro.soc.model", "gs201"));
        setStringField(buildClass, "STRONGBOX_MANUFACTURER", prop("ro.strongbox.manufacturer", "unsupported"));
        setStringField(buildClass, "STRONGBOX_MODEL", prop("ro.strongbox.model", "unsupported"));
        setStringField(buildClass, "TAGS", ConfigManager.getBuildTags());
        long buildTime = getBuildTimeMillis("ro.build.date.utc");
        if (buildTime > 0) {
            setLongField(buildClass, "TIME", buildTime);
        }
        setStringField(buildClass, "TYPE", ConfigManager.getBuildType());
        setStringField(buildClass, "UNKNOWN", EnvironmentCompat.MEDIA_UNKNOWN);
        setStringField(buildClass, "USER", prop("ro.build.user", "android-build"));
        spoofAbiFields(buildClass);
        String buildType = ConfigManager.getBuildType();
        setBooleanField(buildClass, "IS_DEBUGGABLE", propBoolean("ro.debuggable", false));
        setBooleanField(buildClass, "IS_EMULATOR", false);
        setBooleanField(buildClass, "IS_ENG", "eng".equals(buildType));
        setBooleanField(buildClass, "IS_TREBLE_ENABLED", propBoolean("ro.treble.enabled", true));
        setBooleanField(buildClass, "IS_USER", "user".equals(buildType));
        setBooleanField(buildClass, "IS_USERDEBUG", "userdebug".equals(buildType));
    }

    private static void spoofVersionFields(ClassLoader classLoader) throws IllegalAccessException, NoSuchMethodException, InstantiationException, ClassNotFoundException, IOException, InvocationTargetException {
        Class<?> versionClass = XposedHelpers.findClassIfExists("android.os.Build$VERSION", classLoader);
        if (versionClass == null) {
            versionClass = XposedHelpers.findClassIfExists("android.os.Build$VERSION", ClassLoader.getSystemClassLoader());
        }
        if (versionClass == null) {
            return;
        }
        int sdk = ConfigManager.getBuildVersionSdk();
        int previewSdk = propInt("ro.build.version.preview_sdk", 0);
        setStringField(versionClass, "BASE_OS", prop("ro.build.version.base_os", ""));
        setStringField(versionClass, "CODENAME", ConfigManager.getBuildVersionCodename());
        setStringField(versionClass, "INCREMENTAL", ConfigManager.getBuildVersionIncremental());
        setIntField(versionClass, "PREVIEW_SDK_INT", previewSdk);
        setStringField(versionClass, "PREVIEW_SDK_FINGERPRINT", prop("ro.build.version.preview_sdk_fingerprint", "REL"));
        setStringField(versionClass, "RELEASE", ConfigManager.getBuildVersionRelease());
        setStringField(versionClass, "RELEASE_OR_CODENAME", prop("ro.build.version.release_or_codename", ConfigManager.getBuildVersionRelease()));
        setStringField(versionClass, "RELEASE_OR_PREVIEW_DISPLAY", prop("ro.build.version.release_or_preview_display", prop("ro.build.version.release_or_codename", ConfigManager.getBuildVersionRelease())));
        setIntField(versionClass, "RESOURCES_SDK_INT", previewSdk > 0 ? sdk + 1 : sdk);
        setStringField(versionClass, "SDK", String.valueOf(sdk));
        setIntField(versionClass, "SDK_INT", sdk);
        setIntField(versionClass, "SDK_INT_FULL", sdkIntFull(sdk));
        setIntField(versionClass, "RESOURCES_SDK_INT_FULL", sdkIntFull(sdk) + (previewSdk > 0 ? 100000 : 0));
        setStringField(versionClass, "SECURITY_PATCH", ConfigManager.getBuildVersionSecurityPatch());
        setStringArrayField(versionClass, "ACTIVE_CODENAMES", new String[0]);
    }

    private static void spoofAbiFields(Class<?> buildClass) throws IllegalAccessException, NoSuchMethodException, InstantiationException, ClassNotFoundException, IOException, InvocationTargetException {
        if (ConfigManager.isAbiSpoofSuppressed()) {
            return;
        }
        String[] abis = splitCsv(prop("ro.product.cpu.abilist", ""));
        if (abis.length == 0) {
            return;
        }
        String[] abis64 = splitCsv(prop("ro.product.cpu.abilist64", ""));
        String[] abis32 = splitCsv(prop("ro.product.cpu.abilist32", ""));
        setStringArrayField(buildClass, "SUPPORTED_ABIS", abis);
        setStringArrayField(buildClass, "SUPPORTED_64_BIT_ABIS", abis64);
        setStringArrayField(buildClass, "SUPPORTED_32_BIT_ABIS", abis32);
        String[] own = Process.is64Bit() ? abis64 : abis32;
        if (own.length > 0) {
            setStringField(buildClass, "CPU_ABI", own[0]);
            setStringField(buildClass, "CPU_ABI2", own.length > 1 ? own[1] : "");
        }
    }

    private static int sdkIntFull(int sdk) throws IllegalAccessException, NoSuchMethodException, InstantiationException, ClassNotFoundException, IOException, InvocationTargetException {
        String strSubstring = "";
        String full = prop("ro.build.version.sdk_full", "");
        int dot = full.indexOf(46);
        if (dot < 0) {
            strSubstring = full;
        } else {
            try {
                strSubstring = full.substring(0, dot);
            } catch (NumberFormatException e) {
            }
        }
        int major = Integer.parseInt(strSubstring);
        int minor = dot >= 0 ? Integer.parseInt(full.substring(dot + 1)) : 0;
        if (major == sdk && minor >= 0 && minor < 100000) {
            return (100000 * major) + minor;
        }
        return 100000 * sdk;
    }

    private static void spoofHttpAgent() {
        try {
            String current = System.getProperty("http.agent");
            if (current == null) {
                return;
            }
            String real = sRealHttpAgent;
            if (real == null) {
                real = current;
            } else if (!current.equals(sSpoofedHttpAgent) && !current.equals(real)) {
                return;
            }
            Matcher m = HTTP_AGENT.matcher(real);
            if (m.matches()) {
                String release = ConfigManager.getBuildVersionRelease();
                String model = ConfigManager.getBuildModel();
                String buildId = ConfigManager.getBuildId();
                StringBuilder agent = new StringBuilder(m.group(1));
                agent.append((release == null || release.isEmpty()) ? "1.0" : release);
                if (model != null && !model.isEmpty()) {
                    agent.append("; ").append(model);
                } else if (m.group(2) != null) {
                    agent.append("; ").append(m.group(2));
                }
                if (buildId != null && !buildId.isEmpty()) {
                    agent.append(" Build/").append(buildId);
                } else if (m.group(3) != null) {
                    agent.append(m.group(3));
                }
                agent.append(')');
                sRealHttpAgent = real;
                sSpoofedHttpAgent = agent.toString();
                System.setProperty("http.agent", sSpoofedHttpAgent);
            }
        } catch (Throwable t) {
            XposedBridge.log("DeviceSpoofLab-Build: Failed to set http.agent: " + t.getMessage());
        }
    }

    private static void hookGetSerial(Class<?> buildClass) {
        try {
            XposedHelpers.findAndHookMethod(buildClass, "getSerial", new Object[]{new XC_MethodHook() { // from class: com.devicespooflab.hooks.hooks.BuildHooks.1
                protected void beforeHookedMethod(XC_MethodHook.MethodHookParam param) throws Throwable {
                    String v = ConfigManager.getSerial();
                    if (v != null) {
                        param.setResult(v);
                    }
                }
            }});
        } catch (Exception e) {
            XposedBridge.log("DeviceSpoofLab-Build: Failed to hook getSerial(): " + e.getMessage());
        } catch (NoSuchMethodError e2) {
        }
    }

    private static void hookGetRadioVersion(Class<?> buildClass) {
        try {
            XposedHelpers.findAndHookMethod(buildClass, "getRadioVersion", new Object[]{new XC_MethodHook() { // from class: com.devicespooflab.hooks.hooks.BuildHooks.2
                protected void beforeHookedMethod(XC_MethodHook.MethodHookParam param) throws Throwable {
                    String radio = ConfigManager.getSystemProperty("gsm.version.baseband", null);
                    if (radio != null) {
                        param.setResult(radio.isEmpty() ? EnvironmentCompat.MEDIA_UNKNOWN : radio);
                    }
                }
            }});
        } catch (Exception e) {
            XposedBridge.log("DeviceSpoofLab-Build: Failed to hook getRadioVersion(): " + e.getMessage());
        } catch (NoSuchMethodError e2) {
        }
    }

    private static void hookBuildGetString(Class<?> buildClass) {
        try {
            XposedHelpers.findAndHookMethod(buildClass, "getString", new Object[]{String.class, new XC_MethodHook() { // from class: com.devicespooflab.hooks.hooks.BuildHooks.3
                protected void beforeHookedMethod(XC_MethodHook.MethodHookParam param) throws Throwable {
                    String key = (String) param.args[0];
                    String spoofedValue = ConfigManager.getSystemProperty(key, null);
                    if (spoofedValue != null) {
                        param.setResult(spoofedValue.isEmpty() ? EnvironmentCompat.MEDIA_UNKNOWN : spoofedValue);
                    }
                }
            }});
        } catch (Exception e) {
            XposedBridge.log("DeviceSpoofLab-Build: Failed to hook Build.getString(): " + e.getMessage());
        } catch (NoSuchMethodError e2) {
        }
    }

    private static void hookBuildGetLong(Class<?> buildClass) {
        try {
            XposedHelpers.findAndHookMethod(buildClass, "getLong", new Object[]{String.class, Long.TYPE, new XC_MethodHook() { // from class: com.devicespooflab.hooks.hooks.BuildHooks.4
                protected void beforeHookedMethod(XC_MethodHook.MethodHookParam param) throws Throwable {
                    String key = (String) param.args[0];
                    String spoofedValue = ConfigManager.getSystemProperty(key, null);
                    if (spoofedValue == null) {
                        return;
                    }
                    try {
                        param.setResult(Long.valueOf(Long.parseLong(spoofedValue)));
                    } catch (NumberFormatException e) {
                    }
                }
            }});
        } catch (Exception e) {
            XposedBridge.log("DeviceSpoofLab-Build: Failed to hook Build.getLong(): " + e.getMessage());
        } catch (NoSuchMethodError e2) {
        }
    }

    private static void hookPartitionMethods(ClassLoader classLoader) {
        Class<?> partitionClass = XposedHelpers.findClassIfExists("android.os.Build$Partition", classLoader);
        if (partitionClass == null) {
            partitionClass = XposedHelpers.findClassIfExists("android.os.Build$Partition", ClassLoader.getSystemClassLoader());
        }
        if (partitionClass == null) {
            return;
        }
        try {
            XposedHelpers.findAndHookMethod(partitionClass, "getFingerprint", new Object[]{new XC_MethodHook() { // from class: com.devicespooflab.hooks.hooks.BuildHooks.5
                protected void afterHookedMethod(XC_MethodHook.MethodHookParam param) throws Throwable {
                    String partitionName = BuildHooks.getPartitionName(param.thisObject);
                    String spoofedValue = BuildHooks.getPartitionFingerprint(partitionName);
                    if (spoofedValue != null) {
                        param.setResult(spoofedValue);
                    }
                }
            }});
        } catch (Exception e) {
            XposedBridge.log("DeviceSpoofLab-Build: Failed to hook Partition.getFingerprint(): " + e.getMessage());
        } catch (NoSuchMethodError e2) {
        }
        try {
            XposedHelpers.findAndHookMethod(partitionClass, "getBuildTimeMillis", new Object[]{new XC_MethodHook() { // from class: com.devicespooflab.hooks.hooks.BuildHooks.6
                protected void afterHookedMethod(XC_MethodHook.MethodHookParam param) throws Throwable {
                    String partitionName = BuildHooks.getPartitionName(param.thisObject);
                    long time = BuildHooks.getBuildTimeMillis((partitionName == null || partitionName.isEmpty()) ? "ro.build.date.utc" : "ro." + partitionName + ".build.date.utc");
                    if (time > 0) {
                        param.setResult(Long.valueOf(time));
                    }
                }
            }});
        } catch (Exception e3) {
            XposedBridge.log("DeviceSpoofLab-Build: Failed to hook Partition.getBuildTimeMillis(): " + e3.getMessage());
        } catch (NoSuchMethodError e4) {
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static String getPartitionName(Object partition) {
        try {
            Object name = XposedHelpers.callMethod(partition, "getName", new Object[0]);
            if (name instanceof String) {
                return (String) name;
            }
            return null;
        } catch (Throwable th) {
            return null;
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static String getPartitionFingerprint(String partitionName) throws IllegalAccessException, NoSuchMethodException, InstantiationException, ClassNotFoundException, IOException, InvocationTargetException {
        if (partitionName == null || partitionName.isEmpty()) {
            return ConfigManager.getBuildFingerprint();
        }
        String value = ConfigManager.getSystemProperty("ro." + partitionName + ".build.fingerprint", null);
        return value != null ? value : ConfigManager.getBuildFingerprint();
    }

    private static void setStringField(Class<?> clazz, String fieldName, String value) {
        if (value == null) {
            return;
        }
        setStaticField(clazz, fieldName, value);
    }

    private static void setStringArrayField(Class<?> clazz, String fieldName, String[] value) {
        if (value == null) {
            return;
        }
        setStaticField(clazz, fieldName, value);
    }

    private static void setIntField(Class<?> clazz, String fieldName, int value) {
        setStaticField(clazz, fieldName, Integer.valueOf(value));
    }

    private static void setBooleanField(Class<?> clazz, String fieldName, boolean value) {
        setStaticField(clazz, fieldName, Boolean.valueOf(value));
    }

    private static void setLongField(Class<?> clazz, String fieldName, long value) {
        setStaticField(clazz, fieldName, Long.valueOf(value));
    }

    private static void setStaticField(Class<?> clazz, String fieldName, Object value) {
        try {
            Field field = XposedHelpers.findField(clazz, fieldName);
            try {
                field.set(null, value);
            } catch (IllegalAccessException e) {
                putStaticWithUnsafe(field, value);
            }
        } catch (NoSuchFieldError e2) {
        } catch (Throwable t) {
            XposedBridge.log("DeviceSpoofLab-Build: Failed to set " + clazz.getName() + "." + fieldName + ": " + t.getMessage());
        }
    }

    private static void putStaticWithUnsafe(Field field, Object value) throws Throwable {
        String writer;
        Class<?> valueType;
        if (sUnsafe == null) {
            Field theUnsafe = Class.forName("sun.misc.Unsafe").getDeclaredField("theUnsafe");
            theUnsafe.setAccessible(true);
            sFieldGetOffset = Field.class.getMethod("getOffset", new Class[0]);
            sUnsafe = theUnsafe.get(null);
        }
        Class<?> type = field.getType();
        if (type == Integer.TYPE) {
            writer = "putInt";
            valueType = Integer.TYPE;
        } else if (type == Long.TYPE) {
            writer = "putLong";
            valueType = Long.TYPE;
        } else if (type == Boolean.TYPE) {
            writer = "putBoolean";
            valueType = Boolean.TYPE;
        } else if (!type.isPrimitive() && type.isInstance(value)) {
            writer = "putObject";
            valueType = Object.class;
        } else {
            throw new IllegalArgumentException("no Unsafe write for " + type.getName());
        }
        long offset = ((Integer) sFieldGetOffset.invoke(field, new Object[0])).intValue();
        sUnsafe.getClass().getMethod(writer, Object.class, Long.TYPE, valueType).invoke(sUnsafe, field.getDeclaringClass(), Long.valueOf(offset), value);
        if (!sUnsafeLogged && ConfigManager.isVerboseLoggingEnabled()) {
            sUnsafeLogged = true;
            XposedBridge.log("DeviceSpoofLab-Build: static final writes blocked (target SDK 37+), using Unsafe");
        }
    }

    private static String prop(String key, String defaultValue) throws IllegalAccessException, NoSuchMethodException, InstantiationException, ClassNotFoundException, IOException, InvocationTargetException {
        String value = ConfigManager.getSystemProperty(key, null);
        return (value == null || value.isEmpty()) ? defaultValue : value;
    }

    private static int propInt(String key, int defaultValue) throws IllegalAccessException, NoSuchMethodException, InstantiationException, ClassNotFoundException, IOException, InvocationTargetException {
        String value = prop(key, String.valueOf(defaultValue));
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException e) {
            return defaultValue;
        }
    }

    private static boolean propBoolean(String key, boolean defaultValue) throws IllegalAccessException, NoSuchMethodException, InstantiationException, ClassNotFoundException, IOException, InvocationTargetException {
        String value = prop(key, String.valueOf(defaultValue));
        return "1".equals(value) || "true".equalsIgnoreCase(value);
    }

    private static long propLong(String key, long defaultValue) throws IllegalAccessException, NoSuchMethodException, InstantiationException, ClassNotFoundException, IOException, InvocationTargetException {
        String value = prop(key, String.valueOf(defaultValue));
        try {
            return Long.parseLong(value);
        } catch (NumberFormatException e) {
            return defaultValue;
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static long getBuildTimeMillis(String key) throws IllegalAccessException, NoSuchMethodException, InstantiationException, ClassNotFoundException, IOException, InvocationTargetException {
        long seconds = propLong(key, -1L);
        if (seconds > 0) {
            return 1000 * seconds;
        }
        return -1L;
    }

    private static String[] splitCsv(String value) {
        if (value == null || value.trim().isEmpty()) {
            return new String[0];
        }
        String[] rawValues = value.split(",");
        int count = 0;
        for (String rawValue : rawValues) {
            if (!rawValue.trim().isEmpty()) {
                count++;
            }
        }
        String[] values = new String[count];
        int index = 0;
        for (String rawValue2 : rawValues) {
            String trimmed = rawValue2.trim();
            if (!trimmed.isEmpty()) {
                values[index] = trimmed;
                index++;
            }
        }
        return values;
    }
}
