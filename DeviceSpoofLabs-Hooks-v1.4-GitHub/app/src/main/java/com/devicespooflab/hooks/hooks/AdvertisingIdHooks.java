package com.devicespooflab.hooks.hooks;

import android.content.ComponentName;
import android.content.Intent;
import android.os.Binder;
import android.os.IBinder;
import android.os.IInterface;
import android.os.Parcel;
import android.os.Process;
import android.os.RemoteException;
import com.devicespooflab.hooks.utils.ConfigManager;
import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XposedBridge;
import de.robv.android.xposed.XposedHelpers;
import de.robv.android.xposed.callbacks.XC_LoadPackage;
import java.io.FileDescriptor;
import java.lang.ref.WeakReference;
import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.atomic.AtomicBoolean;

/* JADX INFO: loaded from: classes5.dex */
public class AdvertisingIdHooks {
    private static final String CHIMERA_SERVICE_NAME_A = "com.google.android.gms.adid.service.AdvertisingIdChimeraService";
    private static final String CHIMERA_SERVICE_NAME_B = "com.google.android.gms.ads.identifier.service.AdvertisingIdChimeraService";
    private static final String GAID_AIDL_DESCRIPTOR = "com.google.android.gms.ads.identifier.internal.IAdvertisingIdService";
    private static final String GAID_STUB_NAME = "com.google.android.gms.ads.identifier.internal.IAdvertisingIdService$Stub";
    private static final long WATCHER_BUDGET_NANOS = 120000000000L;
    private static WeakReference<AdIdBinder> sAdIdBinder;
    private static final AtomicBoolean sStubHookInstalled = new AtomicBoolean(false);
    private static final AtomicBoolean sChimeraOnBindInstalled = new AtomicBoolean(false);
    private static final AtomicBoolean sGetIdHooked = new AtomicBoolean(false);
    private static final AtomicBoolean sAttachIfaceHooked = new AtomicBoolean(false);
    private static final AtomicBoolean sClientBinderHooked = new AtomicBoolean(false);
    private static final List<XC_MethodHook.Unhook> sWatcherUnhooks = new ArrayList();
    private static final AtomicBoolean sWatcherRetired = new AtomicBoolean(false);
    private static volatile long sWatcherDeadlineNanos = 0;
    private static final Set<Class<?>> sHookedClasses = Collections.synchronizedSet(new HashSet());

    public static void hook(XC_LoadPackage.LoadPackageParam lpparam) {
        Class<?> advertisingIdInfoClass = XposedHelpers.findClassIfExists("com.google.android.gms.ads.identifier.AdvertisingIdClient$Info", lpparam.classLoader);
        if (advertisingIdInfoClass != null && sHookedClasses.add(advertisingIdInfoClass)) {
            try {
                XposedHelpers.findAndHookMethod(advertisingIdInfoClass, "getId", new Object[]{new XC_MethodHook() { // from class: com.devicespooflab.hooks.hooks.AdvertisingIdHooks.1
                    protected void afterHookedMethod(XC_MethodHook.MethodHookParam param) {
                        String v = ConfigManager.getGAID();
                        if (v != null) {
                            param.setResult(v);
                        }
                    }
                }});
            } catch (NoSuchMethodError e) {
            }
            try {
                XposedHelpers.findAndHookConstructor(advertisingIdInfoClass, new Object[]{String.class, Boolean.TYPE, new XC_MethodHook() { // from class: com.devicespooflab.hooks.hooks.AdvertisingIdHooks.2
                    protected void beforeHookedMethod(XC_MethodHook.MethodHookParam param) {
                        String v = ConfigManager.getGAID();
                        if (v != null) {
                            param.args[0] = v;
                        }
                    }
                }});
            } catch (NoSuchMethodError e2) {
            }
        }
        Class<?> adIdServiceStub = XposedHelpers.findClassIfExists("com.google.android.gms.ads.identifier.internal.IAdvertisingIdService$Stub$Proxy", lpparam.classLoader);
        if (adIdServiceStub != null && sHookedClasses.add(adIdServiceStub)) {
            try {
                XposedHelpers.findAndHookMethod(adIdServiceStub, "getId", new Object[]{new XC_MethodHook() { // from class: com.devicespooflab.hooks.hooks.AdvertisingIdHooks.3
                    protected void afterHookedMethod(XC_MethodHook.MethodHookParam param) {
                        String v = ConfigManager.getGAID();
                        if (v != null) {
                            param.setResult(v);
                        }
                    }
                }});
            } catch (NoSuchMethodError e3) {
            }
        }
        Class<?> adIdClass = XposedHelpers.findClassIfExists("android.adservices.adid.AdId", lpparam.classLoader);
        if (adIdClass != null && sHookedClasses.add(adIdClass)) {
            try {
                XposedHelpers.findAndHookMethod(adIdClass, "getAdId", new Object[]{new XC_MethodHook() { // from class: com.devicespooflab.hooks.hooks.AdvertisingIdHooks.4
                    protected void afterHookedMethod(XC_MethodHook.MethodHookParam param) {
                        String v = ConfigManager.getGAID();
                        if (v != null) {
                            param.setResult(v);
                        }
                    }
                }});
            } catch (NoSuchMethodError e4) {
            }
            for (Constructor<?> c : adIdClass.getDeclaredConstructors()) {
                Class<?>[] types = c.getParameterTypes();
                if (types.length >= 1 && types[0] == String.class) {
                    try {
                        XposedBridge.hookMethod(c, new XC_MethodHook() { // from class: com.devicespooflab.hooks.hooks.AdvertisingIdHooks.5
                            protected void beforeHookedMethod(XC_MethodHook.MethodHookParam param) {
                                String v = ConfigManager.getGAID();
                                if (v != null) {
                                    param.args[0] = v;
                                }
                            }
                        });
                    } catch (Throwable th) {
                    }
                }
            }
        }
        if ("com.google.android.gms".equals(lpparam.packageName)) {
            if (isProcessOwner(lpparam)) {
                installGmsAdIdAttachInterfaceHook();
                hookIAdvertisingIdServiceStub(lpparam);
                return;
            }
            return;
        }
        if (lpparam.isFirstApplication && !"android".equals(lpparam.packageName)) {
            installClientBinderHook(lpparam);
        }
    }

    static boolean isProcessOwner(XC_LoadPackage.LoadPackageParam lpparam) {
        if (lpparam.appInfo == null) {
            return lpparam.isFirstApplication;
        }
        return lpparam.appInfo.uid == Process.myUid();
    }

    private static void installClientBinderHook(XC_LoadPackage.LoadPackageParam lpparam) {
        if (sClientBinderHooked.compareAndSet(false, true)) {
            try {
                Class<?> dispatcher = XposedHelpers.findClassIfExists("android.app.LoadedApk$ServiceDispatcher", lpparam.classLoader);
                if (dispatcher == null) {
                    XposedBridge.log("DeviceSpoofLab-GAID: ServiceDispatcher not found, client binder hook skipped");
                    return;
                }
                XC_MethodHook swapBinder = new XC_MethodHook() { // from class: com.devicespooflab.hooks.hooks.AdvertisingIdHooks.6
                    protected void beforeHookedMethod(XC_MethodHook.MethodHookParam param) {
                        try {
                            if (param.args.length >= 2 && (param.args[0] instanceof ComponentName) && (param.args[1] instanceof IBinder) && !(param.args[1] instanceof AdIdBinder)) {
                                ComponentName name = (ComponentName) param.args[0];
                                if ("com.google.android.gms".equals(name.getPackageName()) && ConfigManager.getGAID() != null) {
                                    IBinder service = (IBinder) param.args[1];
                                    if (AdvertisingIdHooks.GAID_AIDL_DESCRIPTOR.equals(service.getInterfaceDescriptor())) {
                                        param.args[1] = AdvertisingIdHooks.wrapAdIdBinder(service);
                                    }
                                }
                            }
                        } catch (Throwable th) {
                        }
                    }
                };
                if (XposedBridge.hookAllMethods(dispatcher, "doConnected", swapBinder).isEmpty()) {
                    XposedBridge.log("DeviceSpoofLab-GAID: ServiceDispatcher.doConnected not found, client binder hook skipped");
                }
            } catch (Throwable t) {
                sClientBinderHooked.set(false);
                XposedBridge.log("DeviceSpoofLab-GAID: client binder hook install failed: " + t.getMessage());
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static synchronized IBinder wrapAdIdBinder(IBinder service) {
        AdIdBinder wrapper;
        wrapper = sAdIdBinder != null ? sAdIdBinder.get() : null;
        if (wrapper == null || wrapper.mRemote != service) {
            wrapper = new AdIdBinder(service);
            sAdIdBinder = new WeakReference<>(wrapper);
            boolean verbose = false;
            try {
                verbose = ConfigManager.isVerboseLoggingEnabled();
            } catch (Exception e) {
                XposedBridge.log("DeviceSpoofLab-GAID: verbose setting failed: " + e.getMessage());
            }
            if (verbose) {
                XposedBridge.log("DeviceSpoofLab-GAID: wrapped adid service binder");
            }
        }
        return wrapper;
    }

    private static final class AdIdBinder implements IBinder {
        final IBinder mRemote;

        AdIdBinder(IBinder remote) {
            this.mRemote = remote;
        }

        @Override // android.os.IBinder
        public boolean transact(int code, Parcel data, Parcel reply, int flags) throws RemoteException {
            boolean handled = this.mRemote.transact(code, data, reply, flags);
            if (handled && code == 1 && reply != null && (flags & 1) == 0) {
                try {
                    AdvertisingIdHooks.rewriteGetIdReply(reply);
                } catch (Throwable th) {
                }
            }
            return handled;
        }

        @Override // android.os.IBinder
        public String getInterfaceDescriptor() throws RemoteException {
            return this.mRemote.getInterfaceDescriptor();
        }

        @Override // android.os.IBinder
        public boolean pingBinder() {
            return this.mRemote.pingBinder();
        }

        @Override // android.os.IBinder
        public boolean isBinderAlive() {
            return this.mRemote.isBinderAlive();
        }

        @Override // android.os.IBinder
        public IInterface queryLocalInterface(String descriptor) {
            return this.mRemote.queryLocalInterface(descriptor);
        }

        @Override // android.os.IBinder
        public void dump(FileDescriptor fd, String[] args) throws RemoteException {
            this.mRemote.dump(fd, args);
        }

        @Override // android.os.IBinder
        public void dumpAsync(FileDescriptor fd, String[] args) throws RemoteException {
            this.mRemote.dumpAsync(fd, args);
        }

        @Override // android.os.IBinder
        public void linkToDeath(IBinder.DeathRecipient recipient, int flags) throws RemoteException {
            this.mRemote.linkToDeath(recipient, flags);
        }

        @Override // android.os.IBinder
        public boolean unlinkToDeath(IBinder.DeathRecipient recipient, int flags) {
            return this.mRemote.unlinkToDeath(recipient, flags);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static void rewriteGetIdReply(Parcel reply) {
        String spoof = ConfigManager.getGAID();
        if (spoof == null) {
            return;
        }
        reply.setDataPosition(0);
        try {
            reply.readException();
            reply.setDataSize(0);
            reply.setDataPosition(0);
            reply.writeInt(0);
            reply.writeString(spoof);
            reply.setDataPosition(0);
        } catch (Throwable th) {
            reply.setDataPosition(0);
        }
    }

    private static void installGmsAdIdAttachInterfaceHook() {
        if (sAttachIfaceHooked.compareAndSet(false, true)) {
            try {
                XposedHelpers.findAndHookMethod(Binder.class, "attachInterface", new Object[]{IInterface.class, String.class, new XC_MethodHook() { // from class: com.devicespooflab.hooks.hooks.AdvertisingIdHooks.7
                    protected void afterHookedMethod(XC_MethodHook.MethodHookParam param) {
                        Object stub;
                        Class<?> dispatcher;
                        try {
                            if (!AdvertisingIdHooks.sStubHookInstalled.get() && AdvertisingIdHooks.GAID_AIDL_DESCRIPTOR.equals(param.args[1]) && (stub = param.thisObject) != null && (dispatcher = AdvertisingIdHooks.findOnTransactDeclaringClass(stub.getClass())) != null) {
                                AdvertisingIdHooks.installStubOnTransactHook(dispatcher);
                            }
                        } catch (Throwable th) {
                        }
                    }
                }});
            } catch (Throwable t) {
                sAttachIfaceHooked.set(false);
                XposedBridge.log("DeviceSpoofLab-GAID: attachInterface discovery install failed: " + t.getMessage());
            }
        }
    }

    /* JADX WARN: Bottom block not found for handler: all -> 0x003d */
    /* JADX WARN: Code restructure failed: missing block: B:17:0x0058, code lost:
    
        return;
     */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
    */
    private static void hookIAdvertisingIdServiceStub(XC_LoadPackage.LoadPackageParam lpparam) {
        Class<?> stub = XposedHelpers.findClassIfExists(GAID_STUB_NAME, lpparam.classLoader);
        if (stub != null) {
            installStubOnTransactHook(stub);
            return;
        }
        XC_MethodHook watcher = watchForStub();
        sWatcherDeadlineNanos = System.nanoTime() + WATCHER_BUDGET_NANOS;
        Class<?> baseDex;
        try {
            baseDex = Class.forName("dalvik.system.BaseDexClassLoader");
        } catch (ClassNotFoundException e) {
            XposedBridge.log("DeviceSpoofLab-GAID: BaseDexClassLoader not found: " + e.getMessage());
            return;
        }
        XC_MethodHook.Unhook u = XposedHelpers.findAndHookMethod(baseDex, "findClass", new Object[]{String.class, watcher});
        synchronized (sWatcherUnhooks) {
            try {
                sWatcherUnhooks.add(u);
            } catch (Throwable th) {
                throw th;
            }
        }
    }

    private static XC_MethodHook watchForStub() {
        return new XC_MethodHook() { // from class: com.devicespooflab.hooks.hooks.AdvertisingIdHooks.8
            protected void afterHookedMethod(XC_MethodHook.MethodHookParam param) {
                if (AdvertisingIdHooks.sWatcherRetired.get()) {
                    return;
                }
                if (System.nanoTime() - AdvertisingIdHooks.sWatcherDeadlineNanos > 0) {
                    AdvertisingIdHooks.removeWatchers();
                    return;
                }
                try {
                    Object result = param.getResult();
                    if (result instanceof Class) {
                        Class<?> cls = (Class) result;
                        String n = cls.getName();
                        if (AdvertisingIdHooks.GAID_STUB_NAME.equals(n)) {
                            AdvertisingIdHooks.installStubOnTransactHook(cls);
                            if (AdvertisingIdHooks.sStubHookInstalled.get()) {
                                AdvertisingIdHooks.removeWatchers();
                                return;
                            }
                            return;
                        }
                        if (AdvertisingIdHooks.CHIMERA_SERVICE_NAME_A.equals(n) || AdvertisingIdHooks.CHIMERA_SERVICE_NAME_B.equals(n)) {
                            AdvertisingIdHooks.installChimeraServiceOnBindHook(cls);
                            if (AdvertisingIdHooks.sChimeraOnBindInstalled.get()) {
                                AdvertisingIdHooks.removeWatchers();
                            }
                        }
                    }
                } catch (Throwable th) {
                }
            }
        };
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static void removeWatchers() {
        if (sWatcherRetired.compareAndSet(false, true)) {
            synchronized (sWatcherUnhooks) {
                for (XC_MethodHook.Unhook u : sWatcherUnhooks) {
                    u.unhook();
                }
                sWatcherUnhooks.clear();
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static void installChimeraServiceOnBindHook(Class<?> cls) {
        if (sChimeraOnBindInstalled.compareAndSet(false, true)) {
            try {
                XposedHelpers.findAndHookMethod(cls, "onBind", new Object[]{Intent.class, new XC_MethodHook() { // from class: com.devicespooflab.hooks.hooks.AdvertisingIdHooks.9
                    protected void afterHookedMethod(XC_MethodHook.MethodHookParam param) {
                        Object binder = param.getResult();
                        if (binder == null) {
                            return;
                        }
                        Class<?> bc = binder.getClass();
                        Method m = AdvertisingIdHooks.findGetIdInHierarchy(bc);
                        if (m != null) {
                            AdvertisingIdHooks.hookGetIdMethod(m);
                            return;
                        }
                        Class<?> dispatcher = AdvertisingIdHooks.findOnTransactDeclaringClass(bc);
                        if (dispatcher != null) {
                            AdvertisingIdHooks.installStubOnTransactHook(dispatcher);
                        }
                    }
                }});
            } catch (Throwable t) {
                sChimeraOnBindInstalled.set(false);
                XposedBridge.log("DeviceSpoofLab-GAID: ChimeraService.onBind hook failed: " + t.getMessage());
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static Class<?> findOnTransactDeclaringClass(Class<?> cls) {
        for (Class<?> walk = cls; walk != null && walk != Object.class && walk != Binder.class; walk = walk.getSuperclass()) {
            try {
                walk.getDeclaredMethod("onTransact", Integer.TYPE, Parcel.class, Parcel.class, Integer.TYPE);
                return walk;
            } catch (NoSuchMethodException e) {
            }
        }
        return null;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static Method findGetIdInHierarchy(Class<?> cls) {
        for (Class<?> walk = cls; walk != null && walk != Object.class; walk = walk.getSuperclass()) {
            for (Method m : walk.getDeclaredMethods()) {
                if ("getId".equals(m.getName()) && m.getReturnType() == String.class && m.getParameterTypes().length == 0 && !Modifier.isAbstract(m.getModifiers())) {
                    return m;
                }
            }
        }
        return null;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static void hookGetIdMethod(Method m) {
        if (sGetIdHooked.compareAndSet(false, true)) {
            try {
                XposedBridge.hookMethod(m, new XC_MethodHook() { // from class: com.devicespooflab.hooks.hooks.AdvertisingIdHooks.10
                    protected void afterHookedMethod(XC_MethodHook.MethodHookParam param) {
                        String v = ConfigManager.getGAID();
                        if (v != null) {
                            param.setResult(v);
                        }
                    }
                });
            } catch (Throwable th) {
                sGetIdHooked.set(false);
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static void installStubOnTransactHook(Class<?> stub) {
        if (sStubHookInstalled.compareAndSet(false, true)) {
            try {
                XposedHelpers.findAndHookMethod(stub, "onTransact", new Object[]{Integer.TYPE, Parcel.class, Parcel.class, Integer.TYPE, new XC_MethodHook() { // from class: com.devicespooflab.hooks.hooks.AdvertisingIdHooks.11
                    protected void afterHookedMethod(XC_MethodHook.MethodHookParam param) {
                        String spoof;
                        int code = ((Integer) param.args[0]).intValue();
                        Parcel reply = (Parcel) param.args[2];
                        if (reply == null || code != 1 || (spoof = ConfigManager.getGAID()) == null) {
                            return;
                        }
                        try {
                            reply.setDataSize(0);
                            reply.setDataPosition(0);
                            reply.writeNoException();
                            reply.writeString(spoof);
                        } catch (Throwable th) {
                        }
                    }
                }});
            } catch (Throwable th) {
                sStubHookInstalled.set(false);
            }
        }
    }
}
