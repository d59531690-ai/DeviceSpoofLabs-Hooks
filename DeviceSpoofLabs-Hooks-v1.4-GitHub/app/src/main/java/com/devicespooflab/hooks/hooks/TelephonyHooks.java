package com.devicespooflab.hooks.hooks;

import com.devicespooflab.hooks.utils.ConfigManager;
import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XposedHelpers;
import de.robv.android.xposed.callbacks.XC_LoadPackage;
import java.io.IOException;
import java.lang.reflect.InvocationTargetException;

/* JADX INFO: loaded from: classes5.dex */
public class TelephonyHooks {
    public static void hook(XC_LoadPackage.LoadPackageParam lpparam) {
        Class<?> telephonyManager = XposedHelpers.findClassIfExists("android.telephony.TelephonyManager", lpparam.classLoader);
        if (telephonyManager == null) {
            return;
        }
        try {
            XposedHelpers.findAndHookMethod(telephonyManager, "getDeviceId", new Object[]{new XC_MethodHook() { // from class: com.devicespooflab.hooks.hooks.TelephonyHooks.1
                protected void afterHookedMethod(XC_MethodHook.MethodHookParam param) {
                    String v = ConfigManager.getIMEI();
                    if (v != null) {
                        param.setResult(v);
                    }
                }
            }});
        } catch (NoSuchMethodError e) {
        }
        XC_MethodHook slotImeiHook = new XC_MethodHook() { // from class: com.devicespooflab.hooks.hooks.TelephonyHooks.2
            protected void afterHookedMethod(XC_MethodHook.MethodHookParam param) {
                String v;
                int slot = ((Integer) param.args[0]).intValue();
                if (slot < 0 || slot > 1 || (v = ConfigManager.getIMEI(slot)) == null) {
                    return;
                }
                param.setResult(v);
            }
        };
        try {
            XposedHelpers.findAndHookMethod(telephonyManager, "getDeviceId", new Object[]{Integer.TYPE, slotImeiHook});
        } catch (NoSuchMethodError e2) {
        }
        try {
            XposedHelpers.findAndHookMethod(telephonyManager, "getImei", new Object[]{new XC_MethodHook() { // from class: com.devicespooflab.hooks.hooks.TelephonyHooks.3
                protected void afterHookedMethod(XC_MethodHook.MethodHookParam param) {
                    String v = ConfigManager.getIMEI();
                    if (v != null) {
                        param.setResult(v);
                    }
                }
            }});
        } catch (NoSuchMethodError e3) {
        }
        try {
            XposedHelpers.findAndHookMethod(telephonyManager, "getImei", new Object[]{Integer.TYPE, slotImeiHook});
        } catch (NoSuchMethodError e4) {
        }
        try {
            XposedHelpers.findAndHookMethod(telephonyManager, "getTypeAllocationCode", new Object[]{new XC_MethodHook() { // from class: com.devicespooflab.hooks.hooks.TelephonyHooks.4
                protected void afterHookedMethod(XC_MethodHook.MethodHookParam param) {
                    String v = TelephonyHooks.leadingCode(ConfigManager.getIMEI());
                    if (v != null) {
                        param.setResult(v);
                    }
                }
            }});
        } catch (NoSuchMethodError e5) {
        }
        try {
            XposedHelpers.findAndHookMethod(telephonyManager, "getTypeAllocationCode", new Object[]{Integer.TYPE, new XC_MethodHook() { // from class: com.devicespooflab.hooks.hooks.TelephonyHooks.5
                protected void afterHookedMethod(XC_MethodHook.MethodHookParam param) {
                    String v;
                    int slot = ((Integer) param.args[0]).intValue();
                    if (slot < 0 || slot > 1 || (v = TelephonyHooks.leadingCode(ConfigManager.getIMEI(slot))) == null) {
                        return;
                    }
                    param.setResult(v);
                }
            }});
        } catch (NoSuchMethodError e6) {
        }
        XC_MethodHook manufacturerCodeHook = new XC_MethodHook() { // from class: com.devicespooflab.hooks.hooks.TelephonyHooks.6
            protected void afterHookedMethod(XC_MethodHook.MethodHookParam param) {
                String v = TelephonyHooks.leadingCode(ConfigManager.getMEID());
                if (v != null) {
                    param.setResult(v);
                }
            }
        };
        try {
            XposedHelpers.findAndHookMethod(telephonyManager, "getManufacturerCode", new Object[]{manufacturerCodeHook});
        } catch (NoSuchMethodError e7) {
        }
        try {
            XposedHelpers.findAndHookMethod(telephonyManager, "getManufacturerCode", new Object[]{Integer.TYPE, manufacturerCodeHook});
        } catch (NoSuchMethodError e8) {
        }
        try {
            XposedHelpers.findAndHookMethod(telephonyManager, "getMeid", new Object[]{new XC_MethodHook() { // from class: com.devicespooflab.hooks.hooks.TelephonyHooks.7
                protected void afterHookedMethod(XC_MethodHook.MethodHookParam param) {
                    String v = ConfigManager.getMEID();
                    if (v != null) {
                        param.setResult(v);
                    }
                }
            }});
        } catch (NoSuchMethodError e9) {
        }
        try {
            XposedHelpers.findAndHookMethod(telephonyManager, "getMeid", new Object[]{Integer.TYPE, new XC_MethodHook() { // from class: com.devicespooflab.hooks.hooks.TelephonyHooks.8
                protected void afterHookedMethod(XC_MethodHook.MethodHookParam param) {
                    String v = ConfigManager.getMEID();
                    if (v != null) {
                        param.setResult(v);
                    }
                }
            }});
        } catch (NoSuchMethodError e10) {
        }
        try {
            XposedHelpers.findAndHookMethod(telephonyManager, "getSubscriberId", new Object[]{new XC_MethodHook() { // from class: com.devicespooflab.hooks.hooks.TelephonyHooks.9
                protected void afterHookedMethod(XC_MethodHook.MethodHookParam param) {
                    String v = ConfigManager.getIMSI();
                    if (v != null) {
                        param.setResult(v);
                    }
                }
            }});
        } catch (NoSuchMethodError e11) {
        }
        try {
            XposedHelpers.findAndHookMethod(telephonyManager, "getSubscriberId", new Object[]{Integer.TYPE, new XC_MethodHook() { // from class: com.devicespooflab.hooks.hooks.TelephonyHooks.10
                protected void afterHookedMethod(XC_MethodHook.MethodHookParam param) {
                    String v = ConfigManager.getIMSI();
                    if (v != null) {
                        param.setResult(v);
                    }
                }
            }});
        } catch (NoSuchMethodError e12) {
        }
        try {
            XposedHelpers.findAndHookMethod(telephonyManager, "getSimSerialNumber", new Object[]{new XC_MethodHook() { // from class: com.devicespooflab.hooks.hooks.TelephonyHooks.11
                protected void afterHookedMethod(XC_MethodHook.MethodHookParam param) {
                    String v = ConfigManager.getICCID();
                    if (v != null) {
                        param.setResult(v);
                    }
                }
            }});
        } catch (NoSuchMethodError e13) {
        }
        try {
            XposedHelpers.findAndHookMethod(telephonyManager, "getSimSerialNumber", new Object[]{Integer.TYPE, new XC_MethodHook() { // from class: com.devicespooflab.hooks.hooks.TelephonyHooks.12
                protected void afterHookedMethod(XC_MethodHook.MethodHookParam param) {
                    String v = ConfigManager.getICCID();
                    if (v != null) {
                        param.setResult(v);
                    }
                }
            }});
        } catch (NoSuchMethodError e14) {
        }
        try {
            XposedHelpers.findAndHookMethod(telephonyManager, "getLine1Number", new Object[]{new XC_MethodHook() { // from class: com.devicespooflab.hooks.hooks.TelephonyHooks.13
                protected void afterHookedMethod(XC_MethodHook.MethodHookParam param) {
                    String v = ConfigManager.getPhoneNumber();
                    if (v != null) {
                        param.setResult(v);
                    }
                }
            }});
        } catch (NoSuchMethodError e15) {
        }
        try {
            XposedHelpers.findAndHookMethod(telephonyManager, "getLine1Number", new Object[]{Integer.TYPE, new XC_MethodHook() { // from class: com.devicespooflab.hooks.hooks.TelephonyHooks.14
                protected void afterHookedMethod(XC_MethodHook.MethodHookParam param) {
                    String v = ConfigManager.getPhoneNumber();
                    if (v != null) {
                        param.setResult(v);
                    }
                }
            }});
        } catch (NoSuchMethodError e16) {
        }
        try {
            XposedHelpers.findAndHookMethod(telephonyManager, "getNetworkOperator", new Object[]{new XC_MethodHook() { // from class: com.devicespooflab.hooks.hooks.TelephonyHooks.15
                protected void afterHookedMethod(XC_MethodHook.MethodHookParam param) throws IllegalAccessException, NoSuchMethodException, InstantiationException, ClassNotFoundException, IOException, InvocationTargetException {
                    String mccMnc = ConfigManager.getSystemProperty("gsm.operator.numeric", null);
                    if (mccMnc != null) {
                        param.setResult(mccMnc);
                    }
                }
            }});
        } catch (NoSuchMethodError e17) {
        }
        try {
            XposedHelpers.findAndHookMethod(telephonyManager, "getNetworkOperatorName", new Object[]{new XC_MethodHook() { // from class: com.devicespooflab.hooks.hooks.TelephonyHooks.16
                protected void afterHookedMethod(XC_MethodHook.MethodHookParam param) throws IllegalAccessException, NoSuchMethodException, InstantiationException, ClassNotFoundException, IOException, InvocationTargetException {
                    String operatorName = ConfigManager.getSystemProperty("gsm.operator.alpha", null);
                    if (operatorName != null) {
                        param.setResult(operatorName);
                    }
                }
            }});
        } catch (NoSuchMethodError e18) {
        }
        try {
            XposedHelpers.findAndHookMethod(telephonyManager, "getSimOperator", new Object[]{new XC_MethodHook() { // from class: com.devicespooflab.hooks.hooks.TelephonyHooks.17
                protected void afterHookedMethod(XC_MethodHook.MethodHookParam param) throws IllegalAccessException, NoSuchMethodException, InstantiationException, ClassNotFoundException, IOException, InvocationTargetException {
                    String simMccMnc = ConfigManager.getSystemProperty("gsm.sim.operator.numeric", null);
                    if (simMccMnc != null) {
                        param.setResult(simMccMnc);
                    }
                }
            }});
        } catch (NoSuchMethodError e19) {
        }
        try {
            XposedHelpers.findAndHookMethod(telephonyManager, "getSimOperatorName", new Object[]{new XC_MethodHook() { // from class: com.devicespooflab.hooks.hooks.TelephonyHooks.18
                protected void afterHookedMethod(XC_MethodHook.MethodHookParam param) throws IllegalAccessException, NoSuchMethodException, InstantiationException, ClassNotFoundException, IOException, InvocationTargetException {
                    String simOperatorName = ConfigManager.getSystemProperty("gsm.sim.operator.alpha", null);
                    if (simOperatorName != null) {
                        param.setResult(simOperatorName);
                    }
                }
            }});
        } catch (NoSuchMethodError e20) {
        }
        try {
            XposedHelpers.findAndHookMethod(telephonyManager, "getSimCountryIso", new Object[]{new XC_MethodHook() { // from class: com.devicespooflab.hooks.hooks.TelephonyHooks.19
                protected void afterHookedMethod(XC_MethodHook.MethodHookParam param) throws IllegalAccessException, NoSuchMethodException, InstantiationException, ClassNotFoundException, IOException, InvocationTargetException {
                    String simCountry = ConfigManager.getSystemProperty("gsm.sim.operator.iso-country", null);
                    if (simCountry != null) {
                        param.setResult(simCountry);
                    }
                }
            }});
        } catch (NoSuchMethodError e21) {
        }
        try {
            XposedHelpers.findAndHookMethod(telephonyManager, "getNetworkCountryIso", new Object[]{new XC_MethodHook() { // from class: com.devicespooflab.hooks.hooks.TelephonyHooks.20
                protected void afterHookedMethod(XC_MethodHook.MethodHookParam param) throws IllegalAccessException, NoSuchMethodException, InstantiationException, ClassNotFoundException, IOException, InvocationTargetException {
                    String networkCountry = ConfigManager.getSystemProperty("gsm.operator.iso-country", null);
                    if (networkCountry != null) {
                        param.setResult(networkCountry);
                    }
                }
            }});
        } catch (NoSuchMethodError e22) {
        }
        Class<?> subscriptionManager = XposedHelpers.findClassIfExists("android.telephony.SubscriptionManager", lpparam.classLoader);
        if (subscriptionManager != null) {
            XC_MethodHook phoneNumberHook = new XC_MethodHook() { // from class: com.devicespooflab.hooks.hooks.TelephonyHooks.21
                protected void afterHookedMethod(XC_MethodHook.MethodHookParam param) {
                    String v = ConfigManager.getPhoneNumber();
                    if (v != null) {
                        param.setResult(v);
                    }
                }
            };
            try {
                XposedHelpers.findAndHookMethod(subscriptionManager, "getPhoneNumber", new Object[]{Integer.TYPE, phoneNumberHook});
            } catch (NoSuchMethodError e23) {
            }
            try {
                XposedHelpers.findAndHookMethod(subscriptionManager, "getPhoneNumber", new Object[]{Integer.TYPE, Integer.TYPE, phoneNumberHook});
            } catch (NoSuchMethodError e24) {
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static String leadingCode(String id) {
        if (id == null || id.length() < 8) {
            return null;
        }
        return id.substring(0, 8);
    }
}
