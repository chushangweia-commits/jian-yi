package com.jianyi.yixue.app;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.animation.DecelerateInterpolator;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

/** Offline picture lessons; the only network links are explicit choices in the reading list. */
public final class TrigramGalleryActivity extends Activity {
    private static final int PAPER = 0xfffaf8f2, INK = 0xff202a25, MUTED = 0xff536257;
    private static final int JADE = 0xff26554c, CLAY = 0xff80573b, AMBER = 0xffac501e;
    private static final int SOFT = 0xffeaece3, LINE = 0xffd7dbd0;
    private static final int ALL_LINES = -1;
    private TrigramLesson lesson;
    private int line = ALL_LINES;
    private boolean rotated, bamboo;
    private ScrollView scroll;
    private TextView title, instruction, headline, explanation, property;
    private Button changeView, next;
    private final Button[] stepButtons = new Button[4];
    private LinearLayout steps;
    private Diagram diagram;
    private Scene scene;

    static void open(Activity activity, int id) {
        activity.startActivity(new Intent(activity, TrigramGalleryActivity.class).putExtra("trigram", id));
    }

    @Override protected void attachBaseContext(Context base) {
        super.attachBaseContext(JianYiUi.withReadingScale(base));
    }

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        int id = state == null ? getIntent().getIntExtra("trigram", TrigramLesson.WATER) : state.getInt("trigram");
        lesson = TrigramLesson.forId(id);
        if (state != null) {
            line = Math.min(2, Math.max(ALL_LINES, state.getInt("line", ALL_LINES)));
            rotated = lesson.id == TrigramLesson.FIRE && state.getBoolean("rotated");
            bamboo = lesson.id == TrigramLesson.WIND && state.getBoolean("bamboo");
        }
        buildPage();
        refresh(false);
        if (state != null) {
            final int y = state.getInt("position");
            scroll.post(() -> scroll.scrollTo(0, y));
        }
    }

    @Override protected void onSaveInstanceState(Bundle state) {
        super.onSaveInstanceState(state);
        state.putInt("trigram", lesson.id);
        state.putInt("line", line);
        state.putBoolean("rotated", rotated);
        state.putBoolean("bamboo", bamboo);
        state.putInt("position", scroll.getScrollY());
    }

    static View homeFeature(Activity a) {
        AspectFrame frame = new AspectFrame(a, 1.90f);
        roundFrame(frame, 15);
        ImageView art = new ImageView(a);
        art.setScaleType(ImageView.ScaleType.CENTER_CROP);
        art.setImageResource(imageId(a, "kan"));
        frame.addView(art, fill());
        View shade = new View(a);
        shade.setBackground(new GradientDrawable(GradientDrawable.Orientation.BOTTOM_TOP,
                new int[] {0xdb162a23, 0x36212c24, 0x00000000}));
        frame.addView(shade, fill());
        LinearLayout words = column(a);
        words.setPadding(dp(a, 18), dp(a, 6), dp(a, 18), dp(a, 14));
        words.addView(label(a, "八卦取象", 29, 0xffffffff, true));
        words.addView(label(a, "从坎为水开始  →", 15, 0xfffaf9ed, false));
        frame.addView(words, new FrameLayout.LayoutParams(-1, -2, Gravity.BOTTOM));
        for (int i = 0; i < frame.getChildCount(); i++)
            frame.getChildAt(i).setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
        frame.setContentDescription("打开八卦取象");
        frame.setFocusable(true);
        frame.setForeground(new RippleDrawable(ColorStateList.valueOf(0x36ffffff), null, null));
        frame.setOnClickListener(v -> open(a, TrigramLesson.WATER));
        return frame;
    }

    private void buildPage() {
        LinearLayout frame = column(this);
        frame.setFitsSystemWindows(true);
        frame.setBackgroundColor(PAPER);
        LinearLayout bar = new LinearLayout(this);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setPadding(dp(this, 10), dp(this, 2), dp(this, 10), dp(this, 2));
        bar.addView(control("返回", v -> finish()));
        TextView name = label(this, "八卦取象", 17, INK, true);
        name.setGravity(Gravity.CENTER);
        bar.addView(name, new LinearLayout.LayoutParams(0, -2, 1));
        bar.addView(control("选卦", v -> chooseLesson()));
        frame.addView(bar);
        frame.addView(rule());
        scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setVerticalScrollBarEnabled(false);
        frame.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));
        LinearLayout page = column(this);
        page.setPadding(dp(this, 20), dp(this, 12), dp(this, 20), dp(this, 20));
        scroll.addView(page);

        LinearLayout heading = new LinearLayout(this);
        heading.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout book = column(this);
        title = label(this, "", 34, INK, true);
        if (Build.VERSION.SDK_INT >= 28) title.setAccessibilityHeading(true);
        book.addView(title);
        instruction = label(this, "", 15, MUTED, false);
        book.addView(instruction);
        heading.addView(book, new LinearLayout.LayoutParams(0, -2, 1));
        diagram = new Diagram(this);
        heading.addView(diagram, new LinearLayout.LayoutParams(dp(this, 64), dp(this, 64)));
        page.addView(heading);
        scene = new Scene(this);
        page.addView(scene, below(14));
        steps = new LinearLayout(this);
        steps.setPadding(dp(this, 3), dp(this, 3), dp(this, 3), dp(this, 3));
        steps.setBackground(JianYiUi.rounded(this, SOFT, 0, 12));
        String[] labels = {"全景", "初爻", "中爻", "上爻"};
        for (int i = 0; i < labels.length; i++) {
            final int step = i - 1;
            Button b = control(labels[i], v -> {
                line = step;
                if (lesson.id == TrigramLesson.FIRE && step != ALL_LINES) rotated = true;
                refresh(true);
            });
            steps.addView(b, new LinearLayout.LayoutParams(0, -2, 1));
            stepButtons[i] = b;
        }
        page.addView(steps, below(12));
        headline = label(this, "", 21, INK, true);
        page.addView(headline, below(18));
        explanation = label(this, "", 16, MUTED, false);
        explanation.setLineSpacing(dp(this, 3), 1.03f);
        explanation.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        page.addView(explanation, below(5));
        changeView = control("", v -> changePerspective());
        page.addView(changeView, below(13));
        property=label(this,"",15,JADE,true);
        property.setGravity(Gravity.CENTER_VERTICAL);property.setMinHeight(dp(this,48));
        XiangViews.link(property,null,v->DiscoverActivity.term(this,7+lesson.id));
        page.addView(property,below(7));
        page.addView(rule(), below(21, 1));
        LinearLayout footer = new LinearLayout(this);
        footer.setGravity(Gravity.CENTER_VERTICAL);
        Button source = control("图解来源", v -> showSources());
        footer.addView(source);
        View space = new View(this);
        footer.addView(space, new LinearLayout.LayoutParams(0, 1, 1));
        next = control("", v -> showLesson(lesson.id % 8 + 1));
        footer.addView(next);
        page.addView(footer, below(4));
        setContentView(frame);
        JianYiUi.applySystemBars(this);
        getWindow().setStatusBarColor(PAPER);
        getWindow().setNavigationBarColor(PAPER);
    }

    private void chooseLesson() {
        String[] titles = new String[8];
        for (int i = 0; i < titles.length; i++) titles[i] = TrigramLesson.forId(i + 1).title();
        AlertDialog dialog = JianYiUi.dialogBuilder(this).setTitle("选择卦象")
            .setSingleChoiceItems(titles, lesson.id - 1, (d, index) -> {
                d.dismiss();
                if (lesson.id != index + 1) showLesson(index + 1);
            }).setNegativeButton("关闭", null).create();
        JianYiUi.showDialog(this, dialog);
    }

    private void showLesson(int id) {
        lesson = TrigramLesson.forId(id);
        line = ALL_LINES;
        rotated = false;
        bamboo = false;
        refresh(true);
        scroll.scrollTo(0, 0);
    }

    private void changePerspective() {
        switch (lesson.id) {
            case TrigramLesson.WATER: showLesson(TrigramLesson.LAKE); return;
            case TrigramLesson.LAKE: showLesson(TrigramLesson.WATER); return;
            case TrigramLesson.FIRE: rotated = !rotated; break;
            case TrigramLesson.WIND: bamboo = !bamboo; break;
            default: return;
        }
        line = ALL_LINES;
        refresh(true);
    }

    private void refresh(boolean animate) {
        int accent = lesson.id == TrigramLesson.FIRE ? AMBER : JADE;
        title.setText(lesson.title());
        instruction.setText(bamboo ? "沿竹节看长直" : lesson.phrase);
        diagram.show(lesson, line, accent, rotated, animate);
        String heading = lesson.view;
        String body = lesson.description;
        if (bamboo) {
            heading = "同是巽，这次取长直";
            body = "从一节看到下一节，竹干细长，方向清楚。试着伸直一根手指，再比较它和竹干共有的轮廓。";
        } else if (line != ALL_LINES) {
            TrigramLesson.Observation observation = lesson.lines[line];
            heading = TrigramLesson.POSITIONS[line] + "取" + lesson.polarity(line) + " · " + observation.name;
            body = observation.detail;
        } else if (rotated) {
            heading = "从左到右，焰、芯、焰";
            body = "初爻转到左侧，上爻转到右侧。两道阳爻取外焰，中间的阴爻对应烛芯。点下方的爻，找一找它在图里的位置。";
        }
        headline.setText(heading);
        explanation.setText(body);
        property.setText("《说卦》卦德   ·   "+MeihuaEngine.trigramName(lesson.id)+"为"+BookPaths.NATURE[lesson.id]+"     ›");
        property.setTextColor(accent);
        steps.setVisibility(bamboo ? View.GONE : View.VISIBLE);
        for (int i = 0; i < stepButtons.length; i++) {
            Button b = stepButtons[i];
            boolean selected = i - 1 == line;
            b.setSelected(selected);
            styleControl(b, selected ? accent : 0, selected ? 0xffffffff : INK, 9);
        }
        scene.show(lesson, line, bamboo, rotated, animate);
        String action = null;
        switch (lesson.id) {
            case TrigramLesson.WATER: action = "对照兑为泽"; break;
            case TrigramLesson.LAKE: action = "对照坎为水"; break;
            case TrigramLesson.FIRE: action = rotated ? "回到正向卦形" : "把卦形转九十度"; break;
            case TrigramLesson.WIND: action = bamboo ? "回到草叶看风" : "换个物象看竹干"; break;
            default: break;
        }
        changeView.setVisibility(action == null ? View.GONE : View.VISIBLE);
        if (action != null) {
            changeView.setText(action);
            styleControl(changeView, SOFT, accent, 10);
        }
        next.setText("下一卦 · " + MeihuaEngine.trigramName(lesson.id % 8 + 1) + "  ›");
    }

    private void showSources() {
        String[] choices = {"《说卦传》第十一章 · 离线阅读", "易学徐老师 · 八卦与自然物象",
            "易学徐老师 · 两仪、四象与八卦", "易学徐老师 · 巽与长直之物"};
        LinearLayout list = column(this);
        int pad = dp(this, 20);
        list.setPadding(pad, dp(this, 4), pad, dp(this, 8));
        list.addView(label(this, "三爻与八种自然物象的对应见《说卦传》。本页的日常观察参考易学徐老师的记忆方法，插图与互动由简易重新制作。", 15, MUTED, false));
        ScrollView sourceScroll = new ScrollView(this);
        sourceScroll.addView(list);
        final AlertDialog dialog = JianYiUi.dialogBuilder(this).setTitle("图解来源")
                .setView(sourceScroll).setNegativeButton("关闭", null).create();
        for (int i = 0; i < choices.length; i++) {
            final int which = i;
            Button link = control(choices[i], v -> {
                dialog.dismiss();
                if (which == 0) MeihuaReferenceActivity.openFullTextSection(this, "SHUOGUA", 10);
                else openSource(which == 1 ? TrigramLesson.ARTICLE : which == 2
                        ? TrigramLesson.LAYERS_VIDEO : TrigramLesson.SHAPE_VIDEO);
            });
            link.setGravity(Gravity.START | Gravity.CENTER_VERTICAL);
            list.addView(link);
        }
        JianYiUi.showDialog(this, dialog);
    }

    private void openSource(String url) {
        try { startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url))); }
        catch (ActivityNotFoundException e) { Toast.makeText(this, "请安装浏览器后打开 B 站原作。", Toast.LENGTH_LONG).show(); }
    }

    private Button control(String text, View.OnClickListener listener) {
        Button b = new Button(this);
        b.setText(text);
        b.setTextSize(15);
        b.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        b.setAllCaps(false);
        b.setMinWidth(0);
        b.setMinimumWidth(0);
        b.setMinimumHeight(dp(this, 48));
        b.setMinHeight(dp(this, 48));
        b.setPadding(dp(this, 9), dp(this, 6), dp(this, 9), dp(this, 6));
        b.setStateListAnimator(null);
        styleControl(b, 0, JADE, 8);
        b.setOnClickListener(listener);
        return b;
    }

    private static void styleControl(Button b, int fillColor, int ink, int radius) {
        b.setTextColor(ink);
        b.setBackground(new RippleDrawable(ColorStateList.valueOf(0x273e6a5b),
            JianYiUi.rounded(b.getContext(), fillColor, 0, radius), null));
    }

    private View rule() {
        View view = new View(this);
        view.setBackgroundColor(LINE);
        view.setLayoutParams(new LinearLayout.LayoutParams(-1, dp(this, 1)));
        return view;
    }

    private LinearLayout.LayoutParams below(int top) { return below(top, -2); }
    private LinearLayout.LayoutParams below(int top, int height) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, height < 0 ? height : dp(this, height));
        p.topMargin = dp(this, top);
        return p;
    }
    private static int dp(Context c, int n) { return JianYiUi.dp(c, n); }
    private static int imageId(Context c, String art) {
        return c.getResources().getIdentifier("trigram_" + art, "drawable", c.getPackageName());
    }
    private static LinearLayout column(Context c) {
        LinearLayout v = new LinearLayout(c);
        v.setOrientation(LinearLayout.VERTICAL);
        return v;
    }
    private static TextView label(Context c, String text, int size, int color, boolean strong) {
        TextView v = new TextView(c);
        v.setText(text);
        v.setTextSize(size);
        v.setTextColor(color);
        v.setTypeface(Typeface.create(strong ? "sans-serif-medium" : "sans-serif", Typeface.NORMAL));
        return v;
    }
    private static FrameLayout.LayoutParams fill() { return new FrameLayout.LayoutParams(-1, -1); }
    private static void roundFrame(View v, int radius) {
        v.setBackground(JianYiUi.rounded(v.getContext(), SOFT, 0, radius));
        v.setClipToOutline(true);
    }

    private static class AspectFrame extends FrameLayout {
        private final float ratio;
        AspectFrame(Context c, float ratio) { super(c); this.ratio = ratio; }
        @Override protected void onMeasure(int ws, int hs) {
            super.onMeasure(ws, MeasureSpec.makeMeasureSpec(Math.round(MeasureSpec.getSize(ws) / ratio), MeasureSpec.EXACTLY));
        }
    }

    private static final class Scene extends AspectFrame {
        private final ImageView image;
        private final Marks marks;
        private String art;
        Scene(Context c) {
            super(c, 1.5f);
            roundFrame(this, 12);
            image = new ImageView(c);
            image.setScaleType(ImageView.ScaleType.FIT_CENTER);
            image.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            marks = new Marks(c);
            marks.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            addView(image, fill());
            addView(marks, fill());
            setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_YES);
        }
        void show(TrigramLesson item, int selected, boolean bamboo, boolean rotated, boolean animate) {
            String wanted = bamboo ? "xun_wood" : item.art;
            if (!wanted.equals(art)) {
                art = wanted;
                image.setImageResource(imageId(getContext(), art));
                if (animate) JianYiUi.enter(image);
            }
            marks.lesson = item;
            marks.line = selected;
            marks.showAll = item.id == TrigramLesson.FIRE && rotated && selected == ALL_LINES;
            marks.invalidate();
            String summary = bamboo ? "竹节相连的直竹干" : item.view;
            if (selected != ALL_LINES) summary += "，图上标出" + item.lines[selected].name;
            setContentDescription(summary);
        }
    }

    private static final class Marks extends View {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private TrigramLesson lesson;
        private int line;
        private boolean showAll;
        Marks(Context c) { super(c); }
        @Override protected void onDraw(Canvas canvas) {
            if (lesson == null || (line == ALL_LINES && !showAll)) return;
            for (int i = 0; i < 3; i++) {
                if (i != line && !showAll) continue;
                TrigramLesson.Observation o = lesson.lines[i];
                float x = getWidth() * o.x, y = getHeight() * o.y;
                float radius = dp(getContext(), showAll ? 4 : 8);
                paint.setStyle(Paint.Style.FILL);
                paint.setColor(0xb32c3027);
                canvas.drawCircle(x, y, radius + dp(getContext(), 1), paint);
                paint.setColor(0xffffffff);
                canvas.drawCircle(x, y, radius, paint);
                paint.setColor("阴".equals(lesson.polarity(i)) ? CLAY : lesson.id == TrigramLesson.FIRE ? AMBER : JADE);
                canvas.drawCircle(x, y, radius * .52f, paint);
            }
        }
    }

    private static final class Diagram extends View {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private int[] bits = {0, 1, 0};
        private int selected = ALL_LINES, accent = JADE;
        Diagram(Context c) { super(c); }
        void show(TrigramLesson item, int line, int tone, boolean rotated, boolean animate) {
            bits = MeihuaEngine.trigramBits(item.id);
            selected = line;
            accent = tone;
            float angle = rotated ? 90f : 0f;
            animate().cancel();
            if (animate && JianYiUi.animationsEnabled(getContext())) {
                animate().rotation(angle).setDuration(220).setInterpolator(new DecelerateInterpolator()).start();
            } else setRotation(angle);
            StringBuilder spoken = new StringBuilder(item.title());
            for (int i = 0; i < 3 && (line == ALL_LINES || i <= line); i++)
                spoken.append("，").append(TrigramLesson.POSITIONS[i]).append(item.polarity(i));
            if (rotated) spoken.append("，从左向右读");
            setContentDescription(spoken.toString());
            invalidate();
        }
        @Override protected void onDraw(Canvas c) {
            float s = Math.min(getWidth(), getHeight());
            float left = (getWidth() - s * .76f) / 2f, right = getWidth() - left;
            float mid = getWidth() / 2f, gap = s * .07f;
            for (int i = 0; i < 3; i++) {
                if (selected != ALL_LINES && i > selected) continue;
                float y = getHeight() / 2f + (1 - i) * s * .187f;
                float half = s * .043f;
                paint.setColor(bits[i] == 1 ? accent : CLAY);
                if (bits[i] == 1) c.drawRect(left, y - half, right, y + half, paint);
                else {
                    c.drawRect(left, y - half, mid - gap, y + half, paint);
                    c.drawRect(mid + gap, y - half, right, y + half, paint);
                }
            }
        }
    }
}
