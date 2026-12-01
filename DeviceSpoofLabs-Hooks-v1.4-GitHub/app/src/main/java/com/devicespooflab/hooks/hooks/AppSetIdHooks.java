package com.devicespooflab.hooks.hooks;

import android.os.Binder;
import android.os.Build;
import android.os.IInterface;
import android.os.Parcel;
import androidx.core.internal.view.SupportMenu;
import com.devicespooflab.hooks.utils.ConfigManager;
import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XposedBridge;
import de.robv.android.xposed.XposedHelpers;
import de.robv.android.xposed.callbacks.XC_LoadPackage;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.lang.reflect.Proxy;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.regex.Pattern;

/* JADX INFO: loaded from: classes5.dex */
public class AppSetIdHooks {
    private static final String EXTRA_PATCHED_DATA = "ds_appset_data";
    private static final String IAPPSET_CALLBACK_DESCRIPTOR = "com.google.android.gms.appset.internal.IAppSetIdCallback";
    private static final String IAPPSET_SERVICE_DESCRIPTOR = "com.google.android.gms.appset.internal.IAppSetService";
    private static final int MIN_SDK = 30;
    private static final int SAFE_PARCEL_OBJECT = 20293;
    private static final String TAG = "DeviceSpoofLab-AppSetId";
    private static final Set<Class<?>> sClientHookedClasses = Collections.synchronizedSet(new HashSet());
    private static final AtomicBoolean sCallbackWatcherInstalled = new AtomicBoolean(false);
    private static final Set<Class<?>> sCallbackHookedClasses = Collections.synchronizedSet(new HashSet());
    private static final AtomicBoolean sAttachWatcherInstalled = new AtomicBoolean(false);
    private static final Set<String> sApiBinderHookedClasses = Collections.synchronizedSet(new HashSet());
    private static final Pattern APP_SET_ID_PATTERN = Pattern.compile("[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}");

    public static void hook(XC_LoadPackage.LoadPackageParam lpparam) {
        hook(lpparam, Build.VERSION.SDK_INT);
    }

    public static void hook(XC_LoadPackage.LoadPackageParam lpparam, int realDeviceSdk) {
        if (realDeviceSdk < 30) {
            return;
        }
        try {
            hookClientSide(lpparam);
        } catch (Exception e) {
            XposedBridge.log("DeviceSpoofLab-AppSetId: client hook failed: " + e.getMessage());
        }
        if ("com.google.android.gms".equals(lpparam.packageName)) {
            if (AdvertisingIdHooks.isProcessOwner(lpparam)) {
                try {
                    hookGmsServerSide();
                    return;
                } catch (Throwable t) {
                    XposedBridge.log("DeviceSpoofLab-AppSetId: GMS hook failed: " + t.getMessage());
                    return;
                }
            }
            return;
        }
        if (lpparam.isFirstApplication && !"android".equals(lpparam.packageName)) {
            hookClientCallback();
        }
    }

    private static void hookClientSide(XC_LoadPackage.LoadPackageParam lpparam) {
        Class<?> appSetIdInfoClass = XposedHelpers.findClassIfExists("com.google.android.gms.appset.AppSetIdInfo", lpparam.classLoader);
        if (appSetIdInfoClass != null && sClientHookedClasses.add(appSetIdInfoClass)) {
            try {
                XposedHelpers.findAndHookMethod(appSetIdInfoClass, "getId", new Object[]{new XC_MethodHook() { // from class: com.devicespooflab.hooks.hooks.AppSetIdHooks.1
                    protected void afterHookedMethod(XC_MethodHook.MethodHookParam param) {
                        String v = ConfigManager.getAppSetId();
                        if (v != null) {
                            param.setResult(v);
                        }
                    }
                }});
            } catch (NoSuchMethodError e) {
            }
            try {
                XposedHelpers.findAndHookMethod(appSetIdInfoClass, "getScope", new Object[]{new XC_MethodHook() { // from class: com.devicespooflab.hooks.hooks.AppSetIdHooks.2
                    protected void afterHookedMethod(XC_MethodHook.MethodHookParam param) {
                        param.setResult(1);
                    }
                }});
            } catch (NoSuchMethodError e2) {
            }
            try {
                XposedHelpers.findAndHookConstructor(appSetIdInfoClass, new Object[]{String.class, Integer.TYPE, new XC_MethodHook() { // from class: com.devicespooflab.hooks.hooks.AppSetIdHooks.3
                    protected void beforeHookedMethod(XC_MethodHook.MethodHookParam param) {
                        String v = ConfigManager.getAppSetId();
                        if (v != null) {
                            param.args[0] = v;
                        }
                        param.args[1] = 1;
                    }
                }});
            } catch (NoSuchMethodError e3) {
            }
        }
        Class<?> appSetServiceStub = XposedHelpers.findClassIfExists("com.google.android.gms.appset.internal.IAppSetService$Stub$Proxy", lpparam.classLoader);
        if (appSetServiceStub != null && sClientHookedClasses.add(appSetServiceStub)) {
            try {
                XposedHelpers.findAndHookMethod(appSetServiceStub, "getAppSetIdInfo", new Object[]{new XC_MethodHook() { // from class: com.devicespooflab.hooks.hooks.AppSetIdHooks.4
                    protected void afterHookedMethod(XC_MethodHook.MethodHookParam param) {
                        String v;
                        Object info = param.getResult();
                        if (info == null || (v = ConfigManager.getAppSetId()) == null) {
                            return;
                        }
                        try {
                            XposedHelpers.setObjectField(info, "id", v);
                            XposedHelpers.setIntField(info, "scope", 1);
                        } catch (Throwable th) {
                        }
                    }
                }});
            } catch (NoSuchMethodError e4) {
            }
        }
        Class<?> systemAppSetId = XposedHelpers.findClassIfExists("android.adservices.appsetid.AppSetId", lpparam.classLoader);
        if (systemAppSetId != null && sClientHookedClasses.add(systemAppSetId)) {
            try {
                XposedHelpers.findAndHookMethod(systemAppSetId, "getId", new Object[]{new XC_MethodHook() { // from class: com.devicespooflab.hooks.hooks.AppSetIdHooks.5
                    protected void afterHookedMethod(XC_MethodHook.MethodHookParam param) {
                        String v = ConfigManager.getAppSetId();
                        if (v != null) {
                            param.setResult(v);
                        }
                    }
                }});
            } catch (Throwable th) {
            }
            try {
                XposedHelpers.findAndHookMethod(systemAppSetId, "getScope", new Object[]{new XC_MethodHook() { // from class: com.devicespooflab.hooks.hooks.AppSetIdHooks.6
                    protected void afterHookedMethod(XC_MethodHook.MethodHookParam param) {
                        param.setResult(1);
                    }
                }});
            } catch (Throwable th2) {
            }
            for (Constructor<?> c : systemAppSetId.getDeclaredConstructors()) {
                Class<?>[] types = c.getParameterTypes();
                if (types.length >= 1 && types[0] == String.class) {
                    try {
                        XposedBridge.hookMethod(c, new XC_MethodHook() { // from class: com.devicespooflab.hooks.hooks.AppSetIdHooks.7
                            protected void beforeHookedMethod(XC_MethodHook.MethodHookParam param) {
                                String v = ConfigManager.getAppSetId();
                                if (v != null) {
                                    param.args[0] = v;
                                }
                                if (param.args.length > 1 && (param.args[1] instanceof Integer)) {
                                    param.args[1] = 1;
                                }
                            }
                        });
                    } catch (Throwable th3) {
                    }
                }
            }
        }
    }

    private static void hookClientCallback() {
        if (sCallbackWatcherInstalled.compareAndSet(false, true)) {
            try {
                XposedHelpers.findAndHookMethod(Binder.class, "attachInterface", new Object[]{IInterface.class, String.class, new XC_MethodHook() { // from class: com.devicespooflab.hooks.hooks.AppSetIdHooks.8
                    protected void afterHookedMethod(XC_MethodHook.MethodHookParam param) {
                        Object stub;
                        try {
                            if (AppSetIdHooks.IAPPSET_CALLBACK_DESCRIPTOR.equals(param.args[1]) && (stub = param.thisObject) != null) {
                                AppSetIdHooks.installCallbackOnTransactHook(stub.getClass());
                            }
                        } catch (Throwable th) {
                        }
                    }
                }});
            } catch (Throwable t) {
                sCallbackWatcherInstalled.set(false);
                XposedBridge.log("DeviceSpoofLab-AppSetId: callback watcher failed: " + t.getMessage());
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static void installCallbackOnTransactHook(Class<?> stubClass) {
        Class<?> declaring = findOnTransactDeclaringClass(stubClass);
        if (declaring == null || !sCallbackHookedClasses.add(declaring)) {
            return;
        }
        try {
            XposedHelpers.findAndHookMethod(declaring, "onTransact", new Object[]{Integer.TYPE, Parcel.class, Parcel.class, Integer.TYPE, new XC_MethodHook() { // from class: com.devicespooflab.hooks.hooks.AppSetIdHooks.9
                protected void beforeHookedMethod(XC_MethodHook.MethodHookParam param) {
                    Parcel patched;
                    try {
                        if (((Integer) param.args[0]).intValue() == 1 && AppSetIdHooks.IAPPSET_CALLBACK_DESCRIPTOR.equals(((Binder) param.thisObject).getInterfaceDescriptor()) && (patched = AppSetIdHooks.patchCallbackData((Parcel) param.args[1])) != null) {
                            param.args[1] = patched;
                            param.setObjectExtra(AppSetIdHooks.EXTRA_PATCHED_DATA, patched);
                        }
                    } catch (Throwable th) {
                    }
                }

                protected void afterHookedMethod(XC_MethodHook.MethodHookParam param) {
                    if (((Integer) param.args[0]).intValue() != 1) {
                        return;
                    }
                    Object patched = param.getObjectExtra(AppSetIdHooks.EXTRA_PATCHED_DATA);
                    if (patched instanceof Parcel) {
                        ((Parcel) patched).recycle();
                    }
                }
            }});
            if (ConfigManager.isVerboseLoggingEnabled()) {
                XposedBridge.log("DeviceSpoofLab-AppSetId: callback stub hooked: " + declaring.getName());
            }
        } catch (Throwable t) {
            sCallbackHookedClasses.remove(declaring);
            XposedBridge.log("DeviceSpoofLab-AppSetId: callback hook on " + declaring.getName() + " failed: " + t.getMessage());
        }
    }

    private static Class<?> findOnTransactDeclaringClass(Class<?> cls) {
        for (Class<?> walk = cls; walk != null && walk != Object.class && walk != Binder.class; walk = walk.getSuperclass()) {
            try {
                walk.getDeclaredMethod("onTransact", Integer.TYPE, Parcel.class, Parcel.class, Integer.TYPE);
                return walk;
            } catch (NoSuchMethodException e) {
            }
        }
        return null;
    }

    private static boolean isLongSize(int header) {
        return (header & SupportMenu.CATEGORY_MASK) == -65536;
    }

    private static int readSafeParcelSize(Parcel p, int header) {
        return isLongSize(header) ? p.readInt() : header >>> 16;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static Parcel patchCallbackData(Parcel data) {
        String spoof = ConfigManager.getAppSetId();
        if (spoof == null) {
            return null;
        }
        int start = data.dataPosition();
        Parcel out = null;
        try {
            data.enforceInterface(IAPPSET_CALLBACK_DESCRIPTOR);
            int i = data.readInt();
            int i2 = SupportMenu.USER_MASK;
            if (i != 0) {
                int header = data.readInt();
                if ((header & SupportMenu.USER_MASK) != SAFE_PARCEL_OBJECT) {
                    if (0 != 0) {
                        out.recycle();
                    }
                    data.setDataPosition(start);
                    return null;
                }
                int size = readSafeParcelSize(data, header);
                int pos = data.dataPosition();
                if (size >= 0 && size <= data.dataSize() - pos) {
                    data.setDataPosition(pos + size);
                }
                if (0 != 0) {
                    out.recycle();
                }
                data.setDataPosition(start);
                return null;
            }
            if (data.readInt() == 0) {
                if (0 != 0) {
                    out.recycle();
                }
                data.setDataPosition(start);
                return null;
            }
            int header2 = data.readInt();
            if ((header2 & SupportMenu.USER_MASK) != SAFE_PARCEL_OBJECT) {
                if (0 != 0) {
                    out.recycle();
                }
                data.setDataPosition(start);
                return null;
            }
            int objectSize = readSafeParcelSize(data, header2);
            int objectStart = data.dataPosition();
            if (objectSize >= 0 && objectSize <= data.dataSize() - objectStart) {
                int objectEnd = objectStart + objectSize;
                int idStart = -1;
                int idEnd = -1;
                boolean longSizes = isLongSize(header2);
                int scopePos = -1;
                while (data.dataPosition() < objectEnd) {
                    int field = data.readInt();
                    int size2 = readSafeParcelSize(data, field);
                    int pos2 = data.dataPosition();
                    if (size2 >= 0 && size2 <= objectEnd - pos2) {
                        if ((field & i2) == 1) {
                            int idEnd2 = pos2 + size2;
                            longSizes = isLongSize(field) & longSizes;
                            idEnd = idEnd2;
                            idStart = pos2;
                        } else if ((field & SupportMenu.USER_MASK) == 2 && size2 == 4) {
                            scopePos = pos2;
                        }
                        data.setDataPosition(pos2 + size2);
                        i2 = SupportMenu.USER_MASK;
                    }
                    if (0 != 0) {
                        out.recycle();
                    }
                    data.setDataPosition(start);
                    return null;
                }
                if (idEnd <= idStart) {
                    if (0 != 0) {
                        out.recycle();
                    }
                    data.setDataPosition(start);
                    return null;
                }
                out = Parcel.obtain();
                out.appendFrom(data, 0, idStart);
                out.writeString(spoof);
                int delta = out.dataPosition() - idEnd;
                out.appendFrom(data, idEnd, data.dataSize() - idEnd);
                if (delta != 0) {
                    if (!longSizes) {
                        if (out != null) {
                            out.recycle();
                        }
                        data.setDataPosition(start);
                        return null;
                    }
                    out.setDataPosition(idStart - 4);
                    out.writeInt((idEnd - idStart) + delta);
                    out.setDataPosition(objectStart - 4);
                    out.writeInt(objectSize + delta);
                }
                if (scopePos >= 0) {
                    out.setDataPosition(scopePos > idStart ? scopePos + delta : scopePos);
                    out.writeInt(1);
                }
                out.setDataPosition(0);
                Parcel out2 = null;
                if (0 != 0) {
                    out2.recycle();
                }
                data.setDataPosition(start);
                return out;
            }
            if (0 != 0) {
                out.recycle();
            }
            data.setDataPosition(start);
            return null;
        } catch (Throwable th) {
            if (out != null) {
                out.recycle();
            }
            data.setDataPosition(start);
            return null;
        }
    }

    private static void hookGmsServerSide() {
        if (sAttachWatcherInstalled.compareAndSet(false, true)) {
            try {
                XposedHelpers.findAndHookMethod(Binder.class, "attachInterface", new Object[]{IInterface.class, String.class, new XC_MethodHook() { // from class: com.devicespooflab.hooks.hooks.AppSetIdHooks.10
                    protected void afterHookedMethod(XC_MethodHook.MethodHookParam param) {
                        Object stub;
                        if (AppSetIdHooks.IAPPSET_SERVICE_DESCRIPTOR.equals(param.args[1]) && (stub = param.args[0]) != null) {
                            AppSetIdHooks.installAppSetStubHooks(stub.getClass());
                        }
                    }
                }});
            } catch (Throwable t) {
                sAttachWatcherInstalled.set(false);
                XposedBridge.log("DeviceSpoofLab-AppSetId: attachInterface watcher failed: " + t.getMessage());
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static void installAppSetStubHooks(Class<?> stubClass) {
        if (sApiBinderHookedClasses.add(stubClass.getName())) {
            for (Method m : stubClass.getDeclaredMethods()) {
                if (!Modifier.isAbstract(m.getModifiers()) && !Modifier.isStatic(m.getModifiers())) {
                    String n = m.getName();
                    if (!"asBinder".equals(n) && !"onTransact".equals(n) && !"getInterfaceDescriptor".equals(n) && !"queryLocalInterface".equals(n) && !"dispatchTransaction".equals(n) && !"toString".equals(n)) {
                        try {
                            XposedBridge.hookMethod(m, new XC_MethodHook() { // from class: com.devicespooflab.hooks.hooks.AppSetIdHooks.11
                                protected void beforeHookedMethod(XC_MethodHook.MethodHookParam param) {
                                    Object wrapped;
                                    if (param.args == null) {
                                        return;
                                    }
                                    for (int i = 0; i < param.args.length; i++) {
                                        Object a = param.args[i];
                                        if ((a instanceof IInterface) && (wrapped = AppSetIdHooks.wrapCallback(a)) != null) {
                                            param.args[i] = wrapped;
                                        }
                                    }
                                }
                            });
                        } catch (Throwable t) {
                            XposedBridge.log("DeviceSpoofLab-AppSetId: hook " + stubClass.getSimpleName() + "." + n + " failed: " + t.getMessage());
                        }
                    }
                }
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static Object wrapCallback(final Object cb) {
        Class<?>[] ifaces = collectInterfaces(cb.getClass());
        if (ifaces.length == 0) {
            return null;
        }
        try {
            return Proxy.newProxyInstance(cb.getClass().getClassLoader(), ifaces, new InvocationHandler() { // from class: com.devicespooflab.hooks.hooks.AppSetIdHooks$$ExternalSyntheticLambda0
                @Override // java.lang.reflect.InvocationHandler
                public final Object invoke(Object obj, Method method, Object[] objArr) throws Throwable {
                    return AppSetIdHooks.lambda$wrapCallback$0(cb, obj, method, objArr);
                }
            });
        } catch (Throwable th) {
            return null;
        }
    }

    static /* synthetic */ Object lambda$wrapCallback$0(Object delegate, Object proxy, Method method, Object[] args) throws Throwable {
        if (args != null) {
            for (Object arg : args) {
                if (arg != null) {
                    maybeRewriteAppSetPayload(arg);
                }
            }
        }
        return method.invoke(delegate, args);
    }

    private static Class<?>[] collectInterfaces(Class<?> cls) {
        LinkedHashSet<Class<?>> set = new LinkedHashSet<>();
        Class<?> walk = cls;
        while (true) {
            if (walk == null || walk == Object.class) {
                break;
            }
            for (Class<?> i : walk.getInterfaces()) {
                set.add(i);
            }
            walk = walk.getSuperclass();
        }
        return (Class[]) set.toArray(new Class[0]);
    }

    private static void maybeRewriteAppSetPayload(Object obj) {
        String spoof;
        Field target;
        Class<?> c;
        Class<?> c2 = obj.getClass();
        String n = c2.getName();
        if ((n.contains("AppSet") || n.contains("appset")) && (spoof = ConfigManager.getAppSetId()) != null) {
            Field[] declaredFields = c2.getDeclaredFields();
            int length = declaredFields.length;
            int i = 0;
            int intFieldCount = 0;
            Field soleIntField = null;
            int stringFieldCount = 0;
            Field soleStringField = null;
            Field soleStringField2 = null;
            while (i < length) {
                Field f = declaredFields[i];
                if (Modifier.isStatic(f.getModifiers())) {
                    c = c2;
                } else {
                    Class<?> t = f.getType();
                    if (t == String.class) {
                        stringFieldCount++;
                        soleStringField = f;
                        if (soleStringField2 != null) {
                            c = c2;
                        } else {
                            try {
                                f.setAccessible(true);
                                Object cur = f.get(obj);
                                if (!(cur instanceof String)) {
                                    c = c2;
                                } else {
                                    c = c2;
                                    try {
                                        if (APP_SET_ID_PATTERN.matcher((String) cur).matches()) {
                                            soleStringField2 = f;
                                        }
                                    } catch (Throwable th) {
                                    }
                                }
                            } catch (Throwable th2) {
                                c = c2;
                            }
                        }
                    } else {
                        c = c2;
                        if (t == Integer.TYPE) {
                            intFieldCount++;
                            soleIntField = f;
                        }
                    }
                }
                i++;
                c2 = c;
            }
            if (soleStringField2 != null) {
                target = soleStringField2;
            } else {
                target = stringFieldCount == 1 ? soleStringField : null;
            }
            if (target == null) {
                XposedBridge.log("DeviceSpoofLab-AppSetId: " + n + " exposed no UUID-shaped id (" + stringFieldCount + " string fields); skipping rewrite");
                return;
            }
            try {
                target.setAccessible(true);
                target.set(obj, spoof);
                if (soleStringField2 != null && intFieldCount == 1) {
                    try {
                        soleIntField.setAccessible(true);
                        soleIntField.setInt(obj, 1);
                    } catch (Throwable th3) {
                    }
                }
            } catch (Throwable t2) {
                XposedBridge.log("DeviceSpoofLab-AppSetId: id rewrite on " + n + " failed: " + t2.getMessage());
            }
        }
    }
}
