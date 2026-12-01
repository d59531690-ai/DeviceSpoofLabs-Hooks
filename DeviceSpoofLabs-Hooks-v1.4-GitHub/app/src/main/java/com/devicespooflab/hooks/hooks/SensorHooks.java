package com.devicespooflab.hooks.hooks;

import android.hardware.Sensor;
import android.hardware.SensorManager;
import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XposedBridge;
import de.robv.android.xposed.XposedHelpers;
import de.robv.android.xposed.callbacks.XC_LoadPackage;
import java.util.ArrayList;
import java.util.List;

/* JADX INFO: loaded from: classes5.dex */
public class SensorHooks {
    private static final String[] DENY = {"goldfish", "ranchu", "emulator", "qemu", "vbox"};
    private static final String TAG = "DeviceSpoofLab-Sensor";

    public static void hook(XC_LoadPackage.LoadPackageParam lpparam) {
        try {
            XposedHelpers.findAndHookMethod(SensorManager.class, "getSensorList", new Object[]{Integer.TYPE, new XC_MethodHook() { // from class: com.devicespooflab.hooks.hooks.SensorHooks.1
                protected void afterHookedMethod(XC_MethodHook.MethodHookParam param) {
                    List<Sensor> orig = (List) param.getResult();
                    param.setResult(SensorHooks.filter(orig));
                }
            }});
        } catch (Throwable t) {
            XposedBridge.log("DeviceSpoofLab-Sensor: failed to hook getSensorList: " + t);
        }
        try {
            XposedHelpers.findAndHookMethod(SensorManager.class, "getDefaultSensor", new Object[]{Integer.TYPE, new XC_MethodHook() { // from class: com.devicespooflab.hooks.hooks.SensorHooks.2
                protected void afterHookedMethod(XC_MethodHook.MethodHookParam param) {
                    Sensor s = (Sensor) param.getResult();
                    if (s != null && SensorHooks.isEmulatorSensor(s)) {
                        param.setResult((Object) null);
                    }
                }
            }});
        } catch (Throwable t2) {
            XposedBridge.log("DeviceSpoofLab-Sensor: failed to hook getDefaultSensor: " + t2);
        }
        try {
            XposedHelpers.findAndHookMethod(SensorManager.class, "getDefaultSensor", new Object[]{Integer.TYPE, Boolean.TYPE, new XC_MethodHook() { // from class: com.devicespooflab.hooks.hooks.SensorHooks.3
                protected void afterHookedMethod(XC_MethodHook.MethodHookParam param) {
                    Sensor s = (Sensor) param.getResult();
                    if (s != null && SensorHooks.isEmulatorSensor(s)) {
                        param.setResult((Object) null);
                    }
                }
            }});
        } catch (Throwable th) {
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static List<Sensor> filter(List<Sensor> orig) {
        if (orig == null) {
            return new ArrayList();
        }
        List<Sensor> kept = new ArrayList<>(orig.size());
        for (Sensor s : orig) {
            if (s != null && !isEmulatorSensor(s)) {
                kept.add(s);
            }
        }
        return kept;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static boolean isEmulatorSensor(Sensor s) {
        String name = nullSafe(s.getName()).toLowerCase();
        String vendor = nullSafe(s.getVendor()).toLowerCase();
        for (String token : DENY) {
            if (name.contains(token) || vendor.contains(token)) {
                return true;
            }
        }
        return false;
    }

    private static String nullSafe(String s) {
        return s == null ? "" : s;
    }
}
