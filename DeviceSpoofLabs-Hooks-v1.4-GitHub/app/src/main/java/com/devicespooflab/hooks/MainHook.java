package com.devicespooflab.hooks;

import android.content.Context;
import android.os.Build;
import android.os.Handler;
import android.os.HandlerThread;
import android.util.Log;
import com.devicespooflab.hooks.hooks.AccountHooks;
import com.devicespooflab.hooks.hooks.AdvertisingIdHooks;
import com.devicespooflab.hooks.hooks.AppSetIdHooks;
import com.devicespooflab.hooks.hooks.BatteryHooks;
import com.devicespooflab.hooks.hooks.BuildHooks;
import com.devicespooflab.hooks.hooks.CameraHooks;
import com.devicespooflab.hooks.hooks.DisplayHooks;
import com.devicespooflab.hooks.hooks.EuiccHooks;
import com.devicespooflab.hooks.hooks.HardwareHooks;
import com.devicespooflab.hooks.hooks.InputDeviceHooks;
import com.devicespooflab.hooks.hooks.KernelHooks;
import com.devicespooflab.hooks.hooks.LocaleHooks;
import com.devicespooflab.hooks.hooks.MediaDrmHooks;
import com.devicespooflab.hooks.hooks.NetworkHooks;
import com.devicespooflab.hooks.hooks.PackageInfoHooks;
import com.devicespooflab.hooks.hooks.PackageManagerHooks;
import com.devicespooflab.hooks.hooks.SensorHooks;
import com.devicespooflab.hooks.hooks.SettingsHooks;
import com.devicespooflab.hooks.hooks.StorageHooks;
import com.devicespooflab.hooks.hooks.SystemPropertiesHooks;
import com.devicespooflab.hooks.hooks.TelephonyHooks;
import com.devicespooflab.hooks.hooks.WebViewHooks;
import com.devicespooflab.hooks.utils.ConfigManager;
import com.devicespooflab.hooks.utils.XposedServiceBridge;
import de.robv.android.xposed.IXposedHookLoadPackage;
import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XposedBridge;
import de.robv.android.xposed.XposedHelpers;
import de.robv.android.xposed.callbacks.XC_LoadPackage;
import java.io.IOException;
import java.lang.reflect.InvocationTargetException;
import java.util.HashMap;
import java.util.concurrent.atomic.AtomicBoolean;

/* JADX INFO: loaded from: classes3.dex */
public class MainHook implements IXposedHookLoadPackage {
    private static final long REFRESH_INTERVAL_MS = 2000;
    private static final String TAG = "DeviceSpoofLab";
    private static volatile int sRealDeviceSdk;
    private static Handler sRefreshHandler;
    private static HandlerThread sRefreshThread;
    private static final AtomicBoolean sProcessHooked = new AtomicBoolean(false);
    private static final AtomicBoolean sDisplayHooked = new AtomicBoolean(false);
    private static final AtomicBoolean sAccountsHooked = new AtomicBoolean(false);
    private static final AtomicBoolean sRefreshInstalled = new AtomicBoolean(false);

    public void handleLoadPackage(final XC_LoadPackage.LoadPackageParam lpparam) throws IllegalAccessException, NoSuchMethodException, InstantiationException, ClassNotFoundException, IOException, InvocationTargetException {
        try {
            ConfigManager.init();
            if (sRealDeviceSdk == 0) {
                sRealDeviceSdk = Build.VERSION.SDK_INT;
                ConfigManager.setRealSdkIntFull(readSdkIntFull());
            }
            int realDeviceSdk = sRealDeviceSdk;
            if (!sProcessHooked.compareAndSet(false, true)) {
                hookLoadedPackage(lpparam, realDeviceSdk);
                return;
            }
            final boolean isOwnPackage = ConfigManager.isOwnPackageProcess(lpparam.processName) || "com.devicespooflab.hooks".equals(lpparam.packageName);
            if (!isOwnPackage && XposedServiceBridge.isServiceAvailable()) {
                ConfigManager.loadFromRemotePreferences();
            }
            boolean verbose = ConfigManager.isVerboseLoggingEnabled();
            logInfo(verbose, "DeviceSpoofLab: Loading hooks for " + lpparam.packageName + " (config from " + ConfigManager.getLoadSource() + ")");
            final Runnable onBinderReady = new Runnable() { // from class: com.devicespooflab.hooks.MainHook.1
                @Override // java.lang.Runnable
                public void run() {
                    if (isOwnPackage) {
                        if (XposedServiceBridge.isServiceWritable()) {
                            ConfigManager.publishToRemotePreferences();
                        }
                    } else {
                        boolean loaded = ConfigManager.loadFromRemotePreferences();
                        if (loaded) {
                            try {
                                MainHook.applyLoadedConfig(lpparam);
                            } catch (Throwable t) {
                                Log.w(MainHook.TAG, "Remote config hook refresh failed: " + t.getMessage());
                            }
                        }
                        MainHook.installRemoteRefreshLoop(lpparam);
                        MainHook.logInfo(ConfigManager.isVerboseLoggingEnabled(), "DeviceSpoofLab: RemotePreferences load=" + loaded);
                    }
                }
            };
            try {
                XposedHelpers.findAndHookMethod("android.app.Application", lpparam.classLoader, "attach", new Object[]{Context.class, new XC_MethodHook() { // from class: com.devicespooflab.hooks.MainHook.2
                    protected void afterHookedMethod(XC_MethodHook.MethodHookParam param) {
                        try {
                            Context ctx = (Context) param.args[0];
                            XposedServiceBridge.init(ctx, onBinderReady);
                            if (!isOwnPackage && ConfigManager.getIdentifierValue("imei").isEmpty() && XposedServiceBridge.isServiceAvailable() && ConfigManager.loadFromRemotePreferences()) {
                                MainHook.applyLoadedConfig(lpparam);
                            }
                        } catch (Throwable t) {
                            Log.w(MainHook.TAG, "Application.attach hook failed: " + t.getMessage());
                        }
                    }
                }});
            } catch (Throwable t) {
                Log.w(TAG, "Failed to hook Application.attach: " + t.getMessage());
            }
            try {
                BuildHooks.hook(lpparam);
                logInfo(verbose, "DeviceSpoofLab: BuildHooks loaded");
            } catch (Exception e) {
                XposedBridge.log("DeviceSpoofLab: BuildHooks failed: " + e.getMessage());
            }
            if (!isOwnPackage) {
                try {
                    SystemPropertiesHooks.hook(lpparam);
                    logInfo(verbose, "DeviceSpoofLab: SystemPropertiesHooks loaded");
                } catch (Exception e2) {
                    XposedBridge.log("DeviceSpoofLab: SystemPropertiesHooks failed: " + e2.getMessage());
                }
            } else {
                logInfo(verbose, "DeviceSpoofLab: SystemPropertiesHooks skipped for module process");
            }
            try {
                HardwareHooks.hook(lpparam);
                logInfo(verbose, "DeviceSpoofLab: HardwareHooks loaded");
            } catch (Exception e3) {
                XposedBridge.log("DeviceSpoofLab: HardwareHooks failed: " + e3.getMessage());
            }
            try {
                TelephonyHooks.hook(lpparam);
                logInfo(verbose, "DeviceSpoofLab: TelephonyHooks loaded");
            } catch (Exception e4) {
                XposedBridge.log("DeviceSpoofLab: TelephonyHooks failed: " + e4.getMessage());
            }
            try {
                SettingsHooks.hook(lpparam);
                logInfo(verbose, "DeviceSpoofLab: SettingsHooks loaded");
            } catch (Exception e5) {
                XposedBridge.log("DeviceSpoofLab: SettingsHooks failed: " + e5.getMessage());
            }
            try {
                AdvertisingIdHooks.hook(lpparam);
                logInfo(verbose, "DeviceSpoofLab: AdvertisingIdHooks loaded");
            } catch (Exception e6) {
                XposedBridge.log("DeviceSpoofLab: AdvertisingIdHooks failed: " + e6.getMessage());
            }
            if (realDeviceSdk >= 30) {
                try {
                    AppSetIdHooks.hook(lpparam, realDeviceSdk);
                    logInfo(verbose, "DeviceSpoofLab: AppSetIdHooks loaded");
                } catch (Exception e7) {
                    XposedBridge.log("DeviceSpoofLab: AppSetIdHooks failed: " + e7.getMessage());
                }
            }
            try {
                MediaDrmHooks.hook(lpparam);
                logInfo(verbose, "DeviceSpoofLab: MediaDrmHooks loaded");
            } catch (Exception e8) {
                XposedBridge.log("DeviceSpoofLab: MediaDrmHooks failed: " + e8.getMessage());
            }
            try {
                WebViewHooks.hook(lpparam);
                logInfo(verbose, "DeviceSpoofLab: WebViewHooks loaded");
            } catch (Exception e9) {
                XposedBridge.log("DeviceSpoofLab: WebViewHooks failed: " + e9.getMessage());
            }
            try {
                PackageManagerHooks.hook(lpparam);
                logInfo(verbose, "DeviceSpoofLab: PackageManagerHooks loaded");
            } catch (Exception e10) {
                XposedBridge.log("DeviceSpoofLab: PackageManagerHooks failed: " + e10.getMessage());
            }
            try {
                NetworkHooks.hook(lpparam);
                logInfo(verbose, "DeviceSpoofLab: NetworkHooks loaded");
            } catch (Exception e11) {
                XposedBridge.log("DeviceSpoofLab: NetworkHooks failed: " + e11.getMessage());
            }
            try {
                SensorHooks.hook(lpparam);
                logInfo(verbose, "DeviceSpoofLab: SensorHooks loaded");
            } catch (Exception e12) {
                XposedBridge.log("DeviceSpoofLab: SensorHooks failed: " + e12.getMessage());
            }
            try {
                CameraHooks.hook(lpparam);
                logInfo(verbose, "DeviceSpoofLab: CameraHooks loaded");
            } catch (Exception e13) {
                XposedBridge.log("DeviceSpoofLab: CameraHooks failed: " + e13.getMessage());
            }
            try {
                StorageHooks.hook(lpparam);
                logInfo(verbose, "DeviceSpoofLab: StorageHooks loaded");
            } catch (Exception e14) {
                XposedBridge.log("DeviceSpoofLab: StorageHooks failed: " + e14.getMessage());
            }
            if (!isOwnPackage) {
                try {
                    LocaleHooks.hook(lpparam);
                    logInfo(verbose, "DeviceSpoofLab: LocaleHooks loaded");
                } catch (Exception e15) {
                    XposedBridge.log("DeviceSpoofLab: LocaleHooks failed: " + e15.getMessage());
                }
                try {
                    KernelHooks.hook(lpparam);
                    logInfo(verbose, "DeviceSpoofLab: KernelHooks loaded");
                } catch (Exception e16) {
                    XposedBridge.log("DeviceSpoofLab: KernelHooks failed: " + e16.getMessage());
                }
            } else {
                logInfo(verbose, "DeviceSpoofLab: LocaleHooks, KernelHooks skipped for module process");
            }
            try {
                PackageInfoHooks.hook(lpparam);
                logInfo(verbose, "DeviceSpoofLab: PackageInfoHooks loaded");
            } catch (Exception e17) {
                XposedBridge.log("DeviceSpoofLab: PackageInfoHooks failed: " + e17.getMessage());
            }
            try {
                BatteryHooks.hook(lpparam);
                logInfo(verbose, "DeviceSpoofLab: BatteryHooks loaded");
            } catch (Exception e18) {
                XposedBridge.log("DeviceSpoofLab: BatteryHooks failed: " + e18.getMessage());
            }
            if (realDeviceSdk >= 28) {
                try {
                    EuiccHooks.hook(lpparam, realDeviceSdk);
                    logInfo(verbose, "DeviceSpoofLab: EuiccHooks loaded");
                } catch (Exception e19) {
                    XposedBridge.log("DeviceSpoofLab: EuiccHooks failed: " + e19.getMessage());
                }
            }
            try {
                InputDeviceHooks.hook(lpparam);
                logInfo(verbose, "DeviceSpoofLab: InputDeviceHooks loaded");
            } catch (Exception e20) {
                XposedBridge.log("DeviceSpoofLab: InputDeviceHooks failed: " + e20.getMessage());
            }
            installFlaggedHooks(lpparam, isOwnPackage);
            logInfo(verbose, "DeviceSpoofLab: All hooks initialized for " + lpparam.packageName);
        } catch (Exception e21) {
            Log.e(TAG, "Failed to init config: " + e21.getMessage(), e21);
            XposedBridge.log("DeviceSpoofLab: Failed to init config: " + e21.getMessage());
        }
    }

    private static int readSdkIntFull() {
        try {
            return Build.VERSION.class.getField("SDK_INT_FULL").getInt(null);
        } catch (Throwable th) {
            return 0;
        }
    }

    private static void hookLoadedPackage(XC_LoadPackage.LoadPackageParam lpparam, int realDeviceSdk) {
        try {
            AdvertisingIdHooks.hook(lpparam);
            if (realDeviceSdk >= 30) {
                AppSetIdHooks.hook(lpparam, realDeviceSdk);
            }
        } catch (Throwable t) {
            XposedBridge.log("DeviceSpoofLab: hooks for loaded package " + lpparam.packageName + " failed: " + t.getMessage());
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static void applyLoadedConfig(XC_LoadPackage.LoadPackageParam lpparam) throws IllegalAccessException, NoSuchMethodException, InstantiationException, ClassNotFoundException, IOException, InvocationTargetException {
        BuildHooks.refreshStaticFields(lpparam.classLoader);
        LocaleHooks.applyDefaults();
        KernelHooks.applyDefaults();
        WebViewHooks.onConfigChanged();
        installFlaggedHooks(lpparam, false);
        maybeInstallNativeHooks(lpparam);
    }

    private static void installFlaggedHooks(XC_LoadPackage.LoadPackageParam lpparam, boolean isOwnPackage) throws IllegalAccessException, NoSuchMethodException, InstantiationException, ClassNotFoundException, IOException, InvocationTargetException {
        if (isOwnPackage) {
            return;
        }
        boolean verbose = ConfigManager.isVerboseLoggingEnabled();
        if (ConfigManager.isDisplaySpoofEnabled() && sDisplayHooked.compareAndSet(false, true)) {
            try {
                DisplayHooks.hook(lpparam);
                logInfo(verbose, "DeviceSpoofLab: DisplayHooks loaded");
            } catch (Exception e) {
                XposedBridge.log("DeviceSpoofLab: DisplayHooks failed: " + e.getMessage());
            }
        }
        if (ConfigManager.isHideAccountsEnabled() && sAccountsHooked.compareAndSet(false, true)) {
            try {
                AccountHooks.hook(lpparam);
                logInfo(verbose, "DeviceSpoofLab: AccountHooks loaded");
            } catch (Exception e2) {
                XposedBridge.log("DeviceSpoofLab: AccountHooks failed: " + e2.getMessage());
            }
        }
    }

    private static void maybeInstallNativeHooks(XC_LoadPackage.LoadPackageParam lpparam) {
        if (!ConfigManager.isNativePropsEnabled()) {
            return;
        }
        try {
            HashMap<String, String> settings = ConfigManager.getNativeSettings();
            settings.put("app.package", lpparam.packageName);
            NativeHooks.tryInstall(ConfigManager.getAllSpoofedProperties(), settings);
        } catch (Throwable t) {
            XposedBridge.log("DeviceSpoofLab: NativeHooks failed: " + t.getMessage());
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static void logInfo(boolean verbose, String message) {
        if (verbose) {
            XposedBridge.log(message);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static void installRemoteRefreshLoop(final XC_LoadPackage.LoadPackageParam lpparam) {
        if (sRefreshInstalled.compareAndSet(false, true)) {
            try {
                sRefreshThread = new HandlerThread("spoof-refresh", 10);
                sRefreshThread.start();
                sRefreshHandler = new Handler(sRefreshThread.getLooper());
                Runnable tick = new Runnable() { // from class: com.devicespooflab.hooks.MainHook.3
                    @Override // java.lang.Runnable
                    public void run() {
                        try {
                            if (ConfigManager.refreshFromRemoteIfNewer()) {
                                MainHook.applyLoadedConfig(lpparam);
                            }
                            NativeHooks.rehook();
                        } catch (Throwable t) {
                            try {
                                Log.w(MainHook.TAG, "Remote refresh tick failed: " + t.getMessage());
                            } finally {
                                MainHook.sRefreshHandler.postDelayed(this, MainHook.REFRESH_INTERVAL_MS);
                            }
                        }
                    }
                };
                sRefreshHandler.postDelayed(tick, REFRESH_INTERVAL_MS);
                logInfo(ConfigManager.isVerboseLoggingEnabled(), "DeviceSpoofLab: Remote refresh loop installed (interval=2000ms)");
            } catch (Throwable t) {
                sRefreshInstalled.set(false);
                Log.w(TAG, "installRemoteRefreshLoop failed: " + t.getMessage());
            }
        }
    }
}
