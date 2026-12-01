package com.devicespooflab.hooks.hooks;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.graphics.Bitmap;
import android.net.http.SslError;
import android.os.Handler;
import android.os.Looper;
import android.os.Message;
import android.view.KeyEvent;
import android.webkit.ClientCertRequest;
import android.webkit.HttpAuthHandler;
import android.webkit.RenderProcessGoneDetail;
import android.webkit.SafeBrowsingResponse;
import android.webkit.SslErrorHandler;
import android.webkit.WebResourceError;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import com.devicespooflab.hooks.utils.ConfigManager;
import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XposedBridge;
import de.robv.android.xposed.XposedHelpers;
import de.robv.android.xposed.callbacks.XC_LoadPackage;
import java.io.IOException;
import java.lang.ref.WeakReference;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.WeakHashMap;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/* JADX INFO: loaded from: classes5.dex */
public class WebViewHooks {
    private static final String EXTRA_TIME_ZONE = "time-zone";
    private static final String SCRIPT_TEMPLATE = "(function(){\n  __DS_GUARD__\n  var KEY = \"__DS_KEY__\";\n  var SEED = __DS_SEED__|0;\n  var NOISE = __DS_NOISE__;\n  var GPU_VENDOR = \"__DS_GPU_VENDOR__\";\n  var GPU_RENDERER = \"__DS_GPU_RENDERER__\";\n  var CORES = __DS_CORES__;\n  var MEMORY = __DS_MEMORY__;\n  var UACH_MODEL = \"__DS_UACH_MODEL__\";\n  var UACH_PLATFORM_VERSION = \"__DS_UACH_PLATFORM_VERSION__\";\n  var SCREEN_W = __DS_SCREEN_W__;\n  var SCREEN_H = __DS_SCREEN_H__;\n  var DPR = __DS_DPR__;\n  var SPOOF_SCREEN = __DS_SPOOF_SCREEN__;\n  var LANGUAGE = \"__DS_LANGUAGE__\";\n\n  function makeRng(s){ s = s|0; if(s===0) s = 0x9e3779b9|0; return function(){ s ^= s<<13; s ^= s>>17; s ^= s<<5; return ((s>>>0)/4294967296); }; }\n\n  // Patched functions read as native: source text by function. One\n  // made for a frame also has to be a function of that frame, like the\n  // original it stands in for (fn instanceof frame.Function).\n  var nativeToString = Function.prototype.toString;\n  var masks = new WeakMap();\n  function mask(fn, original){\n    try {\n      masks.set(fn, nativeToString.call(original));\n      var proto = Object.getPrototypeOf(original);\n      if (Object.getPrototypeOf(fn) !== proto) Object.setPrototypeOf(fn, proto);\n    } catch(e){}\n    return fn;\n  }\n  // Replaces a prototype method, keeping its name and property flags.\n  function patchMethod(proto, name, make){\n    try {\n      var d = Object.getOwnPropertyDescriptor(proto, name);\n      if (!d || typeof d.value !== 'function') return;\n      var replacement = mask(make(d.value), d.value);\n      Object.defineProperty(proto, name, { value: replacement, writable: d.writable, enumerable: d.enumerable, configurable: d.configurable });\n    } catch(e){}\n  }\n  // Replaces a prototype getter. The original runs first, so a call on\n  // the wrong receiver still throws the native error; then() maps the\n  // real value to the reported one.\n  function patchGetter(proto, name, then){\n    try {\n      var d = Object.getOwnPropertyDescriptor(proto, name);\n      if (!d || !d.get) return;\n      var original = d.get;\n      var holder = { get [name](){ return then(original.call(this)); } };\n      var getter = mask(Object.getOwnPropertyDescriptor(holder, name).get, original);\n      Object.defineProperty(proto, name, { get: getter, set: d.set, enumerable: d.enumerable, configurable: d.configurable });\n    } catch(e){}\n  }\n  function constant(value){ return function(){ return value; }; }\n\n  // Frames of another origin: nothing to do there, and no need to find\n  // that out again on every access.\n  var foreign = new WeakSet();\n\n  function install(w){\n    try {\n      if (!w || foreign.has(w)) return;\n      // Already done, by this script or by another copy of it: only a\n      // stand-in answers the key, the engine's toString ignores it. The\n      // source text alone can't tell. A frame navigated from its initial\n      // about:blank to a same-origin page keeps the window the parent has\n      // patched, and to the copy that then runs in it, nativeToString is\n      // the parent's stand-in, which reads as native.\n      var current = w.Function.prototype.toString;\n      if (current.call(current, KEY) === KEY) return;\n      if (nativeToString.call(current).indexOf('[native code]') < 0) return;\n    } catch(e){\n      try { foreign.add(w); } catch(e2){}\n      return;\n    }\n\n    try {\n      var realToString = w.Function.prototype.toString;\n      var shim = ({ toString(){\n        if (arguments[0] === KEY) return KEY;\n        var text = masks.get(this);\n        return text !== undefined ? text : realToString.call(this);\n      } }).toString;\n      mask(shim, realToString);\n      Object.defineProperty(w.Function.prototype, 'toString', { value: shim, writable: true, enumerable: false, configurable: true });\n    } catch(e){ return; }\n\n    // ---- Canvas: deterministic per-pixel noise ----\n    if (NOISE) try {\n      var origGetImage = w.CanvasRenderingContext2D.prototype.getImageData;\n      var addNoise = function(d, rng){\n        for (var i=0; i<d.length; i+=4){\n          var n = ((rng()*3)|0) - 1;\n          d[i]   = Math.max(0, Math.min(255, d[i]   + n));\n          d[i+1] = Math.max(0, Math.min(255, d[i+1] + n));\n          d[i+2] = Math.max(0, Math.min(255, d[i+2] + n));\n        }\n      };\n      // Works on a copy: the page's canvas keeps its pixels, and a canvas\n      // without a context yet (or a WebGL one) is never given a 2d context.\n      var noisyCopy = function(canvas){\n        try {\n          var cw = canvas.width, ch = canvas.height;\n          if (!cw || !ch) return null;\n          var copy = w.document.createElement('canvas');\n          copy.width = cw; copy.height = ch;\n          var ctx = copy.getContext('2d');\n          ctx.drawImage(canvas, 0, 0);\n          var img = origGetImage.call(ctx, 0, 0, cw, ch);\n          addNoise(img.data, makeRng(SEED ^ (cw*131) ^ (ch*17)));\n          ctx.putImageData(img, 0, 0);\n          return copy;\n        } catch(e){ return null; }\n      };\n      patchMethod(w.HTMLCanvasElement.prototype, 'toDataURL', function(orig){\n        return ({ toDataURL(){ return orig.apply((this instanceof w.HTMLCanvasElement && noisyCopy(this)) || this, arguments); } }).toDataURL;\n      });\n      patchMethod(w.HTMLCanvasElement.prototype, 'toBlob', function(orig){\n        return ({ toBlob(callback){ return orig.apply((this instanceof w.HTMLCanvasElement && noisyCopy(this)) || this, arguments); } }).toBlob;\n      });\n      patchMethod(w.CanvasRenderingContext2D.prototype, 'getImageData', function(orig){\n        return ({ getImageData(sx, sy, sw, sh){\n          var img = orig.apply(this, arguments);\n          try { addNoise(img.data, makeRng(SEED ^ (sw*131) ^ (sh*17) ^ (sx*7) ^ (sy*23))); } catch(e){}\n          return img;\n        } }).getImageData;\n      });\n    } catch(e){}\n\n    // ---- WebGL: the unmasked vendor / renderer (WEBGL_debug_renderer_info) ----\n    if (GPU_VENDOR && GPU_RENDERER) try {\n      var patchGL = function(proto){\n        patchMethod(proto, 'getParameter', function(orig){\n          return ({ getParameter(pname){\n            var real = orig.apply(this, arguments);\n            // Still null without the extension.\n            if (typeof real === 'string') {\n              if (pname === 37445) return GPU_VENDOR;\n              if (pname === 37446) return GPU_RENDERER;\n            }\n            return real;\n          } }).getParameter;\n        });\n      };\n      if (w.WebGLRenderingContext)  patchGL(w.WebGLRenderingContext.prototype);\n      if (w.WebGL2RenderingContext) patchGL(w.WebGL2RenderingContext.prototype);\n    } catch(e){}\n\n    // ---- AudioContext: tiny offsets in channel data, once per channel ----\n    if (NOISE) try {\n      if (w.AudioBuffer) {\n        var noised = new WeakMap();\n        patchMethod(w.AudioBuffer.prototype, 'getChannelData', function(orig){\n          return ({ getChannelData(channel){\n            var data = orig.apply(this, arguments);\n            try {\n              var done = noised.get(this);\n              if (!done) { done = {}; noised.set(this, done); }\n              if (!done[channel]) {\n                done[channel] = true;\n                var rng = makeRng(SEED ^ (data.length|0));\n                for (var i=0; i<data.length; i+=500) data[i] += (rng()-0.5) * 1e-7;\n              }\n            } catch(e){}\n            return data;\n          } }).getChannelData;\n        });\n      }\n    } catch(e){}\n\n    // ---- navigator: only what differs from the profile ----\n    try {\n      var nav = w.navigator, navProto = w.Navigator.prototype;\n      if (CORES > 0 && nav.hardwareConcurrency !== CORES) patchGetter(navProto, 'hardwareConcurrency', constant(CORES));\n      if (MEMORY > 0 && nav.deviceMemory !== undefined && nav.deviceMemory !== MEMORY) patchGetter(navProto, 'deviceMemory', constant(MEMORY));\n      // The WebView takes its languages from the app's locale, which is\n      // already spoofed; this only covers a WebView that didn't follow.\n      if (LANGUAGE && nav.language !== LANGUAGE) {\n        patchGetter(navProto, 'language', constant(LANGUAGE));\n        patchGetter(navProto, 'languages', constant(Object.freeze([LANGUAGE])));\n      }\n      // Only for a WebView whose client hints can't be overridden natively.\n      if (UACH_MODEL && w.NavigatorUAData) {\n        patchMethod(w.NavigatorUAData.prototype, 'getHighEntropyValues', function(orig){\n          return ({ getHighEntropyValues(hints){\n            return orig.apply(this, arguments).then(function(values){\n              try {\n                if ('model' in values) values.model = UACH_MODEL;\n                if ('platformVersion' in values) values.platformVersion = UACH_PLATFORM_VERSION;\n              } catch(e){}\n              return values;\n            });\n          } }).getHighEntropyValues;\n        });\n      }\n    } catch(e){}\n\n    // ---- screen + devicePixelRatio (opt-in, hooks.spoof_display) ----\n    if (SPOOF_SCREEN) try {\n      var statusH = 80;\n      patchGetter(w.Screen.prototype, 'width',  constant(Math.floor(SCREEN_W / DPR)));\n      patchGetter(w.Screen.prototype, 'height', constant(Math.floor(SCREEN_H / DPR)));\n      patchGetter(w.Screen.prototype, 'availWidth',  constant(Math.floor(SCREEN_W / DPR)));\n      patchGetter(w.Screen.prototype, 'availHeight', constant(Math.floor((SCREEN_H - statusH) / DPR)));\n      patchGetter(w, 'devicePixelRatio', constant(DPR));\n    } catch(e){}\n\n    // ---- frames: patched before the page can read from them ----\n    try {\n      var reach = function(frameWindow){ try { install(frameWindow); } catch(e){} return frameWindow; };\n      ['HTMLIFrameElement', 'HTMLFrameElement', 'HTMLObjectElement', 'HTMLEmbedElement'].forEach(function(cls){\n        if (!w[cls]) return;\n        patchGetter(w[cls].prototype, 'contentWindow', reach);\n        patchGetter(w[cls].prototype, 'contentDocument', function(doc){ try { if (doc) install(doc.defaultView); } catch(e){} return doc; });\n      });\n    } catch(e){}\n  }\n\n  install(window);\n})();";
    private static final String TAG = "DeviceSpoofLab-WebView";
    private static Handler sMainHandler;
    private static volatile String sRealDefaultUserAgent;
    private static volatile WeakReference<Context> sTimeZoneContext;
    private static volatile WeakReference<BroadcastReceiver> sTimeZoneReceiver;
    private static volatile ClassLoader sWebViewLoader;
    private static final Pattern UA_PLATFORM = Pattern.compile("\\(Linux; Android ([^;)]*); (.*?)( Build/[^;)]*)?(; wv)?\\)(?= AppleWebKit/)");
    private static final Set<WebView> sInitialized = Collections.synchronizedSet(Collections.newSetFromMap(new WeakHashMap()));
    private static final Set<WebView> sLegacyInjected = Collections.synchronizedSet(Collections.newSetFromMap(new WeakHashMap()));
    private static final Set<Class<?>> sSettingsClasses = Collections.synchronizedSet(new HashSet());
    private static final long[] TIME_ZONE_PUSH_DELAYS_MS = {0, 16, 50, 120, 250, 600, 1500, 3000};
    private static final Set<Class<?>> sTimeZoneReceiverClasses = Collections.synchronizedSet(new HashSet());
    private static final Runnable sTimeZonePush = new Runnable() { // from class: com.devicespooflab.hooks.hooks.WebViewHooks.7
        @Override // java.lang.Runnable
        public void run() {
            try {
                String zone = LocaleHooks.getSpoofedTimeZoneId();
                WeakReference<BroadcastReceiver> ref = WebViewHooks.sTimeZoneReceiver;
                BroadcastReceiver receiver = ref == null ? null : ref.get();
                if (zone != null && receiver != null) {
                    WeakReference<Context> contextRef = WebViewHooks.sTimeZoneContext;
                    receiver.onReceive(contextRef != null ? contextRef.get() : null, new Intent("android.intent.action.TIMEZONE_CHANGED").putExtra(WebViewHooks.EXTRA_TIME_ZONE, zone));
                }
            } catch (Throwable th) {
            }
        }
    };
    private static final AtomicBoolean sLegacyInstalled = new AtomicBoolean(false);
    private static final String LEGACY_MARKER = "__" + UUID.randomUUID().toString().replace("-", "");
    private static final String SCRIPT_KEY = UUID.randomUUID().toString();

    public static void hook(XC_LoadPackage.LoadPackageParam lpparam) {
        try {
            hookDefaultUserAgent();
            hookWebViewConstructors();
            hookLoadUrl();
            hookTimeZoneReceiver(lpparam);
        } catch (Throwable t) {
            XposedBridge.log("DeviceSpoofLab-WebView: init failed: " + t);
        }
    }

    public static void onConfigChanged() {
        scheduleTimeZonePush();
    }

    private static void hookDefaultUserAgent() {
        try {
            XposedHelpers.findAndHookMethod(WebSettings.class, "getDefaultUserAgent", new Object[]{Context.class, new XC_MethodHook() { // from class: com.devicespooflab.hooks.hooks.WebViewHooks.1
                protected void afterHookedMethod(XC_MethodHook.MethodHookParam param) throws IllegalAccessException, NoSuchMethodException, InstantiationException, ClassNotFoundException, IOException, InvocationTargetException {
                    if (param.getResult() instanceof String) {
                        String real = (String) param.getResult();
                        String unused = WebViewHooks.sRealDefaultUserAgent = real;
                        String spoofed = WebViewHooks.spoofUserAgent(real);
                        if (spoofed != null) {
                            param.setResult(spoofed);
                        }
                    }
                }
            }});
        } catch (Throwable t) {
            logFail("WebSettings.getDefaultUserAgent", t);
        }
    }

    private static boolean isVerboseLoggingEnabledSafe() {
        try {
            return ConfigManager.isVerboseLoggingEnabled();
        } catch (Throwable t) {
            return false;
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static String spoofUserAgent(String real) throws IllegalAccessException, NoSuchMethodException, InstantiationException, ClassNotFoundException, IOException, InvocationTargetException {
        String configured = ConfigManager.getWebViewUserAgent();
        if (configured != null) {
            return configured;
        }
        if (real == null) {
            return null;
        }
        try {
            Matcher m = UA_PLATFORM.matcher(real);
            if (!m.find()) {
                return null;
            }
            if (m.group(3) == null && "10".equals(m.group(1)) && "K".equals(m.group(2))) {
                return null;
            }
            String model = ConfigManager.getBuildModel();
            String release = ConfigManager.getBuildVersionRelease();
            if (model != null && release != null) {
                StringBuilder platform = new StringBuilder("(Linux; Android ").append(release).append("; ").append(model);
                if (m.group(3) != null) {
                    String buildId = ConfigManager.getBuildId();
                    platform.append(buildId != null ? " Build/" + buildId : m.group(3));
                }
                if (m.group(4) != null) {
                    platform.append("; wv");
                }
                platform.append(')');
                return real.substring(0, m.start()) + ((Object) platform) + real.substring(m.end());
            }
            return null;
        } catch (Throwable th) {
            return null;
        }
    }

    private static String resolveUserAgent(Context context) {
        try {
            String ua = WebSettings.getDefaultUserAgent(context);
            String spoofed = spoofUserAgent(ua);
            return spoofed != null ? spoofed : ua;
        } catch (Throwable th) {
            return null;
        }
    }

    private static void hookSettingsClass(Class<?> settingsClass) {
        if (sSettingsClasses.add(settingsClass)) {
            for (Class<?> c = settingsClass; c != null && c != WebSettings.class; c = c.getSuperclass()) {
                try {
                    Method m = c.getDeclaredMethod("setUserAgentString", String.class);
                    XposedBridge.hookMethod(m, new XC_MethodHook() { // from class: com.devicespooflab.hooks.hooks.WebViewHooks.2
                        protected void beforeHookedMethod(XC_MethodHook.MethodHookParam param) {
                            String spoofed;
                            String ua = (String) param.args[0];
                            if (ua == null || ua.isEmpty()) {
    try {
        spoofed = WebViewHooks.spoofUserAgent(WebViewHooks.sRealDefaultUserAgent);
        if (spoofed != null) {
            param.args[0] = spoofed;
        }
    } catch (Throwable t) {
        logFail("WebSettings user-agent spoof", t);
    }
}
                        }
                    });
                    return;
                } catch (NoSuchMethodException e) {
                } catch (Throwable t) {
                    logFail("WebSettings.setUserAgentString", t);
                    return;
                }
            }
        }
    }

    private static void hookWebViewConstructors() {
        try {
            XposedBridge.hookAllConstructors(WebView.class, new XC_MethodHook() { // from class: com.devicespooflab.hooks.hooks.WebViewHooks.3
                protected void afterHookedMethod(XC_MethodHook.MethodHookParam param) {
                    if (param.hasThrowable() || !(param.thisObject instanceof WebView)) {
                        return;
                    }
                    WebView webView = (WebView) param.thisObject;
                    try {
                        if (WebViewHooks.sInitialized.add(webView)) {
                            WebViewHooks.initWebView(webView);
                        }
                    } catch (Throwable t) {
                        XposedBridge.log("DeviceSpoofLab-WebView: WebView setup failed: " + t);
                    }
                }
            });
        } catch (Throwable t) {
            logFail("WebView constructors", t);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static void initWebView(WebView webView) {
        WebSettings settings = webView.getSettings();
        if (settings != null) {
            hookSettingsClass(settings.getClass());
            String ua = resolveUserAgent(webView.getContext());
            if (ua != null && !ua.equals(settings.getUserAgentString())) {
                settings.setUserAgentString(ua);
            }
        }
        SupportLibrary lib = SupportLibrary.get();
        boolean nativeHints = (lib == null || settings == null || !lib.setClientHints(settings)) ? false : true;
        boolean documentStart = false;
        if (lib != null) {
            try {
                documentStart = lib.addDocumentStartScript(webView, buildScript(nativeHints, false));
            } catch (Throwable t) {
                logFail("WebView document-start script", t);
            }
        }
        if (!documentStart) {
            installLegacyInjection();
            sLegacyInjected.add(webView);
            webView.setWebViewClient(new SpoofingWebViewClient(null));
        }
        if (isVerboseLoggingEnabledSafe()) {
            XposedBridge.log("DeviceSpoofLab-WebView: WebView set up (client hints " + (nativeHints ? "native" : "script") + ", script at " + (documentStart ? "document start" : "page start") + ")");
        }
        scheduleTimeZonePush();
    }

    private static final class SupportLibrary {
        private static final String BOUNDARY = "org.chromium.support_lib_boundary.";
        private static final String FACTORY = "WebViewProviderFactoryBoundaryInterface";
        private static volatile SupportLibrary sInstance;
        private static volatile boolean sUnavailable;
        private final InvocationHandler factory;
        private final Set<String> features;
        private final ClassLoader loader;

        private SupportLibrary(ClassLoader loader, InvocationHandler factory, String[] features) {
            this.loader = loader;
            this.factory = factory;
            this.features = new HashSet(Arrays.asList(features));
        }

        static SupportLibrary get() {
            SupportLibrary lib = sInstance;
            if (lib != null || sUnavailable) {
                return lib;
            }
            synchronized (SupportLibrary.class) {
                if (sInstance == null && !sUnavailable) {
                    try {
                        ClassLoader loader = WebViewHooks.webViewClassLoader();
                        if (loader == null) {
                            loader = (ClassLoader) XposedHelpers.callStaticMethod(WebView.class, "getWebViewClassLoader", new Object[0]);
                            ClassLoader unused = WebViewHooks.sWebViewLoader = loader;
                        }
                        Class<?> glue = Class.forName("org.chromium.support_lib_glue.SupportLibReflectionUtil", false, loader);
                        Method create = glue.getDeclaredMethod("createWebViewProviderFactory", new Class[0]);
                        create.setAccessible(true);
                        InvocationHandler factory = (InvocationHandler) create.invoke(null, new Object[0]);
                        String[] features = (String[]) call(loader, factory, FACTORY, "getSupportedFeatures", new Class[0], new Object[0]);
                        sInstance = new SupportLibrary(loader, factory, features);
                    } catch (Throwable t) {
                        sUnavailable = true;
                        if (isVerboseLoggingEnabledSafe()) {
                            XposedBridge.log("DeviceSpoofLab-WebView: no WebView support library: " + t);
                        }
                    }
                    return sInstance;
                }
                return sInstance;
            }
        }

        private static Object call(ClassLoader loader, InvocationHandler target, String iface, String method, Class<?>[] types, Object... args) throws Throwable {
            Method m = Class.forName(BOUNDARY + iface, false, loader).getMethod(method, types);
            return target.invoke(null, m, args);
        }

        boolean setClientHints(WebSettings settings) {
            if (!this.features.contains("USER_AGENT_METADATA")) {
                return false;
            }
            Object model = ConfigManager.getBuildModel();
            String release = ConfigManager.getBuildVersionRelease();
            if (model == null || release == null) {
                return false;
            }
            try {
                InvocationHandler converter = (InvocationHandler) call(this.loader, this.factory, FACTORY, "getWebkitToCompatConverter", new Class[0], new Object[0]);
                InvocationHandler adapter = (InvocationHandler) call(this.loader, converter, "WebkitToCompatConverterBoundaryInterface", "convertSettings", new Class[]{WebSettings.class}, settings);
                Map<String, Object> metadata = new HashMap<>();
                metadata.put("MODEL", model);
                metadata.put("PLATFORM_VERSION", WebViewHooks.platformVersion(release));
                call(this.loader, adapter, "WebSettingsBoundaryInterface", "setUserAgentMetadataFromMap", new Class[]{Map.class}, metadata);
                return true;
            } catch (Throwable t) {
                XposedBridge.log("DeviceSpoofLab-WebView: client hints override failed: " + t);
                return false;
            }
        }

        boolean addDocumentStartScript(WebView webView, String script) {
            if (!this.features.contains("DOCUMENT_START_SCRIPT:1")) {
                return false;
            }
            try {
                InvocationHandler provider = (InvocationHandler) call(this.loader, this.factory, FACTORY, "createWebView", new Class[]{WebView.class}, webView);
                call(this.loader, provider, "WebViewProviderBoundaryInterface", "addDocumentStartJavaScript", new Class[]{String.class, String[].class}, script, new String[]{"*"});
                return true;
            } catch (Throwable t) {
                XposedBridge.log("DeviceSpoofLab-WebView: document-start script failed: " + t);
                return false;
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static ClassLoader webViewClassLoader() {
        ClassLoader loader = sWebViewLoader;
        if (loader != null) {
            return loader;
        }
        try {
            Object provider = XposedHelpers.getStaticObjectField(XposedHelpers.findClass("android.webkit.WebViewFactory", (ClassLoader) null), "sProviderInstance");
            if (provider != null) {
                loader = provider.getClass().getClassLoader();
                sWebViewLoader = loader;
                return loader;
            }
            return loader;
        } catch (Throwable th) {
            return loader;
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static String platformVersion(String release) {
        String[] parts = release.split("\\.");
        StringBuilder out = new StringBuilder();
        int i = 0;
        while (i < 3) {
            if (i > 0) {
                out.append('.');
            }
            String part = i < parts.length ? parts[i].trim() : "";
            out.append(part.matches("\\d+") ? part : "0");
            i++;
        }
        return out.toString();
    }

    private static void hookTimeZoneReceiver(XC_LoadPackage.LoadPackageParam lpparam) {
        Class<?> contextImpl = XposedHelpers.findClassIfExists("android.app.ContextImpl", lpparam.classLoader);
        if (contextImpl == null) {
            return;
        }
        try {
            XposedBridge.hookAllMethods(contextImpl, "registerReceiverInternal", new XC_MethodHook() { // from class: com.devicespooflab.hooks.hooks.WebViewHooks.4
                protected void afterHookedMethod(XC_MethodHook.MethodHookParam param) {
                    ClassLoader webView;
                    BroadcastReceiver receiver = null;
                    IntentFilter filter = null;
                    Context context = null;
                    try {
                        for (Object arg : param.args) {
                            if (arg instanceof BroadcastReceiver) {
                                receiver = (BroadcastReceiver) arg;
                            } else if (arg instanceof IntentFilter) {
                                filter = (IntentFilter) arg;
                            } else if (arg instanceof Context) {
                                context = (Context) arg;
                            }
                        }
                        if (receiver != null && filter != null && filter.hasAction("android.intent.action.TIMEZONE_CHANGED") && (webView = WebViewHooks.webViewClassLoader()) != null && receiver.getClass().getClassLoader() == webView) {
                            WebViewHooks.hookTimeZoneReceiverClass(receiver.getClass());
                            WeakReference unused = WebViewHooks.sTimeZoneReceiver = new WeakReference(receiver);
                            WeakReference unused2 = WebViewHooks.sTimeZoneContext = new WeakReference(context);
                            if (isVerboseLoggingEnabledSafe()) {
                                XposedBridge.log("DeviceSpoofLab-WebView: time zone receiver found: " + receiver.getClass().getName());
                            }
                            WebViewHooks.scheduleTimeZonePush();
                        }
                    } catch (Throwable th) {
                    }
                }
            });
        } catch (Throwable t) {
            logFail("ContextImpl.registerReceiverInternal", t);
        }
        try {
            XposedHelpers.findAndHookMethod(contextImpl, "unregisterReceiver", new Object[]{BroadcastReceiver.class, new XC_MethodHook() { // from class: com.devicespooflab.hooks.hooks.WebViewHooks.5
                protected void beforeHookedMethod(XC_MethodHook.MethodHookParam param) {
                    WeakReference<BroadcastReceiver> ref = WebViewHooks.sTimeZoneReceiver;
                    if (ref != null && param.args[0] != null && ref.get() == param.args[0]) {
                        WeakReference unused = WebViewHooks.sTimeZoneReceiver = null;
                    }
                }
            }});
        } catch (Throwable t2) {
            logFail("ContextImpl.unregisterReceiver", t2);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static void hookTimeZoneReceiverClass(Class<?> receiverClass) {
        if (sTimeZoneReceiverClasses.add(receiverClass)) {
            try {
                XposedHelpers.findAndHookMethod(receiverClass, "onReceive", new Object[]{Context.class, Intent.class, new XC_MethodHook() { // from class: com.devicespooflab.hooks.hooks.WebViewHooks.6
                    protected void beforeHookedMethod(XC_MethodHook.MethodHookParam param) {
                        String zone = LocaleHooks.getSpoofedTimeZoneId();
                        Intent intent = (Intent) param.args[1];
                        if (zone != null && intent != null && "android.intent.action.TIMEZONE_CHANGED".equals(intent.getAction()) && !zone.equals(intent.getStringExtra(WebViewHooks.EXTRA_TIME_ZONE))) {
                            param.args[1] = new Intent(intent).putExtra(WebViewHooks.EXTRA_TIME_ZONE, zone);
                        }
                    }
                }});
            } catch (Throwable t) {
                logFail("time zone receiver", t);
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static synchronized void scheduleTimeZonePush() {
        if (LocaleHooks.getSpoofedTimeZoneId() == null || sTimeZoneReceiver == null) {
            return;
        }
        try {
            if (sMainHandler == null) {
                sMainHandler = new Handler(Looper.getMainLooper());
            }
            sMainHandler.removeCallbacks(sTimeZonePush);
            for (long delay : TIME_ZONE_PUSH_DELAYS_MS) {
                sMainHandler.postDelayed(sTimeZonePush, delay);
            }
        } catch (Throwable th) {
        }
    }

    private static void hookLoadUrl() {
        XC_MethodHook loadHook = new XC_MethodHook() { // from class: com.devicespooflab.hooks.hooks.WebViewHooks.8
            protected void afterHookedMethod(XC_MethodHook.MethodHookParam param) {
                try {
                    if (WebViewHooks.sLegacyInjected.contains(param.thisObject)) {
                        WebViewHooks.injectAsync(param.thisObject);
                    }
                } catch (Throwable th) {
                }
                if (param.args.length <= 0 || !(param.args[0] instanceof String) || !((String) param.args[0]).regionMatches(true, 0, "javascript:", 0, 11)) {
                    WebViewHooks.scheduleTimeZonePush();
                }
            }
        };
        try {
            XposedHelpers.findAndHookMethod(WebView.class, "loadUrl", new Object[]{String.class, loadHook});
        } catch (Throwable t) {
            logFail("WebView.loadUrl(String)", t);
        }
        try {
            XposedHelpers.findAndHookMethod(WebView.class, "loadUrl", new Object[]{String.class, Map.class, loadHook});
        } catch (Throwable th) {
        }
        try {
            XposedHelpers.findAndHookMethod(WebView.class, "loadData", new Object[]{String.class, String.class, String.class, loadHook});
        } catch (Throwable th2) {
        }
        try {
            XposedHelpers.findAndHookMethod(WebView.class, "loadDataWithBaseURL", new Object[]{String.class, String.class, String.class, String.class, String.class, loadHook});
        } catch (Throwable th3) {
        }
        try {
            XposedHelpers.findAndHookMethod(WebView.class, "postUrl", new Object[]{String.class, byte[].class, loadHook});
        } catch (Throwable th4) {
        }
    }

    private static void installLegacyInjection() {
        if (sLegacyInstalled.compareAndSet(false, true)) {
            try {
                XposedHelpers.findAndHookMethod(WebView.class, "setWebViewClient", new Object[]{WebViewClient.class, new XC_MethodHook() { // from class: com.devicespooflab.hooks.hooks.WebViewHooks.9
                    protected void beforeHookedMethod(XC_MethodHook.MethodHookParam param) {
                        try {
                            if (WebViewHooks.sLegacyInjected.contains(param.thisObject)) {
                                WebViewClient orig = (WebViewClient) param.args[0];
                                if (orig instanceof SpoofingWebViewClient) {
                                    return;
                                }
                                param.args[0] = new SpoofingWebViewClient(orig);
                            }
                        } catch (Throwable th) {
                        }
                    }
                }});
            } catch (Throwable t) {
                logFail("WebView.setWebViewClient", t);
            }
            try {
                XposedHelpers.findAndHookMethod(WebView.class, "getWebViewClient", new Object[]{new XC_MethodHook() { // from class: com.devicespooflab.hooks.hooks.WebViewHooks.10
                    protected void afterHookedMethod(XC_MethodHook.MethodHookParam param) {
                        Object res = param.getResult();
                        if (!(res instanceof SpoofingWebViewClient)) {
                            return;
                        }
                        WebViewClient delegate = ((SpoofingWebViewClient) res).delegate;
                        param.setResult(delegate != null ? delegate : new WebViewClient());
                    }
                }});
            } catch (Throwable th) {
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static void injectAsync(Object webView) {
        if (webView instanceof WebView) {
            final WebView wv = (WebView) webView;
            try {
                wv.post(new Runnable() { // from class: com.devicespooflab.hooks.hooks.WebViewHooks.11
                    @Override // java.lang.Runnable
                    public void run() {
                        try {
                            wv.evaluateJavascript(WebViewHooks.buildScript(false, true), null);
                        } catch (Throwable th) {
                        }
                    }
                });
            } catch (Throwable th) {
            }
        }
    }

    private static void logFail(String what, Throwable t) {
        XposedBridge.log("DeviceSpoofLab-WebView: failed to hook " + what + ": " + t);
    }

    static class SpoofingWebViewClient extends WebViewClient {
        private final WebViewClient delegate;

        SpoofingWebViewClient(WebViewClient delegate) {
            this.delegate = delegate;
        }

        @Override // android.webkit.WebViewClient
        public void onPageStarted(WebView view, String url, Bitmap favicon) {
            inject(view);
            if (this.delegate == null) {
                super.onPageStarted(view, url, favicon);
            } else {
                this.delegate.onPageStarted(view, url, favicon);
            }
        }

        @Override // android.webkit.WebViewClient
        public void onPageFinished(WebView view, String url) {
            inject(view);
            if (this.delegate == null) {
                super.onPageFinished(view, url);
            } else {
                this.delegate.onPageFinished(view, url);
            }
        }

        @Override // android.webkit.WebViewClient
        public void onPageCommitVisible(WebView view, String url) {
            if (this.delegate == null) {
                super.onPageCommitVisible(view, url);
            } else {
                this.delegate.onPageCommitVisible(view, url);
            }
        }

        @Override // android.webkit.WebViewClient
        public boolean shouldOverrideUrlLoading(WebView view, String url) {
            if (this.delegate != null) {
                return this.delegate.shouldOverrideUrlLoading(view, url);
            }
            return super.shouldOverrideUrlLoading(view, url);
        }

        @Override // android.webkit.WebViewClient
        public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
            if (this.delegate != null) {
                return this.delegate.shouldOverrideUrlLoading(view, request);
            }
            return super.shouldOverrideUrlLoading(view, request);
        }

        @Override // android.webkit.WebViewClient
        public void doUpdateVisitedHistory(WebView view, String url, boolean isReload) {
            if (this.delegate == null) {
                super.doUpdateVisitedHistory(view, url, isReload);
            } else {
                this.delegate.doUpdateVisitedHistory(view, url, isReload);
            }
        }

        @Override // android.webkit.WebViewClient
        public void onFormResubmission(WebView view, Message dontResend, Message resend) {
            if (this.delegate == null) {
                super.onFormResubmission(view, dontResend, resend);
            } else {
                this.delegate.onFormResubmission(view, dontResend, resend);
            }
        }

        @Override // android.webkit.WebViewClient
        public void onLoadResource(WebView view, String url) {
            if (this.delegate == null) {
                super.onLoadResource(view, url);
            } else {
                this.delegate.onLoadResource(view, url);
            }
        }

        @Override // android.webkit.WebViewClient
        public WebResourceResponse shouldInterceptRequest(WebView view, String url) {
            if (this.delegate != null) {
                return this.delegate.shouldInterceptRequest(view, url);
            }
            return super.shouldInterceptRequest(view, url);
        }

        @Override // android.webkit.WebViewClient
        public WebResourceResponse shouldInterceptRequest(WebView view, WebResourceRequest request) {
            if (this.delegate != null) {
                return this.delegate.shouldInterceptRequest(view, request);
            }
            return super.shouldInterceptRequest(view, request);
        }

        @Override // android.webkit.WebViewClient
        public void onReceivedError(WebView view, int errorCode, String description, String failingUrl) {
            if (this.delegate == null) {
                super.onReceivedError(view, errorCode, description, failingUrl);
            } else {
                this.delegate.onReceivedError(view, errorCode, description, failingUrl);
            }
        }

        @Override // android.webkit.WebViewClient
        public void onReceivedError(WebView view, WebResourceRequest request, WebResourceError error) {
            if (this.delegate == null) {
                super.onReceivedError(view, request, error);
            } else {
                this.delegate.onReceivedError(view, request, error);
            }
        }

        @Override // android.webkit.WebViewClient
        public void onReceivedHttpError(WebView view, WebResourceRequest request, WebResourceResponse errorResponse) {
            if (this.delegate == null) {
                super.onReceivedHttpError(view, request, errorResponse);
            } else {
                this.delegate.onReceivedHttpError(view, request, errorResponse);
            }
        }

        @Override // android.webkit.WebViewClient
        public void onReceivedSslError(WebView view, SslErrorHandler handler, SslError error) {
            if (this.delegate == null) {
                super.onReceivedSslError(view, handler, error);
            } else {
                this.delegate.onReceivedSslError(view, handler, error);
            }
        }

        @Override // android.webkit.WebViewClient
        public void onReceivedClientCertRequest(WebView view, ClientCertRequest request) {
            if (this.delegate == null) {
                super.onReceivedClientCertRequest(view, request);
            } else {
                this.delegate.onReceivedClientCertRequest(view, request);
            }
        }

        @Override // android.webkit.WebViewClient
        public void onReceivedHttpAuthRequest(WebView view, HttpAuthHandler handler, String host, String realm) {
            if (this.delegate == null) {
                super.onReceivedHttpAuthRequest(view, handler, host, realm);
            } else {
                this.delegate.onReceivedHttpAuthRequest(view, handler, host, realm);
            }
        }

        @Override // android.webkit.WebViewClient
        public void onReceivedLoginRequest(WebView view, String realm, String account, String args) {
            if (this.delegate == null) {
                super.onReceivedLoginRequest(view, realm, account, args);
            } else {
                this.delegate.onReceivedLoginRequest(view, realm, account, args);
            }
        }

        @Override // android.webkit.WebViewClient
        public void onSafeBrowsingHit(WebView view, WebResourceRequest request, int threatType, SafeBrowsingResponse callback) {
            if (this.delegate == null) {
                super.onSafeBrowsingHit(view, request, threatType, callback);
            } else {
                this.delegate.onSafeBrowsingHit(view, request, threatType, callback);
            }
        }

        @Override // android.webkit.WebViewClient
        public boolean onRenderProcessGone(WebView view, RenderProcessGoneDetail detail) {
            if (this.delegate != null) {
                return this.delegate.onRenderProcessGone(view, detail);
            }
            return super.onRenderProcessGone(view, detail);
        }

        @Override // android.webkit.WebViewClient
        public boolean shouldOverrideKeyEvent(WebView view, KeyEvent event) {
            if (this.delegate != null) {
                return this.delegate.shouldOverrideKeyEvent(view, event);
            }
            return super.shouldOverrideKeyEvent(view, event);
        }

        @Override // android.webkit.WebViewClient
        public void onUnhandledKeyEvent(WebView view, KeyEvent event) {
            if (this.delegate == null) {
                super.onUnhandledKeyEvent(view, event);
            } else {
                this.delegate.onUnhandledKeyEvent(view, event);
            }
        }

        @Override // android.webkit.WebViewClient
        public void onScaleChanged(WebView view, float oldScale, float newScale) {
            if (this.delegate == null) {
                super.onScaleChanged(view, oldScale, newScale);
            } else {
                this.delegate.onScaleChanged(view, oldScale, newScale);
            }
        }

        private void inject(WebView view) {
            try {
                view.evaluateJavascript(WebViewHooks.buildScript(false, true), null);
            } catch (Throwable th) {
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static String buildScript(boolean nativeHints, boolean reinjected) throws IllegalAccessException, NoSuchMethodException, InstantiationException, ClassNotFoundException, IOException, InvocationTargetException {
        String guard;
        long seed = ConfigManager.getFingerprintSeed();
        int seedLow = (int) (4294967295L & seed);
        String release = ConfigManager.getBuildVersionRelease();
        if (release == null || release.isEmpty()) {
            release = "15";
        }
        String language = ConfigManager.getLocaleLanguage();
        String country = ConfigManager.getLocaleCountry();
        String tag = country.isEmpty() ? language : language + "-" + country;
        if (!reinjected) {
            guard = "";
        } else {
            guard = "if (window[\"" + LEGACY_MARKER + "\"]) return;\n  Object.defineProperty(window, \"" + LEGACY_MARKER + "\", {value:true});";
        }
        return SCRIPT_TEMPLATE.replace("__DS_GUARD__", guard).replace("__DS_KEY__", SCRIPT_KEY).replace("__DS_SEED__", Integer.toString(seedLow)).replace("__DS_NOISE__", Boolean.toString(ConfigManager.isIdentifierEnabled("fingerprint_seed"))).replace("__DS_GPU_VENDOR__", esc(ConfigManager.getGpuVendor())).replace("__DS_GPU_RENDERER__", esc(ConfigManager.getGpuRenderer())).replace("__DS_CORES__", Integer.toString(ConfigManager.getCpuCoreCount())).replace("__DS_MEMORY__", deviceMemoryGb(ConfigManager.getMemoryTotalBytes())).replace("__DS_UACH_MODEL__", nativeHints ? "" : esc(ConfigManager.getBuildModel())).replace("__DS_UACH_PLATFORM_VERSION__", esc(platformVersion(release))).replace("__DS_SCREEN_W__", Integer.toString(ConfigManager.getScreenWidth())).replace("__DS_SCREEN_H__", Integer.toString(ConfigManager.getScreenHeight())).replace("__DS_DPR__", Float.toString(ConfigManager.getScreenDensity() / 160.0f)).replace("__DS_SPOOF_SCREEN__", Boolean.toString(ConfigManager.isDisplaySpoofEnabled())).replace("__DS_LANGUAGE__", esc(tag));
    }

    private static String deviceMemoryGb(long totalBytes) {
        long mb = totalBytes / 1048576;
        if (mb <= 0) {
            return "0";
        }
        long lower = Long.highestOneBit(mb);
        long upper = lower << 1;
        double gb = Math.max(0.25d, Math.min(8.0d, (mb - lower <= upper - mb ? lower : upper) / 1024.0d));
        return gb == Math.rint(gb) ? Long.toString((long) gb) : String.format(Locale.US, "%s", Double.valueOf(gb));
    }

    private static String esc(String s) {
        return s == null ? "" : s.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n").replace("\r", "\\r").replace("\u2028", "\\u2028").replace("\u2029", "\\u2029");
    }
}
