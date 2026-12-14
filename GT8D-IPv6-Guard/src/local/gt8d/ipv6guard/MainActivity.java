package local.gt8d.ipv6guard;

import android.app.Activity;
import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Insets;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.StateListDrawable;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Layout;
import android.view.Gravity;
import android.view.View;
import android.view.WindowInsets;
import android.widget.Button;
import android.widget.CompoundButton;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;

import java.util.Collections;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public final class MainActivity extends Activity {
    private static final int BACKGROUND = 0xFF0C0D11;
    private static final int PANEL = 0xFF202128;
    private static final int TEXT = Color.rgb(245, 245, 245);
    private static final int DETAILS = Color.rgb(208, 208, 208);
    private static final int STANDARD_HEIGHT_PX = 36;
    private static final int TWO_COLUMNS_DP = 720;
    private static final int CONTENT_MAX_DP = 960;
    private static final int GAP_DP = 16;

    private static final ExecutorService WORKER = Executors.newSingleThreadExecutor();
    private static final Handler MAIN = new Handler(Looper.getMainLooper());

    // Only the worker accesses the migration flag. Screen state is owned by the main thread.
    private static boolean initialized;
    private static final Set<MainActivity> SCREENS = Collections.newSetFromMap(new WeakHashMap<>());
    private static Operation running;
    private static boolean pendingOpen;
    private static Ipv6State ipv6;
    private static HeightState height;
    private static String ipv6Message = "";
    private static String heightMessage = "";

    private boolean applyOnOpen;
    private boolean renderingSwitches;
    private Switch ipv6Switch;
    private Switch heightSwitch;
    private TextView ipv6Status;
    private TextView heightStatus;
    private Button ipv6Apply;
    private Button heightApply;
    private Button refresh;

    private enum Operation {
        OPEN, READ, REFRESH, IPV6_ON, IPV6_OFF, IPV6_APPLY, HEIGHT_ON, HEIGHT_OFF, HEIGHT_APPLY;

        boolean changesIpv6() {
            return this == IPV6_ON || this == IPV6_OFF || this == IPV6_APPLY;
        }

        boolean changesHeight() {
            return this == HEIGHT_ON || this == HEIGHT_OFF || this == HEIGHT_APPLY;
        }
    }

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        applyOnOpen = state == null;

        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(BACKGROUND);
        scroll.setClipToPadding(true);
        scroll.setFillViewport(true);
        if (Build.VERSION.SDK_INT >= 35) {
            scroll.setOnApplyWindowInsetsListener((view, windowInsets) -> {
                Insets insets = windowInsets.getInsets(
                        WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
                view.setPadding(insets.left, insets.top, insets.right, insets.bottom);
                return windowInsets;
            });
        }

        scroll.addView(new ContentLayout(), new FrameLayout.LayoutParams(-1, -2));
        render();
        setContentView(scroll);
    }

    private final class ContentLayout extends LinearLayout {
        private final LinearLayout header = new LinearLayout(MainActivity.this);
        private final TextView title = text("GT8Dシステム補助", 24, TEXT);
        private final LinearLayout sections = new LinearLayout(MainActivity.this);
        private final LinearLayout ipv6Panel = panel();
        private final LinearLayout heightPanel = panel();

        ContentLayout() {
            super(MainActivity.this);
            setOrientation(VERTICAL);
            setPadding(dp(GAP_DP), dp(GAP_DP), dp(GAP_DP), dp(GAP_DP));

            header.setOrientation(VERTICAL);
            header.setBaselineAligned(false);
            header.setGravity(Gravity.CENTER_VERTICAL);
            title.setTypeface(title.getTypeface(), Typeface.BOLD);
            if (Build.VERSION.SDK_INT >= 28) {
                title.setAccessibilityHeading(true);
            }
            header.addView(title, new LinearLayout.LayoutParams(-1, -2));
            refresh = button(header, "状態を更新", view -> start(Operation.REFRESH));
            addView(header, new LinearLayout.LayoutParams(-1, -2));

            sections.setOrientation(VERTICAL);
            sections.setBaselineAligned(false);
            LinearLayout.LayoutParams sectionsParams = new LinearLayout.LayoutParams(-1, -2);
            sectionsParams.topMargin = dp(GAP_DP);
            addView(sections, sectionsParams);

            ipv6Switch = toggle(ipv6Panel, "IPv6補助を自動適用", (view, checked) ->
                    start(checked ? Operation.IPV6_ON : Operation.IPV6_OFF));
            ipv6Panel.addView(text("Wi-Fi通信がSIM側のIPv6経路へ流れるのを防ぎます。"
                    + "OFFにしても現在のルールは再起動まで残ります。", 16, DETAILS));
            ipv6Status = status(ipv6Panel);
            ipv6Apply = button(ipv6Panel, "今すぐ適用", view -> start(Operation.IPV6_APPLY));
            sections.addView(ipv6Panel, new LinearLayout.LayoutParams(-1, -2));

            heightSwitch = toggle(heightPanel, "ステータスバーを隠す", (view, checked) ->
                    start(checked ? Operation.HEIGHT_ON : Operation.HEIGHT_OFF));
            heightPanel.addView(text("ONでは再起動時に一度、非表示を試します。OFFでは標準の高さに戻します。"
                    + "非表示中は上から通知欄を開けず、ステータスアイコンも見えません。", 16, DETAILS));
            heightStatus = status(heightPanel);
            heightApply = button(heightPanel, "再適用", view -> start(Operation.HEIGHT_APPLY));
            LinearLayout.LayoutParams heightParams = new LinearLayout.LayoutParams(-1, -2);
            heightParams.topMargin = dp(GAP_DP);
            sections.addView(heightPanel, heightParams);
        }

        @Override protected void onMeasure(int widthSpec, int heightSpec) {
            int width = MeasureSpec.getSize(widthSpec);
            int sidePadding = dp(GAP_DP) + Math.max(0, width - dp(CONTENT_MAX_DP)) / 2;
            if (getPaddingLeft() != sidePadding) {
                setPadding(sidePadding, dp(GAP_DP), sidePadding, dp(GAP_DP));
            }
            int available = width - sidePadding * 2;
            measureHeader(available);
            measureSections(available >= dp(TWO_COLUMNS_DP));
            super.onMeasure(widthSpec, heightSpec);
        }

        private void measureHeader(int available) {
            boolean inline = preferredWidth(title) + dp(GAP_DP) + preferredWidth(refresh) <= available;
            int orientation = inline ? HORIZONTAL : VERTICAL;
            if (header.getOrientation() != orientation) {
                header.setOrientation(orientation);
                title.setLayoutParams(inline ? new LinearLayout.LayoutParams(0, -2, 1)
                        : new LinearLayout.LayoutParams(-1, -2));
                LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-2, -2);
                params.setMarginStart(inline ? dp(GAP_DP) : 0);
                params.topMargin = inline ? 0 : dp(8);
                refresh.setLayoutParams(params);
            }
        }

        private void measureSections(boolean wide) {
            int orientation = wide ? HORIZONTAL : VERTICAL;
            if (sections.getOrientation() != orientation) {
                sections.setOrientation(orientation);
                setGravity(wide ? Gravity.CENTER_VERTICAL : Gravity.TOP);
                // The horizontal row measures the taller card, then matches both card heights.
                ipv6Panel.setLayoutParams(wide ? new LinearLayout.LayoutParams(0, -1, 1)
                        : new LinearLayout.LayoutParams(-1, -2));
                LinearLayout.LayoutParams params = wide ? new LinearLayout.LayoutParams(0, -1, 1)
                        : new LinearLayout.LayoutParams(-1, -2);
                params.setMarginStart(wide ? dp(GAP_DP) : 0);
                params.topMargin = wide ? 0 : dp(GAP_DP);
                heightPanel.setLayoutParams(params);
            }
        }
    }

    @Override protected void onResume() {
        super.onResume();
        SCREENS.add(this);
        Operation operation = applyOnOpen ? Operation.OPEN : Operation.READ;
        applyOnOpen = false;
        start(operation);
    }

    @Override protected void onPause() {
        SCREENS.remove(this);
        super.onPause();
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    private static int preferredWidth(TextView view) {
        int textWidth = (int) Math.ceil(Layout.getDesiredWidth(view.getText(), view.getPaint()));
        int paddedWidth = textWidth + view.getCompoundPaddingLeft() + view.getCompoundPaddingRight();
        return Math.max(paddedWidth, Math.max(view.getMinWidth(), view.getMinimumWidth()));
    }

    private LinearLayout panel() {
        LinearLayout panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setPadding(dp(GAP_DP), dp(12), dp(GAP_DP), dp(12));
        panel.setBackground(rounded(PANEL, 18));
        return panel;
    }

    private GradientDrawable rounded(int color, int radiusDp) {
        GradientDrawable background = new GradientDrawable();
        background.setColor(color);
        background.setCornerRadius(dp(radiusDp));
        return background;
    }

    private TextView text(String label, int size, int color) {
        TextView view = new TextView(this);
        view.setText(label);
        view.setTextSize(size);
        view.setTextColor(color);
        return view;
    }

    private TextView status(LinearLayout parent) {
        View divider = new View(this);
        divider.setBackgroundColor(0xFF3C3D44);
        divider.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        LinearLayout.LayoutParams dividerParams = new LinearLayout.LayoutParams(-1, dp(1));
        dividerParams.topMargin = dp(8);
        parent.addView(divider, dividerParams);

        TextView view = text("", 16, TEXT);
        view.setPadding(0, dp(8), 0, 0);
        view.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        parent.addView(view);
        return view;
    }

    private Switch toggle(LinearLayout parent, String label, CompoundButton.OnCheckedChangeListener listener) {
        Switch view = new Switch(this);
        view.setText(label);
        view.setTextColor(TEXT);
        view.setTextSize(18);
        view.setTypeface(view.getTypeface(), Typeface.BOLD);
        view.setSingleLine(false);
        view.setMinHeight(dp(48));
        view.setSwitchPadding(dp(12));
        view.setThumbTintList(switchTint(Color.WHITE, 0xFFBABABA, 0xFFB0B0B0, 0xFF858585));
        view.setTrackTintList(switchTint(0xFFD0D0D0, 0xFF767676, 0xFFA0A0A0, 0xFF606060));
        view.setOnCheckedChangeListener((button, checked) -> {
            if (!renderingSwitches) {
                listener.onCheckedChanged(button, checked);
            }
        });
        view.setSaveEnabled(false);
        view.setFocusable(true);
        parent.addView(view, new LinearLayout.LayoutParams(-1, -2));
        return view;
    }

    private static ColorStateList switchTint(int checked, int unchecked,
            int disabledChecked, int disabledUnchecked) {
        return new ColorStateList(new int[][] {
            {-android.R.attr.state_enabled, android.R.attr.state_checked},
            {-android.R.attr.state_enabled},
            {android.R.attr.state_checked},
            {}
        }, new int[] {disabledChecked, disabledUnchecked, checked, unchecked});
    }

    private Button button(LinearLayout parent, String label, View.OnClickListener listener) {
        Button view = new Button(this);
        view.setText(label);
        view.setTextSize(16);
        view.setAllCaps(false);
        view.setSingleLine(false);
        view.setMinHeight(dp(48));
        view.setPadding(dp(GAP_DP), dp(8), dp(GAP_DP), dp(8));
        view.setTextColor(new ColorStateList(new int[][] {
            {-android.R.attr.state_enabled}, {}
        }, new int[] {0xFFCCCCCC, BACKGROUND}));
        GradientDrawable focused = rounded(Color.WHITE, 12);
        focused.setStroke(dp(2), 0xFF686868);
        StateListDrawable background = new StateListDrawable();
        background.addState(new int[] {-android.R.attr.state_enabled}, rounded(0xFF454545, 12));
        background.addState(new int[] {android.R.attr.state_pressed}, rounded(0xFFBBBBBB, 12));
        background.addState(new int[] {android.R.attr.state_focused}, focused);
        background.addState(new int[] {}, rounded(0xFFECECEC, 12));
        view.setBackground(background);
        view.setBackgroundTintList(null);
        view.setStateListAnimator(null);
        view.setOnClickListener(listener);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-2, -2);
        params.topMargin = dp(8);
        parent.addView(view, params);
        return view;
    }

    private void render() {
        boolean idle = running == null;
        boolean ipv6Enabled = ipv6 != null && ipv6.enabled;
        boolean heightSupported = height != null && height.supported;
        boolean heightEnabled = heightSupported && height.enabled;
        boolean ipv6Checked = running == Operation.IPV6_ON
                || (running != Operation.IPV6_OFF && ipv6Enabled);
        boolean heightChecked = running == Operation.HEIGHT_ON
                || (running != Operation.HEIGHT_OFF && heightEnabled);

        renderingSwitches = true;
        if (ipv6Switch.isChecked() != ipv6Checked) {
            ipv6Switch.setChecked(ipv6Checked);
        }
        if (heightSwitch.isChecked() != heightChecked) {
            heightSwitch.setChecked(heightChecked);
        }
        renderingSwitches = false;

        refresh.setEnabled(idle);
        ipv6Switch.setEnabled(idle && ipv6 != null);
        ipv6Apply.setVisibility(ipv6Enabled ? View.VISIBLE : View.GONE);
        ipv6Apply.setEnabled(idle && ipv6Enabled);
        showStatus(ipv6Status, ipv6StatusText());

        heightSwitch.setEnabled(idle && heightSupported);
        boolean heightMismatch = heightSupported && height.needsApply();
        heightApply.setText(heightEnabled ? "再適用" : "標準に戻す");
        heightApply.setVisibility(heightMismatch ? View.VISIBLE : View.GONE);
        heightApply.setEnabled(idle && heightMismatch);
        showStatus(heightStatus, heightStatusText());
    }

    private static void showStatus(TextView view, String status) {
        if (!status.contentEquals(view.getText())) {
            view.setText(status);
        }
    }

    private String ipv6StatusText() {
        if (running == Operation.IPV6_ON || running == Operation.IPV6_OFF) {
            return selectionText(running == Operation.IPV6_ON);
        }
        if (running == Operation.OPEN) {
            return "IPv6補助を確認中…";
        }
        if (running == Operation.READ || running == Operation.REFRESH) {
            return "IPv6ルールを確認中…";
        }
        if (ipv6 == null) {
            if (running == Operation.IPV6_APPLY) {
                return "IPv6ルールを適用中…";
            }
            return ipv6Message.isEmpty() ? "IPv6補助の状態を読み取れませんでした。" : ipv6Message;
        }
        String status = ipv6.rulePresent ? "ルール：設定済み" : "ルール：設定を確認できません";
        status += "\nルールの最終確認：" + ipv6.lastSuccess;
        status += "\n保存した設定：" + (ipv6.enabled ? "ON" : "OFF");
        if (running == Operation.IPV6_APPLY) {
            return "IPv6ルールを適用中…\n直前の確認結果\n" + status;
        }
        return ipv6Message.isEmpty() ? status : status + "\n" + ipv6Message;
    }

    private String heightStatusText() {
        if (running == Operation.HEIGHT_ON || running == Operation.HEIGHT_OFF) {
            return selectionText(running == Operation.HEIGHT_ON);
        }
        if (running == Operation.OPEN || running == Operation.READ || running == Operation.REFRESH) {
            return "ステータスバーの高さを確認中…";
        }
        if (height == null) {
            if (running == Operation.HEIGHT_APPLY) {
                return "ステータスバーの設定を反映中…";
            }
            String status = "ステータスバーの状態を読み取れませんでした。";
            return heightMessage.isEmpty() ? status : status + "\n" + heightMessage;
        }
        if (!height.supported) {
            return "この機種ではステータスバーの高さを変更できません。";
        }
        String status;
        switch (height.pixels) {
            case 0:
                status = "現在：非表示（0px）";
                break;
            case STANDARD_HEIGHT_PX:
                status = "現在：標準（36px）";
                break;
            default:
                status = "現在：不明";
                break;
        }
        status += "\n保存した設定：" + (height.enabled ? "ON" : "OFF");
        if (running == Operation.HEIGHT_APPLY) {
            return "ステータスバーの設定を反映中…\n直前の確認結果\n" + status;
        }
        if (!heightMessage.isEmpty()) {
            return status + "\n" + heightMessage;
        }
        if (height.needsApply()) {
            return status + (height.pixels < 0
                    ? "\n反映を確認できません。" : "\n保存した設定と一致していません。");
        }
        return status;
    }

    private static String selectionText(boolean checked) {
        return checked ? "ONを選択（処理中…）" : "OFFを選択（処理中…）";
    }

    private void start(Operation operation) {
        if (running != null) {
            if (operation == Operation.OPEN && running != Operation.OPEN) {
                pendingOpen = true;
            }
            render();
            return;
        }
        start(getApplicationContext(), operation);
    }

    private static void start(Context context, Operation operation) {
        running = operation;
        renderScreens();
        WORKER.execute(() -> perform(context, operation));
    }

    private static void renderScreens() {
        for (MainActivity screen : SCREENS) {
            screen.render();
        }
    }

    private static void perform(Context context, Operation operation) {
        boolean clearMessages = operation == Operation.OPEN || operation == Operation.REFRESH;
        String ipv6Result = clearMessages ? "" : null;
        String heightResult = clearMessages ? "" : null;
        if (!initialized && !operation.changesHeight()) {
            try {
                Guard.initialize(context);
                initialized = true;
                ipv6Result = "";
            } catch (Exception e) {
                ipv6Result = "IPv6補助の設定を準備できませんでした。状態を更新してください。";
            }
        }
        if (initialized && (operation == Operation.OPEN || operation.changesIpv6())) {
            ipv6Result = changeIpv6(context, operation);
        }
        if (operation.changesHeight()) {
            heightResult = changeHeight(context, operation);
        }

        Ipv6State nextIpv6 = initialized ? Ipv6State.read(context) : null;
        HeightState nextHeight = HeightState.read(context);
        String nextIpv6Message = ipv6Result;
        String nextHeightMessage = heightResult;
        MAIN.post(() -> {
            ipv6 = nextIpv6;
            height = nextHeight;
            if (nextIpv6Message != null) {
                ipv6Message = nextIpv6Message;
            }
            if (nextHeightMessage != null) {
                heightMessage = nextHeightMessage;
            }
            running = null;
            if (pendingOpen) {
                pendingOpen = false;
                start(context, Operation.OPEN);
            } else {
                renderScreens();
            }
        });
    }

    private static String changeIpv6(Context context, Operation operation) {
        try {
            if (operation == Operation.IPV6_OFF || operation == Operation.IPV6_ON) {
                Guard.setEnabled(context, operation == Operation.IPV6_ON);
            }
            if (operation == Operation.IPV6_OFF || !Guard.enabled(context)) {
                return "";
            }
        } catch (Exception e) {
            return "IPv6補助の設定を保存できませんでした。";
        }

        try {
            String reason = operation == Operation.OPEN ? "app opened"
                    : operation == Operation.IPV6_ON ? "user enabled" : "manual apply";
            Guard.apply(context, reason);
            return "";
        } catch (Exception e) {
            try {
                Guard.scheduleRetry(context);
                return "IPv6ルールの適用に失敗しました。自動適用が有効なら、あとで再試行します。";
            } catch (RuntimeException retryError) {
                return "IPv6ルールの適用と再試行の予約に失敗しました。";
            }
        }
    }

    private static String changeHeight(Context context, Operation operation) {
        try {
            if (operation == Operation.HEIGHT_APPLY) {
                HeightGuard.applyCurrent(context);
            } else {
                HeightGuard.setEnabled(context, operation == Operation.HEIGHT_ON);
            }
            return "";
        } catch (Exception e) {
            String message = e.getMessage();
            return message == null || message.isEmpty() || e instanceof RuntimeException
                    ? "ステータスバーの設定を反映できませんでした。" : message;
        }
    }

    private static final class Ipv6State {
        final boolean enabled;
        final boolean rulePresent;
        final String lastSuccess;

        private Ipv6State(boolean enabled, boolean rulePresent, String lastSuccess) {
            this.enabled = enabled;
            this.rulePresent = rulePresent;
            this.lastSuccess = lastSuccess;
        }

        static Ipv6State read(Context context) {
            try {
                return new Ipv6State(Guard.enabled(context), Guard.rulePresentNoRoot(),
                        Guard.preferences(context).getString("last_success", "未確認"));
            } catch (RuntimeException e) {
                return null;
            }
        }
    }

    private static final class HeightState {
        final boolean supported;
        final boolean enabled;
        final int pixels;

        private HeightState(boolean supported, boolean enabled, int pixels) {
            this.supported = supported;
            this.enabled = enabled;
            this.pixels = pixels;
        }

        static HeightState read(Context context) {
            try {
                if (!HeightGuard.supported(context)) {
                    return new HeightState(false, false, -1);
                }
                return new HeightState(true, HeightGuard.enabled(context), HeightGuard.currentPixels(context));
            } catch (RuntimeException e) {
                return null;
            }
        }

        boolean needsApply() {
            return pixels != (enabled ? 0 : STANDARD_HEIGHT_PX);
        }
    }
}
