package com.devicespooflab.hooks.hooks;

import android.os.StatFs;
import com.devicespooflab.hooks.utils.ConfigManager;
import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XposedBridge;
import de.robv.android.xposed.XposedHelpers;
import de.robv.android.xposed.callbacks.XC_LoadPackage;
import java.io.File;

/* JADX INFO: loaded from: classes5.dex */
public class StorageHooks {
    private static final int AVAILABLE = 2;
    private static final int BLOCK = 0;
    private static final long BLOCK_SIZE = 4096;
    private static final String PATH_FIELD = "ds_path";
    private static final String TAG = "DeviceSpoofLab-Storage";
    private static final int TOTAL = 1;

    public static void hook(XC_LoadPackage.LoadPackageParam lpparam) {
        XC_MethodHook rememberPath = new XC_MethodHook() { // from class: com.devicespooflab.hooks.hooks.StorageHooks.1
            protected void afterHookedMethod(XC_MethodHook.MethodHookParam param) {
                if (param.hasThrowable()) {
                    return;
                }
                XposedHelpers.setAdditionalInstanceField(param.thisObject, StorageHooks.PATH_FIELD, param.args[0]);
            }
        };
        try {
            XposedHelpers.findAndHookConstructor(StatFs.class, new Object[]{String.class, rememberPath});
            XposedHelpers.findAndHookMethod(StatFs.class, "restat", new Object[]{String.class, rememberPath});
        } catch (Throwable t) {
            logFail("StatFs(String)", t);
        }
        hookStatFs("getBlockSize", 0, false, true);
        hookStatFs("getBlockSizeLong", 0, false, false);
        hookStatFs("getBlockCount", 1, true, true);
        hookStatFs("getBlockCountLong", 1, true, false);
        hookStatFs("getAvailableBlocks", 2, true, true);
        hookStatFs("getAvailableBlocksLong", 2, true, false);
        hookStatFs("getFreeBlocks", 2, true, true);
        hookStatFs("getFreeBlocksLong", 2, true, false);
        hookStatFs("getTotalBytes", 1, false, false);
        hookStatFs("getAvailableBytes", 2, false, false);
        hookStatFs("getFreeBytes", 2, false, false);
        hookFile("getTotalSpace", 1);
        hookFile("getFreeSpace", 2);
        hookFile("getUsableSpace", 2);
    }

    private static void hookStatFs(String method, final int what, final boolean inBlocks, final boolean asInt) {
        try {
            XposedHelpers.findAndHookMethod(StatFs.class, method, new Object[]{new XC_MethodHook() { // from class: com.devicespooflab.hooks.hooks.StorageHooks.2
                protected void afterHookedMethod(XC_MethodHook.MethodHookParam param) {
                    Object path = XposedHelpers.getAdditionalInstanceField(param.thisObject, StorageHooks.PATH_FIELD);
                    if ((path instanceof String) && StorageHooks.isInternalStorage((String) path)) {
                        long value = StorageHooks.value(what);
                        if (inBlocks) {
                            value /= StorageHooks.BLOCK_SIZE;
                        }
                        if (asInt) {
                            param.setResult(Integer.valueOf((int) value));
                        } else {
                            param.setResult(Long.valueOf(value));
                        }
                    }
                }
            }});
        } catch (Throwable t) {
            logFail("StatFs." + method, t);
        }
    }

    private static void hookFile(String method, final int what) {
        try {
            XposedHelpers.findAndHookMethod(File.class, method, new Object[]{new XC_MethodHook() { // from class: com.devicespooflab.hooks.hooks.StorageHooks.3
                protected void afterHookedMethod(XC_MethodHook.MethodHookParam param) {
                    if ((param.getResult() instanceof Long) && ((Long) param.getResult()).longValue() > 0 && StorageHooks.isInternalStorage(((File) param.thisObject).getAbsolutePath())) {
                        param.setResult(Long.valueOf(StorageHooks.value(what)));
                    }
                }
            }});
        } catch (Throwable t) {
            logFail("File." + method, t);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static long value(int what) {
        switch (what) {
            case 1:
                return ConfigManager.getStorageTotalBytes();
            case 2:
                return ConfigManager.getStorageAvailableBytes();
            default:
                return BLOCK_SIZE;
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static boolean isInternalStorage(String path) {
        return path.equals("/data") || path.startsWith("/data/") || path.startsWith("/storage/emulated") || path.startsWith("/storage/self") || path.equals("/sdcard") || path.startsWith("/sdcard/") || path.startsWith("/mnt/sdcard") || path.startsWith("/mnt/user/");
    }

    private static void logFail(String what, Throwable t) {
        XposedBridge.log("DeviceSpoofLab-Storage: failed to hook " + what + ": " + t);
    }
}
