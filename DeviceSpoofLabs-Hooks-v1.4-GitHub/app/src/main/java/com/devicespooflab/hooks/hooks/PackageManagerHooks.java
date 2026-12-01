package com.devicespooflab.hooks.hooks;

import android.content.pm.FeatureInfo;
import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XposedBridge;
import de.robv.android.xposed.XposedHelpers;
import de.robv.android.xposed.callbacks.XC_LoadPackage;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/* JADX INFO: loaded from: classes5.dex */
public class PackageManagerHooks {
    private static final Set<String> BASELINE_FEATURES = new HashSet(Arrays.asList("android.hardware.camera", "android.hardware.camera.any", "android.hardware.camera.autofocus", "android.hardware.camera.flash", "android.hardware.camera.front", "android.hardware.sensor.accelerometer", "android.hardware.telephony", "android.hardware.telephony.gsm", "android.hardware.wifi", "android.hardware.wifi.direct", "android.hardware.bluetooth", "android.hardware.bluetooth_le", "android.hardware.touchscreen", "android.hardware.touchscreen.multitouch", "android.hardware.touchscreen.multitouch.distinct", "android.hardware.touchscreen.multitouch.jazzhand", "android.hardware.screen.portrait", "android.hardware.screen.landscape", "android.hardware.location", "android.hardware.location.gps", "android.hardware.location.network", "android.hardware.audio.output", "android.hardware.microphone", "android.hardware.usb.host", "android.hardware.usb.accessory", "android.software.device_admin", "android.software.managed_users", "android.software.webview", "android.software.backup", "android.software.app_widgets", "android.software.home_screen", "android.software.input_methods", "android.software.autofill", "android.software.verified_boot", "android.software.secure_lock_screen"));
    private static final Set<String> DENIED_FEATURES = new HashSet(Arrays.asList("android.hardware.sensor.emulator", "goldfish"));
    private static final String TAG = "DeviceSpoofLab-PackageManager";

    public static void hook(XC_LoadPackage.LoadPackageParam lpparam) {
        try {
            Class<?> appPackageManagerClass = XposedHelpers.findClassIfExists("android.app.ApplicationPackageManager", lpparam.classLoader);
            if (appPackageManagerClass != null) {
                hookHasSystemFeature(appPackageManagerClass);
                hookGetSystemAvailableFeatures(appPackageManagerClass);
            }
        } catch (Exception e) {
            XposedBridge.log("DeviceSpoofLab-PackageManager: Failed to hook PackageManager: " + e.getMessage());
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static boolean isDenied(String feature) {
        String lower = feature.toLowerCase();
        for (String denied : DENIED_FEATURES) {
            if (lower.contains(denied)) {
                return true;
            }
        }
        return false;
    }

    private static void hookHasSystemFeature(Class<?> pmClass) {
        try {
            XposedHelpers.findAndHookMethod(pmClass, "hasSystemFeature", new Object[]{String.class, new XC_MethodHook() { // from class: com.devicespooflab.hooks.hooks.PackageManagerHooks.1
                protected void afterHookedMethod(XC_MethodHook.MethodHookParam param) throws Throwable {
                    String feature = (String) param.args[0];
                    if (feature != null) {
                        if (!PackageManagerHooks.isDenied(feature)) {
                            if (PackageManagerHooks.BASELINE_FEATURES.contains(feature)) {
                                param.setResult(true);
                                return;
                            }
                            return;
                        }
                        param.setResult(false);
                    }
                }
            }});
        } catch (Exception e) {
            XposedBridge.log("DeviceSpoofLab-PackageManager: Failed to hook hasSystemFeature(String): " + e.getMessage());
        }
        try {
            XposedHelpers.findAndHookMethod(pmClass, "hasSystemFeature", new Object[]{String.class, Integer.TYPE, new XC_MethodHook() { // from class: com.devicespooflab.hooks.hooks.PackageManagerHooks.2
                protected void afterHookedMethod(XC_MethodHook.MethodHookParam param) throws Throwable {
                    String feature = (String) param.args[0];
                    if (feature != null) {
                        if (PackageManagerHooks.isDenied(feature)) {
                            param.setResult(false);
                        } else if (((Integer) param.args[1]).intValue() <= 0 && PackageManagerHooks.BASELINE_FEATURES.contains(feature)) {
                            param.setResult(true);
                        }
                    }
                }
            }});
        } catch (Exception e2) {
            XposedBridge.log("DeviceSpoofLab-PackageManager: Failed to hook hasSystemFeature(String, int): " + e2.getMessage());
        }
    }

    private static void hookGetSystemAvailableFeatures(Class<?> pmClass) {
        try {
            XposedHelpers.findAndHookMethod(pmClass, "getSystemAvailableFeatures", new Object[]{new XC_MethodHook() { // from class: com.devicespooflab.hooks.hooks.PackageManagerHooks.3
                protected void afterHookedMethod(XC_MethodHook.MethodHookParam param) throws Throwable {
                    Object result = param.getResult();
                    if (!(result instanceof FeatureInfo[])) {
                        return;
                    }
                    FeatureInfo[] features = (FeatureInfo[]) result;
                    List<FeatureInfo> listed = new ArrayList<>(features.length);
                    Set<String> missing = new HashSet<>(PackageManagerHooks.BASELINE_FEATURES);
                    boolean changed = false;
                    int length = features.length;
                    for (int i = 0; i < length; i++) {
                        FeatureInfo feature = features[i];
                        String name = feature == null ? null : feature.name;
                        if (name != null && PackageManagerHooks.isDenied(name)) {
                            changed = true;
                        } else {
                            if (name != null) {
                                missing.remove(name);
                            }
                            listed.add(feature);
                        }
                    }
                    for (String name2 : missing) {
                        FeatureInfo added = new FeatureInfo();
                        added.name = name2;
                        listed.add(added);
                        changed = true;
                    }
                    if (changed) {
                        param.setResult(listed.toArray(new FeatureInfo[0]));
                    }
                }
            }});
        } catch (Exception e) {
            XposedBridge.log("DeviceSpoofLab-PackageManager: Failed to hook getSystemAvailableFeatures(): " + e.getMessage());
        }
    }
}
