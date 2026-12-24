package net.ninelite.android;

import android.app.Activity;
import android.app.AlertDialog;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import org.json.JSONArray;
import org.json.JSONObject;

/**
 * Native Android plugin list and settings screens, backed by the real desktop
 * plugin manager and config store through the shim's loopback control port
 * (see ControlServer and LiteMobileBridge).
 */
public final class PluginsActivity extends Activity {
    private static final int BG = 0xFF1E1E1E;
    private static final int CARD = 0xFF2D2D2D;
    private static final int TEXT = 0xFFFFFFFF;
    private static final int MUTED = 0xFFAAAAAA;
    private static final int ORANGE = 0xFFFFBB00;

    private static final class Option {
        String value;
        String label;
    }

    private static final class Item {
        String group;
        String key;
        String name;
        String description;
        String type;
        String value;
        String display;
        boolean secret;
        List<Option> options = new ArrayList<>();
    }

    private static final class Block {
        String type;
        String name;
        String description;
        Item item;
        List<Item> items = new ArrayList<>();
    }

    private static final class Group {
        String group;
        String title;
        List<Block> blocks = new ArrayList<>();
    }

    private static final class Plugin {
        String id;
        String name;
        String description;
        boolean enabled;
        boolean resettable;
    }

    private static final class Detail {
        Plugin plugin;
        List<Group> groups = new ArrayList<>();
    }

    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final Handler ui = new Handler(Looper.getMainLooper());
    private LinearLayout root;
    private LinearLayout topBar;
    private LinearLayout listHeader;
    private TextView titleView;
    private TextView backView;
    private EditText searchField;
    private TextView countView;
    private LinearLayout content;
    private InputMethodManager imm;

    private final List<Plugin> plugins = new ArrayList<>();
    private boolean showingDetail;
    private String selectedId;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        imm = (InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);

        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(BG);
        root.setPadding(dp(8), dp(6), dp(8), dp(4));

        topBar = new LinearLayout(this);
        topBar.setOrientation(LinearLayout.HORIZONTAL);
        topBar.setGravity(Gravity.CENTER_VERTICAL);
        backView = new TextView(this);
        backView.setText("\u2039 Back");
        backView.setTextColor(ORANGE);
        backView.setTextSize(15f);
        backView.setTypeface(Typeface.DEFAULT_BOLD);
        backView.setPadding(dp(8), dp(8), dp(8), dp(8));
        backView.setFocusable(false);
        backView.setOnClickListener(v -> goBack());
        topBar.addView(backView);
        titleView = new TextView(this);
        titleView.setTextColor(TEXT);
        titleView.setTextSize(16f);
        titleView.setTypeface(Typeface.DEFAULT_BOLD);
        titleView.setPadding(dp(4), 0, 0, 0);
        topBar.addView(titleView);
        root.addView(topBar);

        listHeader = new LinearLayout(this);
        listHeader.setOrientation(LinearLayout.VERTICAL);
        searchField = new EditText(this);
        searchField.setHint("Search plugins");
        searchField.setSingleLine(true);
        searchField.setTextColor(TEXT);
        searchField.setHintTextColor(MUTED);
        searchField.setTextSize(14f);
        searchField.setBackgroundColor(CARD);
        searchField.setPadding(dp(8), dp(4), dp(8), dp(4));
        searchField.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        searchField.setImeOptions(EditorInfo.IME_ACTION_DONE | EditorInfo.IME_FLAG_NO_EXTRACT_UI);
        searchField.setOnEditorActionListener((v, actionId, event) -> {
            hideKeyboard(searchField);
            searchField.clearFocus();
            return true;
        });
        searchField.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                if (!showingDetail) {
                    renderRows(s.toString());
                }
            }
        });
        listHeader.addView(searchField, new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        countView = new TextView(this);
        countView.setTextColor(MUTED);
        countView.setTextSize(11f);
        countView.setPadding(dp(2), dp(2), 0, dp(2));
        listHeader.addView(countView);
        root.addView(listHeader);

        ScrollView scroll = new ScrollView(this);
        content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        scroll.addView(content);
        root.addView(scroll, new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));

        setContentView(root);
        showList();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        executor.shutdownNow();
    }

    @Override
    public void onBackPressed() {
        goBack();
    }

    private void goBack() {
        if (showingDetail) {
            hideKeyboard();
            showList();
        } else {
            finish();
        }
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    private TextView text(String value, float size, int color, boolean bold) {
        TextView view = new TextView(this);
        view.setText(value);
        view.setTextSize(size);
        view.setTextColor(color);
        if (bold) {
            view.setTypeface(Typeface.DEFAULT_BOLD);
        }
        return view;
    }

    private void toast(String message) {
        Toast.makeText(this, message == null ? "Failed" : message, Toast.LENGTH_SHORT).show();
    }

    // ---- plugin list ------------------------------------------------------------

    private void showList() {
        showingDetail = false;
        selectedId = null;
        titleView.setText("Plugins");
        listHeader.setVisibility(View.VISIBLE);
        content.removeAllViews();
        content.addView(text("Loading plugins\u2026", 14f, MUTED, false));
        executor.execute(() -> {
            try {
                JSONObject request = new JSONObject().put("cmd", "plugins");
                JSONObject response = ControlClient.call(request);
                JSONArray array = response.optJSONArray("plugins");
                List<Plugin> loaded = new ArrayList<>();
                if (array != null) {
                    for (int i = 0; i < array.length(); i++) {
                        loaded.add(parsePlugin(array.getJSONObject(i)));
                    }
                }
                ui.post(() -> {
                    if (showingDetail) {
                        return;
                    }
                    plugins.clear();
                    plugins.addAll(loaded);
                    renderRows(searchField.getText().toString());
                });
            } catch (Exception ex) {
                ui.post(() -> {
                    if (showingDetail) {
                        return;
                    }
                    showMessage("Could not load plugins: " + ex.getMessage(), this::showList);
                });
            }
        });
    }

    private void renderRows(String query) {
        content.removeAllViews();
        String needle = query == null ? "" : query.trim().toLowerCase(Locale.ROOT);
        int shown = 0;
        for (Plugin plugin : plugins) {
            if (!needle.isEmpty() && !matches(plugin, needle)) {
                continue;
            }
            content.addView(pluginRow(plugin));
            shown++;
        }
        countView.setText(shown + " of " + plugins.size() + " plugins");
        if (shown == 0) {
            TextView empty = text("No plugins match.", 14f, MUTED, false);
            empty.setPadding(dp(4), dp(12), dp(4), dp(4));
            content.addView(empty);
        }
    }

    private static boolean matches(Plugin plugin, String needle) {
        return contains(plugin.name, needle) || contains(plugin.id, needle)
            || contains(plugin.description, needle);
    }

    private static boolean contains(String value, String needle) {
        return value != null && value.toLowerCase(Locale.ROOT).contains(needle);
    }

    private View pluginRow(Plugin plugin) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setBackgroundColor(CARD);
        row.setPadding(dp(8), dp(6), dp(8), dp(6));
        LinearLayout.LayoutParams rowLp = new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        rowLp.bottomMargin = dp(4);
        row.setLayoutParams(rowLp);
        row.setClickable(true);
        row.setOnClickListener(v -> loadDetail(plugin.id));

        LinearLayout labels = new LinearLayout(this);
        labels.setOrientation(LinearLayout.VERTICAL);
        TextView name = text(plugin.name == null ? plugin.id : plugin.name, 15f, TEXT, true);
        labels.addView(name);
        if (plugin.description != null && !plugin.description.isEmpty()) {
            TextView desc = text(plugin.description, 11f, MUTED, false);
            desc.setMaxLines(2);
            labels.addView(desc);
        }
        row.addView(labels, new LinearLayout.LayoutParams(0,
            LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        TextView toggle = toggleView(plugin.enabled);
        toggle.setOnClickListener(v -> {
            boolean next = !plugin.enabled;
            plugin.enabled = next;
            applyToggle(toggle, next);
            setEnabled(plugin.id, next, () -> {
                plugin.enabled = !next;
                applyToggle(toggle, !next);
            });
        });
        row.addView(toggle);
        return row;
    }

    private TextView toggleView(boolean checked) {
        TextView toggle = new TextView(this);
        toggle.setTextSize(12f);
        toggle.setTypeface(Typeface.DEFAULT_BOLD);
        toggle.setGravity(Gravity.CENTER);
        toggle.setPadding(dp(10), dp(5), dp(10), dp(5));
        toggle.setMinWidth(dp(54));
        applyToggle(toggle, checked);
        return toggle;
    }

    private void applyToggle(TextView toggle, boolean on) {
        toggle.setText(on ? "ON" : "OFF");
        toggle.setTextColor(on ? BG : TEXT);
        toggle.setBackgroundColor(on ? ORANGE : 0xFF555555);
    }

    private void setEnabled(String id, boolean enabled, Runnable onFail) {
        executor.execute(() -> {
            try {
                JSONObject request = new JSONObject()
                    .put("cmd", "enable").put("id", id).put("enabled", enabled);
                ControlClient.call(request);
            } catch (Exception ex) {
                ui.post(() -> {
                    toast(ex.getMessage());
                    if (onFail != null) {
                        onFail.run();
                    }
                });
            }
        });
    }

    // ---- plugin settings --------------------------------------------------------

    private void loadDetail(String id) {
        showingDetail = true;
        selectedId = id;
        hideKeyboard();
        listHeader.setVisibility(View.GONE);
        for (Plugin plugin : plugins) {
            if (id.equals(plugin.id)) {
                titleView.setText(plugin.name);
            }
        }
        content.removeAllViews();
        content.addView(text("Loading settings\u2026", 14f, MUTED, false));
        executor.execute(() -> {
            try {
                JSONObject request = new JSONObject().put("cmd", "detail").put("id", id);
                JSONObject response = ControlClient.call(request);
                Detail detail = parseDetail(response.getJSONObject("detail"));
                ui.post(() -> {
                    if (!showingDetail || !id.equals(selectedId)) {
                        return;
                    }
                    titleView.setText(detail.plugin.name == null ? id : detail.plugin.name);
                    renderDetail(detail);
                });
            } catch (Exception ex) {
                ui.post(() -> {
                    if (!showingDetail || !id.equals(selectedId)) {
                        return;
                    }
                    showMessage("Could not load settings: " + ex.getMessage(),
                        () -> loadDetail(id));
                });
            }
        });
    }

    private void renderDetail(Detail detail) {
        content.removeAllViews();
        if (detail.plugin.description != null && !detail.plugin.description.isEmpty()) {
            TextView desc = text(detail.plugin.description, 12f, MUTED, false);
            desc.setPadding(dp(4), 0, dp(4), dp(6));
            content.addView(desc);
        }
        if (detail.groups.isEmpty()) {
            TextView none = text("This plugin has no settings.", 14f, MUTED, false);
            none.setPadding(dp(4), dp(8), dp(4), dp(4));
            content.addView(none);
            return;
        }
        if (detail.plugin.resettable) {
            Button reset = new Button(this);
            reset.setText("Reset to defaults");
            reset.setTextSize(13f);
            reset.setTextColor(TEXT);
            reset.setBackgroundColor(CARD);
            reset.setOnClickListener(v -> resetPlugin(detail.plugin.id));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            lp.bottomMargin = dp(4);
            content.addView(reset, lp);
        }
        boolean many = detail.groups.size() > 1;
        for (Group group : detail.groups) {
            if (many && group.title != null && !group.title.isEmpty()) {
                TextView heading = text(group.title, 15f, ORANGE, true);
                heading.setPadding(dp(4), dp(6), dp(4), dp(2));
                content.addView(heading);
            }
            for (Block block : group.blocks) {
                if ("section".equals(block.type)) {
                    TextView header = text("\u25be " + block.name, 14f, ORANGE, true);
                    header.setPadding(dp(4), dp(8), dp(4), dp(2));
                    content.addView(header);
                    if (block.description != null && !block.description.isEmpty()) {
                        TextView sectionDesc = text(block.description, 11f, MUTED, false);
                        sectionDesc.setPadding(dp(8), 0, dp(4), dp(2));
                        content.addView(sectionDesc);
                    }
                    for (Item item : block.items) {
                        content.addView(itemRow(item));
                    }
                } else if (block.item != null) {
                    content.addView(itemRow(block.item));
                }
            }
        }
    }

    private View itemRow(Item item) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.VERTICAL);
        row.setBackgroundColor(CARD);
        row.setPadding(dp(8), dp(6), dp(8), dp(8));
        LinearLayout.LayoutParams rowLp = new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        rowLp.bottomMargin = dp(4);
        row.setLayoutParams(rowLp);

        row.addView(text(item.name == null ? item.key : item.name, 14f, TEXT, true));
        if (item.description != null && !item.description.isEmpty()) {
            TextView desc = text(item.description, 11f, MUTED, false);
            desc.setPadding(0, 0, 0, dp(4));
            row.addView(desc);
        }
        row.addView(buildControl(item));
        return row;
    }

    private View buildControl(Item item) {
        String type = item.type == null ? "" : item.type;
        if ("bool".equals(type)) {
            TextView toggle = toggleView("true".equals(item.value));
            toggle.setOnClickListener(v -> {
                boolean next = !"true".equals(item.value);
                applyToggle(toggle, next);
                saveValue(item, next ? "true" : "false", saved -> {
                    applyToggle(toggle, "true".equals(saved));
                }, () -> applyToggle(toggle, "true".equals(item.value)));
            });
            return wrapCompact(toggle);
        }
        if ("int".equals(type) || "double".equals(type)) {
            EditText field = editField(item,
                "int".equals(type)
                    ? InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_SIGNED
                    : InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL
                        | InputType.TYPE_NUMBER_FLAG_SIGNED,
                false, null);
            return field;
        }
        if ("enum".equals(type)) {
            TextView picker = text(optionLabel(item, item.value) + " \u25be", 14f, TEXT, false);
            picker.setBackgroundColor(BG);
            picker.setPadding(dp(8), dp(6), dp(8), dp(6));
            picker.setClickable(true);
            picker.setOnClickListener(v -> pickEnum(item, picker));
            return wrapCompact(picker);
        }
        if ("color".equals(type)) {
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            View swatch = new View(this);
            swatch.setBackgroundColor(parseColour(item.value));
            LinearLayout.LayoutParams swatchLp = new LinearLayout.LayoutParams(dp(28), dp(28));
            swatchLp.rightMargin = dp(8);
            row.addView(swatch, swatchLp);
            EditText field = editField(item,
                InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS,
                true, "AARRGGBB");
            field.setTag(swatch);
            row.addView(field, new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
            return row;
        }
        if ("dimension".equals(type)) {
            return editField(item,
                InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS,
                false, "WxH");
        }
        if ("string".equals(type)) {
            int input = InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS;
            if (item.secret) {
                input = InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD;
            }
            return editField(item, input, false, null);
        }
        // Keybinds and types with no native editor are shown read-only.
        String shown = item.display != null ? item.display : item.value;
        TextView readOnly = text(shown == null ? "" : shown, 13f, MUTED, false);
        readOnly.setPadding(0, dp(2), 0, 0);
        return readOnly;
    }

    private View wrapCompact(View child) {
        LinearLayout holder = new LinearLayout(this);
        holder.setOrientation(LinearLayout.HORIZONTAL);
        holder.addView(child);
        return holder;
    }

    private EditText editField(Item item, int inputType, boolean mono, String hint) {
        EditText field = new EditText(this);
        field.setSingleLine(true);
        field.setTextSize(14f);
        field.setTextColor(TEXT);
        field.setHintTextColor(MUTED);
        field.setBackgroundColor(BG);
        field.setPadding(dp(8), dp(5), dp(8), dp(5));
        field.setInputType(inputType);
        field.setImeOptions(EditorInfo.IME_ACTION_DONE | EditorInfo.IME_FLAG_NO_EXTRACT_UI);
        if (mono) {
            field.setTypeface(Typeface.MONOSPACE);
        }
        if (hint != null) {
            field.setHint(hint);
        }
        field.setText(item.value == null ? "" : item.value);
        Runnable commit = () -> {
            String text = field.getText().toString();
            if (text.equals(item.value)) {
                return;
            }
            saveValue(item, text, saved -> {
                if (!saved.equals(field.getText().toString())) {
                    field.setText(saved);
                }
                View swatch = field.getTag() instanceof View ? (View) field.getTag() : null;
                if (swatch != null) {
                    swatch.setBackgroundColor(parseColour(saved));
                }
            }, () -> field.setText(item.value));
        };
        field.setOnEditorActionListener((v, actionId, event) -> {
            commit.run();
            field.clearFocus();
            hideKeyboard(field);
            return true;
        });
        field.setOnFocusChangeListener((v, hasFocus) -> {
            if (!hasFocus) {
                commit.run();
            }
        });
        return field;
    }

    private void pickEnum(Item item, TextView picker) {
        int count = item.options.size();
        String[] labels = new String[count];
        int selected = 0;
        for (int i = 0; i < count; i++) {
            Option option = item.options.get(i);
            labels[i] = option.label == null ? option.value : option.label;
            if (option.value.equals(item.value)) {
                selected = i;
            }
        }
        AlertDialog dialog = new AlertDialog.Builder(this)
            .setTitle(item.name)
            .setSingleChoiceItems(labels, selected, null)
            .setNegativeButton("Cancel", null)
            .create();
        dialog.setOnShowListener(d -> {
            android.widget.ListView list = dialog.getListView();
            if (list != null) {
                list.setOnItemClickListener((parent, view, position, id) -> {
                    dialog.dismiss();
                    String value = item.options.get(position).value;
                    if (value.equals(item.value)) {
                        return;
                    }
                    saveValue(item, value, saved -> {
                        picker.setText(optionLabel(item, saved) + " \u25be");
                    }, null);
                });
            }
        });
        dialog.show();
    }

    private static String optionLabel(Item item, String value) {
        for (Option option : item.options) {
            if (option.value.equals(value)) {
                return option.label == null ? option.value : option.label;
            }
        }
        return value == null ? "" : value;
    }

    private static int parseColour(String hex) {
        try {
            String value = hex == null ? "" : hex.trim();
            if (value.startsWith("#")) {
                value = value.substring(1);
            }
            if (value.length() == 6) {
                value = "ff" + value;
            }
            if (value.length() != 8) {
                return CARD;
            }
            return (int) Long.parseLong(value, 16);
        } catch (RuntimeException ex) {
            return CARD;
        }
    }

    private void saveValue(Item item, String value, java.util.function.Consumer<String> onDone,
            Runnable onFail) {
        executor.execute(() -> {
            try {
                JSONObject request = new JSONObject()
                    .put("cmd", "set")
                    .put("group", item.group)
                    .put("key", item.key)
                    .put("value", value);
                JSONObject response = ControlClient.call(request);
                String saved = response.has("value") && !response.isNull("value")
                    ? response.optString("value", value) : value;
                item.value = saved;
                ui.post(() -> {
                    if (onDone != null) {
                        onDone.accept(saved);
                    }
                });
            } catch (Exception ex) {
                ui.post(() -> {
                    toast(ex.getMessage());
                    if (onFail != null) {
                        onFail.run();
                    }
                });
            }
        });
    }

    private void resetPlugin(String id) {
        executor.execute(() -> {
            try {
                JSONObject request = new JSONObject().put("cmd", "reset").put("id", id);
                ControlClient.call(request);
                ui.post(() -> {
                    if (showingDetail && id.equals(selectedId)) {
                        loadDetail(id);
                    }
                });
            } catch (Exception ex) {
                ui.post(() -> toast(ex.getMessage()));
            }
        });
    }

    private void showMessage(String message, Runnable retry) {
        content.removeAllViews();
        TextView label = text(message, 14f, MUTED, false);
        label.setPadding(dp(4), dp(8), dp(4), dp(8));
        content.addView(label);
        if (retry != null) {
            Button button = new Button(this);
            button.setText("Retry");
            button.setTextColor(TEXT);
            button.setBackgroundColor(CARD);
            button.setOnClickListener(v -> retry.run());
            content.addView(button, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        }
    }

    private void hideKeyboard() {
        View focus = getCurrentFocus();
        if (focus != null && imm != null) {
            imm.hideSoftInputFromWindow(focus.getWindowToken(), 0);
            focus.clearFocus();
        }
    }

    private void hideKeyboard(View view) {
        if (view != null && imm != null) {
            imm.hideSoftInputFromWindow(view.getWindowToken(), 0);
        }
    }

    // ---- JSON parsing -----------------------------------------------------------

    private static Plugin parsePlugin(JSONObject o) {
        Plugin plugin = new Plugin();
        plugin.id = o.optString("id", "");
        plugin.name = o.optString("name", plugin.id);
        plugin.description = o.optString("description", "");
        plugin.enabled = o.optBoolean("enabled", false);
        plugin.resettable = o.optBoolean("resettable", false);
        return plugin;
    }

    private static Detail parseDetail(JSONObject o) {
        Detail detail = new Detail();
        JSONObject plugin = o.optJSONObject("plugin");
        detail.plugin = plugin == null ? new Plugin() : parsePlugin(plugin);
        JSONArray groups = o.optJSONArray("groups");
        if (groups != null) {
            for (int i = 0; i < groups.length(); i++) {
                JSONObject g = groups.optJSONObject(i);
                if (g == null) {
                    continue;
                }
                Group group = new Group();
                group.group = g.optString("group", "");
                group.title = g.optString("title", group.group);
                JSONArray blocks = g.optJSONArray("blocks");
                if (blocks != null) {
                    for (int j = 0; j < blocks.length(); j++) {
                        JSONObject b = blocks.optJSONObject(j);
                        if (b == null) {
                            continue;
                        }
                        Block block = new Block();
                        block.type = b.optString("type", "item");
                        block.name = b.optString("name", "");
                        block.description = b.optString("description", "");
                        JSONObject single = b.optJSONObject("item");
                        if (single != null) {
                            block.item = parseItem(single);
                        }
                        JSONArray items = b.optJSONArray("items");
                        if (items != null) {
                            for (int k = 0; k < items.length(); k++) {
                                JSONObject it = items.optJSONObject(k);
                                if (it != null) {
                                    block.items.add(parseItem(it));
                                }
                            }
                        }
                        if (block.item != null && block.items.isEmpty()) {
                            block.items.add(block.item);
                        }
                        group.blocks.add(block);
                    }
                }
                detail.groups.add(group);
            }
        }
        return detail;
    }

    private static Item parseItem(JSONObject o) {
        Item item = new Item();
        item.group = o.optString("group", "");
        item.key = o.optString("key", "");
        item.name = o.optString("name", item.key);
        item.description = o.optString("description", "");
        item.type = o.optString("type", "unsupported");
        item.value = o.isNull("value") ? "" : o.optString("value", "");
        item.display = o.isNull("display") ? null : o.optString("display", null);
        item.secret = o.optBoolean("secret", false);
        JSONArray options = o.optJSONArray("options");
        if (options != null) {
            for (int i = 0; i < options.length(); i++) {
                JSONObject opt = options.optJSONObject(i);
                if (opt == null) {
                    continue;
                }
                Option option = new Option();
                option.value = opt.optString("value", "");
                option.label = opt.optString("label", option.value);
                item.options.add(option);
            }
        }
        return item;
    }
}
