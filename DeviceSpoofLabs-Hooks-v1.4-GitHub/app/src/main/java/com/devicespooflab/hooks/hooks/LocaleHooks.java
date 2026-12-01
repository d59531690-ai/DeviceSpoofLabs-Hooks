package com.devicespooflab.hooks.hooks;

import android.content.res.Configuration;
import android.os.LocaleList;
import android.system.Os;
import android.util.DisplayMetrics;
import com.devicespooflab.hooks.utils.ConfigManager;
import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XposedBridge;
import de.robv.android.xposed.XposedHelpers;
import de.robv.android.xposed.callbacks.XC_LoadPackage;
import java.util.Locale;
import java.util.TimeZone;

/* JADX INFO: loaded from: classes5.dex */
public class LocaleHooks {
    private static final String TAG = "DeviceSpoofLab-Locale";
    private static volatile LocaleList sLocales;
    private static volatile TimeZone sTimeZone;

    public static void hook(XC_LoadPackage.LoadPackageParam lpparam) {
        hookTimeZoneReset();
        hookLocaleListReset();
        hookResourcesConfiguration(lpparam);
        applyDefaults();
    }

    public static String getSpoofedTimeZoneId() {
        TimeZone tz = sTimeZone;
        if (tz == null) {
            return null;
        }
        return tz.getID();
    }

    public static void applyDefaults() {
        applyTimeZone();
        applyLocale();
    }

    private static void applyTimeZone() {
        try {
            String id = ConfigManager.getTimeZoneId();
            if (id.isEmpty()) {
                return;
            }
            TimeZone tz = TimeZone.getTimeZone(id);
            if (!id.equals(tz.getID())) {
                XposedBridge.log("DeviceSpoofLab-Locale: unknown timezone " + id + ", leaving default");
                return;
            }
            sTimeZone = tz;
            TimeZone.setDefault(tz);
            try {
                Os.setenv("TZ", id, true);
            } catch (Throwable th) {
            }
        } catch (Throwable t) {
            XposedBridge.log("DeviceSpoofLab-Locale: failed to apply timezone: " + t);
        }
    }

    private static void applyLocale() {
        try {
            String language = ConfigManager.getLocaleLanguage();
            if (language.isEmpty()) {
                return;
            }
            LocaleList locales = new LocaleList(new Locale(language, ConfigManager.getLocaleCountry()));
            sLocales = locales;
            LocaleList.setDefault(locales);
        } catch (Throwable t) {
            XposedBridge.log("DeviceSpoofLab-Locale: failed to apply locale: " + t);
        }
    }

    private static void hookTimeZoneReset() {
        try {
            XposedHelpers.findAndHookMethod(TimeZone.class, "setDefault", new Object[]{TimeZone.class, new XC_MethodHook() { // from class: com.devicespooflab.hooks.hooks.LocaleHooks.1
                protected void beforeHookedMethod(XC_MethodHook.MethodHookParam param) {
                    TimeZone tz = LocaleHooks.sTimeZone;
                    if (param.args[0] == null && tz != null) {
                        param.args[0] = tz;
                    }
                }
            }});
        } catch (Throwable t) {
            XposedBridge.log("DeviceSpoofLab-Locale: failed to hook TimeZone.setDefault: " + t);
        }
    }

    private static void hookLocaleListReset() {
        try {
            XposedHelpers.findAndHookMethod(LocaleList.class, "setDefault", new Object[]{LocaleList.class, Integer.TYPE, new XC_MethodHook() { // from class: com.devicespooflab.hooks.hooks.LocaleHooks.2
                protected void beforeHookedMethod(XC_MethodHook.MethodHookParam param) {
                    LocaleList locales = LocaleHooks.sLocales;
                    if (locales != null) {
                        param.args[0] = locales;
                        param.args[1] = 0;
                    }
                }
            }});
        } catch (Throwable t) {
            XposedBridge.log("DeviceSpoofLab-Locale: failed to hook LocaleList.setDefault: " + t);
        }
    }

    private static void hookResourcesConfiguration(XC_LoadPackage.LoadPackageParam lpparam) {
        Class<?> implClass = XposedHelpers.findClassIfExists("android.content.res.ResourcesImpl", lpparam.classLoader);
        if (implClass == null) {
            return;
        }
        XC_MethodHook patchLocales = new XC_MethodHook() { // from class: com.devicespooflab.hooks.hooks.LocaleHooks.3
            protected void beforeHookedMethod(XC_MethodHook.MethodHookParam param) {
                LocaleList locales = LocaleHooks.sLocales;
                if (locales == null || param.args.length == 0 || !(param.args[0] instanceof Configuration)) {
                    return;
                }
                Configuration config = (Configuration) param.args[0];
                if (locales.equals(config.getLocales())) {
                    return;
                }
                Configuration patched = new Configuration(config);
                patched.setLocales(locales);
                param.args[0] = patched;
            }
        };
        try {
            XposedHelpers.findAndHookMethod(implClass, "updateConfiguration", new Object[]{Configuration.class, DisplayMetrics.class, "android.content.res.CompatibilityInfo", patchLocales});
        } catch (Throwable t) {
            XposedBridge.log("DeviceSpoofLab-Locale: failed to hook ResourcesImpl.updateConfiguration: " + t);
        }
        try {
            XposedBridge.hookAllMethods(implClass, "updateConfigurationImpl", patchLocales);
        } catch (Throwable t2) {
            XposedBridge.log("DeviceSpoofLab-Locale: failed to hook ResourcesImpl.updateConfigurationImpl: " + t2);
        }
    }
}
