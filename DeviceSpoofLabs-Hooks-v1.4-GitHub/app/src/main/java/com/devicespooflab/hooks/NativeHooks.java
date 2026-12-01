package com.devicespooflab.hooks;

import com.devicespooflab.hooks.utils.ConfigManager;
import de.robv.android.xposed.XposedBridge;
import java.io.File;
import java.lang.reflect.Method;
import java.util.HashMap;
import java.util.Map;

/* JADX INFO: loaded from: classes3.dex */
public final class NativeHooks {
    private static final String LIB_NAME = "ds_native";
    private static final String TAG = "DeviceSpoofLab-Native";
    private static volatile boolean libraryLoaded = false;
    private static volatile boolean installed = false;

    private static native int nativeInstall(HashMap<String, String> map, HashMap<String, String> map2);

    private static native String nativeQuery(String str);

    private static native int nativeRehook();

    private NativeHooks() {
    }

    public static synchronized boolean tryInstall(Map<String, String> props, Map<String, String> settings) {
        boolean z = true;
        if (installed) {
            return true;
        }
        if (!loadLibrary()) {
            return false;
        }
        try {
            int n = nativeInstall(new HashMap(props), new HashMap(settings));
            if (n < 0) {
                z = false;
            }
            installed = z;
            if (ConfigManager.isVerboseLoggingEnabled()) {
                XposedBridge.log("DeviceSpoofLab-Native: nativeInstall returned " + n);
            }
            return installed;
        } catch (Throwable t) {
            XposedBridge.log("DeviceSpoofLab-Native: nativeInstall threw: " + t);
            return false;
        }
    }

    public static void rehook() {
        if (!installed) {
            return;
        }
        try {
            nativeRehook();
        } catch (Throwable th) {
        }
    }

    public static String debugQuery(String key) {
        if (!installed) {
            return null;
        }
        try {
            return nativeQuery(key);
        } catch (Throwable th) {
            return null;
        }
    }

    private static boolean loadLibrary() {
        if (libraryLoaded) {
            return true;
        }
        try {
            System.loadLibrary(LIB_NAME);
            libraryLoaded = true;
            return true;
        } catch (UnsatisfiedLinkError e) {
            String absPath = locateLibraryOnDisk();
            if (absPath == null) {
                XposedBridge.log("DeviceSpoofLab-Native: could not locate ds_native .so");
                return false;
            }
            try {
                System.load(absPath);
                libraryLoaded = true;
                if (ConfigManager.isVerboseLoggingEnabled()) {
                    XposedBridge.log("DeviceSpoofLab-Native: loaded native lib via System.load(" + absPath + ")");
                }
                return true;
            } catch (Throwable t) {
                XposedBridge.log("DeviceSpoofLab-Native: System.load(" + absPath + ") failed: " + t);
                return false;
            }
        }
    }

    private static String locateLibraryOnDisk() {
        String soName = System.mapLibraryName(LIB_NAME);
        String classLoaderPath = findLibraryFromClassLoader();
        if (isUsableLibraryPath(classLoaderPath, soName)) {
            return classLoaderPath;
        }
        String[] exactPaths = {"/data/data/com.devicespooflab.hooks/lib/" + soName, "/data/user/0/com.devicespooflab.hooks/lib/" + soName};
        for (String path : exactPaths) {
            if (path.contains("com.devicespooflab.hooks") && isUsableLibraryPath(path, soName)) {
                return path;
            }
        }
        return null;
    }

    private static String findLibraryFromClassLoader() {
        ClassLoader loader = NativeHooks.class.getClassLoader();
        if (loader == null) {
            return null;
        }
        for (Class<?> clazz = loader.getClass(); clazz != null; clazz = clazz.getSuperclass()) {
            try {
                Method method = clazz.getDeclaredMethod("findLibrary", String.class);
                method.setAccessible(true);
                Object value = method.invoke(loader, LIB_NAME);
                if (!(value instanceof String) || ((String) value).isEmpty()) {
                    return null;
                }
                return (String) value;
            } catch (NoSuchMethodException e) {
            } catch (Throwable th) {
                return null;
            }
        }
        return null;
    }

    private static boolean isUsableLibraryPath(String path, String soName) {
        if (path == null || path.isEmpty() || !path.endsWith("/" + soName)) {
            return false;
        }
        try {
            File file = new File(path);
            return file.isFile() && file.canRead();
        } catch (Throwable th) {
            return false;
        }
    }
}
