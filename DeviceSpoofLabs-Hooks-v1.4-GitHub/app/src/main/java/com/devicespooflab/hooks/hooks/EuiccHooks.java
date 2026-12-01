package com.devicespooflab.hooks.hooks;

import android.os.Build;
import com.devicespooflab.hooks.utils.ConfigManager;
import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XposedBridge;
import de.robv.android.xposed.XposedHelpers;
import de.robv.android.xposed.callbacks.XC_LoadPackage;

/* JADX INFO: loaded from: classes5.dex */
public class EuiccHooks {
    private static final String TAG = "DeviceSpoofLab-Euicc";

    public static void hook(XC_LoadPackage.LoadPackageParam lpparam) {
        hook(lpparam, Build.VERSION.SDK_INT);
    }

    public static void hook(XC_LoadPackage.LoadPackageParam lpparam, int realDeviceSdk) {
        Class<?> em;
        if (realDeviceSdk >= 28 && (em = XposedHelpers.findClassIfExists("android.telephony.euicc.EuiccManager", lpparam.classLoader)) != null) {
            try {
                XposedHelpers.findAndHookMethod(em, "getEid", new Object[]{new XC_MethodHook() { // from class: com.devicespooflab.hooks.hooks.EuiccHooks.1
                    protected void afterHookedMethod(XC_MethodHook.MethodHookParam param) {
                        String v = ConfigManager.getEid();
                        if (v != null) {
                            param.setResult(v);
                        }
                    }
                }});
            } catch (Throwable t) {
                XposedBridge.log("DeviceSpoofLab-Euicc: failed to hook EuiccManager.getEid: " + t);
            }
        }
    }
}
