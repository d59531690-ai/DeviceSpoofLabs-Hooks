package com.devicespooflab.hooks.hooks;

import com.devicespooflab.hooks.utils.ConfigManager;
import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XposedHelpers;
import de.robv.android.xposed.callbacks.XC_LoadPackage;

/* JADX INFO: loaded from: classes5.dex */
public class MediaDrmHooks {
    private static final String DEVICE_UNIQUE_ID = "deviceUniqueId";

    public static void hook(XC_LoadPackage.LoadPackageParam lpparam) {
        Class<?> mediaDrmClass = XposedHelpers.findClassIfExists("android.media.MediaDrm", lpparam.classLoader);
        if (mediaDrmClass == null) {
            return;
        }
        try {
            XposedHelpers.findAndHookMethod(mediaDrmClass, "getPropertyByteArray", new Object[]{String.class, new XC_MethodHook() { // from class: com.devicespooflab.hooks.hooks.MediaDrmHooks.1
                protected void afterHookedMethod(XC_MethodHook.MethodHookParam param) {
                    byte[] v;
                    String propertyName = (String) param.args[0];
                    if (!MediaDrmHooks.DEVICE_UNIQUE_ID.equals(propertyName) || (v = ConfigManager.getMediaDrmId()) == null) {
                        return;
                    }
                    param.setResult(v);
                }
            }});
        } catch (NoSuchMethodError e) {
        }
    }
}
