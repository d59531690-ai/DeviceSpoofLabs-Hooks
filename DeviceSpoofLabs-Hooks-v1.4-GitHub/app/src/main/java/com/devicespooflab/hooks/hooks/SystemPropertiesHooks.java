package com.devicespooflab.hooks.hooks;

import com.devicespooflab.hooks.utils.ConfigManager;
import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XposedBridge;
import de.robv.android.xposed.XposedHelpers;
import de.robv.android.xposed.callbacks.XC_LoadPackage;
import java.util.Collections;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/* JADX INFO: loaded from: classes5.dex */
public class SystemPropertiesHooks {
    private static final Set<Class<?>> HOOKED_CLASSES = Collections.newSetFromMap(new ConcurrentHashMap());
    private static final String SYSTEM_PROPERTIES_CLASS = "android.os.SystemProperties";
    private static final String TAG = "DeviceSpoofLab-SystemProps";

    public static void hook(XC_LoadPackage.LoadPackageParam lpparam) {
        try {
            hookSystemProperties(lpparam.classLoader);
            try {
                ClassLoader systemClassLoader = ClassLoader.getSystemClassLoader();
                if (systemClassLoader != null && systemClassLoader != lpparam.classLoader) {
                    hookSystemProperties(systemClassLoader);
                }
            } catch (Exception e) {
            }
        } catch (Exception e2) {
            XposedBridge.log("DeviceSpoofLab-SystemProps: Failed to hook SystemProperties: " + e2.getMessage());
        }
    }

    private static void hookSystemProperties(ClassLoader classLoader) {
        Class<?> sysPropClass = XposedHelpers.findClassIfExists(SYSTEM_PROPERTIES_CLASS, classLoader);
        if (sysPropClass != null && HOOKED_CLASSES.add(sysPropClass)) {
            try {
                XposedHelpers.findAndHookMethod(sysPropClass, "get", new Object[]{String.class, new XC_MethodHook() { // from class: com.devicespooflab.hooks.hooks.SystemPropertiesHooks.1
                    protected void afterHookedMethod(XC_MethodHook.MethodHookParam param) throws Throwable {
                        String key = (String) param.args[0];
                        String spoofedValue = ConfigManager.getSystemProperty(key, null);
                        if (spoofedValue != null) {
                            param.setResult(spoofedValue);
                        }
                    }
                }});
            } catch (Exception e) {
                XposedBridge.log("DeviceSpoofLab-SystemProps: Failed to hook get(String): " + e.getMessage());
            }
            try {
                XposedHelpers.findAndHookMethod(sysPropClass, "get", new Object[]{String.class, String.class, new XC_MethodHook() { // from class: com.devicespooflab.hooks.hooks.SystemPropertiesHooks.2
                    protected void afterHookedMethod(XC_MethodHook.MethodHookParam param) throws Throwable {
                        Object obj;
                        String key = (String) param.args[0];
                        String spoofedValue = ConfigManager.getSystemProperty(key, null);
                        if (spoofedValue != null) {
                            Object def = param.args[1];
                            if (spoofedValue.isEmpty()) {
                                obj = def != null ? def : "";
                            } else {
                                obj = spoofedValue;
                            }
                            param.setResult(obj);
                        }
                    }
                }});
            } catch (Exception e2) {
                XposedBridge.log("DeviceSpoofLab-SystemProps: Failed to hook get(String, String): " + e2.getMessage());
            }
            try {
                XposedHelpers.findAndHookMethod(sysPropClass, "getInt", new Object[]{String.class, Integer.TYPE, new XC_MethodHook() { // from class: com.devicespooflab.hooks.hooks.SystemPropertiesHooks.3
                    protected void afterHookedMethod(XC_MethodHook.MethodHookParam param) throws Throwable {
                        String key = (String) param.args[0];
                        String spoofedValue = ConfigManager.getSystemProperty(key, null);
                        if (spoofedValue != null) {
                            try {
                                param.setResult(Integer.valueOf(Integer.parseInt(spoofedValue)));
                            } catch (NumberFormatException e3) {
                                param.setResult(param.args[1]);
                            }
                        }
                    }
                }});
            } catch (Exception e3) {
                XposedBridge.log("DeviceSpoofLab-SystemProps: Failed to hook getInt(String, int): " + e3.getMessage());
            }
            try {
                XposedHelpers.findAndHookMethod(sysPropClass, "getBoolean", new Object[]{String.class, Boolean.TYPE, new XC_MethodHook() { // from class: com.devicespooflab.hooks.hooks.SystemPropertiesHooks.4
                    /* JADX WARN: Can't fix incorrect switch cases order, some code will duplicate */
                    /* JADX WARN: Code duplicated, block: B:37:0x007e  */
                    protected void afterHookedMethod(XC_MethodHook.MethodHookParam param) throws Throwable {
                        String key = (String) param.args[0];
                        String spoofedValue = ConfigManager.getSystemProperty(key, null);
                        if (spoofedValue != null) {
                            switch (spoofedValue) {
                                case "1":
                                case "y":
                                case "yes":
                                case "on":
                                case "true":
                                    param.setResult(true);
                                    break;
                                case "0":
                                case "n":
                                case "no":
                                case "off":
                                case "false":
                                    param.setResult(false);
                                    break;
                                default:
                                    param.setResult(param.args[1]);
                                    break;
                            }
                        }
                    }
                }});
            } catch (Exception e4) {
                XposedBridge.log("DeviceSpoofLab-SystemProps: Failed to hook getBoolean(String, boolean): " + e4.getMessage());
            }
            try {
                XposedHelpers.findAndHookMethod(sysPropClass, "getLong", new Object[]{String.class, Long.TYPE, new XC_MethodHook() { // from class: com.devicespooflab.hooks.hooks.SystemPropertiesHooks.5
                    protected void afterHookedMethod(XC_MethodHook.MethodHookParam param) throws Throwable {
                        String key = (String) param.args[0];
                        String spoofedValue = ConfigManager.getSystemProperty(key, null);
                        if (spoofedValue != null) {
                            try {
                                param.setResult(Long.valueOf(Long.parseLong(spoofedValue)));
                            } catch (NumberFormatException e5) {
                                param.setResult(param.args[1]);
                            }
                        }
                    }
                }});
            } catch (Exception e5) {
                XposedBridge.log("DeviceSpoofLab-SystemProps: Failed to hook getLong(String, long): " + e5.getMessage());
            }
        }
    }
}
