package com.devicespooflab.hooks;

import android.app.AlertDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.DialogInterface;
import android.content.SharedPreferences;
import android.graphics.Typeface;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.TypedValue;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.CompoundButton;
import android.widget.EditText;
import android.widget.Filter;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ListAdapter;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import com.devicespooflab.hooks.ui.AndroidVersionTable;
import com.devicespooflab.hooks.ui.DevicePresets;
import com.devicespooflab.hooks.ui.DeviceProfile;
import com.devicespooflab.hooks.ui.IdentifierItem;
import com.devicespooflab.hooks.ui.IdentifierRegistry;
import com.devicespooflab.hooks.utils.ConfigManager;
import com.devicespooflab.hooks.utils.XposedServiceBridge;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.materialswitch.MaterialSwitch;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.text.Collator;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TimeZone;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.ThreadFactory;
import java.util.function.IntConsumer;

/* JADX INFO: loaded from: classes3.dex */
public class MainActivity extends AppCompatActivity {
    private static final String DEFAULTS_MIGRATED_FLAG = "_defaults_v13";
    private static final String DISPLAY_SPOOF_PROPERTY = "hooks.spoof_display";
    private static final String HIDE_ACCOUNTS_PROPERTY = "hooks.hide_accounts";
    private static final String LEGACY_DEFAULT_COUNTRY = "US";
    private static final String LEGACY_DEFAULT_LANGUAGE = "en";
    private static final String LEGACY_DEFAULT_TIMEZONE = "America/Los_Angeles";
    private static final String LOCALE_COUNTRY_PROPERTY = "locale.country";
    private static final String LOCALE_LANGUAGE_PROPERTY = "locale.language";
    private static final String LOCALE_SEEDED_FLAG = "_locale_seeded";
    private static final String LOCALE_TAG_PROPERTY = "persist.sys.locale";
    private static final String NATIVE_PROPS_PROPERTY = "hooks.native_props";
    private static final long PERSIST_DEBOUNCE_MS = 80;
    private static final String TIMEZONE_PROPERTY = "persist.sys.timezone";
    private static final String TIMEZONE_SEEDED_FLAG = "_tz_seeded";
    private static final String VERBOSE_PROPERTY = "debug.verbose";
    private int androidVersionIdx;
    private MaterialButton androidVersionMinus;
    private MaterialButton androidVersionPlus;
    private TextView androidVersionValue;
    private File configFile;
    private TextView deviceValue;
    private TextView languageValue;
    private TextView saveStatus;
    private CompoundButton.OnCheckedChangeListener selectAllListener;
    private MaterialSwitch selectAllSwitch;
    private TextView timezoneValue;
    private final Map<String, IdentifierItem> items = new LinkedHashMap();
    private final Map<String, View> rowViews = new LinkedHashMap();
    private final Handler debounceHandler = new Handler(Looper.getMainLooper());
    private final ExecutorService persistExecutor = Executors.newSingleThreadExecutor(new ThreadFactory() { // from class: com.devicespooflab.hooks.MainActivity$$ExternalSyntheticLambda7
        @Override // java.util.concurrent.ThreadFactory
        public final Thread newThread(Runnable runnable) {
            return MainActivity.lambda$new$0(runnable);
        }
    });
    private final Runnable persistRunnable = new Runnable() { // from class: com.devicespooflab.hooks.MainActivity$$ExternalSyntheticLambda8
        @Override // java.lang.Runnable
        public final void run() {
            MainActivity.this.m66lambda$new$1$comdevicespooflabhooksMainActivity();
        }
    };
    private final Runnable onServiceReady = new Runnable() { // from class: com.devicespooflab.hooks.MainActivity$$ExternalSyntheticLambda9
        @Override // java.lang.Runnable
        public final void run() {
            MainActivity.this.m67lambda$new$2$comdevicespooflabhooksMainActivity();
        }
    };

    public final class ApplyRebootListener implements View.OnClickListener {
        @Override // android.view.View.OnClickListener
        public final void onClick(View view) {
            new Handler(Looper.getMainLooper()).postDelayed(new Runnable() { // from class: com.devicespooflab.hooks.MainActivity.ApplyRebootListener.1
                @Override // java.lang.Runnable
                public final void run() {
                    try {
                        Thread.sleep(100L);
                    } catch (InterruptedException e) {
                        e.printStackTrace();
                    }
                    ConfigManager.publishToRemotePreferences();
                    new Thread(new Runnable() { // from class: com.devicespooflab.hooks.MainActivity.ApplyRebootListener.1.1
                        @Override // java.lang.Runnable
                        public final void run() {
                            try {
                                Runtime.getRuntime().exec(new String[]{"su", "-c", "reboot"}).waitFor();
                            } catch (Throwable th) {
                                th.printStackTrace();
                            }
                        }
                    }).start();
                }
            }, 1000L);
        }
    }

    static /* synthetic */ Thread lambda$new$0(Runnable r) {
        Thread t = new Thread(r, "spoof-persist");
        t.setPriority(4);
        return t;
    }

    /* JADX INFO: renamed from: lambda$new$1$com-devicespooflab-hooks-MainActivity, reason: not valid java name */
    /* synthetic */ void m66lambda$new$1$comdevicespooflabhooksMainActivity() {
        this.persistExecutor.execute(new MainActivity$$ExternalSyntheticLambda23(this));
    }

    /* JADX INFO: renamed from: lambda$new$2$com-devicespooflab-hooks-MainActivity, reason: not valid java name */
    /* synthetic */ void m67lambda$new$2$comdevicespooflabhooksMainActivity() {
        try {
            this.persistExecutor.execute(new Runnable() { // from class: com.devicespooflab.hooks.MainActivity$$ExternalSyntheticLambda2
                @Override // java.lang.Runnable
                public final void run() {
                    MainActivity.this.publishIfWritable();
                }
            });
        } catch (RejectedExecutionException e) {
        }
    }

    @Override // androidx.fragment.app.FragmentActivity, androidx.activity.ComponentActivity, androidx.core.app.ComponentActivity, android.app.Activity
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        this.configFile = new File(getFilesDir(), "device_profile.conf");
        ensureConfigFile();
        ConfigManager.reload();
        migrateLegacyDefaults();
        populateMissingValues();
        schedulePersist();
        setContentView(R.layout.activity_main);
        for (IdentifierRegistry.Definition d : IdentifierRegistry.all()) {
            String value = ConfigManager.getIdentifierValue(d.id);
            boolean enabled = ConfigManager.isIdentifierEnabled(d.id);
            this.items.put(d.id, new IdentifierItem(d.id, d.displayName, value, enabled));
        }
        wireDeviceCard();
        wireAndroidVersionStepper();
        populateTimezoneIfMissing();
        wireTimezonePicker();
        populateLocaleIfMissing();
        wireLanguagePicker();
        wireFlagSwitch(R.id.display_spoof_switch, DISPLAY_SPOOF_PROPERTY, ConfigManager.isDisplaySpoofEnabled());
        wireFlagSwitch(R.id.native_props_switch, NATIVE_PROPS_PROPERTY, ConfigManager.isNativePropsEnabled());
        wireFlagSwitch(R.id.hide_accounts_switch, HIDE_ACCOUNTS_PROPERTY, ConfigManager.isHideAccountsEnabled());
        boolean verboseEnabled = false;
        try {
            verboseEnabled = ConfigManager.isVerboseLoggingEnabled();
        } catch (Exception e) {
            android.util.Log.w("DeviceSpoofLab", "Unable to read verbose logging setting", e);
        }
        wireFlagSwitch(R.id.verbose_switch, VERBOSE_PROPERTY, verboseEnabled);
        wireRandomizeAll();
        buildSections();
        this.selectAllSwitch = (MaterialSwitch) findViewById(R.id.select_all_switch);
        this.selectAllListener = new CompoundButton.OnCheckedChangeListener() { // from class: com.devicespooflab.hooks.MainActivity$$ExternalSyntheticLambda16
            @Override // android.widget.CompoundButton.OnCheckedChangeListener
            public final void onCheckedChanged(CompoundButton compoundButton, boolean z) {
                MainActivity.this.m68lambda$onCreate$3$comdevicespooflabhooksMainActivity(compoundButton, z);
            }
        };
        silentSetSelectAll(allEnabled());
        XposedServiceBridge.init(this, this.onServiceReady);
        ((MaterialButton) findViewById(R.id.btn_apply_reboot)).setOnClickListener(new ApplyRebootListener());
        this.saveStatus = (TextView) findViewById(R.id.save_status);
    }

    /* JADX INFO: renamed from: lambda$onCreate$3$com-devicespooflab-hooks-MainActivity, reason: not valid java name */
    /* synthetic */ void m68lambda$onCreate$3$comdevicespooflabhooksMainActivity(CompoundButton btn, boolean checked) {
        boolean changed = false;
        for (IdentifierItem item : this.items.values()) {
            if (item.enabled != checked) {
                item.enabled = checked;
                ConfigManager.setIdentifierEnabled(item.id, checked);
                changed = true;
            }
        }
        if (changed) {
            schedulePersist();
            syncRowSwitches();
        }
    }

    @Override // androidx.appcompat.app.AppCompatActivity, androidx.fragment.app.FragmentActivity, android.app.Activity
    protected void onDestroy() {
        this.debounceHandler.removeCallbacks(this.persistRunnable);
        this.persistExecutor.execute(new MainActivity$$ExternalSyntheticLambda23(this));
        this.persistExecutor.shutdown();
        super.onDestroy();
    }

    private void wireRandomizeAll() {
        MaterialButton btn = (MaterialButton) findViewById(R.id.btn_randomize_all);
        btn.setOnClickListener(new View.OnClickListener() { // from class: com.devicespooflab.hooks.MainActivity$$ExternalSyntheticLambda5
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.m80lambda$wireRandomizeAll$4$comdevicespooflabhooksMainActivity(view);
            }
        });
    }

    /* JADX INFO: renamed from: lambda$wireRandomizeAll$4$com-devicespooflab-hooks-MainActivity, reason: not valid java name */
    /* synthetic */ void m80lambda$wireRandomizeAll$4$comdevicespooflabhooksMainActivity(View v) {
        randomizeAll();
    }

    private void randomizeAll() {
        for (IdentifierRegistry.Definition d : IdentifierRegistry.all()) {
            IdentifierItem item = this.items.get(d.id);
            if (item != null) {
                String newVal = d.generator.generate();
                item.currentValue = newVal;
                ConfigManager.setIdentifierValue(item.id, newVal);
                View row = this.rowViews.get(item.id);
                if (row != null) {
                    TextView value = (TextView) row.findViewById(R.id.identifier_value);
                    View invalidRow = row.findViewById(R.id.invalid_row);
                    if (value != null) {
                        value.setText(newVal);
                    }
                    if (invalidRow != null) {
                        invalidRow.setVisibility(d.isValid(newVal) ? 8 : 0);
                    }
                }
            }
        }
        schedulePersist();
    }

    private void wireDeviceCard() {
        this.deviceValue = (TextView) findViewById(R.id.device_value);
        renderDeviceValue();
        MaterialButton preset = (MaterialButton) findViewById(R.id.device_preset);
        MaterialButton edit = (MaterialButton) findViewById(R.id.device_edit);
        preset.setOnClickListener(new View.OnClickListener() { // from class: com.devicespooflab.hooks.MainActivity$$ExternalSyntheticLambda14
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.m76lambda$wireDeviceCard$5$comdevicespooflabhooksMainActivity(view);
            }
        });
        edit.setOnClickListener(new View.OnClickListener() { // from class: com.devicespooflab.hooks.MainActivity$$ExternalSyntheticLambda15
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.m77lambda$wireDeviceCard$6$comdevicespooflabhooksMainActivity(view);
            }
        });
    }

    /* JADX INFO: renamed from: lambda$wireDeviceCard$5$com-devicespooflab-hooks-MainActivity, reason: not valid java name */
    /* synthetic */ void m76lambda$wireDeviceCard$5$comdevicespooflabhooksMainActivity(View v) {
        showPresetPicker();
    }

    /* JADX INFO: renamed from: lambda$wireDeviceCard$6$com-devicespooflab-hooks-MainActivity, reason: not valid java name */
    /* synthetic */ void m77lambda$wireDeviceCard$6$comdevicespooflabhooksMainActivity(View v) {
        showDeviceEditDialog();
    }

    private void renderDeviceValue() {
        if (this.deviceValue == null) {
            return;
        }
        String name = DeviceProfile.fromConfig().displayName();
        this.deviceValue.setText(name.isEmpty() ? "—" : name);
    }

    private void showPresetPicker() {
        final List<DeviceProfile> presets = DevicePresets.load(this);
        String currentFingerprint = ConfigManager.getRawProperty("ro.build.fingerprint");
        List<String> labels = new ArrayList<>(presets.size());
        int checkedIdx = -1;
        for (int i = 0; i < presets.size(); i++) {
            DeviceProfile preset = presets.get(i);
            labels.add(preset.label());
            if (checkedIdx < 0 && preset.fingerprint().equals(currentFingerprint)) {
                checkedIdx = i;
            }
        }
        int i2 = R.string.device_preset_dialog_title;
        showSearchPicker(i2, labels, checkedIdx, new IntConsumer() { // from class: com.devicespooflab.hooks.MainActivity$$ExternalSyntheticLambda3
            @Override // java.util.function.IntConsumer
            public final void accept(int i3) {
                MainActivity.this.m72lambda$showPresetPicker$7$comdevicespooflabhooksMainActivity(presets, i3);
            }
        });
    }

    /* JADX INFO: renamed from: lambda$showPresetPicker$7$com-devicespooflab-hooks-MainActivity, reason: not valid java name */
    /* synthetic */ void m72lambda$showPresetPicker$7$comdevicespooflabhooksMainActivity(List presets, int index) {
        applyDeviceProperties(((DeviceProfile) presets.get(index)).toProperties());
    }

    private void showDeviceEditDialog() {
        View view = LayoutInflater.from(this).inflate(R.layout.dialog_device_edit, (ViewGroup) null);
        final DeviceProfile current = DeviceProfile.fromConfig();
        final EditText brand = bindField(view, R.id.field_brand, current.brand);
        final EditText manufacturer = bindField(view, R.id.field_manufacturer, current.manufacturer);
        final EditText model = bindField(view, R.id.field_model, current.model);
        final EditText name = bindField(view, R.id.field_name, current.name);
        final EditText device = bindField(view, R.id.field_device, current.device);
        final EditText board = bindField(view, R.id.field_board, current.board);
        final EditText hardware = bindField(view, R.id.field_hardware, current.hardware);
        final EditText platform = bindField(view, R.id.field_platform, current.platform);
        final EditText buildId = bindField(view, R.id.field_build_id, current.buildId);
        final EditText incremental = bindField(view, R.id.field_incremental, current.incremental);
        final EditText securityPatch = bindField(view, R.id.field_security_patch, current.securityPatch);
        final EditText fingerprint = bindField(view, R.id.field_fingerprint, current.fingerprint);
        AlertDialog dialog = new AlertDialog.Builder(this).setTitle(R.string.device_edit_title).setView(view).setPositiveButton(R.string.dialog_save, new DialogInterface.OnClickListener() { // from class: com.devicespooflab.hooks.MainActivity$$ExternalSyntheticLambda6
            @Override // android.content.DialogInterface.OnClickListener
            public final void onClick(DialogInterface dialogInterface, int i) {
                MainActivity.this.m69xf7086de(brand, manufacturer, model, name, device, board, hardware, platform, buildId, incremental, securityPatch, fingerprint, current, dialogInterface, i);
            }
        }).setNegativeButton(R.string.dialog_cancel, (DialogInterface.OnClickListener) null).create();
        dialog.show();
        Window window = dialog.getWindow();
        if (window != null) {
            window.setSoftInputMode(16);
        }
    }

    /* JADX INFO: renamed from: lambda$showDeviceEditDialog$8$com-devicespooflab-hooks-MainActivity, reason: not valid java name */
    /* synthetic */ void m69xf7086de(EditText brand, EditText manufacturer, EditText model, EditText name, EditText device, EditText board, EditText hardware, EditText platform, EditText buildId, EditText incremental, EditText securityPatch, EditText fingerprint, DeviceProfile current, DialogInterface d, int w) {
        DeviceProfile edited = DeviceProfile.fromConfig();
        edited.brand = fieldText(brand);
        edited.manufacturer = fieldText(manufacturer);
        edited.model = fieldText(model);
        edited.name = fieldText(name);
        edited.device = fieldText(device);
        edited.board = fieldText(board);
        edited.hardware = fieldText(hardware);
        edited.platform = fieldText(platform);
        edited.buildId = fieldText(buildId);
        edited.incremental = fieldText(incremental);
        edited.securityPatch = fieldText(securityPatch);
        edited.fingerprint = fieldText(fingerprint).replaceAll("\\s", "");
        applyDeviceProperties(DeviceProfile.changedProperties(current, edited));
    }

    private void applyDeviceProperties(Map<String, String> updates) {
        if (updates.isEmpty()) {
            return;
        }
        ConfigManager.setProperties(updates);
        schedulePersist();
        renderDeviceValue();
        this.androidVersionIdx = AndroidVersionTable.currentIndex();
        renderAndroidVersion();
    }

    private static EditText bindField(View root, int id, String value) {
        EditText field = (EditText) root.findViewById(id);
        field.setText(value);
        return field;
    }

    private static String fieldText(EditText field) {
        return field.getText().toString().trim();
    }

    private void wireAndroidVersionStepper() {
        this.androidVersionValue = (TextView) findViewById(R.id.android_version_value);
        this.androidVersionMinus = (MaterialButton) findViewById(R.id.android_version_minus);
        this.androidVersionPlus = (MaterialButton) findViewById(R.id.android_version_plus);
        this.androidVersionIdx = AndroidVersionTable.currentIndex();
        renderAndroidVersion();
        this.androidVersionMinus.setOnClickListener(new View.OnClickListener() { // from class: com.devicespooflab.hooks.MainActivity$$ExternalSyntheticLambda12
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.m75x2f468263(view);
            }
        });
        this.androidVersionPlus.setOnClickListener(new View.OnClickListener() { // from class: com.devicespooflab.hooks.MainActivity$$ExternalSyntheticLambda13
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.m74x434d9345(view);
            }
        });
    }

    /* JADX INFO: renamed from: lambda$wireAndroidVersionStepper$9$com-devicespooflab-hooks-MainActivity, reason: not valid java name */
    /* synthetic */ void m75x2f468263(View v) {
        stepAndroidVersion(-1);
    }

    /* JADX INFO: renamed from: lambda$wireAndroidVersionStepper$10$com-devicespooflab-hooks-MainActivity, reason: not valid java name */
    /* synthetic */ void m74x434d9345(View v) {
        stepAndroidVersion(1);
    }

    private void stepAndroidVersion(int delta) {
        int next = this.androidVersionIdx + delta;
        if (next < 0 || next >= AndroidVersionTable.size()) {
            return;
        }
        this.androidVersionIdx = next;
        AndroidVersionTable.Entry entry = AndroidVersionTable.get(next);
        ConfigManager.setProperties(AndroidVersionTable.buildUpdates(entry));
        renderAndroidVersion();
        schedulePersist();
    }

    private void renderAndroidVersion() {
        if (this.androidVersionValue == null) {
            return;
        }
        AndroidVersionTable.Entry entry = AndroidVersionTable.get(this.androidVersionIdx);
        this.androidVersionValue.setText(entry.displayName);
        this.androidVersionMinus.setEnabled(this.androidVersionIdx > 0);
        this.androidVersionPlus.setEnabled(this.androidVersionIdx < AndroidVersionTable.size() - 1);
    }

    private void populateTimezoneIfMissing() {
        String current = ConfigManager.getRawProperty(TIMEZONE_PROPERTY);
        String seeded = ConfigManager.getRawProperty(TIMEZONE_SEEDED_FLAG);
        boolean isLegacyDefaultUnseeded = false;
        boolean isEmpty = current == null || current.isEmpty();
        if (!"1".equals(seeded) && LEGACY_DEFAULT_TIMEZONE.equals(current)) {
            isLegacyDefaultUnseeded = true;
        }
        if (isEmpty || isLegacyDefaultUnseeded) {
            Map<String, String> updates = new HashMap<>();
            updates.put(TIMEZONE_PROPERTY, TimeZone.getDefault().getID());
            updates.put(TIMEZONE_SEEDED_FLAG, "1");
            ConfigManager.setProperties(updates);
            schedulePersist();
        }
    }

    private void wireTimezonePicker() {
        View card = findViewById(R.id.timezone_card);
        this.timezoneValue = (TextView) findViewById(R.id.timezone_value);
        renderTimezoneValue();
        card.setOnClickListener(new View.OnClickListener() { // from class: com.devicespooflab.hooks.MainActivity$$ExternalSyntheticLambda24
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.m81x2f54f523(view);
            }
        });
    }

    /* JADX INFO: renamed from: lambda$wireTimezonePicker$11$com-devicespooflab-hooks-MainActivity, reason: not valid java name */
    /* synthetic */ void m81x2f54f523(View v) {
        showTimezonePicker();
    }

    private void renderTimezoneValue() {
        if (this.timezoneValue == null) {
            return;
        }
        String tz = ConfigManager.getRawProperty(TIMEZONE_PROPERTY);
        this.timezoneValue.setText((tz == null || tz.isEmpty()) ? "—" : tz);
    }

    private void showTimezonePicker() {
        final List<String> ids = new ArrayList<>(Arrays.asList(TimeZone.getAvailableIDs()));
        Collections.sort(ids, String.CASE_INSENSITIVE_ORDER);
        String current = ConfigManager.getRawProperty(TIMEZONE_PROPERTY);
        showSearchPicker(R.string.timezone_dialog_title, ids, ids.indexOf(current), new IntConsumer() { // from class: com.devicespooflab.hooks.MainActivity$$ExternalSyntheticLambda1
            @Override // java.util.function.IntConsumer
            public final void accept(int i) {
                MainActivity.this.m73xcda75aec(ids, i);
            }
        });
    }

    /* JADX INFO: renamed from: lambda$showTimezonePicker$12$com-devicespooflab-hooks-MainActivity, reason: not valid java name */
    /* synthetic */ void m73xcda75aec(List ids, int index) {
        Map<String, String> updates = new HashMap<>();
        updates.put(TIMEZONE_PROPERTY, (String) ids.get(index));
        ConfigManager.setProperties(updates);
        schedulePersist();
        renderTimezoneValue();
    }

    private void populateLocaleIfMissing() {
        String language = ConfigManager.getRawProperty(LOCALE_LANGUAGE_PROPERTY);
        String country = ConfigManager.getRawProperty(LOCALE_COUNTRY_PROPERTY);
        String seeded = ConfigManager.getRawProperty(LOCALE_SEEDED_FLAG);
        boolean isEmpty = language.isEmpty();
        boolean isLegacyDefaultUnseeded = !"1".equals(seeded) && LEGACY_DEFAULT_LANGUAGE.equals(language) && LEGACY_DEFAULT_COUNTRY.equals(country);
        Locale real = Locale.getDefault();
        if ((isEmpty || isLegacyDefaultUnseeded) && !real.getLanguage().isEmpty()) {
            Map<String, String> updates = localeUpdates(real);
            updates.put(LOCALE_SEEDED_FLAG, "1");
            ConfigManager.setProperties(updates);
            schedulePersist();
        }
    }

    private void wireLanguagePicker() {
        View card = findViewById(R.id.language_card);
        this.languageValue = (TextView) findViewById(R.id.language_value);
        renderLanguageValue();
        card.setOnClickListener(new View.OnClickListener() { // from class: com.devicespooflab.hooks.MainActivity$$ExternalSyntheticLambda20
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.m79x9024a66(view);
            }
        });
    }

    /* JADX INFO: renamed from: lambda$wireLanguagePicker$13$com-devicespooflab-hooks-MainActivity, reason: not valid java name */
    /* synthetic */ void m79x9024a66(View v) {
        showLanguagePicker();
    }

    private void renderLanguageValue() {
        if (this.languageValue == null) {
            return;
        }
        String tag = currentLocaleTag();
        this.languageValue.setText(tag.isEmpty() ? "—" : tag);
    }

    private static String currentLocaleTag() {
        String language = ConfigManager.getRawProperty(LOCALE_LANGUAGE_PROPERTY);
        String country = ConfigManager.getRawProperty(LOCALE_COUNTRY_PROPERTY);
        return (language.isEmpty() || country.isEmpty()) ? language : language + "-" + country;
    }

    private void showLanguagePicker() {
        final Map<String, Locale> byLabel = new HashMap<>();
        for (Locale l : Locale.getAvailableLocales()) {
            if (!l.getLanguage().isEmpty() && !l.getCountry().isEmpty()) {
                Locale base = new Locale(l.getLanguage(), l.getCountry());
                byLabel.put(base.getDisplayName(base) + " · " + base.toLanguageTag(), base);
            }
        }
        final List<String> labels = new ArrayList<>(byLabel.keySet());
        Collections.sort(labels, Collator.getInstance());
        String current = currentLocaleTag();
        int checkedIdx = -1;
        for (int i = 0; i < labels.size(); i++) {
            if (byLabel.get(labels.get(i)).toLanguageTag().equals(current)) {
                checkedIdx = i;
                break;
            }
        }
        int i2 = R.string.language_dialog_title;
        showSearchPicker(i2, labels, checkedIdx, new IntConsumer() { // from class: com.devicespooflab.hooks.MainActivity$$ExternalSyntheticLambda21
            @Override // java.util.function.IntConsumer
            public final void accept(int i3) {
                MainActivity.this.m71xa754b02f(byLabel, labels, i3);
            }
        });
    }

    /* JADX INFO: renamed from: lambda$showLanguagePicker$14$com-devicespooflab-hooks-MainActivity, reason: not valid java name */
    /* synthetic */ void m71xa754b02f(Map byLabel, List labels, int index) {
        ConfigManager.setProperties(localeUpdates((Locale) byLabel.get(labels.get(index))));
        schedulePersist();
        renderLanguageValue();
    }

    private static Map<String, String> localeUpdates(Locale locale) {
        String tag = new Locale(locale.getLanguage(), locale.getCountry()).toLanguageTag();
        int dash = tag.indexOf(45);
        Map<String, String> updates = new HashMap<>();
        updates.put(LOCALE_LANGUAGE_PROPERTY, dash < 0 ? tag : tag.substring(0, dash));
        updates.put(LOCALE_COUNTRY_PROPERTY, locale.getCountry());
        updates.put(LOCALE_TAG_PROPERTY, tag);
        return updates;
    }

    private void wireFlagSwitch(int switchId, final String property, boolean checked) {
        MaterialSwitch sw = (MaterialSwitch) findViewById(switchId);
        sw.setChecked(checked);
        sw.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() { // from class: com.devicespooflab.hooks.MainActivity$$ExternalSyntheticLambda4
            @Override // android.widget.CompoundButton.OnCheckedChangeListener
            public final void onCheckedChanged(CompoundButton compoundButton, boolean z) {
                MainActivity.this.m78lambda$wireFlagSwitch$15$comdevicespooflabhooksMainActivity(property, compoundButton, z);
            }
        });
    }

    /* JADX INFO: renamed from: lambda$wireFlagSwitch$15$com-devicespooflab-hooks-MainActivity, reason: not valid java name */
    /* synthetic */ void m78lambda$wireFlagSwitch$15$comdevicespooflabhooksMainActivity(String property, CompoundButton btn, boolean isChecked) {
        Map<String, String> updates = new HashMap<>();
        updates.put(property, isChecked ? "1" : "0");
        ConfigManager.setProperties(updates);
        schedulePersist();
    }

    private void showSearchPicker(int titleRes, List<String> labels, int checkedIdx, final IntConsumer onPicked) {
        String str;
        View dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_search_picker, (ViewGroup) null);
        EditText search = (EditText) dialogView.findViewById(R.id.search);
        final ListView list = (ListView) dialogView.findViewById(R.id.list);
        final List<String> all = new ArrayList<>(labels);
        if (checkedIdx < 0 || checkedIdx >= all.size()) {
            str = null;
        } else {
            str = all.get(checkedIdx);
        }
        final String checkedLabel = str;
        final ArrayAdapter<String> adapter = new ArrayAdapter<String>(this, android.R.layout.simple_list_item_single_choice, new ArrayList(all)) { // from class: com.devicespooflab.hooks.MainActivity.1
            private final Filter substringFilter = new Filter() { // from class: com.devicespooflab.hooks.MainActivity.1.1
                @Override // android.widget.Filter
                protected Filter.FilterResults performFiltering(CharSequence constraint) {
                    Filter.FilterResults results = new Filter.FilterResults();
                    if (constraint == null || constraint.length() == 0) {
                        results.values = new ArrayList(all);
                        results.count = all.size();
                        return results;
                    }
                    String needle = constraint.toString().toLowerCase(Locale.ROOT);
                    List<String> matches = new ArrayList<>();
                    for (String label : all) {
                        if (label.toLowerCase(Locale.ROOT).contains(needle)) {
                            matches.add(label);
                        }
                    }
                    results.values = matches;
                    results.count = matches.size();
                    return results;
                }

                @Override // android.widget.Filter
                protected void publishResults(CharSequence constraint, Filter.FilterResults results) {
                    clear();
                    if (results.values instanceof List) {
                        addAll((List) results.values);
                    }
                    notifyDataSetChanged();
                    list.clearChoices();
                    int pos = checkedLabel == null ? -1 : getPosition(checkedLabel);
                    if (pos >= 0) {
                        list.setItemChecked(pos, true);
                    }
                }
            };

            @Override // android.widget.ArrayAdapter, android.widget.Filterable
            public Filter getFilter() {
                return this.substringFilter;
            }
        };
        list.setAdapter((ListAdapter) adapter);
        if (checkedLabel != null) {
            list.setItemChecked(checkedIdx, true);
            list.setSelection(checkedIdx);
        }
        final AlertDialog dialog = new AlertDialog.Builder(this).setTitle(titleRes).setView(dialogView).setNegativeButton(R.string.dialog_cancel, (DialogInterface.OnClickListener) null).create();
        search.addTextChangedListener(new TextWatcher() { // from class: com.devicespooflab.hooks.MainActivity.2
            @Override // android.text.TextWatcher
            public void beforeTextChanged(CharSequence s, int a, int b, int c) {
            }

            @Override // android.text.TextWatcher
            public void onTextChanged(CharSequence s, int a, int b, int c) {
            }

            @Override // android.text.TextWatcher
            public void afterTextChanged(Editable s) {
                adapter.getFilter().filter(s);
            }
        });
        list.setOnItemClickListener(new AdapterView.OnItemClickListener() { // from class: com.devicespooflab.hooks.MainActivity$$ExternalSyntheticLambda10
            @Override // android.widget.AdapterView.OnItemClickListener
            public final void onItemClick(AdapterView adapterView, View view, int i, long j) {
                MainActivity.lambda$showSearchPicker$16(adapter, all, onPicked, dialog, adapterView, view, i, j);
            }
        });
        dialog.show();
        Window window = dialog.getWindow();
        if (window != null) {
            window.setLayout(-1, -1);
            window.setSoftInputMode(16);
        }
    }

    static /* synthetic */ void lambda$showSearchPicker$16(ArrayAdapter adapter, List all, IntConsumer onPicked, AlertDialog dialog, AdapterView parent, View view, int position, long id) {
        String chosen = (String) adapter.getItem(position);
        int index = chosen == null ? -1 : all.indexOf(chosen);
        if (index >= 0) {
            onPicked.accept(index);
        }
        dialog.dismiss();
    }

    private void buildSections() {
        LinearLayout container = (LinearLayout) findViewById(R.id.section_container);
        LayoutInflater inflater = LayoutInflater.from(this);
        String currentCategory = null;
        LinearLayout currentCardBody = null;
        for (IdentifierRegistry.Definition d : IdentifierRegistry.all()) {
            IdentifierItem item = this.items.get(d.id);
            if (item != null) {
                if (!d.category.equals(currentCategory)) {
                    currentCategory = d.category;
                    TextView header = (TextView) inflater.inflate(R.layout.section_header, (ViewGroup) container, false);
                    header.setText(d.category.toUpperCase(Locale.ROOT));
                    container.addView(header);
                    MaterialCardView card = new MaterialCardView(this);
                    LinearLayout.LayoutParams cardLp = new LinearLayout.LayoutParams(-1, -2);
                    card.setLayoutParams(cardLp);
                    card.setCardBackgroundColor(ContextCompat.getColor(this, R.color.surface));
                    card.setRadius(dpToPx(16));
                    card.setCardElevation(0.0f);
                    card.setStrokeColor(ContextCompat.getColor(this, R.color.divider));
                    card.setStrokeWidth((int) dpToPx(1));
                    currentCardBody = new LinearLayout(this);
                    currentCardBody.setOrientation(1);
                    card.addView(currentCardBody, new FrameLayout.LayoutParams(-1, -2));
                    container.addView(card);
                } else if (currentCardBody != null) {
                    currentCardBody.addView(buildDivider());
                }
                if (currentCardBody != null) {
                    View row = inflater.inflate(R.layout.item_identifier, (ViewGroup) currentCardBody, false);
                    bindRow(row, item, d);
                    currentCardBody.addView(row);
                    this.rowViews.put(d.id, row);
                }
            }
        }
    }

    private View buildDivider() {
        View divider = new View(this);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, Math.max(1, (int) dpToPx(1)));
        lp.setMarginStart((int) dpToPx(20));
        lp.setMarginEnd((int) dpToPx(20));
        divider.setLayoutParams(lp);
        divider.setBackgroundColor(ContextCompat.getColor(this, R.color.divider));
        return divider;
    }

    private void bindRow(View row, final IdentifierItem item, final IdentifierRegistry.Definition def) {
        TextView name = (TextView) row.findViewById(R.id.identifier_name);
        TextView value = (TextView) row.findViewById(R.id.identifier_value);
        View invalidRow = row.findViewById(R.id.invalid_row);
        MaterialSwitch sw = (MaterialSwitch) row.findViewById(R.id.identifier_switch);
        MaterialButton copy = (MaterialButton) row.findViewById(R.id.identifier_copy);
        MaterialButton edit = (MaterialButton) row.findViewById(R.id.identifier_edit);
        MaterialButton randomize = (MaterialButton) row.findViewById(R.id.identifier_randomize);
        name.setText(item.displayName);
        value.setText(item.currentValue == null ? "" : item.currentValue);
        invalidRow.setVisibility(def.isValid(item.currentValue) ? 8 : 0);
        sw.setOnCheckedChangeListener(null);
        sw.setChecked(item.enabled);
        sw.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() { // from class: com.devicespooflab.hooks.MainActivity$$ExternalSyntheticLambda11
            @Override // android.widget.CompoundButton.OnCheckedChangeListener
            public final void onCheckedChanged(CompoundButton compoundButton, boolean z) {
                MainActivity.this.m61lambda$bindRow$17$comdevicespooflabhooksMainActivity(item, compoundButton, z);
            }
        });
        copy.setOnClickListener(new View.OnClickListener() { // from class: com.devicespooflab.hooks.MainActivity$$ExternalSyntheticLambda17
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.m62lambda$bindRow$18$comdevicespooflabhooksMainActivity(item, view);
            }
        });
        edit.setOnClickListener(new View.OnClickListener() { // from class: com.devicespooflab.hooks.MainActivity$$ExternalSyntheticLambda18
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.m63lambda$bindRow$19$comdevicespooflabhooksMainActivity(item, def, view);
            }
        });
        randomize.setOnClickListener(new View.OnClickListener() { // from class: com.devicespooflab.hooks.MainActivity$$ExternalSyntheticLambda19
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.m64lambda$bindRow$20$comdevicespooflabhooksMainActivity(item, def, view);
            }
        });
    }

    /* JADX INFO: renamed from: lambda$bindRow$17$com-devicespooflab-hooks-MainActivity, reason: not valid java name */
    /* synthetic */ void m61lambda$bindRow$17$comdevicespooflabhooksMainActivity(IdentifierItem item, CompoundButton btn, boolean checked) {
        if (item.enabled == checked) {
            return;
        }
        item.enabled = checked;
        ConfigManager.setIdentifierEnabled(item.id, checked);
        schedulePersist();
        refreshSelectAllState();
    }

    /* JADX INFO: renamed from: lambda$bindRow$18$com-devicespooflab-hooks-MainActivity, reason: not valid java name */
    /* synthetic */ void m62lambda$bindRow$18$comdevicespooflabhooksMainActivity(IdentifierItem item, View v) {
        ClipboardManager cm = (ClipboardManager) getSystemService("clipboard");
        if (cm != null) {
            cm.setPrimaryClip(ClipData.newPlainText(item.displayName, item.currentValue == null ? "" : item.currentValue));
            Toast.makeText(this, R.string.copied_toast, 0).show();
        }
    }

    /* JADX INFO: renamed from: lambda$bindRow$19$com-devicespooflab-hooks-MainActivity, reason: not valid java name */
    /* synthetic */ void m63lambda$bindRow$19$comdevicespooflabhooksMainActivity(IdentifierItem item, IdentifierRegistry.Definition def, View v) {
        showEditDialog(item, def);
    }

    /* JADX INFO: renamed from: lambda$bindRow$20$com-devicespooflab-hooks-MainActivity, reason: not valid java name */
    /* synthetic */ void m64lambda$bindRow$20$comdevicespooflabhooksMainActivity(IdentifierItem item, IdentifierRegistry.Definition def, View v) {
        updateValue(item, def, def.generator.generate());
    }

    private void showEditDialog(final IdentifierItem item, final IdentifierRegistry.Definition def) {
        final EditText input = new EditText(this);
        input.setText(item.currentValue);
        input.setTypeface(Typeface.MONOSPACE);
        if (item.currentValue != null) {
            input.setSelection(item.currentValue.length());
        }
        FrameLayout container = new FrameLayout(this);
        int padH = (int) dpToPx(20);
        int padV = (int) dpToPx(8);
        container.setPadding(padH, padV, padH, padV);
        container.addView(input);
        new AlertDialog.Builder(this).setTitle(getString(R.string.edit_dialog_title, new Object[]{item.displayName})).setView(container).setPositiveButton(R.string.dialog_save, new DialogInterface.OnClickListener() { // from class: com.devicespooflab.hooks.MainActivity$$ExternalSyntheticLambda22
            @Override // android.content.DialogInterface.OnClickListener
            public final void onClick(DialogInterface dialogInterface, int i) {
                MainActivity.this.m70lambda$showEditDialog$21$comdevicespooflabhooksMainActivity(item, def, input, dialogInterface, i);
            }
        }).setNegativeButton(R.string.dialog_cancel, (DialogInterface.OnClickListener) null).show();
    }

    /* JADX INFO: renamed from: lambda$showEditDialog$21$com-devicespooflab-hooks-MainActivity, reason: not valid java name */
    /* synthetic */ void m70lambda$showEditDialog$21$comdevicespooflabhooksMainActivity(IdentifierItem item, IdentifierRegistry.Definition def, EditText input, DialogInterface d, int w) {
        updateValue(item, def, input.getText().toString());
    }

    private void updateValue(IdentifierItem item, IdentifierRegistry.Definition def, String newVal) {
        item.currentValue = newVal;
        ConfigManager.setIdentifierValue(item.id, newVal);
        schedulePersist();
        View row = this.rowViews.get(item.id);
        if (row == null) {
            return;
        }
        TextView value = (TextView) row.findViewById(R.id.identifier_value);
        View invalidRow = row.findViewById(R.id.invalid_row);
        value.setText(newVal == null ? "" : newVal);
        invalidRow.setVisibility(def.isValid(newVal) ? 8 : 0);
    }

    private void syncRowSwitches() {
        MaterialSwitch sw;
        for (IdentifierItem item : this.items.values()) {
            View row = this.rowViews.get(item.id);
            if (row != null && (sw = (MaterialSwitch) row.findViewById(R.id.identifier_switch)) != null && sw.isChecked() != item.enabled) {
                sw.setChecked(item.enabled);
            }
        }
    }

    private boolean allEnabled() {
        for (IdentifierItem item : this.items.values()) {
            if (!item.enabled) {
                return false;
            }
        }
        return true;
    }

    private void refreshSelectAllState() {
        silentSetSelectAll(allEnabled());
    }

    private void silentSetSelectAll(boolean checked) {
        if (this.selectAllSwitch == null) {
            return;
        }
        this.selectAllSwitch.setOnCheckedChangeListener(null);
        this.selectAllSwitch.setChecked(checked);
        this.selectAllSwitch.setOnCheckedChangeListener(this.selectAllListener);
    }

    private void schedulePersist() {
        this.debounceHandler.removeCallbacks(this.persistRunnable);
        this.debounceHandler.postDelayed(this.persistRunnable, PERSIST_DEBOUNCE_MS);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void doPersist() {
        try {
            ConfigManager.saveConfig(this.configFile);
        } catch (IOException e) {
            runOnUiThread(new Runnable() { // from class: com.devicespooflab.hooks.MainActivity$$ExternalSyntheticLambda0
                @Override // java.lang.Runnable
                public final void run() {
                    MainActivity.this.m65lambda$doPersist$22$comdevicespooflabhooksMainActivity(e);
                }
            });
        }
        SharedPreferences prefs = getSharedPreferences("config", 0);
        SharedPreferences.Editor editor = prefs.edit();
        try {
            for (Map.Entry<String, String> e2 : ConfigManager.getRawProperties().entrySet()) {
                editor.putString(e2.getKey(), e2.getValue());
            }
        } catch (Exception e) {
            android.util.Log.w("DeviceSpoofLab", "Unable to copy config properties", e);
        }
        editor.apply();
        makePrefsWorldReadable();
        publishIfWritable();
    }

    /* JADX INFO: renamed from: lambda$doPersist$22$com-devicespooflab-hooks-MainActivity, reason: not valid java name */
    /* synthetic */ void m65lambda$doPersist$22$comdevicespooflabhooksMainActivity(IOException e) {
        Toast.makeText(this, getString(R.string.save_failed, new Object[]{e.getMessage()}), 1).show();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void publishIfWritable() {
        if (XposedServiceBridge.isServiceWritable()) {
            ConfigManager.publishToRemotePreferences();
        }
    }

    private void makePrefsWorldReadable() {
        try {
            File dataDir = new File(getApplicationInfo().dataDir);
            File prefsDir = new File(dataDir, "shared_prefs");
            File prefsFile = new File(prefsDir, "config.xml");
            if (prefsFile.exists()) {
                prefsFile.setReadable(true, false);
            }
            if (prefsDir.exists()) {
                prefsDir.setExecutable(true, false);
                prefsDir.setReadable(true, false);
            }
            dataDir.setExecutable(true, false);
        } catch (Throwable th) {
        }
    }

    private void migrateLegacyDefaults() {
        if ("1".equals(ConfigManager.getRawProperty(DEFAULTS_MIGRATED_FLAG))) {
            return;
        }
        Map<String, String> updates = ConfigManager.getLegacyDefaultUpdates();
        updates.put(DEFAULTS_MIGRATED_FLAG, "1");
        ConfigManager.setProperties(updates);
    }

    private void populateMissingValues() {
        boolean dirty = false;
        for (IdentifierRegistry.Definition d : IdentifierRegistry.all()) {
            String value = ConfigManager.getIdentifierValue(d.id);
            if (value == null || value.isEmpty()) {
                ConfigManager.setIdentifierValue(d.id, d.generator.generate());
                dirty = true;
            }
        }
        if (dirty) {
            try {
                ConfigManager.saveConfig(this.configFile);
            } catch (IOException e) {
            }
        }
    }

    private void ensureConfigFile() {
        if (this.configFile.exists()) {
            return;
        }
        try {
            FileOutputStream fos = new FileOutputStream(this.configFile);
            try {
                fos.write(ConfigManager.getDefaultConfigText().getBytes());
                fos.flush();
                fos.close();
            } catch (Throwable th) {
                try {
                    fos.close();
                } catch (Throwable th2) {
                    th.addSuppressed(th2);
                }
                throw th;
            }
        } catch (IOException e) {
        }
    }

    private float dpToPx(int dp) {
        return TypedValue.applyDimension(1, dp, getResources().getDisplayMetrics());
    }
}
