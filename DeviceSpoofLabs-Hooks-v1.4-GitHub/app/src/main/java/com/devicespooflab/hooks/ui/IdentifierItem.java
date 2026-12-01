package com.devicespooflab.hooks.ui;

/* JADX INFO: loaded from: classes4.dex */
public class IdentifierItem {
    public String currentValue;
    public final String displayName;
    public boolean enabled;
    public final String id;

    public IdentifierItem(String id, String displayName, String currentValue, boolean enabled) {
        this.id = id;
        this.displayName = displayName;
        this.currentValue = currentValue;
        this.enabled = enabled;
    }
}
