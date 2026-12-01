package com.devicespooflab.hooks.hooks;

import com.devicespooflab.hooks.utils.ConfigManager;
import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XposedBridge;
import de.robv.android.xposed.XposedHelpers;
import de.robv.android.xposed.callbacks.XC_LoadPackage;
import java.net.NetworkInterface;
import java.util.Collections;

/* JADX INFO: loaded from: classes5.dex */
public class NetworkHooks {
    private static final byte[] EMPTY_MAC = new byte[0];
    private static final String TAG = "DeviceSpoofLab-Network";

    public static void hook(XC_LoadPackage.LoadPackageParam lpparam) {
        hookWifiInfo(lpparam);
        hookWifiManager(lpparam);
        hookBluetoothAdapter(lpparam);
        hookNetworkInterface();
    }

    private static void hookWifiInfo(XC_LoadPackage.LoadPackageParam lpparam) {
        Class<?> wifiInfo = XposedHelpers.findClassIfExists("android.net.wifi.WifiInfo", lpparam.classLoader);
        if (wifiInfo == null) {
            return;
        }
        try {
            XposedHelpers.findAndHookMethod(wifiInfo, "getMacAddress", new Object[]{new XC_MethodHook() { // from class: com.devicespooflab.hooks.hooks.NetworkHooks.1
                protected void afterHookedMethod(XC_MethodHook.MethodHookParam param) {
                    String v = ConfigManager.getWifiMacAddress();
                    if (v != null) {
                        param.setResult(v);
                    }
                }
            }});
        } catch (Throwable t) {
            logFail("WifiInfo.getMacAddress", t);
        }
        try {
            XposedHelpers.findAndHookMethod(wifiInfo, "getBSSID", new Object[]{new XC_MethodHook() { // from class: com.devicespooflab.hooks.hooks.NetworkHooks.2
                protected void afterHookedMethod(XC_MethodHook.MethodHookParam param) {
                    String v = ConfigManager.getWifiBssid();
                    if (v != null) {
                        param.setResult(v);
                    }
                }
            }});
        } catch (Throwable t2) {
            logFail("WifiInfo.getBSSID", t2);
        }
        try {
            XposedHelpers.findAndHookMethod(wifiInfo, "getSSID", new Object[]{new XC_MethodHook() { // from class: com.devicespooflab.hooks.hooks.NetworkHooks.3
                protected void afterHookedMethod(XC_MethodHook.MethodHookParam param) {
                    String ssid = ConfigManager.getWifiSsid();
                    param.setResult(ssid.isEmpty() ? "<unknown ssid>" : "\"" + ssid + "\"");
                }
            }});
        } catch (Throwable t3) {
            logFail("WifiInfo.getSSID", t3);
        }
    }

    private static void hookWifiManager(XC_LoadPackage.LoadPackageParam lpparam) {
        Class<?> wm = XposedHelpers.findClassIfExists("android.net.wifi.WifiManager", lpparam.classLoader);
        if (wm == null) {
            return;
        }
        try {
            XposedHelpers.findAndHookMethod(wm, "getScanResults", new Object[]{new XC_MethodHook() { // from class: com.devicespooflab.hooks.hooks.NetworkHooks.4
                protected void afterHookedMethod(XC_MethodHook.MethodHookParam param) {
                    param.setResult(Collections.emptyList());
                }
            }});
        } catch (Throwable t) {
            logFail("WifiManager.getScanResults", t);
        }
    }

    private static void hookBluetoothAdapter(XC_LoadPackage.LoadPackageParam lpparam) {
        Class<?> ba = XposedHelpers.findClassIfExists("android.bluetooth.BluetoothAdapter", lpparam.classLoader);
        if (ba == null) {
            return;
        }
        try {
            XposedHelpers.findAndHookMethod(ba, "getAddress", new Object[]{new XC_MethodHook() { // from class: com.devicespooflab.hooks.hooks.NetworkHooks.5
                protected void afterHookedMethod(XC_MethodHook.MethodHookParam param) {
                    String mac = ConfigManager.getBluetoothMacAddress();
                    if (mac != null) {
                        param.setResult(mac.toUpperCase());
                    }
                }
            }});
        } catch (Throwable t) {
            logFail("BluetoothAdapter.getAddress", t);
        }
        try {
            XposedHelpers.findAndHookMethod(ba, "getName", new Object[]{new XC_MethodHook() { // from class: com.devicespooflab.hooks.hooks.NetworkHooks.6
                protected void afterHookedMethod(XC_MethodHook.MethodHookParam param) {
                    try {
                        String bluetoothName = ConfigManager.getBluetoothName();
                        if (bluetoothName != null && !bluetoothName.isEmpty()) {
                            param.setResult(bluetoothName);
                        }
                    } catch (Exception e) {
                        logFail("BluetoothAdapter.getName config", e);
                    }
                }
            }});
        } catch (Throwable t2) {
            logFail("BluetoothAdapter.getName", t2);
        }
    }

    private static void hookNetworkInterface() {
        try {
            XposedHelpers.findAndHookMethod(NetworkInterface.class, "getHardwareAddress", new Object[]{new XC_MethodHook() { // from class: com.devicespooflab.hooks.hooks.NetworkHooks.7
                protected void afterHookedMethod(XC_MethodHook.MethodHookParam param) {
                    String mac;
                    NetworkInterface ni = (NetworkInterface) param.thisObject;
                    String name = ni == null ? null : ni.getName();
                    if (name == null) {
                        return;
                    }
                    byte[] original = (byte[]) param.getResult();
                    if (original == null) {
                        return;
                    }
                    if (name.startsWith("wlan")) {
                        mac = ConfigManager.getWifiMacAddress();
                    } else if (name.startsWith("bt") || name.startsWith("bnep")) {
                        mac = ConfigManager.getBluetoothMacAddress();
                    } else {
                        param.setResult(new byte[]{0, 0, 0, 0, 0, 0});
                        return;
                    }
                    if (mac == null) {
                        return;
                    }
                    param.setResult(NetworkHooks.macStringToBytes(mac));
                }
            }});
        } catch (Throwable t) {
            logFail("NetworkInterface.getHardwareAddress", t);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static byte[] macStringToBytes(String mac) {
        if (mac == null) {
            return EMPTY_MAC;
        }
        String[] parts = mac.split(":");
        if (parts.length != 6) {
            return EMPTY_MAC;
        }
        byte[] out = new byte[6];
        for (int i = 0; i < 6; i++) {
            try {
                out[i] = (byte) Integer.parseInt(parts[i], 16);
            } catch (NumberFormatException e) {
                return EMPTY_MAC;
            }
        }
        return out;
    }

    private static void logFail(String what, Throwable t) {
        XposedBridge.log("DeviceSpoofLab-Network: failed to hook " + what + ": " + t);
    }
}
