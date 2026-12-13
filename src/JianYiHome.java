package com.jianyi.yixue.app;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.res.ColorStateList;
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
    private static final String DESTINATION_EXTRA = "jianyi_destination";
    static final int CASTING_REQUEST = 201;
    static final String CASTING_QUESTION = "casting_question";
    private static final int NAV_PAPER = 0xffffffff;
    private static final int NAV_ACTIVE = 0xff145746;

    private static WeakReference<Activity> dashboard = new WeakReference<Activity>(null);
    private static String dashboardPage = "home";
    private static String castingQuestion = "";
    private static String firstNumber="",secondNumber="";
    private static int branchNumber;
    private static boolean addHour;

    static void rememberNumbers(Activity activity,String a,String b,boolean hour,int branch){
        if(dashboard.get()==activity && "casting".equals(dashboardPage)){
            firstNumber=a;secondNumber=b;addHour=hour;branchNumber=branch;
        }
    }
    private static boolean meihuaFromHome;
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
        firstNumber=state==null?"":state.getString("draft_first","");
        secondNumber=state==null?"":state.getString("draft_second","");
        addHour=state!=null && state.getBoolean("draft_add_hour");
        branchNumber=state==null?0:state.getInt("draft_branch");
        school = state == null ? 0 : Math.max(0, Math.min(SCHOOLS.length - 1, state.getInt("casting_school")));
        mode = state == null ? 0 : Math.max(0, Math.min(MODES.length - 1, state.getInt("casting_mode")));
        String page = state == null ? "home" : state.getString("dashboard_page", "home");
        if ("meihua".equals(page)) openMeihua(activity, state != null && state.getBoolean("meihua_from_home"));
        else openDestination(activity, page);
    }

    static void save(Activity activity, Bundle state) {
        if (dashboard.get() != activity) return;
        state.putString("dashboard_page", dashboardPage);
        state.putString("casting_question", castingQuestion);
        state.putInt("casting_school", school);
        state.putInt("casting_mode", mode);
        state.putString("draft_first",firstNumber);
        state.putString("draft_second",secondNumber);
        state.putBoolean("draft_add_hour",addHour);
        state.putInt("draft_branch",branchNumber);
        state.putBoolean("meihua_from_home", meihuaFromHome);
    }

    static void handleNavigation(Activity activity, Intent intent) {
        String page = intent == null ? null : intent.getStringExtra(DESTINATION_EXTRA);
        if (page != null) openDestination(activity, page);
    }

    public static boolean onBackPressed(Activity activity) {
        if (dashboard.get() != activity || "home".equals(dashboardPage)) return false;
        if ("meihua".equals(dashboardPage)) leaveMeihua(activity);
        else showHome(activity);
        return true;
    }

    public static void showCastingCenter(Activity activity, String question) {
        castingQuestion = question == null ? "" : question;
        showCasting(activity);
    }

    static void updateMeihuaDraft(Activity activity, String question, int selectedMode) {
        if (dashboard.get() != activity || (!"meihua".equals(dashboardPage) && !"casting".equals(dashboardPage))) return;
        castingQuestion = question;
        mode = selectedMode;
    }

    static void receiveCastingDraft(Activity activity, Intent data) {
        if (dashboard.get() != activity || !"casting".equals(dashboardPage) || data == null) return;
        String updated = data.getStringExtra(CASTING_QUESTION);
        if (updated != null && !updated.equals(castingQuestion)) showCastingCenter(activity, updated);
    }

    static String meihuaReturnLabel() {
        return meihuaFromHome ? "返回首页" : "返回起卦中心";
    }

    static void leaveMeihua(Activity activity) {
        if (meihuaFromHome) showHome(activity);
        else showCasting(activity);
    }

    private static void openMeihua(Activity activity, boolean fromHome) {
        meihuaFromHome = fromHome;
        school=0;
        showCasting(activity);
    }

    static void navigate(Activity activity, String page) {
        if (dashboard.get() == activity) {
            openDestination(activity, page);
        } else {
            Intent intent = new Intent(activity, JianYiActivity.class).putExtra(DESTINATION_EXTRA, page);
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
            activity.startActivity(intent);
        }
    }

    private static void openDestination(Activity activity, String page) {
        switch (page) {
            case "casting":
                showCasting(activity);
                return;
            case "settings":
                showSettings(activity);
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
        LinearLayout masthead = XiangViews.row(activity);
        masthead.addView(Ink.badge(activity,Ink.LEAF,33,21,JianYiUi.WHITE,SEAL),dp(activity,33),dp(activity,33));
        TextView wordmark = Ink.serif(activity, "简易", 26, BOOK_INK);
        if (Build.VERSION.SDK_INT >= 28) wordmark.setAccessibilityHeading(true);
        XiangViews.across(masthead,wordmark,9);
        masthead.addView(Ink.iconButton(activity,Ink.FIND,"搜索课程、卦例与原典",v -> MeihuaReferenceActivity.open(activity)));
        masthead.addView(Ink.iconButton(activity,Ink.SET,"设置",v -> showSettings(activity)));
        root.addView(masthead);
        XiangViews.add(root,new Ink.Deck(activity),10);

        LinearLayout quick = XiangViews.row(activity);
        quick.setGravity(Gravity.TOP);
        shortcut(quick,Ink.DICE,"两数起卦",v -> {
            school = 0;
            mode = 1;
            openMeihua(activity,true);
        });
        shortcut(quick,Ink.EIGHT,"八卦取象",v -> TrigramGalleryActivity.open(activity,TrigramLesson.WATER));
        if (shortcutsNeedTwoRows(activity)) {
            XiangViews.add(root,quick,15);
            quick=XiangViews.row(activity);
        }
        shortcut(quick,Ink.READ,"查六十四卦",v -> openDestination(activity,"library"));
        shortcut(quick,Ink.PEN,"卦例本",v -> NotebookActivity.openList(activity));
        XiangViews.add(root,quick,shortcutsNeedTwoRows(activity) ? 4 : 17);

        XiangViews.add(root,Ink.heading(activity,"图解周易","看图猜卦",v->DiscoverActivity.quiz(activity)),14);
        LinearLayout links=XiangViews.col(activity);
        Ink.block(links); XiangViews.pad(links,13,5);
        links.addView(XiangViews.entry(activity,Xiang.get(4),"山水蒙","山下出泉，怎么想到启蒙？",
            v -> XiangReaderActivity.open(activity,4)));
        links.addView(rule(activity));
        links.addView(XiangViews.entry(activity,Xiang.get(49),"一爻之变","选一爻，看泽火革怎样变卦",
            v -> DiscoverActivity.lab(activity,49)));
        root.addView(links);
        LinearLayout tools=XiangViews.row(activity);
        XiangViews.across(tools,Ink.action(activity,Ink.MAP,"序卦串读",false,v->DiscoverActivity.sequence(activity,0)),0);
        XiangViews.across(tools,Ink.action(activity,Ink.READ,"易学小辞典",false,v->DiscoverActivity.terms(activity)),9);
        XiangViews.add(root,tools,10);
        root.addView(section(activity,"水火换个位置"));
        LinearLayout twins = XiangViews.row(activity);
        twins.setGravity(Gravity.TOP);
        XiangViews.across(twins,XiangViews.tile(activity,Xiang.get(63),"火在下，水渐沸",
            v -> XiangReaderActivity.open(activity,63)),0);
        XiangViews.across(twins,XiangViews.tile(activity,Xiang.get(64),"火在上，水火相离",
            v -> XiangReaderActivity.open(activity,64)),12);
        XiangViews.add(root,twins,8);
        root.addView(section(activity,"研习"));
        root.addView(XiangViews.entry(activity,Xiang.get(35),"进阶资料","象数专题与原典",
            v -> MeihuaReferenceActivity.open(activity)));
        root.addView(XiangViews.entry(activity,Xiang.get(46),"基础习练","八卦、五行与干支",
            v -> FoundationPracticeActivity.open(activity)));
    }

    private static boolean shortcutsNeedTwoRows(Context c) {
        android.content.res.Configuration cfg=c.getResources().getConfiguration();
        return (cfg.screenWidthDp-36)/4f < 65*cfg.fontScale+9;
    }

    private static void shortcut(LinearLayout row,int icon,String label,View.OnClickListener action) {
        Context c = row.getContext();
        boolean compact=shortcutsNeedTwoRows(c);
        LinearLayout column = compact ? XiangViews.row(c) : vertical(c);
        column.setMinimumHeight(dp(c,48));
        if (!compact) column.setGravity(Gravity.CENTER_HORIZONTAL);
        int ink=icon==Ink.EIGHT?XiangViews.COPPER:icon==Ink.PEN?0xff964a41:icon==Ink.READ?0xff36597a:SEAL;
        int bg=icon==Ink.EIGHT?XiangViews.OCHRE:icon==Ink.PEN?0xfff5e4dd:icon==Ink.READ?0xffe3ebf2:XiangViews.TEA;
        int size=compact?36:48;
        column.addView(Ink.badge(c,icon,size,compact?21:25,ink,bg),dp(c,size),dp(c,size));
        TextView title = XiangViews.type(c,label,13,BOOK_INK,true);
        if (compact) {
            title.setGravity(Gravity.CENTER_VERTICAL);
            XiangViews.across(column,title,7);
        } else {
            title.setGravity(Gravity.CENTER);
            XiangViews.add(column,title,7);
        }
        XiangViews.link(column,label,action);
        XiangViews.across(row,column,0);
    }

    private static void showSettings(final Activity activity) {
        dashboardPage = "settings";
        LinearLayout root = dashboardScreen(activity, "home");
        root.addView(title(activity, "设置", 31));
        root.addView(text(activity, "调整阅读字号，管理 AI 解读与动画。", 14, BOOK_MUTED, false));

        root.addView(section(activity, "阅读字号"));
        LinearLayout sizes = horizontal(activity);
        sizes.setPadding(dp(activity, 3), dp(activity, 3), dp(activity, 3), dp(activity, 3));
        sizes.setBackground(JianYiUi.rounded(activity, 0xffe6ede7, 0, 15));
        final int current = JianYiUi.readingSizeIndex(activity);
        for (int index = 0; index < JianYiUi.READING_SIZE_NAMES.length; index++) {
            final int which = index;
            Button choice = compactChoice(activity, JianYiUi.READING_SIZE_NAMES[index], current == index);
            choice.setOnClickListener(v -> {
                if (which == current) return;
                JianYiUi.setReadingSizeIndex(activity, which);
                activity.recreate();
            });
            sizes.addView(choice, new LinearLayout.LayoutParams(0, -2, 1f));
        }
        root.addView(sizes);
        TextView sample = text(activity, "天行健，君子以自强不息。", 17, BOOK_INK, false);
        sample.setTypeface(Typeface.create("serif", Typeface.NORMAL));
        sample.setPadding(dp(activity, 2), dp(activity, 12), 0, dp(activity, 2));
        root.addView(sample);
        root.addView(text(activity, "字号作用于全部页面，包括经文、课程和解读。", 13, BOOK_MUTED, false));

        root.addView(section(activity, "AI 解读"));
        boolean hasKey = AiSettings.hasKey(activity);
        addRow(root, hasKey ? "AI 解读已开启" : "开启 AI 解读",
            hasKey ? "密钥保存在本机，点击更换或清除" : "只需三步：注册、复制密钥、粘贴保存",
            v -> AiReadingActivity.settings(activity));

        root.addView(section(activity, "动画"));
        SharedPreferences preferences = activity.getSharedPreferences("guest_visual_settings_v1", Context.MODE_PRIVATE);
        boolean animations = preferences.getBoolean("animations_enabled", true);
        addRow(root, animations ? "动效已开启" : "动效已关闭", animations ? "点击关闭页面淡入等动效" : "点击开启页面淡入等动效", v -> {
            preferences.edit().putBoolean("animations_enabled", !animations).apply();
            showSettings(activity);
        });
    }

    private static void showCasting(Activity activity) {
        dashboardPage = "casting";
        LinearLayout root = dashboardScreen(activity, "casting");
        root.setFocusableInTouchMode(true);
        root.addView(Ink.heading(activity,"起卦","易学小辞典",v->DiscoverActivity.terms(activity)));


        LinearLayout schools = horizontal(activity);
        schools.setPadding(dp(activity, 3), dp(activity, 3), dp(activity, 3), dp(activity, 3));
        schools.setBackground(JianYiUi.rounded(activity, 0xffe6ede7, 0, 15));
        LinearLayout.LayoutParams schoolBox = new LinearLayout.LayoutParams(-1, -2);
        schoolBox.topMargin = dp(activity, 13);
        root.addView(schools, schoolBox);
        Button[] schoolButtons = new Button[SCHOOLS.length];

        LinearLayout host=vertical(activity), other=vertical(activity);
        root.addView(host); root.addView(other);
        StudyModules.embedMeihua(activity,host,(ScrollView)root.getParent(),castingQuestion,MODES[mode],
                firstNumber,secondNumber,addHour,branchNumber);
        LinearLayout example=Ink.item(activity,Ink.SOUND,"听声起卦","试试古书中的雪夜叩门",v->StoryActivity.open(activity,2));
        XiangViews.add(root,example,12);
        Runnable refresh = () -> {
            example.setVisibility(school==0?View.VISIBLE:View.GONE);
            host.setVisibility(school==0?View.VISIBLE:View.GONE);
            other.removeAllViews();
            other.setVisibility(school==0?View.GONE:View.VISIBLE);
            for(int i=0;i<schoolButtons.length;i++)styleChoice(schoolButtons[i],i==school);
            if(school==0)return;
            boolean coins=school==1;
            int n=coins?35:1;
            XiangViews.add(other,XiangViews.entry(activity,Xiang.get(n),coins?"从初爻往上读":"十八变，成六爻",
                    coins?"下三爻是地，上三爻是日，合为晋":"示例是六个阳爻，合为乾",
                    v->XiangReaderActivity.open(activity,n)),18);
            XiangViews.add(other,text(activity,coins?"投掷三枚铜钱，或手动录入每一爻。":"从四十九策开始，看分二、挂一、揲四、归奇。",16,BOOK_MUTED,false),16);
            if(!castingQuestion.isEmpty())XiangViews.add(other,text(activity,"已保留所问，进入后可以修改。",14,BOOK_MUTED,false),4);
            XiangViews.add(other,action(activity,coins?"进入六爻排盘":"进入大衍筮法",true,v->{
                Intent intent=new Intent(activity,coins?LiuYaoActivity.class:DayanActivity.class);
                intent.putExtra(CASTING_QUESTION,castingQuestion);
                activity.startActivityForResult(intent,CASTING_REQUEST);
            }),16);
            addRow(other,"卦例本","回看已保存的排盘",v->NotebookActivity.openList(activity));
        };
        for(int i=0;i<SCHOOLS.length;i++){
            final int which=i;
            Button choice=compactChoice(activity,SCHOOLS[i],school==i);
            schoolButtons[i]=choice;
            schools.addView(choice,new LinearLayout.LayoutParams(0,-2,1f));
            choice.setOnClickListener(v->{
                if(which==school)return;
                InputMethodManager keyboard=(InputMethodManager)activity.getSystemService(Context.INPUT_METHOD_SERVICE);
                if(keyboard!=null)keyboard.hideSoftInputFromWindow(root.getWindowToken(),0);
                root.requestFocus();
                school=which;
                refresh.run();
                JianYiUi.enter(which==0?host:other);
            });
        }
        refresh.run();
        root.requestFocus();
    }

    private static LinearLayout dashboardScreen(Activity activity, String selected) {
        LinearLayout frame = vertical(activity);
        frame.setBackgroundColor(PAPER);
        frame.setFitsSystemWindows(true);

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
            tab.setMinimumHeight(dp(activity, 63));
            tab.setClickable(true);
            tab.setFocusable(true);
            tab.setSelected(active);
            tab.setContentDescription(TAB_NAMES[i]);
            tab.setBackground(ripple());
            int ink = active ? NAV_ACTIVE : BOOK_MUTED;
            View icon = new Ink.Icon(activity, i, ink);
            icon.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            android.widget.FrameLayout spot = new android.widget.FrameLayout(activity);
            if (active) spot.setBackground(JianYiUi.rounded(activity,XiangViews.TEA,0,16));
            spot.addView(icon,new android.widget.FrameLayout.LayoutParams(dp(activity,20),dp(activity,20),Gravity.CENTER));
            tab.addView(spot,dp(activity,48),dp(activity,30));
            TextView caption = text(activity, TAB_NAMES[i], 12, ink, active);
            caption.setGravity(Gravity.CENTER);
            caption.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            tab.addView(caption);
            tab.setOnClickListener(v -> {
                if (!active) navigate(activity, page);
            });
            bar.addView(tab, new LinearLayout.LayoutParams(0, -2, 1f));
        }
        container.addView(bar);
        return container;
    }

    private static void addRow(LinearLayout root, String name, String detail, View.OnClickListener action) {
        Context context = root.getContext();
        root.addView(JianYiUi.listRow(context, name, detail, action));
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
        button.setTextColor(active ? 0xffffffff : BOOK_INK);
        button.setBackground(new RippleDrawable(ColorStateList.valueOf(0x18175a4d),
            JianYiUi.rounded(button.getContext(), active ? SEAL : 0xffffffff,
                active ? SEAL : PAPER_LINE, 12f), null));
    }

    private static RippleDrawable ripple() {
        return new RippleDrawable(ColorStateList.valueOf(0x19175a4d), null, new ColorDrawable(0xffffffff));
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
}
