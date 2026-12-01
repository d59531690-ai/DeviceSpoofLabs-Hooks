package com.devicespooflab.hooks.hooks;

import android.view.InputDevice;
import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XposedBridge;
import de.robv.android.xposed.XposedHelpers;
import de.robv.android.xposed.callbacks.XC_LoadPackage;

/* JADX INFO: loaded from: classes5.dex */
public class InputDeviceHooks {
    private static final String TAG = "DeviceSpoofLab-InputDevice";

    public static void hook(XC_LoadPackage.LoadPackageParam lpparam) {
        try {
            XposedHelpers.findAndHookMethod(InputDevice.class, "getName", new Object[]{new XC_MethodHook() { // from class: com.devicespooflab.hooks.hooks.InputDeviceHooks.1
                protected void afterHookedMethod(XC_MethodHook.MethodHookParam param) {
                    String name = (String) param.getResult();
                    if (name != null && InputDeviceHooks.isEmulator(name)) {
                        param.setResult("Touch");
                    }
                }
            }});
        } catch (Throwable t) {
            XposedBridge.log("DeviceSpoofLab-InputDevice: failed to hook InputDevice.getName: " + t);
        }
        try {
            XposedHelpers.findAndHookMethod(InputDevice.class, "getDescriptor", new Object[]{new XC_MethodHook() { // from class: com.devicespooflab.hooks.hooks.InputDeviceHooks.2
                protected void afterHookedMethod(XC_MethodHook.MethodHookParam param) {
                    String desc = (String) param.getResult();
                    if (desc != null && InputDeviceHooks.isEmulator(desc)) {
                        param.setResult("0");
                    }
                }
            }});
        } catch (Throwable th) {
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static boolean isEmulator(String s) {
        String lower = s.toLowerCase();
        return lower.contains("goldfish") || lower.contains("qemu") || lower.contains("ranchu") || lower.contains("vbox");
    }
}
