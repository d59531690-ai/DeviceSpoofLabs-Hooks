package com.devicespooflab.hooks;

import android.content.SharedPreferences;
import android.util.Log;
import com.devicespooflab.hooks.utils.XposedServiceBridge;
import de.robv.android.xposed.callbacks.XC_LoadPackage;
import io.github.libxposed.api.XposedModule;
import io.github.libxposed.api.XposedModuleInterface;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.concurrent.CopyOnWriteArraySet;

/* JADX INFO: loaded from: classes3.dex */
public final class XposedModuleImpl extends XposedModule {
    private static final String TAG = "DeviceSpoofLab";
    private static volatile XposedModuleImpl sInstance;

    public XposedModuleImpl() {
        sInstance = this;
    }

    public static XposedModuleImpl get() {
        return sInstance;
    }

    public static SharedPreferences fetchRemotePreferences(String group) {
        XposedModuleImpl instance = sInstance;
        if (instance == null) {
            return null;
        }
        try {
            return instance.getRemotePreferences(group);
        } catch (Throwable t) {
            Log.w(TAG, "fetchRemotePreferences(" + group + ") failed: " + t.getClass().getSimpleName() + ": " + t.getMessage());
            return null;
        }
    }

    public void onModuleLoaded(XposedModuleInterface.ModuleLoadedParam param) {
        XposedServiceBridge.markAvailableViaNewApi();
    }

    public void onPackageLoaded(XposedModuleInterface.PackageLoadedParam param) {
        try {
            XC_LoadPackage.LoadPackageParam lp = newLoadPackageParam();
            lp.packageName = param.getPackageName();
            lp.processName = getProcessName(param);
            lp.classLoader = param.getDefaultClassLoader();
            lp.appInfo = param.getApplicationInfo();
            lp.isFirstApplication = param.isFirstPackage();
            new MainHook().handleLoadPackage(lp);
        } catch (Throwable t) {
            Log.e(TAG, "onPackageLoaded delegation failed: " + t.getClass().getSimpleName() + ": " + t.getMessage(), t);
        }
    }

    private static String getProcessName(XposedModuleInterface.PackageLoadedParam param) {
        try {
            Method method = param.getClass().getMethod("getProcessName", new Class[0]);
            method.setAccessible(true);
            Object value = method.invoke(param, new Object[0]);
            if ((value instanceof String) && !((String) value).isEmpty()) {
                return (String) value;
            }
        } catch (Throwable th) {
        }
        return param.getPackageName();
    }

    private static XC_LoadPackage.LoadPackageParam newLoadPackageParam() throws Exception {
        for (Constructor<?> c : XC_LoadPackage.LoadPackageParam.class.getDeclaredConstructors()) {
            c.setAccessible(true);
            Class<?>[] params = c.getParameterTypes();
            if (params.length != 0) {
                if (params.length == 1 && CopyOnWriteArraySet.class.isAssignableFrom(params[0])) {
                    return (XC_LoadPackage.LoadPackageParam) c.newInstance(new CopyOnWriteArraySet());
                }
            } else {
                return (XC_LoadPackage.LoadPackageParam) c.newInstance(new Object[0]);
            }
        }
        try {
            return allocateLoadPackageParam();
        } catch (Throwable t) {
            NoSuchMethodException e = new NoSuchMethodException("LoadPackageParam constructor not found");
            e.initCause(t);
            throw e;
        }
    }

    private static XC_LoadPackage.LoadPackageParam allocateLoadPackageParam() throws Exception {
        Class<?> unsafeClass = Class.forName("sun.misc.Unsafe");
        Field field = unsafeClass.getDeclaredField("theUnsafe");
        field.setAccessible(true);
        Object unsafe = field.get(null);
        Method allocateInstance = unsafeClass.getMethod("allocateInstance", Class.class);
        Object value = allocateInstance.invoke(unsafe, XC_LoadPackage.LoadPackageParam.class);
        if (value instanceof XC_LoadPackage.LoadPackageParam) {
            Log.w(TAG, "LoadPackageParam created via Unsafe fallback");
            return (XC_LoadPackage.LoadPackageParam) value;
        }
        throw new ClassCastException("Unexpected LoadPackageParam allocation result");
    }
}
