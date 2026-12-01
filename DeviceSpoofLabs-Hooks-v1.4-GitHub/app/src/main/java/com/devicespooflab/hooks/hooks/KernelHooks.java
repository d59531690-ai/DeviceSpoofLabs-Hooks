package com.devicespooflab.hooks.hooks;

import android.system.Os;
import android.system.StructUtsname;
import com.devicespooflab.hooks.utils.ConfigManager;
import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XposedBridge;
import de.robv.android.xposed.XposedHelpers;
import de.robv.android.xposed.callbacks.XC_LoadPackage;
import java.util.Properties;

/* JADX INFO: loaded from: classes5.dex */
public class KernelHooks {
    private static final String TAG = "DeviceSpoofLab-Kernel";
    private static volatile String sRealOsVersion;

    public static void hook(XC_LoadPackage.LoadPackageParam lpparam) {
        try {
            XposedHelpers.findAndHookMethod(Os.class, "uname", new Object[]{new XC_MethodHook() { // from class: com.devicespooflab.hooks.hooks.KernelHooks.1
                protected void afterHookedMethod(XC_MethodHook.MethodHookParam param) {
                    if (param.getResult() instanceof StructUtsname) {
                        StructUtsname real = (StructUtsname) param.getResult();
                        String release = ConfigManager.getKernelOsRelease();
                        String version = ConfigManager.getKernelVersion();
                        String hostname = ConfigManager.getKernelHostname();
                        if (release.isEmpty() && version.isEmpty() && hostname.isEmpty()) {
                            return;
                        }
                        param.setResult(new StructUtsname(real.sysname, hostname.isEmpty() ? real.nodename : hostname, release.isEmpty() ? real.release : release, version.isEmpty() ? real.version : version, real.machine));
                    }
                }
            }});
        } catch (Throwable t) {
            XposedBridge.log("DeviceSpoofLab-Kernel: failed to hook Os.uname: " + t);
        }
        applyDefaults();
    }

    public static void applyDefaults() {
        try {
            Object props = XposedHelpers.getStaticObjectField(System.class, "unchangeableProps");
            if (props instanceof Properties) {
                Properties unchangeable = (Properties) props;
                if (sRealOsVersion == null) {
                    sRealOsVersion = unchangeable.getProperty("os.version");
                }
                String release = ConfigManager.getKernelOsRelease();
                String wanted = release.isEmpty() ? sRealOsVersion : release;
                if (wanted != null && !wanted.equals(unchangeable.getProperty("os.version"))) {
                    unchangeable.setProperty("os.version", wanted);
                }
            }
        } catch (Throwable t) {
            XposedBridge.log("DeviceSpoofLab-Kernel: failed to set os.version: " + t);
        }
    }
}
