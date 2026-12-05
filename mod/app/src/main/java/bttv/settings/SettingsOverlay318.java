package bttv.settings;

import android.app.Activity;
import android.app.Dialog;
import android.content.Context;
import android.content.ContextWrapper;
import android.content.pm.PackageManager;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.util.Log;
import android.view.Gravity;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import java.lang.ref.WeakReference;

import java.util.ArrayList;

import bttv.Data;
import bttv.Res;
import bttv.SplitChat318;
import bttv.emote.Emotes;

/** Open BTTV preferences from the Twitch settings screen.
 * Twitch 31.8.0 uses a Compose row; 32.2.0 uses a view beside Compose content.
 */
public final class SettingsOverlay318 {
    private interface ChoiceHandler { void select(int index); }
    private static final String TAG = "LBTTVSettings318";
    private static final int BACKGROUND = 0xFF0E0E10;
    private static final int SURFACE = 0xFF18181B;
    private static final int DIVIDER = 0xFF2F2F35;
    private static final int FOREGROUND = Color.WHITE;
    private static final int SECONDARY = 0xFFADADB8;
    private static final int ACCENT = 0xFFBF94FF;
    // Do not keep Activities alive after the settings screen is dismissed.
    private static volatile WeakReference<Activity> activeSettingsHost =
            new WeakReference<>(null);

    private SettingsOverlay318() { }

    /** 32.2.0 uses a different Compose settings implementation. Keep its
     * ComposeView intact and add a direct entry to BTTV preferences above it.
     */
    public static View wrap32(View content) {
        if (content == null) return null;
        try {
            Context context = content.getContext();
            rememberContext(context);
            LinearLayout root = new LinearLayout(context);
            root.setOrientation(LinearLayout.VERTICAL);
            root.setBackgroundColor(BACKGROUND);
            LinearLayout entry = new LinearLayout(context);
            entry.setOrientation(LinearLayout.HORIZONTAL);
            entry.setGravity(Gravity.CENTER_VERTICAL);
            entry.setPadding(dp(context, 20), 0, dp(context, 20), 0);
            entry.setBackgroundColor(BACKGROUND);
            TextView icon = new TextView(context);
            icon.setText("B");
            icon.setTextColor(FOREGROUND);
            icon.setTextSize(17);
            icon.setTypeface(null, Typeface.BOLD);
            icon.setGravity(Gravity.CENTER);
            GradientDrawable outline = new GradientDrawable();
            outline.setColor(BACKGROUND);
            outline.setStroke(dp(context, 2), FOREGROUND);
            outline.setCornerRadius(dp(context, 3));
            icon.setBackground(outline);
            entry.addView(icon, new LinearLayout.LayoutParams(dp(context, 26), dp(context, 26)));
            LinearLayout labels = new LinearLayout(context);
            labels.setOrientation(LinearLayout.VERTICAL);
            TextView title = label(context, "BTTV settings", 16, FOREGROUND, true);
            TextView summary = label(context, "Emotes and chat", 14, SECONDARY, false);
            labels.addView(title);
            labels.addView(summary);
            LinearLayout.LayoutParams labelParams = new LinearLayout.LayoutParams(-1, -2);
            labelParams.leftMargin = dp(context, 20);
            entry.addView(labels, labelParams);
            entry.setContentDescription("Open BTTV settings");
            entry.setOnClickListener(view -> open(view.getContext()));
            root.addView(entry, new LinearLayout.LayoutParams(-1, dp(context, 76)));
            View divider = new View(context);
            divider.setBackgroundColor(DIVIDER);
            root.addView(divider, new LinearLayout.LayoutParams(-1, dp(context, 1)));
            root.addView(content, new LinearLayout.LayoutParams(-1, 0, 1));
            return root;
        } catch (Throwable error) {
            Log.e(TAG, "Cannot attach BTTV settings entry", error);
            return content;
        }
    }

    public static String versionLabel() {
        String version = "";
        Context context = Data.ctx;
        if (context != null) {
            try {
                version = context.getPackageManager()
                        .getPackageInfo(context.getPackageName(), 0).versionName;
            } catch (PackageManager.NameNotFoundException ignored) { }
        }
        return "BTTV" + (version == null || version.isEmpty() ? "" : " " + version)
                + " (Twitch v31.8.0)";
    }

    /** Called from MainSettingsFragmentV2.onCreateView with its requireContext().
     * This mirrors the working slop branch's ComposeView.getContext() source,
     * but keeps the row inside the Compose scrolling list.
     */
    public static void rememberContext(Context context) {
        Activity activity = findActivity(context);
        if (activity != null) {
            activeSettingsHost = new WeakReference<>(activity);
            Log.i(TAG, "Captured settings host Activity");
        } else {
            Log.w(TAG, "Settings Fragment context did not resolve to an Activity");
        }
    }

    private static Activity findActivity(Context context) {
        for (int i = 0; i < 30 && context != null; i++) {
            if (context instanceof Activity) {
                Activity activity = (Activity) context;
                return activity.isFinishing() || activity.isDestroyed() ? null : activity;
            }
            if (!(context instanceof ContextWrapper)) break;
            Context base = ((ContextWrapper) context).getBaseContext();
            if (base == context) break;
            context = base;
        }
        return null;
    }

    /** Called by the normal clickable Compose settings-list row. */
    public static void open(Context context) {
        Log.i(TAG, "BTTV settings row clicked");
        Activity activity = findActivity(context);
        if (activity == null) {
            WeakReference<Activity> ref = activeSettingsHost;
            activity = ref == null ? null : ref.get();
            if (activity != null && (activity.isFinishing() || activity.isDestroyed())) {
                activity = null;
            }
        }
        if (activity == null) {
            Log.e(TAG, "No active Activity for BTTV settings; cannot show dialog");
            if (context != null) {
                Toast.makeText(context, "BTTV settings: no active screen", Toast.LENGTH_SHORT).show();
            }
            return;
        }
        final Activity host = activity;
        host.runOnUiThread(() -> showSettings(host));
    }

    private static void showSettings(Activity activity) {
        if (activity.isFinishing() || activity.isDestroyed()) return;
        try {
            Dialog dialog = new Dialog(activity);
            dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
            LinearLayout page = new LinearLayout(activity);
            page.setOrientation(LinearLayout.VERTICAL);
            page.setBackgroundColor(BACKGROUND);

            LinearLayout toolbar = new LinearLayout(activity);
            toolbar.setGravity(Gravity.CENTER_VERTICAL);
            toolbar.setBackgroundColor(BACKGROUND);
            TextView back = label(activity, "‹", 36, FOREGROUND, false);
            back.setGravity(Gravity.CENTER);
            back.setContentDescription("Back");
            back.setOnClickListener(view -> dialog.dismiss());
            toolbar.addView(back, new LinearLayout.LayoutParams(dp(activity, 64), -1));
            TextView title = label(activity, "BTTV settings", 20, FOREGROUND, true);
            LinearLayout.LayoutParams titleParams = new LinearLayout.LayoutParams(-1, -2);
            titleParams.leftMargin = dp(activity, 16);
            toolbar.addView(title, titleParams);
            page.addView(toolbar, new LinearLayout.LayoutParams(-1, dp(activity, 64)));

            ScrollView scroll = new ScrollView(activity);
            scroll.setFillViewport(true);
            scroll.setBackgroundColor(BACKGROUND);
            LinearLayout rows = new LinearLayout(activity);
            rows.setOrientation(LinearLayout.VERTICAL);
            rows.setPadding(0, dp(activity, 6), 0, dp(activity, 24));
            scroll.addView(rows);
            addHeading(activity, rows, "Emotes");
            addSwitch(activity, rows, "BetterTTV emotes", null, Settings.BTTVEmotesEnabled);
            addSwitch(activity, rows, "FrankerFaceZ emotes", null, Settings.FFZEmotesEnabled);
            addSwitch(activity, rows, "7TV emotes", null, Settings.SevenTVEmotesEnabled);
            addGifMode(activity, rows);
            addHeading(activity, rows, "Chat");
            addSwitch(activity, rows, "Chat timestamps", "Show the time before each live message", Settings.AlwaysShowChatTimestamps);
            addSwitch(activity, rows, "Show deleted messages", null, Settings.ShowDeletedMessagesEnabled);
            addSwitch(activity, rows, "Split chat", "Alternate chat row backgrounds", Settings.SplitChatEnabled);
            addSeparatorMode(activity, rows);
            addHeading(activity, rows, "Channel points");
            addSwitch(activity, rows, "Automatically claim bonus points", null, Settings.AutoRedeemChannelPointsEnabled);
            TextView hint = label(activity,
                    "Changes to chat appearance may require reopening the stream.",
                    13, SECONDARY, false);
            hint.setPadding(dp(activity, 20), dp(activity, 24), dp(activity, 20), dp(activity, 8));
            rows.addView(hint);
            page.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));

            dialog.setContentView(page);
            dialog.show();
            Window window = dialog.getWindow();
            if (window != null) {
                window.setBackgroundDrawable(new ColorDrawable(BACKGROUND));
                window.setLayout(WindowManager.LayoutParams.MATCH_PARENT,
                        WindowManager.LayoutParams.MATCH_PARENT);
                window.addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS);
                window.setStatusBarColor(BACKGROUND);
                window.setNavigationBarColor(BACKGROUND);
            }
            Log.i(TAG, "BTTV settings page shown");
        } catch (Throwable error) {
            Log.e(TAG, "Cannot display BTTV settings", error);
        }
    }

    private static void addHeading(Context ctx, LinearLayout root, String title) {
        TextView heading = label(ctx, title, 16, FOREGROUND, true);
        heading.setPadding(dp(ctx, 20), dp(ctx, 25), dp(ctx, 20), dp(ctx, 8));
        root.addView(heading);
    }

    private static void addSwitch(Context ctx, LinearLayout root, String title,
                                  String description, Settings setting) {
        final UserPreferences.Entry.BoolEntry preference =
                (UserPreferences.Entry.BoolEntry) setting.entry;
        LinearLayout row = new LinearLayout(ctx);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(ctx, 20), dp(ctx, 12), dp(ctx, 20), dp(ctx, 12));
        row.setMinimumHeight(dp(ctx, 64));
        LinearLayout labels = new LinearLayout(ctx);
        labels.setOrientation(LinearLayout.VERTICAL);
        labels.addView(label(ctx, title, 16, FOREGROUND, true));
        if (description != null) {
            TextView subtitle = label(ctx, description, 14, SECONDARY, false);
            subtitle.setPadding(0, dp(ctx, 3), 0, 0);
            labels.addView(subtitle);
        }
        row.addView(labels, new LinearLayout.LayoutParams(0, -2, 1));
        Switch toggle = new Switch(ctx);
        int[][] states = {{android.R.attr.state_checked}, {}};
        toggle.setThumbTintList(new ColorStateList(states, new int[] {ACCENT, SECONDARY}));
        toggle.setTrackTintList(new ColorStateList(states, new int[] {0xFF4D3D61, 0xFF3A3A40}));
        LinearLayout.LayoutParams toggleParams = new LinearLayout.LayoutParams(-2, -2);
        toggleParams.leftMargin = dp(ctx, 12);
        row.addView(toggle, toggleParams);
        toggle.setChecked(preference.get(ctx).get());
        toggle.setOnCheckedChangeListener((button, checked) -> {
            preference.set(ctx, new UserPreferences.Entry.BoolValue(checked));
            Log.i(TAG, "Changed " + preference.key + " to " + checked);
            if (setting == Settings.SplitChatEnabled) SplitChat318.refresh();
            if (checked && (setting == Settings.BTTVEmotesEnabled
                    || setting == Settings.FFZEmotesEnabled
                    || setting == Settings.SevenTVEmotesEnabled)) {
                // Fill newly enabled providers without waiting for a stream switch.
                Emotes.ensureChannelEmotes(ctx, Data.currentBroadcasterId);
            }
        });
        row.setOnClickListener(view -> toggle.setChecked(!toggle.isChecked()));
        root.addView(row, new LinearLayout.LayoutParams(-1, -2));
    }

    /** Separator is independent of the row color and uses the BTTV preferences file. */
    private static void addSeparatorMode(Activity activity, LinearLayout root) {
        final String[] values = {"none", "subtle", "strong"};
        final String[] labels = {"None", "Subtle (1 dp)", "Strong (2 dp)"};
        int initial = separatorIndex(UserPreferences.getString(
                activity, SplitChat318.SEPARATOR_PREF, "none"), values);
        TextView choice = addChoiceRow(activity, root, "Chat row separator", labels[initial]);
        View.OnClickListener open = view -> {
            int selected = separatorIndex(UserPreferences.getString(
                    activity, SplitChat318.SEPARATOR_PREF, "none"), values);
            showChoiceSheet(activity, "Chat row separator", labels, selected, index -> {
                        UserPreferences.setString(activity, SplitChat318.SEPARATOR_PREF, values[index]);
                        choice.setText(labels[index]);
                        SplitChat318.refresh();
                        Log.i(TAG, "Changed split chat separator to " + values[index]);
                    });
        };
        choice.setOnClickListener(open);
        ((View) choice.getParent()).setOnClickListener(open);
        ((View) choice.getParent().getParent()).setOnClickListener(open);
    }

    private static int separatorIndex(String selected, String[] values) {
        for (int i = 0; i < values.length; i++) {
            if (values[i].equals(selected)) return i;
        }
        return 0;
    }

    private static void addGifMode(Activity activity, LinearLayout root) {
        TextView choice = addChoiceRow(activity, root, "Animated emotes", gifModeLabel(activity));
        View.OnClickListener open = view -> {
            try {
                UserPreferences.Entry.DropDownEntry pref =
                        (UserPreferences.Entry.DropDownEntry) Settings.GifRenderMode.entry;
                UserPreferences.Entry.DropDownValue value = pref.get(activity);
                ArrayList<Res.strings> options = value.get();
                String[] labels = new String[options.size()];
                int selected = options.indexOf(value.getSelected());
                for (int i = 0; i < options.size(); i++) {
                    labels[i] = gifModeName(options.get(i));
                }
                showChoiceSheet(activity, "Animated emotes", labels, selected, index -> {
                            pref.set(activity, value.newWithSelected(options.get(index)));
                            choice.setText(labels[index]);
                        });
            } catch (Throwable error) {
                Log.e(TAG, "Cannot open animated-emote preferences", error);
            }
        };
        choice.setOnClickListener(open);
        ((View) choice.getParent()).setOnClickListener(open);
        ((View) choice.getParent().getParent()).setOnClickListener(open);
    }

    private static String gifModeLabel(Activity activity) {
        try {
            UserPreferences.Entry.DropDownValue value =
                    ((UserPreferences.Entry.DropDownEntry) Settings.GifRenderMode.entry).get(activity);
            return gifModeName(value.getSelected());
        } catch (Throwable error) {
            return "Choose animation mode";
        }
    }

    private static String gifModeName(Res.strings mode) {
        if (mode == Res.strings.bttv_settings_gif_render_mode_animate_forever) return "Always animate";
        if (mode == Res.strings.bttv_settings_gif_render_mode_animate) return "Play once";
        if (mode == Res.strings.bttv_settings_gif_render_mode_static) return "Static image";
        if (mode == Res.strings.bttv_settings_gif_render_mode_disabled) return "Disabled";
        return mode == null ? "Choose animation mode" : mode.name();
    }

    private static TextView addChoiceRow(Context ctx, LinearLayout root, String title, String value) {
        LinearLayout row = new LinearLayout(ctx);
        row.setOrientation(LinearLayout.VERTICAL);
        row.setPadding(dp(ctx, 20), dp(ctx, 12), dp(ctx, 20), dp(ctx, 12));
        row.addView(label(ctx, title, 16, FOREGROUND, true));
        LinearLayout box = new LinearLayout(ctx);
        box.setGravity(Gravity.CENTER_VERTICAL);
        box.setPadding(dp(ctx, 12), 0, dp(ctx, 12), 0);
        GradientDrawable background = new GradientDrawable();
        background.setColor(0xFF35353B);
        background.setCornerRadius(dp(ctx, 7));
        box.setBackground(background);
        TextView selected = label(ctx, value, 16, FOREGROUND, false);
        box.addView(selected, new LinearLayout.LayoutParams(0, -2, 1));
        TextView arrow = label(ctx, "▾", 20, FOREGROUND, false);
        box.addView(arrow);
        LinearLayout.LayoutParams boxParams = new LinearLayout.LayoutParams(-1, dp(ctx, 48));
        boxParams.topMargin = dp(ctx, 10);
        row.addView(box, boxParams);
        root.addView(row, new LinearLayout.LayoutParams(-1, -2));
        return selected;
    }

    private static void showChoiceSheet(Activity activity, String title, String[] choices,
                                         int selected, ChoiceHandler onSelect) {
        Dialog sheet = new Dialog(activity);
        sheet.requestWindowFeature(Window.FEATURE_NO_TITLE);
        LinearLayout content = new LinearLayout(activity);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(dp(activity, 20), dp(activity, 20), dp(activity, 20), dp(activity, 24));
        GradientDrawable background = new GradientDrawable();
        background.setColor(SURFACE);
        float radius = dp(activity, 14);
        background.setCornerRadii(new float[] {radius, radius, radius, radius, 0, 0, 0, 0});
        content.setBackground(background);
        TextView heading = label(activity, title, 20, FOREGROUND, true);
        heading.setPadding(0, 0, 0, dp(activity, 12));
        content.addView(heading);
        for (int i = 0; i < choices.length; i++) {
            final int index = i;
            LinearLayout row = new LinearLayout(activity);
            row.setGravity(Gravity.CENTER_VERTICAL);
            TextView item = label(activity, choices[i], 16, FOREGROUND, false);
            row.addView(item, new LinearLayout.LayoutParams(0, -2, 1));
            if (i == selected) row.addView(label(activity, "✓", 22, ACCENT, true));
            row.setOnClickListener(view -> {
                onSelect.select(index);
                sheet.dismiss();
            });
            content.addView(row, new LinearLayout.LayoutParams(-1, dp(activity, 54)));
        }
        sheet.setContentView(content);
        sheet.show();
        Window window = sheet.getWindow();
        if (window != null) {
            window.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            window.setLayout(WindowManager.LayoutParams.MATCH_PARENT,
                    WindowManager.LayoutParams.WRAP_CONTENT);
            window.setGravity(Gravity.BOTTOM);
            window.setNavigationBarColor(SURFACE);
        }
    }

    private static TextView label(Context context, String text, int sp, int color, boolean bold) {
        TextView label = new TextView(context);
        label.setText(text);
        label.setTextSize(sp);
        label.setTextColor(color);
        if (bold) label.setTypeface(null, Typeface.BOLD);
        return label;
    }

    private static int dp(Context ctx, int value) {
        return Math.round(value * ctx.getResources().getDisplayMetrics().density);
    }
}
