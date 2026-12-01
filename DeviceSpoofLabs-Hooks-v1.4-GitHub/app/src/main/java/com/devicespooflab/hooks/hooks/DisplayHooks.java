package com.devicespooflab.hooks.hooks;

import android.graphics.Point;
import android.graphics.Rect;
import android.util.DisplayMetrics;
import android.view.Display;
import com.devicespooflab.hooks.utils.ConfigManager;
import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XposedBridge;
import de.robv.android.xposed.XposedHelpers;
import de.robv.android.xposed.callbacks.XC_LoadPackage;

/* JADX INFO: loaded from: classes5.dex */
public class DisplayHooks {
    private static final String TAG = "DeviceSpoofLab-Display";

    public static void hook(XC_LoadPackage.LoadPackageParam lpparam) {
        try {
            hookDisplayMethods();
            hookWindowMetrics(lpparam);
        } catch (Throwable t) {
            XposedBridge.log("DeviceSpoofLab-Display: init failed: " + t);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static boolean enabled() {
        return ConfigManager.isDisplaySpoofEnabled();
    }

    private static void hookDisplayMethods() {
        try {
            XposedHelpers.findAndHookMethod(Display.class, "getRealMetrics", new Object[]{DisplayMetrics.class, new XC_MethodHook() { // from class: com.devicespooflab.hooks.hooks.DisplayHooks.1
                protected void afterHookedMethod(XC_MethodHook.MethodHookParam param) {
                    DisplayMetrics dm = (DisplayMetrics) param.args[0];
                    if (DisplayHooks.enabled()) {
                        DisplayHooks.applySpoofedMetrics(dm);
                    }
                }
            }});
        } catch (Throwable t) {
            logFail("Display.getRealMetrics", t);
        }
        try {
            XposedHelpers.findAndHookMethod(Display.class, "getMetrics", new Object[]{DisplayMetrics.class, new XC_MethodHook() { // from class: com.devicespooflab.hooks.hooks.DisplayHooks.2
                protected void afterHookedMethod(XC_MethodHook.MethodHookParam param) {
                    DisplayMetrics dm = (DisplayMetrics) param.args[0];
                    if (DisplayHooks.enabled()) {
                        DisplayHooks.applySpoofedMetrics(dm);
                    }
                }
            }});
        } catch (Throwable t2) {
            logFail("Display.getMetrics", t2);
        }
        try {
            XposedHelpers.findAndHookMethod(Display.class, "getRealSize", new Object[]{Point.class, new XC_MethodHook() { // from class: com.devicespooflab.hooks.hooks.DisplayHooks.3
                protected void afterHookedMethod(XC_MethodHook.MethodHookParam param) {
                    Point p = (Point) param.args[0];
                    if (p != null && DisplayHooks.enabled()) {
                        p.x = ConfigManager.getScreenWidth();
                        p.y = ConfigManager.getScreenHeight();
                    }
                }
            }});
        } catch (Throwable t3) {
            logFail("Display.getRealSize", t3);
        }
        try {
            XposedHelpers.findAndHookMethod(Display.class, "getSize", new Object[]{Point.class, new XC_MethodHook() { // from class: com.devicespooflab.hooks.hooks.DisplayHooks.4
                protected void afterHookedMethod(XC_MethodHook.MethodHookParam param) {
                    Point p = (Point) param.args[0];
                    if (p != null && DisplayHooks.enabled()) {
                        p.x = ConfigManager.getScreenWidth();
                        p.y = ConfigManager.getScreenHeight();
                    }
                }
            }});
        } catch (Throwable t4) {
            logFail("Display.getSize", t4);
        }
        try {
            XposedHelpers.findAndHookMethod(Display.class, "getWidth", new Object[]{new XC_MethodHook() { // from class: com.devicespooflab.hooks.hooks.DisplayHooks.5
                protected void afterHookedMethod(XC_MethodHook.MethodHookParam param) {
                    if (DisplayHooks.enabled()) {
                        param.setResult(Integer.valueOf(ConfigManager.getScreenWidth()));
                    }
                }
            }});
        } catch (Throwable th) {
        }
        try {
            XposedHelpers.findAndHookMethod(Display.class, "getHeight", new Object[]{new XC_MethodHook() { // from class: com.devicespooflab.hooks.hooks.DisplayHooks.6
                protected void afterHookedMethod(XC_MethodHook.MethodHookParam param) {
                    if (DisplayHooks.enabled()) {
                        param.setResult(Integer.valueOf(ConfigManager.getScreenHeight()));
                    }
                }
            }});
        } catch (Throwable th2) {
        }
    }

    private static void hookWindowMetrics(XC_LoadPackage.LoadPackageParam lpparam) {
        Class<?> wmClass = XposedHelpers.findClassIfExists("android.view.WindowMetrics", lpparam.classLoader);
        if (wmClass == null) {
            return;
        }
        try {
            XposedHelpers.findAndHookMethod(wmClass, "getBounds", new Object[]{new XC_MethodHook() { // from class: com.devicespooflab.hooks.hooks.DisplayHooks.7
                protected void afterHookedMethod(XC_MethodHook.MethodHookParam param) {
                    if (DisplayHooks.enabled()) {
                        param.setResult(new Rect(0, 0, ConfigManager.getScreenWidth(), ConfigManager.getScreenHeight()));
                    }
                }
            }});
        } catch (Throwable t) {
            logFail("WindowMetrics.getBounds", t);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static void applySpoofedMetrics(DisplayMetrics dm) {
        if (dm == null) {
            return;
        }
        int w = ConfigManager.getScreenWidth();
        int h = ConfigManager.getScreenHeight();
        int densityDpi = ConfigManager.getScreenDensity();
        float density = densityDpi / 160.0f;
        float fontScale = dm.density > 0.0f ? dm.scaledDensity / dm.density : 1.0f;
        if (fontScale <= 0.0f || Float.isNaN(fontScale) || Float.isInfinite(fontScale)) {
            fontScale = 1.0f;
        }
        dm.widthPixels = w;
        dm.heightPixels = h;
        dm.densityDpi = densityDpi;
        dm.density = density;
        dm.scaledDensity = density * fontScale;
        dm.xdpi = densityDpi;
        dm.ydpi = densityDpi;
    }

    private static void logFail(String what, Throwable t) {
        XposedBridge.log("DeviceSpoofLab-Display: failed to hook " + what + ": " + t);
    }
}
