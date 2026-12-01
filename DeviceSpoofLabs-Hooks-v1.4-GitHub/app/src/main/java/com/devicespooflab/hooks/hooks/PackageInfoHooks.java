package com.devicespooflab.hooks.hooks;

import android.app.Application;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageInfo;
import com.devicespooflab.hooks.utils.ConfigManager;
import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XposedBridge;
import de.robv.android.xposed.XposedHelpers;
import de.robv.android.xposed.callbacks.XC_LoadPackage;
import java.io.IOException;
import java.lang.reflect.InvocationTargetException;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.WeakHashMap;

/* JADX INFO: loaded from: classes5.dex */
public class PackageInfoHooks {
    private static final long DAY_MS = 86400000;
    private static final int PACKAGE_SOURCE_STORE = 2;
    private static final String TAG = "DeviceSpoofLab-PackageInfo";
    private static volatile String sOwnPackage;
    private static final Set<Object> sPatchedInfos = Collections.synchronizedSet(Collections.newSetFromMap(new WeakHashMap()));
    private static final Set<Object> sOwnInstallSources = Collections.synchronizedSet(Collections.newSetFromMap(new WeakHashMap()));

    public static void hook(XC_LoadPackage.LoadPackageParam lpparam) {
        sOwnPackage = resolveOwnPackage(lpparam);
        hookPackageInfoFields(lpparam);
        hookGetInstallerPackageName(lpparam);
        hookGetInstallSourceInfo(lpparam);
    }

    private static String resolveOwnPackage(XC_LoadPackage.LoadPackageParam lpparam) {
        String packageName = lpparam.packageName;
        ApplicationInfo appInfo = lpparam.appInfo;
        if (!lpparam.isFirstApplication) {
            try {
                Application app = (Application) XposedHelpers.callStaticMethod(XposedHelpers.findClass("android.app.ActivityThread", (ClassLoader) null), "currentApplication", new Object[0]);
                if (app == null) {
                    return null;
                }
                packageName = app.getPackageName();
                appInfo = app.getApplicationInfo();
            } catch (Throwable th) {
                return null;
            }
        }
        if (packageName == null || ConfigManager.isOwnPackageProcess(packageName)) {
            return null;
        }
        if (appInfo == null || (appInfo.flags & 129) == 0) {
            return packageName;
        }
        return null;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static boolean isOwnPackage(String packageName) {
        return packageName != null && packageName.equals(sOwnPackage);
    }

    private static void hookPackageInfoFields(XC_LoadPackage.LoadPackageParam lpparam) {
        Class<?> appPm = XposedHelpers.findClassIfExists("android.app.ApplicationPackageManager", lpparam.classLoader);
        if (appPm == null) {
            return;
        }
        XC_MethodHook patcher = new XC_MethodHook() { // from class: com.devicespooflab.hooks.hooks.PackageInfoHooks.1
            protected void afterHookedMethod(XC_MethodHook.MethodHookParam param) throws IllegalAccessException, NoSuchMethodException, InstantiationException, ClassNotFoundException, IOException, InvocationTargetException {
                Object result = param.getResult();
                if (result instanceof PackageInfo) {
                    PackageInfoHooks.patch((PackageInfo) result);
                    return;
                }
                if (result instanceof List) {
                    for (Object item : (List) result) {
                        if (item instanceof PackageInfo) {
                            PackageInfoHooks.patch((PackageInfo) item);
                        }
                    }
                }
            }
        };
        try {
            XposedHelpers.findAndHookMethod(appPm, "getPackageInfo", new Object[]{String.class, Integer.TYPE, patcher});
        } catch (Throwable t) {
            logFail("getPackageInfo(String,int)", t);
        }
        try {
            XposedHelpers.findAndHookMethod(appPm, "getInstalledPackages", new Object[]{Integer.TYPE, patcher});
        } catch (Throwable t2) {
            logFail("getInstalledPackages(int)", t2);
        }
        try {
            Class<?> flags = XposedHelpers.findClassIfExists("android.content.pm.PackageManager$PackageInfoFlags", lpparam.classLoader);
            if (flags != null) {
                XposedHelpers.findAndHookMethod(appPm, "getPackageInfo", new Object[]{String.class, flags, patcher});
                XposedHelpers.findAndHookMethod(appPm, "getInstalledPackages", new Object[]{flags, patcher});
            }
        } catch (Throwable th) {
        }
    }

    private static void hookGetInstallerPackageName(XC_LoadPackage.LoadPackageParam lpparam) {
        Class<?> appPm = XposedHelpers.findClassIfExists("android.app.ApplicationPackageManager", lpparam.classLoader);
        if (appPm == null) {
            return;
        }
        try {
            XposedHelpers.findAndHookMethod(appPm, "getInstallerPackageName", new Object[]{String.class, new XC_MethodHook() { // from class: com.devicespooflab.hooks.hooks.PackageInfoHooks.2
                protected void afterHookedMethod(XC_MethodHook.MethodHookParam param) {
                    if (PackageInfoHooks.isOwnPackage((String) param.args[0])) {
                        param.setResult(ConfigManager.getInstallerPackage());
                    }
                }
            }});
        } catch (Throwable t) {
            logFail("getInstallerPackageName", t);
        }
    }

    private static void hookGetInstallSourceInfo(XC_LoadPackage.LoadPackageParam lpparam) {
        Class<?> sourceInfo;
        Class<?> appPm = XposedHelpers.findClassIfExists("android.app.ApplicationPackageManager", lpparam.classLoader);
        if (appPm == null || (sourceInfo = XposedHelpers.findClassIfExists("android.content.pm.InstallSourceInfo", lpparam.classLoader)) == null) {
            return;
        }
        try {
            XposedHelpers.findAndHookMethod(appPm, "getInstallSourceInfo", new Object[]{String.class, new XC_MethodHook() { // from class: com.devicespooflab.hooks.hooks.PackageInfoHooks.3
                protected void afterHookedMethod(XC_MethodHook.MethodHookParam param) {
                    Object result = param.getResult();
                    if (result != null && PackageInfoHooks.isOwnPackage((String) param.args[0])) {
                        PackageInfoHooks.sOwnInstallSources.add(result);
                    }
                }
            }});
        } catch (Throwable t) {
            logFail("getInstallSourceInfo", t);
        }
        hookSourceGetter(sourceInfo, "getInstallingPackageName", true);
        hookSourceGetter(sourceInfo, "getInitiatingPackageName", false);
        hookSourceGetter(sourceInfo, "getUpdateOwnerPackageName", true);
        try {
            XposedHelpers.findAndHookMethod(sourceInfo, "getPackageSource", new Object[]{new XC_MethodHook() { // from class: com.devicespooflab.hooks.hooks.PackageInfoHooks.4
                protected void afterHookedMethod(XC_MethodHook.MethodHookParam param) {
                    if (PackageInfoHooks.sOwnInstallSources.contains(param.thisObject)) {
                        param.setResult(2);
                    }
                }
            }});
        } catch (Throwable th) {
        }
    }

    private static void hookSourceGetter(Class<?> sourceInfo, String getter, final boolean installer) {
        try {
            XposedHelpers.findAndHookMethod(sourceInfo, getter, new Object[]{new XC_MethodHook() { // from class: com.devicespooflab.hooks.hooks.PackageInfoHooks.5
                protected void afterHookedMethod(XC_MethodHook.MethodHookParam param) {
                    String initiatingInstallerPackage;
                    if (PackageInfoHooks.sOwnInstallSources.contains(param.thisObject)) {
                        if (installer) {
                            initiatingInstallerPackage = ConfigManager.getInstallerPackage();
                        } else {
                            initiatingInstallerPackage = ConfigManager.getInitiatingInstallerPackage();
                        }
                        param.setResult(initiatingInstallerPackage);
                    }
                }
            }});
        } catch (Throwable th) {
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static void patch(PackageInfo pi) throws IllegalAccessException, NoSuchMethodException, InstantiationException, ClassNotFoundException, IOException, InvocationTargetException {
        if (pi == null || !isOwnPackage(pi.packageName) || pi.firstInstallTime <= 0 || !sPatchedInfos.add(pi)) {
            return;
        }
        long seed = ConfigManager.getFingerprintSeed();
        long offsetDays = ((Long.MAX_VALUE & seed) % 61) + 60;
        pi.firstInstallTime -= DAY_MS * offsetDays;
    }

    private static void logFail(String what, Throwable t) {
        XposedBridge.log("DeviceSpoofLab-PackageInfo: failed to hook " + what + ": " + t);
    }
}
