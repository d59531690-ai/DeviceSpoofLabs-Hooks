package com.devicespooflab.hooks.ui;

import android.content.Context;
import android.util.Log;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

/* JADX INFO: loaded from: classes4.dex */
public final class DevicePresets {
    private static final String ASSET = "device_presets.json";

    public static List<DeviceProfile> load(Context context) {
        List<DeviceProfile> presets = new ArrayList<>();
        try {
            InputStream in = context.getAssets().open(ASSET);
            try {
                JSONArray array = new JSONArray(readFully(in));
                for (int i = 0; i < array.length(); i++) {
                    presets.add(parse(array.getJSONObject(i)));
                }
                if (in != null) {
                    in.close();
                }
            } catch (Throwable th) {
                if (in != null) {
                    try {
                        in.close();
                    } catch (Throwable th2) {
                        th.addSuppressed(th2);
                    }
                }
                throw th;
            }
        } catch (IOException | JSONException e) {
            Log.w("DeviceSpoofLab", "Failed to load device_presets.json: " + e.getMessage());
        }
        return presets;
    }

    private static DeviceProfile parse(JSONObject o) throws JSONException {
        DeviceProfile p = new DeviceProfile();
        p.brand = o.optString("brand");
        p.manufacturer = o.optString("manufacturer");
        p.model = o.optString("model");
        p.marketName = o.optString("marketName");
        p.name = o.optString("name");
        p.device = o.optString("device");
        p.board = o.optString("board");
        p.hardware = o.optString("hardware");
        p.platform = o.optString("platform");
        p.socManufacturer = o.optString("socManufacturer");
        p.socModel = o.optString("socModel");
        p.buildId = o.optString("buildId");
        p.incremental = o.optString("incremental");
        p.securityPatch = o.optString("securityPatch");
        p.release = o.optString("release");
        p.sdk = o.optInt("sdk");
        p.fingerprint = o.optString("fingerprint");
        p.characteristics = o.optString("characteristics");
        p.bootloaderPrefix = o.optString("bootloaderPrefix");
        p.gpuVendor = o.optString("gpuVendor");
        p.gpuRenderer = o.optString("gpuRenderer");
        p.egl = o.optString("egl");
        p.vulkan = o.optString("vulkan");
        p.screenW = o.optInt("screenW");
        p.screenH = o.optInt("screenH");
        p.density = o.optInt("density");
        p.memoryKb = o.optLong("memoryKb");
        p.cpuCores = o.optInt("cpuCores");
        JSONObject props = o.optJSONObject("props");
        if (props != null) {
            Iterator<String> it = props.keys();
            while (it.hasNext()) {
                String key = it.next();
                p.props.put(key, props.getString(key));
            }
        }
        return p;
    }

    private static String readFully(InputStream in) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] buffer = new byte[8192];
        while (true) {
            int n = in.read(buffer);
            if (n != -1) {
                out.write(buffer, 0, n);
            } else {
                return out.toString("UTF-8");
            }
        }
    }

    private DevicePresets() {
    }
}
