package com.devicespooflab.hooks.utils;

import android.app.Application;
import android.content.Context;
import android.content.SharedPreferences;
import android.util.Log;
import com.devicespooflab.hooks.XposedModuleImpl;
import java.lang.reflect.Field;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;

/* JADX INFO: loaded from: classes3.dex */
public final class XposedServiceBridge {
    private static final String CLS_HELPER = "io.github.libxposed.service.XposedServiceHelper";
    private static final String CLS_LISTENER = "io.github.libxposed.service.XposedServiceHelper$OnServiceListener";
    private static final String CLS_SERVICE = "io.github.libxposed.service.XposedService";
    private static final String TAG = "DeviceSpoofLab";
    private static volatile Runnable sOnReady;
    private static final AtomicReference<Object> sService = new AtomicReference<>();
    private static final AtomicBoolean sNewApiAvailable = new AtomicBoolean(false);
    private static volatile boolean sInitialized = false;

    private XposedServiceBridge() {
    }

    public static void markAvailableViaNewApi() {
        sNewApiAvailable.set(true);
        Runnable r = sOnReady;
        if (r != null) {
            try {
                r.run();
            } catch (Throwable t) {
                Log.w(TAG, "XposedServiceBridge onReady (new-api) threw: " + t.getMessage());
            }
        }
    }

    public static synchronized void init(Context appContext, Runnable onReady) {
        try {
            sOnReady = onReady;
            if (sInitialized) {
                if ((sService.get() != null || sNewApiAvailable.get()) && sOnReady != null) {
                    try {
                        sOnReady.run();
                    } catch (Throwable t) {
                        Log.w(TAG, "XposedServiceBridge onReady threw: " + t.getMessage());
                    }
                }
                return;
            }
            ClassLoader appLoader = appContext != null ? appContext.getClassLoader() : resolveAppClassLoader();
            if (appLoader == null) {
                return;
            }
            try {
                Class<?> helperCls = Class.forName(CLS_HELPER, true, appLoader);
                Class<?> listenerCls = Class.forName(CLS_LISTENER, true, appLoader);
                Object listener = Proxy.newProxyInstance(appLoader, new Class[]{listenerCls}, new InvocationHandler() { // from class: com.devicespooflab.hooks.utils.XposedServiceBridge.1
                    @Override // java.lang.reflect.InvocationHandler
                    public Object invoke(Object proxy, Method method, Object[] args) {
                        String name = method.getName();
                        if ("onServiceBind".equals(name) && args != null && args.length == 1) {
                            XposedServiceBridge.sService.set(args[0]);
                            Log.i(XposedServiceBridge.TAG, "XposedService bound (Vector RemotePreferences ready)");
                            Runnable r = XposedServiceBridge.sOnReady;
                            if (r != null) {
                                try {
                                    r.run();
                                } catch (Throwable t2) {
                                    Log.w(XposedServiceBridge.TAG, "XposedServiceBridge onReady threw: " + t2.getMessage());
                                }
                            }
                        } else if ("onServiceDied".equals(name)) {
                            XposedServiceBridge.sService.set(null);
                        }
                        return null;
                    }
                });
                helperCls.getMethod("registerListener", listenerCls).invoke(null, listener);
                sInitialized = true;
            } catch (ClassNotFoundException e) {
                sInitialized = true;
            } catch (Throwable t2) {
                Log.w(TAG, "XposedServiceBridge.init failed: " + t2.getClass().getSimpleName() + ": " + t2.getMessage());
            }
            if (sNewApiAvailable.get() && sOnReady != null) {
                try {
                    sOnReady.run();
                } catch (Throwable t3) {
                    Log.w(TAG, "XposedServiceBridge onReady (new-api init) threw: " + t3.getMessage());
                }
            }
            return;
        } catch (Throwable th) {
            Log.w(TAG, "XposedServiceBridge.init outer failure: " + th.getMessage(), th);
        }
    }

    public static boolean isServiceAvailable() {
        return sNewApiAvailable.get() || sService.get() != null;
    }

    public static boolean isServiceWritable() {
        return sService.get() != null;
    }

    public static SharedPreferences getRemotePreferences(String groupName) {
        Object service = sService.get();
        if (service != null) {
            try {
                return (SharedPreferences) Class.forName(CLS_SERVICE, true, service.getClass().getClassLoader()).getMethod("getRemotePreferences", String.class).invoke(service, groupName);
            } catch (Throwable t) {
                Log.w(TAG, "XposedService.getRemotePreferences(" + groupName + ") failed: " + t.getClass().getSimpleName() + ": " + t.getMessage());
            }
        }
        if (sNewApiAvailable.get()) {
            return XposedModuleImpl.fetchRemotePreferences(groupName);
        }
        return null;
    }

    public static SharedPreferences getRemotePreferencesFresh(String groupName) {
        Object service = sService.get();
        if (service != null) {
            try {
                Class<?> serviceCls = Class.forName(CLS_SERVICE, true, service.getClass().getClassLoader());
                Field f = serviceCls.getDeclaredField("mRemotePrefs");
                f.setAccessible(true);
                Object map = f.get(service);
                if (map instanceof Map) {
                    synchronized (service) {
                        ((Map) map).remove(groupName);
                    }
                }
                return (SharedPreferences) serviceCls.getMethod("getRemotePreferences", String.class).invoke(service, groupName);
            } catch (Throwable t) {
                Log.w(TAG, "XposedService.getRemotePreferencesFresh(" + groupName + ") cache-evict failed: " + t.getClass().getSimpleName() + ": " + t.getMessage());
            }
        }
        if (sNewApiAvailable.get()) {
            return XposedModuleImpl.fetchRemotePreferences(groupName);
        }
        return null;
    }

    private static ClassLoader resolveAppClassLoader() {
        Application app;
        try {
            Class<?> atCls = Class.forName("android.app.ActivityThread");
            Object thread = atCls.getMethod("currentActivityThread", new Class[0]).invoke(null, new Object[0]);
            if (thread == null || (app = (Application) atCls.getMethod("getApplication", new Class[0]).invoke(thread, new Object[0])) == null) {
                return null;
            }
            return app.getClassLoader();
        } catch (Throwable t) {
            Log.w(TAG, "resolveAppClassLoader failed: " + t.getMessage());
            return null;
        }
    }
}
