package com.devicespooflab.hooks.hooks;

import android.content.ContentResolver;
import com.devicespooflab.hooks.utils.ConfigManager;
import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XposedHelpers;
import de.robv.android.xposed.callbacks.XC_LoadPackage;

/* JADX INFO: loaded from: classes5.dex */
public class SettingsHooks {
    private static final String ANDROID_ID = "android_id";
    private static final String BLUETOOTH_ADDRESS = "bluetooth_address";
    private static final String BLUETOOTH_NAME = "bluetooth_name";
    private static final String DEVICE_NAME = "device_name";
    private static final String GSF_ID = "gsf_id";
    private static final int SPOOF_ANDROID_ID = 1;
    private static final int SPOOF_BLUETOOTH_ADDRESS = 4;
    private static final int SPOOF_DEVICE_NAMES = 8;
    private static final int SPOOF_GSF_ID = 2;

    public static void hook(XC_LoadPackage.LoadPackageParam lpparam) {
        hookClass(lpparam, "android.provider.Settings$Secure", 15);
        hookClass(lpparam, "android.provider.Settings$System", 12);
        hookClass(lpparam, "android.provider.Settings$Global", 12);
    }

    private static void hookClass(XC_LoadPackage.LoadPackageParam lpparam, String className, final int spoofFlags) {
        Class<?> clazz = XposedHelpers.findClassIfExists(className, lpparam.classLoader);
        if (clazz == null) {
            return;
        }
        try {
            XposedHelpers.findAndHookMethod(clazz, "getString", new Object[]{ContentResolver.class, String.class, new XC_MethodHook() { // from class: com.devicespooflab.hooks.hooks.SettingsHooks.1
                protected void beforeHookedMethod(XC_MethodHook.MethodHookParam param) {
                    String name = (String) param.args[1];
                    SettingsHooks.applySpoof(param, name, spoofFlags);
                }
            }});
        } catch (NoSuchMethodError e) {
        }
        try {
            XposedHelpers.findAndHookMethod(clazz, "getString", new Object[]{ContentResolver.class, String.class, String.class, new XC_MethodHook() { // from class: com.devicespooflab.hooks.hooks.SettingsHooks.2
                protected void beforeHookedMethod(XC_MethodHook.MethodHookParam param) {
                    String name = (String) param.args[1];
                    SettingsHooks.applySpoof(param, name, spoofFlags);
                }
            }});
        } catch (NoSuchMethodError e2) {
        }
        try {
            XposedHelpers.findAndHookMethod(clazz, "getStringForUser", new Object[]{ContentResolver.class, String.class, Integer.TYPE, new XC_MethodHook() { // from class: com.devicespooflab.hooks.hooks.SettingsHooks.3
                protected void beforeHookedMethod(XC_MethodHook.MethodHookParam param) {
                    String name = (String) param.args[1];
                    SettingsHooks.applySpoof(param, name, spoofFlags);
                }
            }});
        } catch (NoSuchMethodError e3) {
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static void applySpoof(XC_MethodHook.MethodHookParam param, String name, int spoofFlags) {
        String model;
        if (name == null) {
            return;
        }
        if ((spoofFlags & 1) != 0 && ANDROID_ID.equals(name)) {
            String v = ConfigManager.getAndroidId();
            if (v != null) {
                param.setResult(v);
                return;
            }
            return;
        }
        if ((spoofFlags & 2) != 0 && GSF_ID.equals(name)) {
            String v2 = ConfigManager.getGSFId();
            if (v2 != null) {
                param.setResult(v2);
                return;
            }
            return;
        }
        if ((spoofFlags & 4) != 0 && BLUETOOTH_ADDRESS.equals(name)) {
            String mac = ConfigManager.getBluetoothMacAddress();
            if (mac != null) {
                param.setResult(mac.toUpperCase());
                return;
            }
            return;
        }
        if ((spoofFlags & 8) != 0) {
            if ((BLUETOOTH_NAME.equals(name) || DEVICE_NAME.equals(name)) && (model = ConfigManager.getBuildModel()) != null) {
                param.setResult(model);
            }
        }
    }
}
