package com.devicespooflab.hooks.hooks;

import android.accounts.Account;
import com.devicespooflab.hooks.utils.ConfigManager;
import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XposedBridge;
import de.robv.android.xposed.XposedHelpers;
import de.robv.android.xposed.callbacks.XC_LoadPackage;

/* JADX INFO: loaded from: classes5.dex */
public class AccountHooks {
    private static final String TAG = "DeviceSpoofLab-Account";

    public static void hook(XC_LoadPackage.LoadPackageParam lpparam) {
        Class<?> am = XposedHelpers.findClassIfExists("android.accounts.AccountManager", lpparam.classLoader);
        if (am == null) {
            return;
        }
        try {
            XposedHelpers.findAndHookMethod(am, "getAccounts", new Object[]{new XC_MethodHook() { // from class: com.devicespooflab.hooks.hooks.AccountHooks.1
                protected void afterHookedMethod(XC_MethodHook.MethodHookParam param) {
                    if (ConfigManager.isHideAccountsEnabled()) {
                        param.setResult(new Account[0]);
                    }
                }
            }});
        } catch (Throwable t) {
            XposedBridge.log("DeviceSpoofLab-Account: failed to hook getAccounts: " + t);
        }
        try {
            XposedHelpers.findAndHookMethod(am, "getAccountsAsUser", new Object[]{Integer.TYPE, new XC_MethodHook() { // from class: com.devicespooflab.hooks.hooks.AccountHooks.2
                protected void afterHookedMethod(XC_MethodHook.MethodHookParam param) {
                    if (ConfigManager.isHideAccountsEnabled()) {
                        param.setResult(new Account[0]);
                    }
                }
            }});
        } catch (Throwable th) {
        }
    }
}
