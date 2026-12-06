package com.jianyi.yixue.app;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.res.ColorStateList;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.RippleDrawable;
import android.os.Build;
import android.os.Bundle;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.view.inputmethod.InputMethodManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import java.lang.ref.WeakReference;

/** The main reading and casting navigation. */
public final class JianYiHome {
    private static final int PAPER = JianYiUi.PAPER;
    private static final int PAPER_LINE = JianYiUi.PAPER_LINE;
    private static final int SEAL = JianYiUi.SEAL;
    private static final int BOOK_INK = JianYiUi.BOOK_INK;
    private static final int BOOK_MUTED = JianYiUi.BOOK_MUTED;
    private static final String[] DESTINATIONS = {"home", "casting", "study", "library", "bazi"};
    private static final String[] TAB_NAMES = {"首页", "起卦", "学堂", "读易", "八字"};
    private static final String[] SCHOOLS = {"梅花易数", "六爻", "大衍筮法"};
    private static final String[] MODES = {"time", "two", "three", "glyph", "manual"};
    private static final String[] MODE_NAMES = {"时间", "两数", "三数", "测字", "手动排盘"};
    private static final String[] MODE_HINTS = {
        "用本次日期和时辰取数。", "用两个正整数求上下卦与动爻。",
        "分别输入三个正整数。", "按实际字形拆开并填写笔画。", "录入自己得到的上下卦和动爻。"
    };
    private static final String DESTINATION_EXTRA = "jianyi_destination";
    static final int CASTING_REQUEST = 201;
    static final String CASTING_QUESTION = "casting_question";
    private static final int NAV_PAPER = 0xfff6eee1;

    private static WeakReference<Activity> dashboard = new WeakReference<Activity>(null);
    private static String dashboardPage = "home";
    private static String castingQuestion = "";
    private static int school;
    private static int mode;

    private JianYiHome() { }

    public static void render(Activity activity) {
        if (dashboard.get() != activity) restore(activity, null);
        showHome(activity);
    }

    static void restore(Activity activity, Bundle state) {
        dashboard = new WeakReference<Activity>(activity);
        castingQuestion = state == null ? "" : state.getString("casting_question", "");
        school = state == null ? 0 : Math.max(0, Math.min(SCHOOLS.length - 1, state.getInt("casting_school")));
        mode = state == null ? 0 : Math.max(0, Math.min(MODES.length - 1, state.getInt("casting_mode")));
        String page = state == null ? "home" : state.getString("dashboard_page", "home");
        if ("meihua".equals(page)) openMeihua(activity);
        else openDestination(activity, page);
    }

    static void save(Activity activity, Bundle state) {
        if (dashboard.get() != activity) return;
        state.putString("dashboard_page", dashboardPage);
        state.putString("casting_question", castingQuestion);
        state.putInt("casting_school", school);
        state.putInt("casting_mode", mode);
    }

    static void handleNavigation(Activity activity, Intent intent) {
        String page = intent == null ? null : intent.getStringExtra(DESTINATION_EXTRA);
        if (page != null) openDestination(activity, page);
    }

    public static boolean onBackPressed(Activity activity) {
        if (dashboard.get() != activity || "home".equals(dashboardPage)) return false;
        if ("meihua".equals(dashboardPage)) showCasting(activity);
        else showHome(activity);
        return true;
    }

    public static void showCastingCenter(Activity activity, String question) {
        castingQuestion = question == null ? "" : question;
        showCasting(activity);
    }

    static void updateMeihuaDraft(Activity activity, String question, int selectedMode) {
        if (dashboard.get() != activity || !"meihua".equals(dashboardPage)) return;
        castingQuestion = question;
        mode = selectedMode;
    }

    static void receiveCastingDraft(Activity activity, Intent data) {
        if (dashboard.get() != activity || !"casting".equals(dashboardPage) || data == null) return;
        String updated = data.getStringExtra(CASTING_QUESTION);
        if (updated != null && !updated.equals(castingQuestion)) showCastingCenter(activity, updated);
    }

    private static void openMeihua(Activity activity) {
        dashboardPage = "meihua";
        StudyModules.showMeihua(activity, castingQuestion, MODES[mode]);
    }

    private static void openDestination(Activity activity, String page) {
        switch (page) {
            case "casting":
                showCasting(activity);
                return;
            case "library":
                dashboardPage = "library";
                StudyModules.showLibrary(activity);
                return;
            case "study":
                activity.startActivity(new Intent(activity, LearningActivity.class));
                return;
            case "bazi":
                BaziActivity.open(activity);
                return;
            default:
                showHome(activity);
        }
    }

    private static void showHome(final Activity activity) {
        dashboardPage = "home";
        LinearLayout root = dashboardScreen(activity, "home");
        root.addView(cover(activity));

        LinearLayout quick = horizontal(activity);
        quick.setPadding(0, dp(activity, 16), 0, 0);
        pair(quick, action(activity, "开始起卦", true, v -> showCasting(activity)),
            action(activity, "进入学堂", false, v -> openDestination(activity, "study")));
        root.addView(quick);

        root.addView(section(activity, "研习目录"));
        addRow(root, "梅花学习", "图解、原典与分步练习", v -> openDestination(activity, "study"));
        addRow(root, "六爻学堂", "从认爻到实盘复算", v -> LearningActivity.openLiuyaoSchool(activity));
        addRow(root, "六十四卦", "按上下卦查卦，读卦辞和爻辞", v -> openDestination(activity, "library"));
        addRow(root, "八字研习", "先看四柱、起运与大运", v -> openDestination(activity, "bazi"));

        root.addView(section(activity, "阅读与记录"));
        addRow(root, "进阶资料", "象数专题与原典", v -> MeihuaReferenceActivity.open(activity));
        addRow(root, "卦例本", "记录与复盘", v -> NotebookActivity.openList(activity));
        addRow(root, "基础习练", "八卦、五行与干支", v -> FoundationPracticeActivity.open(activity));

        root.addView(section(activity, "设置"));
        addRow(root, "AI 联网设置", "使用时由你选择联网", v -> AiReadingActivity.settings(activity));
        SharedPreferences preferences = activity.getSharedPreferences("guest_visual_settings_v1", Context.MODE_PRIVATE);
        boolean animations = preferences.getBoolean("animations_enabled", true);
        addRow(root, "动画设置", animations ? "动效已开启，点击关闭" : "动效已关闭，点击开启", v -> {
            preferences.edit().putBoolean("animations_enabled", !animations).apply();
            showHome(activity);
        });
    }

    private static View cover(Activity activity) {
        LinearLayout cover = horizontal(activity);
        cover.setGravity(Gravity.CENTER_VERTICAL);
        cover.setMinimumHeight(dp(activity, 222));
        cover.setPadding(dp(activity, 18), dp(activity, 13), dp(activity, 14), dp(activity, 14));
        JianYiUi.applyScenic(cover, JianYiUi.SCENE_HOME);

        LinearLayout words = vertical(activity);
        TextView kicker = text(activity, "读易与起卦", 13, SEAL, true);
        words.addView(kicker);
        TextView title = title(activity, "简\n易", 50);
        title.setContentDescription("简易");
        title.setLineSpacing(-dp(activity, 3), 1f);
        title.setPadding(0, dp(activity, 4), 0, dp(activity, 5));
        words.addView(title);
        words.addView(text(activity, "从一卦一象，\n看懂易理。", 14, BOOK_INK, false));
        cover.addView(words, new LinearLayout.LayoutParams(0, -2, 0.95f));

        LinearLayout picture = vertical(activity);
        picture.setGravity(Gravity.CENTER);
        JianYiUi.TaijiView compass = new JianYiUi.TaijiView(activity, true);
        picture.addView(compass, new LinearLayout.LayoutParams(-1, dp(activity, 155)));
        TextView caption = text(activity, "后天八卦（南上北下）", 12, BOOK_INK, true);
        caption.setGravity(Gravity.CENTER);
        picture.addView(caption, new LinearLayout.LayoutParams(-1, -2));
        cover.addView(picture, new LinearLayout.LayoutParams(0, -2, 1.1f));
        LinearLayout.LayoutParams span = new LinearLayout.LayoutParams(-1, -2);
        span.setMargins(-dp(activity, 18), -dp(activity, 14), -dp(activity, 18), 0);
        cover.setLayoutParams(span);
        return cover;
    }

    private static void showCasting(Activity activity) {
        dashboardPage = "casting";
        LinearLayout root = dashboardScreen(activity, "casting");
        root.setFocusableInTouchMode(true);
        root.addView(title(activity, "起卦", 31));
        root.addView(text(activity, "选一种方法，先把想问的事写清楚。", 14, BOOK_MUTED, false));

        LinearLayout schools = horizontal(activity);
        schools.setPadding(dp(activity, 3), dp(activity, 3), dp(activity, 3), dp(activity, 3));
        schools.setBackground(JianYiUi.rounded(activity, 0xffeee4d5, PAPER_LINE, 3));
        LinearLayout.LayoutParams schoolBox = new LinearLayout.LayoutParams(-1, -2);
        schoolBox.topMargin = dp(activity, 13);
        root.addView(schools, schoolBox);
        Button[] schoolButtons = new Button[SCHOOLS.length];

        LinearLayout reminder = horizontal(activity);
        reminder.setPadding(0, dp(activity, 12), 0, dp(activity, 11));
        View redLine = new View(activity);
        redLine.setBackgroundColor(SEAL);
        reminder.addView(redLine, new LinearLayout.LayoutParams(dp(activity, 2), -1));
        LinearLayout note = vertical(activity);
        note.setPadding(dp(activity, 10), 0, 0, 0);
        note.addView(titleColor(activity, "先定心，再定问", 17, SEAL));
        note.addView(text(activity, "把关注的事和时间范围写下来，一次问一件事。", 14, BOOK_INK, false));
        reminder.addView(note, new LinearLayout.LayoutParams(0, -2, 1));
        root.addView(reminder);

        LinearLayout panel = vertical(activity);
        panel.setPadding(dp(activity, 12), dp(activity, 10), dp(activity, 12), dp(activity, 8));
        panel.setBackground(JianYiUi.rounded(activity, 0xfffcf8f0, PAPER_LINE, 3));
        final EditText question = new EditText(activity);
        question.setId(View.generateViewId());
        TextView label = text(activity, "这次想问什么？", 16, BOOK_INK, true);
        label.setLabelFor(question.getId());
        label.setPadding(0, 0, 0, dp(activity, 5));
        panel.addView(label);
        question.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        question.setGravity(Gravity.TOP | Gravity.START);
        question.setFilters(new android.text.InputFilter[]{new AiReadingActivity.UnicodeQuestionFilter()});
        question.setHint("例如：这周的读书会，怎样安排预习？");
        JianYiUi.styleInput(question);
        question.setMinLines(2);
        question.setMaxLines(4);
        question.setText(castingQuestion);
        panel.addView(question, new LinearLayout.LayoutParams(-1, -2));

        TextView counter = text(activity, "", 12, BOOK_MUTED, false);
        counter.setPadding(0, dp(activity, 4), 0, 0);
        setCount(counter);
        panel.addView(counter);
        question.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) { }
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                castingQuestion = s.toString();
                setCount(counter);
            }
            @Override public void afterTextChanged(Editable s) { }
        });
        root.addView(panel);

        LinearLayout methods = vertical(activity);
        methods.setPadding(0, dp(activity, 10), 0, 0);
        LinearLayout.LayoutParams methodParams = new LinearLayout.LayoutParams(-1, -2);
        methodParams.topMargin = dp(activity, 13);
        root.addView(methods, methodParams);
        Button next = action(activity, "继续排盘", true, v -> {
            hideKeyboard(activity, question);
            if (school == 0) {
                openMeihua(activity);
            } else {
                Intent intent = new Intent(activity, school == 1 ? LiuYaoActivity.class : DayanActivity.class);
                intent.putExtra(CASTING_QUESTION, castingQuestion);
                activity.startActivityForResult(intent, CASTING_REQUEST);
            }
        });
        LinearLayout.LayoutParams nextParams = new LinearLayout.LayoutParams(-1, -2);
        nextParams.topMargin = dp(activity, 12);
        root.addView(next, nextParams);

        for (int index = 0; index < SCHOOLS.length; index++) {
            final int which = index;
            Button choice = compactChoice(activity, SCHOOLS[index], school == index);
            schoolButtons[index] = choice;
            schools.addView(choice, new LinearLayout.LayoutParams(0, -2, 1f));
            choice.setOnClickListener(v -> {
                school = which;
                for (int i = 0; i < schoolButtons.length; i++) styleChoice(schoolButtons[i], i == school);
                showMethods(methods, next);
            });
        }
        showMethods(methods, next);
        addRow(root, "卦例本", "回看已保存的排盘", v -> NotebookActivity.openList(activity));
        addRow(root, "AI 联网设置", "设置个人 DeepSeek 密钥", v -> AiReadingActivity.settings(activity));
        root.requestFocus();
    }

    private static void setCount(TextView counter) {
        counter.setText(AiReadingContext.charCount(castingQuestion) + " / 500 字");
    }

    private static void showMethods(LinearLayout methods, Button next) {
        Context context = methods.getContext();
        methods.removeAllViews();
        methods.addView(rule(context));
        TextView heading = section(context, school == 0 ? "选取数方法" : SCHOOLS[school]);
        heading.setPadding(0, dp(context, 8), 0, dp(context, 4));
        methods.addView(heading);
        TextView hint = text(context, "", 14, BOOK_MUTED, false);
        hint.setPadding(0, dp(context, 6), 0, 0);
        if (school == 0) {
            Button[] choices = new Button[MODE_NAMES.length];
            LinearLayout row = horizontal(context);
            methods.addView(row);
            for (int i = 0; i < choices.length; i++) {
                if (i == 3) {
                    row = horizontal(context);
                    methods.addView(row);
                }
                final int chosen = i;
                Button choice = compactChoice(context, MODE_NAMES[i], mode == i);
                choices[i] = choice;
                LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(0, -2, 1f);
                params.setMargins(0, dp(context, 4), dp(context, 4), 0);
                row.addView(choice, params);
                choice.setOnClickListener(v -> {
                    mode = chosen;
                    for (int j = 0; j < choices.length; j++) styleChoice(choices[j], j == mode);
                    hint.setText(MODE_HINTS[mode]);
                });
            }
            row.addView(new View(context), new LinearLayout.LayoutParams(0, 1, 1f));
            hint.setText(MODE_HINTS[mode]);
            next.setText("继续排盘");
        } else if (school == 1) {
            hint.setText("可以投掷铜钱或手动录入六爻，从初爻往上排。");
            next.setText("进入六爻排盘");
        } else {
            hint.setText("用四十九策，依次演示分二、挂一、揲四、归奇。");
            next.setText("进入大衍筮法");
        }
        methods.addView(hint);
    }

    private static void hideKeyboard(Activity activity, EditText edit) {
        InputMethodManager input = (InputMethodManager)activity.getSystemService(Context.INPUT_METHOD_SERVICE);
        if (input != null) input.hideSoftInputFromWindow(edit.getWindowToken(), 0);
        edit.clearFocus();
    }

    private static LinearLayout dashboardScreen(Activity activity, String selected) {
        LinearLayout frame = vertical(activity);
        frame.setBackgroundColor(PAPER);
        frame.setFitsSystemWindows(true);
        frame.addView(appBar(activity));
        frame.addView(rule(activity));

        ScrollView scroll = new ScrollView(activity);
        scroll.setFillViewport(true);
        scroll.setVerticalScrollBarEnabled(false);
        LinearLayout content = vertical(activity);
        content.setPadding(dp(activity, 18), dp(activity, 14), dp(activity, 18), dp(activity, 20));
        scroll.addView(content, new ScrollView.LayoutParams(-1, -2));
        frame.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1f));
        frame.addView(navigation(activity, selected));
        activity.setContentView(frame);
        JianYiUi.applySystemBars(activity);
        return content;
    }

    private static View appBar(Activity activity) {
        LinearLayout bar = horizontal(activity);
        bar.setPadding(dp(activity, 18), dp(activity, 8), dp(activity, 18), dp(activity, 8));
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setMinimumHeight(dp(activity, 42));
        ImageView icon = new ImageView(activity);
        icon.setImageResource(activity.getResources().getIdentifier("ic_launcher", "drawable", activity.getPackageName()));
        icon.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        bar.addView(icon, new LinearLayout.LayoutParams(dp(activity, 22), dp(activity, 22)));
        TextView name = title(activity, "简易", 16);
        name.setPadding(dp(activity, 7), 0, 0, 0);
        bar.addView(name);
        return bar;
    }

    public static LinearLayout navigation(Activity activity, String selected) {
        LinearLayout container = vertical(activity);
        container.setBackgroundColor(NAV_PAPER);
        container.addView(rule(activity));
        LinearLayout bar = horizontal(activity);
        for (int i = 0; i < DESTINATIONS.length; i++) {
            final String page = DESTINATIONS[i];
            boolean active = page.equals(selected);
            LinearLayout tab = vertical(activity);
            tab.setGravity(Gravity.CENTER);
            tab.setMinimumHeight(dp(activity, 53));
            tab.setClickable(true);
            tab.setFocusable(true);
            tab.setSelected(active);
            tab.setContentDescription(TAB_NAMES[i]);
            tab.setBackground(ripple());
            int ink = active ? SEAL : BOOK_MUTED;
            View icon = new TabIcon(activity, i, ink);
            icon.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            tab.addView(icon, new LinearLayout.LayoutParams(dp(activity, 16), dp(activity, 16)));
            TextView caption = text(activity, TAB_NAMES[i], 12, ink, active);
            caption.setGravity(Gravity.CENTER);
            caption.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            tab.addView(caption);
            View mark = new View(activity);
            mark.setBackgroundColor(active ? SEAL : NAV_PAPER);
            LinearLayout.LayoutParams markParams = new LinearLayout.LayoutParams(dp(activity, 18), dp(activity, 2));
            markParams.topMargin = dp(activity, 4);
            tab.addView(mark, markParams);
            tab.setOnClickListener(v -> {
                if (active) return;
                if (dashboard.get() == activity) {
                    openDestination(activity, page);
                } else {
                    Intent intent = new Intent(activity, JianYiActivity.class).putExtra(DESTINATION_EXTRA, page);
                    intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
                    activity.startActivity(intent);
                }
            });
            bar.addView(tab, new LinearLayout.LayoutParams(0, -2, 1f));
        }
        container.addView(bar);
        return container;
    }

    private static void addRow(LinearLayout root, String name, String detail, View.OnClickListener action) {
        Context context = root.getContext();
        LinearLayout row = horizontal(context);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(context, 2), dp(context, 8), dp(context, 3), dp(context, 8));
        row.setMinimumHeight(dp(context, 54));
        row.setClickable(true);
        row.setFocusable(true);
        row.setBackground(ripple());
        row.setContentDescription(name + "，" + detail);
        row.setOnClickListener(action);
        LinearLayout words = vertical(context);
        words.addView(text(context, name, 16, BOOK_INK, true));
        words.addView(text(context, detail, 13, BOOK_MUTED, false));
        words.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
        row.addView(words, new LinearLayout.LayoutParams(0, -2, 1f));
        TextView more = text(context, "›", 22, SEAL, false);
        more.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        row.addView(more);
        root.addView(row);
        root.addView(rule(context));
    }

    private static TextView section(Context context, String value) {
        TextView heading = title(context, value, 20);
        heading.setPadding(0, dp(context, 18), 0, dp(context, 4));
        return heading;
    }

    private static Button action(Context context, String label, boolean primary, View.OnClickListener listener) {
        Button button = new Button(context);
        button.setText(label);
        JianYiUi.skinButton(button, primary);
        button.setPadding(dp(context, 7), dp(context, 6), dp(context, 7), dp(context, 6));
        button.setOnClickListener(listener);
        return button;
    }

    private static Button compactChoice(Context context, String label, boolean active) {
        Button choice = new Button(context);
        choice.setText(label);
        choice.setAllCaps(false);
        choice.setTextSize(14f);
        choice.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        choice.setMinWidth(0);
        choice.setMinimumWidth(0);
        choice.setMinHeight(dp(context, 46));
        choice.setMinimumHeight(dp(context, 46));
        choice.setPadding(dp(context, 2), dp(context, 4), dp(context, 2), dp(context, 4));
        choice.setStateListAnimator(null);
        styleChoice(choice, active);
        return choice;
    }

    private static void styleChoice(Button button, boolean active) {
        button.setSelected(active);
        button.setTextColor(active ? SEAL : BOOK_INK);
        button.setBackground(new RippleDrawable(ColorStateList.valueOf(0x1893382e),
            JianYiUi.rounded(button.getContext(), active ? 0xfff5e7d7 : PAPER,
                active ? SEAL : PAPER_LINE, 3f), null));
    }

    private static RippleDrawable ripple() {
        return new RippleDrawable(ColorStateList.valueOf(0x1993382e), null, new ColorDrawable(0xffffffff));
    }

    private static void pair(LinearLayout row, View left, View right) {
        LinearLayout.LayoutParams a = new LinearLayout.LayoutParams(0, -2, 1f);
        a.rightMargin = dp(row.getContext(), 8);
        row.addView(left, a);
        row.addView(right, new LinearLayout.LayoutParams(0, -2, 1f));
    }

    private static View rule(Context context) {
        View line = new View(context);
        line.setLayoutParams(new LinearLayout.LayoutParams(-1, dp(context, 1)));
        line.setBackgroundColor(PAPER_LINE);
        return line;
    }

    private static TextView title(Context context, String value, int size) {
        return titleColor(context, value, size, BOOK_INK);
    }

    private static TextView titleColor(Context context, String value, int size, int color) {
        TextView view = text(context, value, size, color, true);
        view.setTypeface(Typeface.create("serif", Typeface.BOLD));
        if (Build.VERSION.SDK_INT >= 28) view.setAccessibilityHeading(true);
        return view;
    }

    private static TextView text(Context context, String value, int size, int color, boolean bold) {
        TextView element = new TextView(context);
        element.setText(value);
        element.setTextSize(size);
        element.setTextColor(color);
        element.setTypeface(Typeface.create(bold ? "sans-serif-medium" : "sans-serif", Typeface.NORMAL));
        return element;
    }

    private static int dp(Context context, float value) { return JianYiUi.dp(context, value); }

    private static LinearLayout vertical(Context context) {
        LinearLayout box = new LinearLayout(context);
        box.setOrientation(LinearLayout.VERTICAL);
        return box;
    }

    private static LinearLayout horizontal(Context context) {
        LinearLayout box = new LinearLayout(context);
        box.setOrientation(LinearLayout.HORIZONTAL);
        return box;
    }

    private static final class TabIcon extends View {
        private final Paint line = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path shape = new Path();
        private final int kind;

        TabIcon(Context context, int kind, int color) {
            super(context);
            this.kind = kind;
            line.setColor(color);
            line.setStyle(Paint.Style.STROKE);
            line.setStrokeCap(Paint.Cap.ROUND);
            line.setStrokeJoin(Paint.Join.ROUND);
            line.setStrokeWidth(1.4f);
        }

        @Override protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            canvas.save();
            canvas.scale(getWidth() / 16f, getHeight() / 16f);
            shape.reset();
            switch (kind) {
                case 0:
                    shape.moveTo(2,7); shape.lineTo(8,2); shape.lineTo(14,7); shape.lineTo(14,14);
                    shape.lineTo(10,14); shape.lineTo(10,10); shape.lineTo(6,10); shape.lineTo(6,14);
                    shape.lineTo(2,14); shape.close();
                    break;
                case 1:
                    shape.moveTo(2,4); shape.lineTo(14,4);
                    shape.moveTo(2,8); shape.lineTo(6,8); shape.moveTo(10,8); shape.lineTo(14,8);
                    shape.moveTo(2,12); shape.lineTo(14,12);
                    break;
                case 2:
                    shape.moveTo(8,5); shape.quadTo(5,2,2,3); shape.lineTo(2,12); shape.quadTo(5,11,8,14);
                    shape.quadTo(11,11,14,12); shape.lineTo(14,3); shape.quadTo(11,2,8,5); shape.lineTo(8,14);
                    break;
                case 3:
                    shape.addRect(2,3,5,13,Path.Direction.CW); shape.addRect(7.1f,3,9.2f,13,Path.Direction.CW);
                    shape.moveTo(10.7f,3.3f); shape.lineTo(12.7f,2.8f); shape.lineTo(15,12.5f);
                    shape.lineTo(13,13); shape.close();
                    break;
                default:
                    shape.addRect(2,4,14,13,Path.Direction.CW);
                    shape.moveTo(2,7); shape.lineTo(14,7);
                    shape.moveTo(5,2); shape.lineTo(5,5); shape.moveTo(11,2); shape.lineTo(11,5);
            }
            canvas.drawPath(shape, line);
            canvas.restore();
        }
    }
}
