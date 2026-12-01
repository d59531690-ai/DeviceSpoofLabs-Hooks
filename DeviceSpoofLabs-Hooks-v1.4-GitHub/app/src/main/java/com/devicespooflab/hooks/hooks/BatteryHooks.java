package com.devicespooflab.hooks.hooks;

import android.os.BatteryManager;
import com.devicespooflab.hooks.utils.ConfigManager;
import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XposedBridge;
import de.robv.android.xposed.XposedHelpers;
import de.robv.android.xposed.callbacks.XC_LoadPackage;

/* JADX INFO: loaded from: classes5.dex */
public class BatteryHooks {
    private static final String TAG = "DeviceSpoofLab-Battery";

    public static void hook(XC_LoadPackage.LoadPackageParam lpparam) {
        try {
            XposedHelpers.findAndHookMethod(BatteryManager.class, "getIntProperty", new Object[]{Integer.TYPE, new XC_MethodHook() { // from class: com.devicespooflab.hooks.hooks.BatteryHooks.1
                protected void afterHookedMethod(XC_MethodHook.MethodHookParam param) {
                    int id = ((Integer) param.args[0]).intValue();
                    if (id == 1) {
                        long capUah = ConfigManager.getBatteryChargeCounterUah();
                        param.setResult(Integer.valueOf((int) Math.min(2147483647L, capUah)));
                    }
                }
            }});
        } catch (Throwable t) {
            logFail("getIntProperty", t);
        }
        try {
            XposedHelpers.findAndHookMethod(BatteryManager.class, "getLongProperty", new Object[]{Integer.TYPE, new XC_MethodHook() { // from class: com.devicespooflab.hooks.hooks.BatteryHooks.2
                protected void afterHookedMethod(XC_MethodHook.MethodHookParam param) {
                    int id = ((Integer) param.args[0]).intValue();
                    if (id == 1) {
                        param.setResult(Long.valueOf(ConfigManager.getBatteryChargeCounterUah()));
                    } else if (id == 5) {
                        param.setResult(Long.valueOf(ConfigManager.getBatteryEnergyCounterNwh()));
                    }
                }
            }});
        } catch (Throwable t2) {
            logFail("getLongProperty", t2);
        }
    }

    private static void logFail(String what, Throwable t) {
        XposedBridge.log("DeviceSpoofLab-Battery: failed to hook BatteryManager." + what + ": " + t);
    }
}
