package com.jianyi.yixue.app;

import android.app.Activity;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.Bundle;
import android.text.InputFilter;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import org.json.JSONArray;
import org.json.JSONObject;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.util.HashSet;

/** Local courses and worked cases. Course completion is always an explicit learner action. */
public final class LearningActivity extends Activity {
    @Override protected void attachBaseContext(android.content.Context base) { super.attachBaseContext(JianYiUi.withReadingScale(base)); }
    private static final int READING_PAPER = 0xffffffff;
    private static final int READING_LINE = JianYiUi.PAPER_LINE;
    private static final int VERMILION = JianYiUi.SEAL;
    public static final String EXTRA_PAGE = "page";
    public static final String EXTRA_ITEM_ID = "item_id";
    private static final String EXTRA_REVEAL = "reveal";
    private static final String EXTRA_RETURN_LABEL = "return_label";
    private static final String PREFS = "guest_meihua_learning_v1";
    private static final int MAX_ASSET_BYTES = 1024 * 1024;
    private JSONObject curriculum;
    private JSONArray lessons, cases, sources, liuyaoUnits;
    private SharedPreferences preferences;
    private ScrollView scroll;
    private LinearLayout content;
    private String page = "index", itemId = "", indexTab = "lessons";
    private String backLesson = "";
    private String caseShelf = "practice";
    private EditText caseThought;
    private Button completedButton;
    private View lessonQuiz;
    private boolean caseRevealed;
    private boolean changingPage;
    private boolean returnToCaller;
    private String callerReturnLabel = "返回上一页";
    private String renderedLearningState = "";
    private Bundle listOffsets=new Bundle();
    private String listKey(){
        return "liuyao".equals(page)?"liuyao":indexTab+("cases".equals(indexTab)?caseShelf:"");
    }
    private void resumeList(){
        int y=listOffsets.getInt(listKey(),0);
        if(y>0)restoreScroll(y);
    }

    public static void openLessonFromOriginal(Activity activity, String id) {
        activity.startActivity(new Intent(activity, LearningActivity.class).putExtra(EXTRA_PAGE, "lesson")
            .putExtra(EXTRA_ITEM_ID, id).putExtra(EXTRA_RETURN_LABEL, "返回原典"));
    }

    public static void openCaseFromOriginal(Activity activity, String id) {
        activity.startActivity(new Intent(activity, LearningActivity.class).putExtra(EXTRA_PAGE, "case")
            .putExtra(EXTRA_ITEM_ID, id).putExtra(EXTRA_REVEAL, true).putExtra(EXTRA_RETURN_LABEL, "返回原典"));
    }

    static void fromGuide(Activity a,String id){
        a.startActivity(new Intent(a,LearningActivity.class).putExtra(EXTRA_PAGE,id.startsWith("L")?"lesson":"case")
                .putExtra(EXTRA_ITEM_ID,id).putExtra(EXTRA_REVEAL,true).putExtra(EXTRA_RETURN_LABEL,"返回上一页"));
    }

    public static void openCaseLibrary(Activity activity) {
        activity.startActivity(new Intent(activity, LearningActivity.class).putExtra(EXTRA_PAGE, "cases"));
    }

    @Override public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        preferences = getSharedPreferences(PREFS, MODE_PRIVATE);
        JianYiUi.applySystemBars(this);
        try {
            curriculum = readAsset("meihua-learning.json");
            lessons = curriculum.getJSONArray("lessons");
            cases = curriculum.getJSONArray("cases");
            sources = curriculum.optJSONArray("sources");
            validateSources();
            validateRecords(lessons, false);
            validateRecords(cases, true);
        } catch (Exception error) {
            errorPage();
            return;
        }
        String requestedPage = getIntent().getStringExtra(EXTRA_PAGE);
        String requestedId = getIntent().getStringExtra(EXTRA_ITEM_ID);
        returnToCaller = "lesson".equals(requestedPage) || "case".equals(requestedPage);
        callerReturnLabel = getIntent().getStringExtra(EXTRA_RETURN_LABEL);
        if (callerReturnLabel == null || callerReturnLabel.length() > 20) callerReturnLabel = "返回上一页";
        int restoreScroll = -1;
        if (savedInstanceState != null) {
            if(savedInstanceState.getBundle("list_offsets")!=null)listOffsets=savedInstanceState.getBundle("list_offsets");
            returnToCaller = savedInstanceState.getBoolean("return_to_caller", returnToCaller);
            callerReturnLabel = savedInstanceState.getString("caller_return_label", callerReturnLabel);
            requestedPage = savedInstanceState.getString("page", "index");
            requestedId = savedInstanceState.getString("item_id", "");
            indexTab = savedInstanceState.getString("index_tab", "lessons");
            caseShelf = savedInstanceState.getString("case_shelf", "practice");
            backLesson = savedInstanceState.getString("back_lesson", "");
            caseRevealed = savedInstanceState.getBoolean("case_revealed", false);
            restoreScroll = savedInstanceState.getInt("scroll_y", 0);
        }
        if ("lesson".equals(requestedPage) && find(lessons, requestedId) != null) {
            showLesson(requestedId);
        } else if ("case".equals(requestedPage) && find(cases, requestedId) != null) {
            showCase(requestedId, savedInstanceState != null ? caseRevealed : getIntent().getBooleanExtra(EXTRA_REVEAL, false));
        } else if ("liu_lesson".equals(requestedPage)) {
            showLiuyaoLesson(requestedId);
        } else if ("liuyao".equals(requestedPage)) {
            showLiuyaoStudy();
        } else {
            if ("cases".equals(requestedPage)) indexTab = "cases";
            else if ("study".equals(requestedPage)) indexTab = "study";
            showIndex();
        }
        if (restoreScroll >= 0) restoreScroll(restoreScroll);
    }

    @Override protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        if (lessons == null || cases == null) return;
        savePosition();
        backLesson = "";
        String id = intent.getStringExtra(EXTRA_ITEM_ID);
        returnToCaller = "lesson".equals(intent.getStringExtra(EXTRA_PAGE)) || "case".equals(intent.getStringExtra(EXTRA_PAGE));
        callerReturnLabel = intent.getStringExtra(EXTRA_RETURN_LABEL);
        if (callerReturnLabel == null || callerReturnLabel.length() > 20) callerReturnLabel = "返回上一页";
        if ("lesson".equals(intent.getStringExtra(EXTRA_PAGE)) && find(lessons, id) != null)
            showLesson(id);
        else if ("case".equals(intent.getStringExtra(EXTRA_PAGE)) && find(cases, id) != null)
            showCase(id, intent.getBooleanExtra(EXTRA_REVEAL, false));
        else if ("liuyao".equals(intent.getStringExtra(EXTRA_PAGE))) showLiuyaoStudy();
        else {
            if ("cases".equals(intent.getStringExtra(EXTRA_PAGE))) indexTab = "cases";
            else if ("study".equals(intent.getStringExtra(EXTRA_PAGE))) indexTab = "study";
            showIndex();
        }
    }

    @Override protected void onPause() {
        savePosition();
        super.onPause();
    }

    @Override protected void onResume() {
        super.onResume();
        if (lessons == null || preferences == null || scroll == null || renderedLearningState.length() == 0
            || !("lesson".equals(page) || "index".equals(page))
            || renderedLearningState.equals(learningState())) return;
        int position = scroll.getScrollY();
        savePosition();
        if ("lesson".equals(page)) showLesson(itemId); else showIndex();
        restoreScroll(position);
    }

    private String learningState() {
        StringBuilder state = new StringBuilder(preferences.getString("last_lesson", ""));
        for (int i = 0; i < lessons.length(); i++) {
            String id = lessons.optJSONObject(i).optString("id");
            state.append('|').append(id).append(':').append(preferences.getBoolean("complete_" + id, false))
                .append(':').append(preferences.getInt("answer_" + id, -1));
        }
        return state.toString();
    }

    @Override protected void onSaveInstanceState(Bundle out) {
        savePosition();
        out.putBundle("list_offsets",listOffsets);
        out.putString("page", page);
        out.putString("item_id", itemId);
        out.putString("index_tab", indexTab);
        out.putString("back_lesson", backLesson);
        out.putString("case_shelf", caseShelf);
        out.putBoolean("case_revealed", caseRevealed);
        out.putBoolean("return_to_caller", returnToCaller);
        out.putString("caller_return_label", callerReturnLabel);
        out.putInt("scroll_y", scroll == null ? 0 : scroll.getScrollY());
        super.onSaveInstanceState(out);
    }

    @Override public void onBackPressed() {
        if ("liu_lesson".equals(page)) {
            showLiuyaoStudy();
        } else if ("liuyao".equals(page)) {
            backFromLiuyaoIndex();
        } else if ("case".equals(page) && backLesson.length() != 0) {
            String previous = backLesson;
            savePosition();
            backLesson = "";
            showLesson(previous);
        } else if (returnToCaller) {
            savePosition(); finish();
        } else if (!"index".equals(page) && lessons != null) {
            savePosition();
            showIndex();
        } else if ("study".equals(indexTab)) {
            savePosition();indexTab = "lessons";
            showIndex();
        } else finish();
    }

    private JSONObject readAsset(String file) throws Exception {
        InputStream stream = getAssets().open("appdata/" + file);
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try {
            byte[] buffer = new byte[4096];
            int count;
            while ((count = stream.read(buffer)) != -1) {
                if (bytes.size() + count > MAX_ASSET_BYTES) throw new IllegalArgumentException("asset too large");
                bytes.write(buffer, 0, count);
            }
        } finally { stream.close(); }
        return new JSONObject(new String(bytes.toByteArray(), "UTF-8"));
    }

    private void validateRecords(JSONArray records, boolean workedCases) throws Exception {
        if (records.length() == 0 || records.length() > 200) throw new IllegalArgumentException("empty curriculum");
        HashSet<String> ids = new HashSet<String>();
        for (int i = 0; i < records.length(); i++) {
            JSONObject record = records.getJSONObject(i);
            String id = record.getString("id");
            if (!id.matches("[A-Za-z0-9_-]{1,64}") || !ids.add(id)
                || record.getString("title").trim().length() == 0)
                throw new IllegalArgumentException("invalid record");
            JSONArray sourceIds = record.getJSONArray("source_ids");
            if (sourceIds.length() == 0) throw new IllegalArgumentException("missing sources");
            for (int j = 0; j < sourceIds.length(); j++)
                if (find(sources, sourceIds.getString(j)) == null) throw new IllegalArgumentException("unknown source");
            JSONArray sections = record.getJSONArray(workedCases ? "steps" : "sections");
            if (sections.length() == 0 || sections.length() > 40) throw new IllegalArgumentException("invalid sections");
            for (int j = 0; j < sections.length(); j++) {
                JSONObject section = sections.getJSONObject(j);
                if (section.optString("title").length() == 0 || prose(section.opt("paragraphs")).length() == 0)
                    throw new IllegalArgumentException("empty section");
            }
            if (!workedCases) {
                validateOriginalLinks(record);
                JSONObject quiz = record.getJSONObject("quiz");
                JSONArray options = quiz.getJSONArray("options");
                int answer = quiz.getInt("answer_index");
                if (quiz.optString("question").length() == 0 || options.length() < 2 || options.length() > 6
                    || answer < 0 || answer >= options.length() || quiz.optString("explanation").length() == 0)
                    throw new IllegalArgumentException("invalid quiz");
            } else {
                JSONObject computed = record.optJSONObject("computed");
                if (computed != null) validateComputed(computed);
            }
        }
    }

    private void validateOriginalLinks(JSONObject lesson) throws Exception {
        JSONArray links = lesson.optJSONArray("original_links");
        if (links == null) return;
        if (links.length() > 4) throw new IllegalArgumentException("too many original links");
        for (int i = 0; i < links.length(); i++) {
            JSONObject link = links.getJSONObject(i);
            String bookId = link.getString("book_id");
            if (!bookId.matches("[A-Z0-9_]{1,40}")) throw new IllegalArgumentException("invalid original book");
            InputStream stream = getAssets().open("appdata/classic-fulltext-" + bookId + ".json");
            ByteArrayOutputStream bytes = new ByteArrayOutputStream();
            try {
                byte[] buffer = new byte[4096]; int count;
                while ((count = stream.read(buffer)) != -1) {
                    if (bytes.size() + count > MAX_ASSET_BYTES) throw new IllegalArgumentException("original too large");
                    bytes.write(buffer, 0, count);
                }
            } finally { stream.close(); }
            JSONArray chapters = new JSONObject(new String(bytes.toByteArray(), "UTF-8")).getJSONArray("sections");
            int section = link.getInt("section");
            if (section < 0 || section >= chapters.length()
                || !link.getString("title").equals(chapters.getJSONObject(section).getString("title")))
                throw new IllegalArgumentException("original link mismatch");
        }
    }

    private void validateSources() throws Exception {
        if (sources == null || sources.length() == 0 || sources.length() > 200)
            throw new IllegalArgumentException("missing sources");
        HashSet<String> ids = new HashSet<String>();
        for (int i = 0; i < sources.length(); i++) {
            JSONObject source = sources.getJSONObject(i);
            String id = source.getString("id");
            String url = source.optString("url");
            Uri uri = Uri.parse(url);
            boolean validUrl = source.optBoolean("local", false) && url.length() == 0
                || "https".equals(uri.getScheme()) && uri.getHost() != null && uri.getUserInfo() == null;
            if (!id.matches("[A-Za-z0-9_-]{1,64}") || !ids.add(id)
                || source.getString("title").trim().length() == 0
                || !validUrl)
                throw new IllegalArgumentException("invalid source");
        }
    }

    private void validateComputed(JSONObject computed) throws Exception {
        MeihuaEngine.Result result = MeihuaEngine.fromTrigrams(computed.getInt("upper"),
            computed.getInt("lower"), computed.getInt("moving"));
        if (!result.baseCode.equals(computed.getString("base_code"))
            || !result.changedCode.equals(computed.getString("changed_code"))
            || !result.mutualCode.equals(computed.getString("mutual_code"))
            || result.bodyTrigram != computed.getInt("body_trigram")
            || result.useTrigram != computed.getInt("use_trigram"))
            throw new IllegalArgumentException("case diagram mismatch");
    }

    private void errorPage() {
        buildPage("梅花学堂", "学习资料未能载入");
        LinearLayout card = card();
        card.addView(body("请重新安装完整版本。原有起卦和练习可以继续使用。"));
        addButton(content, "返回首页", false, new View.OnClickListener() {
            @Override public void onClick(View view) { finish(); }
        });
    }

    private void showIndex() {
        page = "index";
        itemId = "";
        caseThought = null;
        caseRevealed = false;
        buildPage("学堂", "");
        addSchoolTabs("cases".equals(indexTab) ? "cases" : "meihua");
        if ("lessons".equals(indexTab)) {
            addLearningProgress();
            addQuickLesson();
            LinearLayout links=XiangViews.row(this);
            XiangViews.across(links,Ink.action(this,Ink.EIGHT,"八卦速查",false,v->showQuickNumbers()),0);
            XiangViews.across(links,Ink.action(this,Ink.MAP,"专题研习",false,v->{
                savePosition();indexTab = "study";showIndex();
            }),9);
            XiangViews.add(content,links,12);
            content.addView(Ink.item(this,Ink.RIVER,"五行相生相克","沿着生克图，认清谁生谁",v->openLesson("L05")));
        } else if ("study".equals(indexTab)) {
            content.addView(sectionLabel("专题研习"));
        }
        if ("cases".equals(indexTab)) showCaseIndex(); else showLessonIndex("study".equals(indexTab));
        content.addView(sectionLabel("更多学习工具"));
        addLearningEntries();
        renderedLearningState = learningState();
        resumeList();
    }

    private void addSchoolTabs(String selected) {
        Ink.Tabs tabs = new Ink.Tabs(this,new String[]{"梅花易数","六爻学堂","案例课堂"},which->{
            if(which==1){if(!"liuyao".equals(page))showLiuyaoStudy();return;}
            String target=which==0?"lessons":"cases";
            if("index".equals(page)&&target.equals(indexTab))return;
            savePosition();indexTab=target;showIndex();
        });
        tabs.select("cases".equals(selected)?2:"liuyao".equals(selected)?1:0);
        content.addView(tabs);
    }

    private void addQuickLesson() {
        XiangViews.add(content,XiangViews.cover(this,5,"对照读  ·  蒙  需  解","坎的三种样子",
            "同一个坎，怎样读出泉、云和雨？  ›",v -> XiangReaderActivity.water(this)),15);
    }

    private void showQuickNumbers() {
        final android.app.AlertDialog sheet=new android.app.AlertDialog.Builder(this).create();
        ScrollView sheetScroll=new ScrollView(this);
        sheet.setView(sheetScroll);LinearLayout leaf=column();XiangViews.pad(leaf,17,17);
        sheetScroll.addView(leaf);
        leaf.addView(heading("先天卦数", 21));
        leaf.addView(caption("点卦形，看三爻怎样对应实物"));
        String[] symbols = {"☰", "☱", "☲", "☳", "☴", "☵", "☶", "☷"};
        for (int start = 0; start < symbols.length; start += 4) {
            LinearLayout values = row();
            for (int position = start; position < start + 4; position++) {
                String name = MeihuaEngine.trigramName(position + 1);
                TextView value = label((position + 1) + " " + name + " " + symbols[position],
                    15, JianYiUi.BOOK_INK, true);
                value.setContentDescription(name + "，先天数 " + (position + 1));
                value.setPadding(0, 0, 0, 0);
                value.setGravity(Gravity.CENTER);
                final int id = position+1;
                value.setBackground(JianYiUi.rounded(this,XiangViews.TEA,0,10));
                value.setMinHeight(dp(46));
                XiangViews.link(value,null,v -> {sheet.dismiss();TrigramGalleryActivity.open(this,id);});
                XiangViews.across(values,value,position==start?0:5);
            }
            XiangViews.add(leaf,values,5);
        }
        LinearLayout actions = row();
        addWeightedButton(actions, "做一道练习", true, v -> {
            sheet.dismiss();openLesson("L03");
            if (lessonQuiz != null) revealTarget(lessonQuiz);
        });
        addWeightedButton(actions, "看原典", false, v -> {
            sheet.dismiss();MeihuaReferenceActivity.openFullTextSection(this, "MEIHUA_1", 1);
        });
        leaf.addView(actions);
        leaf.addView(caption("余数为 0 时取坤 8。"));
        leaf.addView(Ink.action(this,Ink.CLOSE,"收起",false,v->sheet.dismiss()));
        sheet.show();
    }

    public static void openLiuyaoSchool(Activity activity) {
        activity.startActivity(new Intent(activity, LearningActivity.class).putExtra(EXTRA_PAGE, "liuyao"));
    }

    private void backFromLiuyaoIndex() {
        if ("liuyao".equals(getIntent().getStringExtra(EXTRA_PAGE))) finish();
        else showIndex();
    }

    private boolean loadLiuyaoUnits() {
        if (liuyaoUnits != null) return true;
        try {
            liuyaoUnits = readAsset("liuyao-course.json").getJSONArray("units");
            return true;
        } catch (Exception ex) {
            buildPage("六爻学堂", "六爻课程未能载入");
            addButton(content, "返回", false, v -> backFromLiuyaoIndex());
            return false;
        }
    }

    private void showLiuyaoStudy() {
        savePosition();
        page = "liuyao";
        itemId = "";
        caseThought = null;
        if (!loadLiuyaoUnits()) return;
        buildPage("学堂", "从认爻开始，读盘、取用与复盘。");
        addSchoolTabs("liuyao");
        int read = 0, solved = 0, total = 0;
        String last = preferences.getString("liu_last", "");
        int next = indexOf(liuyaoUnits, last);
        if (next < 0) next = 0;
        for (int i = 0; i < liuyaoUnits.length(); i++) {
            JSONObject unit = liuyaoUnits.optJSONObject(i);
            String id = unit.optString("id");
            if (preferences.getBoolean("liu_read_" + id, false)) read++;
            JSONArray checks = unit.optJSONArray("questions");
            for (int q = 0; q < checks.length(); q++) {
                total++;
                if (preferences.getInt(liuAnswerKey(id, q), -1) == checks.optJSONObject(q).optInt("correct")) solved++;
            }
        }
        if (read < liuyaoUnits.length() && preferences.getBoolean("liu_read_" + liuyaoUnits.optJSONObject(next).optString("id"), false)) {
            while (preferences.getBoolean("liu_read_" + liuyaoUnits.optJSONObject(next).optString("id"), false))
                next = (next + 1) % liuyaoUnits.length();
        }
        final JSONObject current = liuyaoUnits.optJSONObject(next);
        LinearLayout progress = card();
        progress.addView(heading("已读 " + read + " / " + liuyaoUnits.length() + " 课", 21));
        progress.addView(body("自测答对 " + solved + " / " + total + " 题（按各题最近一次作答）"));
        String verb = read == liuyaoUnits.length() ? "继续复习 · " : last.isEmpty() ? "开始学习 · " : "继续学习 · ";
        addButton(progress, verb + current.optString("title"), true,
            v -> showLiuyaoLesson(current.optString("id")));
        boolean casesStarted = false;
        for (int i = 0; i < liuyaoUnits.length(); i++) {
            final JSONObject unit = liuyaoUnits.optJSONObject(i);
            if (i == 0) content.addView(sectionLabel("基础课程"));
            if (!casesStarted && unit.has("fixture")) {
                casesStarted = true;
                content.addView(sectionLabel("原创教学案例"));
            }
            final String id = unit.optString("id");
            String status = preferences.getBoolean("liu_read_" + id, false) ? "已读 · " : "";
            LinearLayout lesson=XiangViews.row(this);
            XiangViews.pad(lesson,3,10);
            TextView number=XiangViews.type(this,String.format(java.util.Locale.ROOT,"%02d",i+1),16,JianYiUi.ACCENT,true);
            number.setGravity(Gravity.CENTER);
            number.setBackground(JianYiUi.rounded(this,XiangViews.TEA,0,12));
            lesson.addView(number,dp(42),dp(42));
            XiangViews.across(lesson,XiangViews.type(this,status+unit.optString("title"),17,JianYiUi.INK,true),10);
            lesson.addView(caption("  ›"));
            XiangViews.link(lesson,status+unit.optString("title"),v->showLiuyaoLesson(id));
            content.addView(lesson);
            content.addView(JianYiUi.rule(this));
        }
        resumeList();
    }

    private static String liuAnswerKey(String id, int index) {
        return "liu_answer_" + id + "_" + index;
    }

    private void showLiuyaoLesson(final String id) {
        if (!loadLiuyaoUnits()) return;
        final int index = indexOf(liuyaoUnits, id);
        if (index < 0) { showLiuyaoStudy(); return; }
        savePosition();
        final JSONObject unit = liuyaoUnits.optJSONObject(index);
        page = "liu_lesson";
        itemId = id;
        caseThought = null;
        commit(preferences.edit().putString("liu_last", id));
        buildPage(unit.optString("title"), unit.optString("goal"));
        addButton(content, "返回六爻目录", false, v -> showLiuyaoStudy());
        JSONObject fixture = unit.optJSONObject("fixture");
        if (fixture != null) addLiuyaoPlate(fixture);
        if(index==0){
            LinearLayout exercise=card();
            exercise.addView(heading("动手试排",21));
            XiangViews.add(exercise,new YaoViews.Worksheet(this),6);
        }
        JSONArray parts = unit.optJSONArray("parts");
        for (int i = 0; i < parts.length(); i++) {
            JSONArray part = parts.optJSONArray(i);
            if(index==0 && "纸上试排".equals(part.optString(0)))continue;
            LinearLayout panel = card();
            panel.addView(heading(part.optString(0), 20));
            panel.addView(body(part.optString(1)));
        }
        final JSONArray checks = unit.optJSONArray("questions");
        for (int i = 0; i < checks.length(); i++) addLiuyaoCheck(id, i, checks.optJSONObject(i));
        LinearLayout guides = card();
        JSONObject source = unit.optJSONObject("source");
        guides.addView(heading(source.optString("chapter"), 20));
        guides.addView(body("“" + source.optString("excerpt") + "”"));
        guides.addView(caption("《增删卜易》节选 · 维基文库校读"));
        guides.addView(body(source.optString("meaning")));
        guides.addView(heading("延伸图解", 18));
        JSONArray refs = unit.optJSONArray("guides");
        for (int i = 0; i < refs.length(); i++) {
            String name = refs.optString(i);
            addButton(guides, name, false, v -> openKnowledgeGuide(name));
        }
        if (fixture == null) {
            addButton(content, "打开六爻排盘练习", false, v ->
                startActivity(new Intent(this, LiuYaoActivity.class).putExtra("from_school", true)));
        }
        boolean last = index == liuyaoUnits.length() - 1;
        boolean wasRead = preferences.getBoolean("liu_read_" + id, false);
        String action = (wasRead ? "" : "标记已读，") + (last ? "返回目录" : "进入下一课");
        addButton(content, action, true, v -> {
            if (!commit(preferences.edit().putBoolean("liu_read_" + id, true))) return;
            if (last) showLiuyaoStudy();
            else showLiuyaoLesson(liuyaoUnits.optJSONObject(index + 1).optString("id"));
        });
        if (index > 0) addButton(content, "上一课", false, v ->
            showLiuyaoLesson(liuyaoUnits.optJSONObject(index - 1).optString("id")));
        restoreScroll(preferences.getInt("scroll_liu_lesson_" + id, 0));
    }

    private void addLiuyaoCheck(String id, int number, JSONObject check) {
        LinearLayout panel = card();
        panel.addView(heading("练一练", 19));
        panel.addView(body(check.optString("prompt")));
        final String key = liuAnswerKey(id, number);
        final int correct = check.optInt("correct");
        final TextView feedback = body("");
        feedback.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        final JSONArray choices = check.optJSONArray("options");
        Runnable refresh = () -> {
            int selected = preferences.getInt(key, -1);
            feedback.setVisibility(selected < 0 ? View.GONE : View.VISIBLE);
            if (selected >= 0) feedback.setText((selected == correct ? "答对了。" : "再核对一下。")
                + "你选了“" + choices.optString(selected) + "”。" + check.optString("reason"));
        };
        for (int i = 0; i < choices.length(); i++) {
            final int selected = i;
            addButton(panel, choices.optString(i), false, v -> {
                if (commit(preferences.edit().putInt(key, selected))) refresh.run();
            });
        }
        panel.addView(feedback);
        refresh.run();
    }

    private void addLiuyaoPlate(JSONObject fixture) {
        final java.util.Calendar time = java.util.Calendar.getInstance(java.util.TimeZone.getTimeZone("Asia/Shanghai"));
        time.clear();
        int year = fixture.optInt("year"), month = fixture.optInt("month"), day = fixture.optInt("day");
        int hour = fixture.optInt("hour"), minute = fixture.optInt("minute");
        time.set(year, month - 1, day, hour, minute);
        final int[] lines = new int[6];
        JSONArray values = fixture.optJSONArray("lines");
        for (int i = 0; i < lines.length; i++) lines[i] = values.optInt(i);
        final String prompt = fixture.optString("question");
        com.nlf.calendar.Lunar date = com.nlf.calendar.Solar.fromYmdHms(year, month, day, hour, minute, 0).getLunar();
        LiuYaoEngine.Result plate = LiuYaoEngine.calculate(lines, date.getMonthInGanZhiExact(), date.getDayInGanZhiExact());
        LinearLayout panel = card();
        panel.addView(heading("给定卦例", 20));
        panel.addView(body(prompt));
        panel.addView(caption(String.format(java.util.Locale.CHINA,
            "原创教学设例 · 北京时间 %d-%02d-%02d %02d:%02d", year, month, day, hour, minute)));
        panel.addView(body("月建 " + plate.monthGanZhi + "　日辰 " + plate.dayGanZhi
            + "　旬空 " + plate.kong + "\n上" + MeihuaEngine.trigramName(plate.upper) + "下" + MeihuaEngine.trigramName(plate.lower)
            + " · " + plate.palace + " " + LiuYaoEngine.stageName(plate.stage) + " · 世" + plate.shi + "应" + plate.ying));
        String[] positions = {"初", "二", "三", "四", "五", "上"};
        for (int i = 5; i >= 0; i--) {
            LiuYaoEngine.Line line = plate.lines[i];
            String glyph = line.yang ? "⚊" : "⚋";
            String change = line.moving ? (line.yang ? " 动→⚋" : " 动→⚊") : "";
            panel.addView(body(positions[i] + "爻　" + lines[i] + " " + glyph + change + "　"
                + line.relative + " " + line.stemBranch + "　" + line.marker));
        }
        panel.addView(caption("点击后会带入题目、时刻和六次爻值。你可在排盘页复算，对照每一行。"));
        addButton(panel, "带入六爻排盘复算", false, v -> {
            Intent intent = new Intent(this, LiuYaoActivity.class);
            intent.putExtra("from_school", true).putExtra("casting_time", time.getTimeInMillis())
                .putExtra("casting_lines", lines).putExtra("casting_question", "教学演练 · " + prompt);
            startActivity(intent);
        });
    }


    private void openKnowledgeGuide(String name) {
        startActivity(new Intent(this, MeihuaReferenceActivity.class).putExtra("search_guide", name).putExtra("from_liu_course", true));
    }

    private void addLearningProgress() {
        int completed = 0, attempted = 0, correct = 0;
        for (int i = 0; i < lessons.length(); i++) {
            JSONObject lesson = lessons.optJSONObject(i);
            String id = lesson.optString("id");
            if (preferences.getBoolean("complete_" + id, false)) completed++;
            int answer = preferences.getInt("answer_" + id, -1);
            if (answer >= 0) {
                attempted++;
                if (answer == lesson.optJSONObject("quiz").optInt("answer_index")) correct++;
            }
        }
        LinearLayout progress=column();
        XiangViews.add(content,progress,15);
        LinearLayout line=XiangViews.row(this);
        XiangViews.across(line,XiangViews.type(this,"已读 "+completed+" / "+lessons.length()+" 课",15,JianYiUi.INK,true),0);
        line.addView(Ink.meta(this,"答对 "+correct+" / "+attempted+" 题"));
        progress.addView(line);
        android.widget.ProgressBar track=new android.widget.ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal);
        track.setMax(lessons.length());track.setProgress(completed);
        track.setProgressTintList(android.content.res.ColorStateList.valueOf(JianYiUi.SEAL));
        track.setProgressBackgroundTintList(android.content.res.ColorStateList.valueOf(JianYiUi.LINE));
        XiangViews.add(progress,track,5);
        String lastId = preferences.getString("last_lesson", "");
        JSONObject last = find(lessons, lastId);
        if (last == null) last = lessons.optJSONObject(0);
        if (preferences.getBoolean("complete_" + last.optString("id"), false) && completed < lessons.length()) {
            int previous = indexOf(lessons, last.optString("id"));
            for (int distance = 1; distance <= lessons.length(); distance++) {
                JSONObject candidate = lessons.optJSONObject((previous + distance) % lessons.length());
                if (!preferences.getBoolean("complete_" + candidate.optString("id"), false)) { last = candidate; break; }
            }
        }
        final String continueId = last.optString("id");
        progress.addView(Ink.item(this,Ink.PLAY,last.optString("title"),
            (completed==lessons.length()?"继续复习":"继续学习")+"  ·  第 "+(indexOf(lessons,continueId)+1)+" 课",
            v->openLesson(continueId)));
    }

    private void addLearningEntries() {
        LinearLayout first = row();
        addLearningEntry(first, "原典书库", "按目录阅读原文", new View.OnClickListener() {
            @Override public void onClick(View view) { MeihuaReferenceActivity.openLibrary(LearningActivity.this); }
        });
        addLearningEntry(first, "知识查找", "进阶主题与图解", new View.OnClickListener() {
            @Override public void onClick(View view) { MeihuaReferenceActivity.open(LearningActivity.this); }
        });
        content.addView(first);
        LinearLayout second = row();
        addLearningEntry(second, "基础练习", "看图答题与错题复习", new View.OnClickListener() {
            @Override public void onClick(View view) { FoundationPracticeActivity.open(LearningActivity.this); }
        });
        addLearningEntry(second, "卦例笔记", "记录判断与复盘", new View.OnClickListener() {
            @Override public void onClick(View view) { openNotebook(null, null); }
        });
        content.addView(second);
    }

    private void addLearningEntry(LinearLayout row, String title, String summary, View.OnClickListener listener) {
        LinearLayout entry = detachedCard(); entry.setMinimumHeight(dp(100));
        entry.addView(heading(title, 19)); entry.addView(caption(summary));
        entry.setClickable(true); entry.setFocusable(true);
        entry.setDescendantFocusability(ViewGroup.FOCUS_BLOCK_DESCENDANTS);
        entry.setContentDescription(title + "，" + summary); entry.setOnClickListener(listener);
        LinearLayout.LayoutParams layout = new LinearLayout.LayoutParams(0, -1, 1f);
        layout.setMargins(dp(3), dp(6), dp(3), dp(6)); row.addView(entry, layout);
    }

    private void showLessonIndex(boolean advanced) {
        String level = "";
        for (int i = 0; i < lessons.length(); i++) {
            final JSONObject lesson = lessons.optJSONObject(i);
            if (lesson.optBoolean("advanced", false) != advanced) continue;
            String nextLevel = lesson.optString("level", "入门课程");
            if (!nextLevel.equals(level)) {
                level = nextLevel;
                content.addView(sectionLabel(level));
            }
            final String id = lesson.optString("id");
            String status = preferences.getBoolean("complete_"+id,false) ? "已完成" : "待学习";
            String info = String.format(java.util.Locale.CHINA,"%02d  ·  %s",i+1,status);
            View item = XiangViews.entry(this,Xiang.get(lessonArt(id)),lesson.optString("title"),info,v -> openLesson(id));
            item.setContentDescription("学习第"+(i+1)+"课 "+lesson.optString("title")+"，"+status);
            content.addView(item);
            content.addView(JianYiUi.rule(this));
        }
    }

    private int lessonArt(String id) {
        final int[] images={4,63,1,50,46,36,10,20,24,63,44,50,5,44,11,10,35,53,44,44,20};
        for(int i=0; i<images.length; i++)
            if (id.equals(i<9 ? "L0"+(i+1) : "L"+(i+1))) return images[i];
        return 4;
    }

    private void showCaseIndex() {
        XiangViews.add(content,new Ink.Deck(this),14);
        content.addView(sectionLabel("案例目录"));
        final LinearLayout choices = row();
        content.addView(choices);
        final LinearLayout list = column();
        content.addView(list);
        refreshCaseShelf(choices, list);
    }

    private static String shelfForCase(JSONObject worked) {
        if ("teaching_example".equals(worked.optString("kind"))) return "practice";
        return worked.optJSONObject("computed") == null ? "reading" : "chart";
    }

    private void refreshCaseShelf(final LinearLayout choices, final LinearLayout list) {
        choices.removeAllViews();
        list.removeAllViews();
        final String[] keys = {"practice", "chart", "reading"};
        final String[] labels = {"方法练习", "古籍卦例", "观物拆字"};
        for (int i = 0; i < keys.length; i++) {
            final String key = keys[i];
            addWeightedButton(choices, labels[i], key.equals(caseShelf), new View.OnClickListener() {
                @Override public void onClick(View view) { caseShelf = key; refreshCaseShelf(choices, list); }
            });
        }
        if ("practice".equals(caseShelf)) {
            list.addView(sectionLabel("起卦四法 · 分步练习"));
            for (int i = 0; i < cases.length(); i++) {
                JSONObject item = cases.optJSONObject(i);
                if (item.has("checkpoints")) addCaseIndexTile(list, item);
            }
            list.addView(sectionLabel("两数起卦 · 情境练习"));
        }
        for (int i = 0; i < cases.length(); i++) {
            JSONObject item = cases.optJSONObject(i);
            if (caseShelf.equals(shelfForCase(item)) && !item.has("checkpoints")) addCaseIndexTile(list, item);
        }
    }

    private void addCaseIndexTile(LinearLayout list, final JSONObject item) {
        final String id = item.optString("id");
        LinearLayout tile = detachedCard();
        list.addView(tile, cardParams());
        JSONArray checks = item.optJSONArray("checkpoints");
        int passed = 0;
        if (checks != null) for (int i = 0; i < checks.length(); i++) {
            if (preferences.getInt(caseCheckKey(id, i), -1) == checks.optJSONObject(i).optInt("answer_index")) passed++;
        }
        LinearLayout banner=XiangViews.row(this);
        String method=item.optString("method");
        banner.addView(new YaoViews.CaseIcon(this,method),dp(61),dp(61));
        LinearLayout words=XiangViews.col(this);
        words.addView(caption(checks==null?methodLabel(method):"已通过 "+passed+" / "+checks.length()+" 步"));
        words.addView(XiangViews.type(this,item.optString("title"),18,JianYiUi.INK,true));
        XiangViews.across(banner,words,12);
        tile.addView(banner);
        TextView summary = body(item.optString("summary", item.optString("scenario")));
        summary.setTextIsSelectable(false);
        tile.addView(summary);
        tile.addView(caption(checks != null ? "进入分步练习　›" :
            (item.has("computed") ? "查看卦图与讲解　›" : "查看原文与讲解　›")));
        tile.setClickable(true);
        tile.setFocusable(true);
        tile.setDescendantFocusability(ViewGroup.FOCUS_BLOCK_DESCENDANTS);
        tile.setContentDescription("阅读案例 " + item.optString("title"));
        tile.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View view) { backLesson = ""; openCase(id); }
        });
    }

    private void openLesson(String id) { savePosition(); showLesson(id); }
    private void openCase(String id) { savePosition(); showCase(id, false); }

    private void showLesson(final String id) {
        final JSONObject lesson = find(lessons, id);
        if (lesson == null) { showIndex(); return; }
        page = "lesson";
        itemId = id;
        caseThought = null;
        caseRevealed = false;
        indexTab = lesson.optBoolean("advanced", false) ? "study" : "lessons";
        commit(preferences.edit().putString("last_lesson", id));
        buildPage(lesson.optBoolean("advanced", false) ? "专题研习" : "入门课程",
            "第 " + (indexOf(lessons, id) + 1) + " 课 · " + lesson.optString("level"));
        LinearLayout navigation = row();
        addWeightedButton(navigation, returnToCaller ? callerReturnLabel : "返回学习路线", false, new View.OnClickListener() {
            @Override public void onClick(View view) { onBackPressed(); }
        });
        if (!returnToCaller) addWeightedButton(navigation, "返回首页", false, new View.OnClickListener() {
            @Override public void onClick(View view) { savePosition(); finish(); }
        });
        content.addView(navigation);
        LinearLayout overview = card();
        overview.addView(heading(lesson.optString("title"), 26));
        overview.addView(body(lesson.optString("summary")));
        addLessonVisual(overview, id);
        JSONArray objectives = lesson.optJSONArray("objectives");
        if (objectives != null && objectives.length() > 0) {
            overview.addView(caption("学完这课，你能"));
            for (int i = 0; i < objectives.length(); i++)
                overview.addView(body("• " + objectives.optString(i)));
        }
        JSONArray sections = lesson.optJSONArray("sections");
        for (int i = 0; i < sections.length(); i++) {
            JSONObject section = sections.optJSONObject(i);
            addTextSection(content, section.optString("title"), section.opt("paragraphs"), false);
        }
        addLessonOriginals(lesson);
        content.addView(sectionLabel("做一道小练习"));
        addQuiz(lesson);
        addRelatedCases(id);
        LinearLayout complete = card();
        complete.addView(heading("按自己的节奏学习", 21));
        complete.addView(body("掌握后可以标记完成；这不会替你提交练习答案。"));
        final int nextIndex = indexOf(lessons, id) + 1;
        final JSONObject nextLesson = nextIndex < lessons.length() ? lessons.optJSONObject(nextIndex) : null;
        completedButton = addButton(complete, "", true, new View.OnClickListener() {
            @Override public void onClick(View view) {
                boolean value = !preferences.getBoolean("complete_" + id, false);
                if (commit(preferences.edit().putBoolean("complete_" + id, value))) {
                    updateCompletionButton(id);
                    if (value) {
                        Toast.makeText(LearningActivity.this, nextLesson == null ? "本轮课程已全部完成" : "已完成，继续下一课", Toast.LENGTH_SHORT).show();
                        completedButton.postDelayed(new Runnable() {
                            @Override public void run() {
                                if (nextLesson == null) showIndex();
                                else openLesson(nextLesson.optString("id"));
                            }
                        }, 260);
                    } else Toast.makeText(LearningActivity.this, "已恢复为待学习", Toast.LENGTH_SHORT).show();
                }
            }
        });
        updateCompletionButton(id);
        if (nextLesson != null) {
            addButton(complete, "下一课 · " + nextLesson.optString("title"), false, new View.OnClickListener() {
                @Override public void onClick(View view) { openLesson(nextLesson.optString("id")); }
            });
        }
        addSources(lesson);
        restoreScroll(preferences.getInt("scroll_lesson_" + id, 0));
        renderedLearningState = learningState();
    }

    private void addLessonOriginals(JSONObject lesson) {
        JSONArray links = lesson.optJSONArray("original_links");
        if (links == null || links.length() == 0) return;
        LinearLayout panel = card(); panel.addView(heading("对照原典", 21));
        panel.addView(caption("按篇章打开本机原文；返回后接着读本课。"));
        for (int i = 0; i < links.length(); i++) {
            final JSONObject link = links.optJSONObject(i);
            addButton(panel, link.optString("title") + "　›", false, new View.OnClickListener() {
                @Override public void onClick(View view) {
                    savePosition(); MeihuaReferenceActivity.openFullTextSection(LearningActivity.this,
                        link.optString("book_id"), link.optInt("section"));
                }
            });
        }
    }

    private void addLessonVisual(LinearLayout parent, String id) {
        if("L01".equals(id)){
            XiangViews.add(parent,XiangViews.entry(this,Xiang.get(4),"山水蒙 · 读图","山下出泉，初学从哪里开始？",
                    v->XiangReaderActivity.open(this,4)),7);
            YaoViews.walkThrough(this,parent);
            return;
        }
        View visual = null;
        if ("L02".equals(id)) visual = new KnowledgeDiagramView(this, "polarity", "");
        else if ("L03".equals(id)) visual = new TrigramMnemonicView(this);
        else if ("L05".equals(id) || "L11".equals(id) || "L15".equals(id)) visual = FivePhaseRelationView.interactive(this);
        else if ("L06".equals(id)) visual = new KnowledgeDiagramView(this, "branches", "");
        else if ("L09".equals(id) || "L10".equals(id)) visual = new KnowledgeDiagramView(this, "hexagrams", "");
        else if ("L17".equals(id)) visual = new ClassicDiagramView(this, "observation_path");
        else if ("L19".equals(id)) visual = new ClassicDiagramView(this, "body_use");
        else if ("L20".equals(id)) visual = new ClassicDiagramView(this, "season_strength");
        else if ("L21".equals(id)) visual = new ClassicDiagramView(this, "observation_path");
        else if ("L04".equals(id) || "L12".equals(id)) visual = FivePhaseRelationView.interactive(this);
        else if ("L18".equals(id)) visual = new ClassicDiagramView(this,"observation_path");
        else if ("L07".equals(id) || "L08".equals(id) || "L16".equals(id)) {
            boolean byTime = "L08".equals(id);
            MeihuaEngine.Result example = byTime ? MeihuaEngine.time(7,9,5,11)
                : MeihuaEngine.numberTwo(java.math.BigInteger.ONE,java.math.BigInteger.valueOf(2));
            parent.addView(caption(byTime ? "例  午年九月初五戌时，21 取巽，32 取坤" : "例  上乾 1，下兑 2，第三爻动"));
            XiangViews.compare(this,parent,example.baseCode,example.mutualCode,example.changedCode,example.moving);
            return;
        } else if ("L13".equals(id)) {
            visual=XiangViews.cover(this,5,"三卦对照","从云看到雨","看坎怎样随景取象  ›",v -> XiangReaderActivity.water(this));
        } else {
            Xiang h=Xiang.get(lessonArt(id));
            visual=XiangViews.entry(this,h,h.title+" · 读图",h.observation,v -> XiangReaderActivity.open(this,h.number));
        }
        LinearLayout.LayoutParams layout = new LinearLayout.LayoutParams(-1, -2);
        layout.setMargins(0, dp(8), 0, dp(14));
        parent.addView(visual, layout);
    }

    private void updateCompletionButton(String id) {
        if (completedButton != null) completedButton.setText(preferences.getBoolean("complete_" + id, false)
            ? "已完成 · 点击恢复为待学习" : "我已掌握，标记完成");
    }

    private void addQuiz(final JSONObject lesson) {
        final JSONObject quiz = lesson.optJSONObject("quiz");
        final String id = lesson.optString("id");
        final LinearLayout quizCard = card();
        lessonQuiz = quizCard;
        quizCard.addView(heading(quiz.optString("question"), 21));
        final LinearLayout answers = column();
        quizCard.addView(answers);
        final LinearLayout explanation = column();
        quizCard.addView(explanation);
        final int correct = quiz.optInt("answer_index", -1);
        final JSONArray options = quiz.optJSONArray("options");
        final Runnable[] refresh = new Runnable[1];
        refresh[0] = new Runnable() {
            @Override public void run() {
                answers.removeAllViews();
                explanation.removeAllViews();
                final int selected = preferences.getInt("answer_" + id, -1);
                for (int i = 0; i < options.length(); i++) {
                    final int option = i;
                    String prefix = selected == option ? "已选 · " : "";
                    Button answer = addButton(answers, prefix + (char) ('A' + i) + ". " + options.optString(i),
                        selected == option, new View.OnClickListener() {
                            @Override public void onClick(View view) {
                                if (commit(preferences.edit().putInt("answer_" + id, option))) refresh[0].run();
                            }
                        });
                    if (selected >= 0) answer.setEnabled(false);
                }
                if (selected >= 0) {
                    explanation.addView(heading(selected == correct ? "答对了" : "再想想这个知识点", 20));
                    explanation.addView(body("正确答案：" + (char) ('A' + correct) + ". " + options.optString(correct)));
                    explanation.addView(body(quiz.optString("explanation")));
                    addButton(explanation, "重新作答", false, new View.OnClickListener() {
                        @Override public void onClick(View view) {
                            if (commit(preferences.edit().remove("answer_" + id))) refresh[0].run();
                        }
                    });
                } else explanation.addView(caption("先选择答案，再展开讲解。"));
            }
        };
        refresh[0].run();
    }

    private void addRelatedCases(final String lessonId) {
        final LinearLayout extra = column();
        int count = 0;
        JSONObject series = find(cases, "C41");
        JSONObject stops = series == null ? null : series.optJSONObject("lesson_stops");
        boolean hasSeries = stops != null && stops.has(lessonId);
        if (hasSeries) {
            LinearLayout stop = card();
            stop.addView(heading("跟着读书会学起卦", 20));
            stop.addView(body(stops.optString(lessonId)));
            addLinkedCaseButton(stop, series, lessonId);
        }
        for (int pass = 0; pass < 2; pass++) {
            for (int i = 0; i < cases.length(); i++) {
                final JSONObject worked = cases.optJSONObject(i);
                if (hasSeries && worked == series) continue;
                if ((pass == 0) != worked.has("checkpoints")) continue;
                if (!contains(worked.optJSONArray("lesson_ids"), lessonId)) continue;
                if (count == 0) content.addView(sectionLabel("用案例巩固"));
                addLinkedCaseButton(count < 3 ? content : extra, worked, lessonId);
                count++;
            }
        }
        if (count > 3) {
            final Button more = addButton(content, "其余 " + (count - 3) + " 则关联案例", false, null);
            extra.setVisibility(View.GONE);
            content.addView(extra);
            more.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) { extra.setVisibility(View.VISIBLE); more.setVisibility(View.GONE); }
            });
        }
    }

    private void addLinkedCaseButton(LinearLayout parent, final JSONObject worked, final String lessonId) {
        addButton(parent, worked.optString("title") + " · " + caseKind(worked), false, new View.OnClickListener() {
            @Override public void onClick(View view) { backLesson = lessonId; openCase(worked.optString("id")); }
        });
    }

    private void showCase(final String id, boolean reveal) {
        final JSONObject worked = find(cases, id);
        if (worked == null) { showIndex(); return; }
        page = "case";
        itemId = id;
        indexTab = "cases";
        caseShelf = shelfForCase(worked);
        caseRevealed = reveal;
        buildPage("案例课堂", caseKind(worked) + " · 先思考，再对照");
        LinearLayout navigation = row();
        addWeightedButton(navigation, backLesson.length() > 0 ? "返回课程" : returnToCaller ? callerReturnLabel : "返回案例目录", false, new View.OnClickListener() {
            @Override public void onClick(View view) { onBackPressed(); }
        });
        if (!returnToCaller) addWeightedButton(navigation, "返回首页", false, new View.OnClickListener() {
            @Override public void onClick(View view) { savePosition(); finish(); }
        });
        content.addView(navigation);
        LinearLayout scenario = card();
        scenario.addView(heading(worked.optString("title"), 26));
        scenario.addView(caption(caseKind(worked)));
        scenario.addView(body(worked.optString("scenario")));
        if (worked.optString("source_note").length() > 0) scenario.addView(caption(worked.optString("source_note")));
        final String originalBook = worked.optString("original_book_id");
        final int originalSection = worked.optInt("original_section_index", -1);
        if (originalBook.length() > 0 && originalSection >= 0) {
            addButton(scenario, "对照本例原典", false, new View.OnClickListener() {
                @Override public void onClick(View view) {
                    savePosition();
                    MeihuaReferenceActivity.openFullTextSection(LearningActivity.this, originalBook, originalSection);
                }
            });
        }
        scenario.addView(caption((worked.has("computed") ? "起卦方式　" : "阅读方法　") + methodLabel(worked.optString("method"))));
        String inputNotes = prose(worked.opt("inputs_notes"));
        if (inputNotes.length() > 0) scenario.addView(body(inputNotes));
        JSONArray checkpoints = worked.optJSONArray("checkpoints");
        if (checkpoints != null) renderCaseChecks(card(), id, checkpoints);
        LinearLayout think = card();
        think.addView(heading("先写下你的思路", 22));
        JSONArray questions = worked.optJSONArray("reflection_questions");
        if (questions != null) for (int i = 0; i < questions.length(); i++)
            think.addView(body((i + 1) + ". " + questions.optString(i)));
        caseThought = new EditText(this);
        caseThought.setHint(worked.has("computed") ? "按什么规则起卦？你会怎样解释？" : "原文记录了什么？作者又联想到了什么？");
        caseThought.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE);
        caseThought.setFilters(new InputFilter[] {new InputFilter.LengthFilter(8000)});
        caseThought.setGravity(Gravity.TOP);
        caseThought.setMinLines(3);
        caseThought.setText(preferences.getString("thought_" + id, ""));
        JianYiUi.styleInput(caseThought);
        think.addView(caseThought, params());
        think.addView(caption("这里的草稿会保存在本机。也可以直接查看讲解，再回来补充。"));
        final LinearLayout walkthrough = column();
        content.addView(walkthrough);
        final Button revealButton = addButton(think, reveal ? "收起分步讲解" : "查看分步讲解", true, null);
        revealButton.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View view) {
                savePosition();
                hideKeyboard();
                caseRevealed = !caseRevealed;
                walkthrough.removeAllViews();
                if (caseRevealed) populateCase(worked, walkthrough);
                revealButton.setText(caseRevealed ? "收起分步讲解" : "查看分步讲解");
                if (caseRevealed) revealTarget(walkthrough);
            }
        });
        if (reveal) populateCase(worked, walkthrough);
        if (worked.has("computed")) {
            LinearLayout note = card();
            note.addView(heading("把思路留下来", 22));
            note.addView(body("保存为教学卦例笔记后，可以继续补充分析、观察与复盘。"));
            addButton(note, "保存为卦例笔记", false, new View.OnClickListener() {
                @Override public void onClick(View view) {
                    savePosition();
                    openNotebook(worked, caseThought == null ? "" : caseThought.getText().toString());
                }
            });
        }
        addSources(worked);
        restoreScroll(preferences.getInt("scroll_case_" + id, 0));
    }

    private static String caseCheckKey(String id, int step) {
        return "method_check_" + id + "_" + step;
    }

    private void renderCaseChecks(final LinearLayout panel, final String id, final JSONArray checks) {
        panel.removeAllViews();
        panel.addView(heading("边算边核对", 22));
        for (int i = 0; i < checks.length(); i++) {
            final JSONObject check = checks.optJSONObject(i);
            final String key = caseCheckKey(id, i);
            final int selected = preferences.getInt(key, -1);
            final int correct = check.optInt("answer_index");
            final JSONArray options = check.optJSONArray("options");
            boolean passed = selected == correct;
            panel.addView(caption("第 " + (i + 1) + " / " + checks.length() + " 步" + (passed ? " · 已通过" : "")));
            panel.addView(body(check.optString("question")));
            if (passed) {
                panel.addView(body("你选了“" + options.optString(correct) + "”。" + check.optString("explanation")));
                continue;
            }
            for (int j = 0; j < options.length(); j++) {
                final int choice = j;
                addButton(panel, options.optString(j), selected == j, new View.OnClickListener() {
                    @Override public void onClick(View view) {
                        if (commit(preferences.edit().putInt(key, choice))) renderCaseChecks(panel, id, checks);
                    }
                });
            }
            if (selected >= 0) panel.addView(body("再算一次。" + check.optString("explanation")));
            return;
        }
        addButton(panel, "再练一次", false, new View.OnClickListener() {
            @Override public void onClick(View view) {
                SharedPreferences.Editor editor = preferences.edit();
                for (int i = 0; i < checks.length(); i++) editor.remove(caseCheckKey(id, i));
                if (commit(editor)) renderCaseChecks(panel, id, checks);
            }
        });
    }

    private void populateCase(JSONObject worked, LinearLayout target) {
        target.addView(sectionLabel("分步讲解"));
        JSONObject computed = worked.optJSONObject("computed");
        if (computed != null) {
            LinearLayout diagrams = detachedCard();
            diagrams.addView(heading("先看成卦与体用", 22));
            XiangViews.compare(this,diagrams,computed.optString("base_code"),computed.optString("mutual_code"),
                computed.optString("changed_code"),computed.optInt("moving"));
            diagrams.addView(body("动爻：第 " + computed.optInt("moving") + " 爻 · 体卦："
                + MeihuaEngine.trigramName(computed.optInt("body_trigram")) + " · 用卦："
                + MeihuaEngine.trigramName(computed.optInt("use_trigram"))));
            if (computed.optString("relation").length() > 0) diagrams.addView(caption(computed.optString("relation")));
            target.addView(diagrams, cardParams());
        } else {
            target.addView(new ClassicDiagramView(this,"observation_path"),params());
        }
        JianYiUi.enter(target);
        JSONArray steps = worked.optJSONArray("steps");
        for (int i = 0; i < steps.length(); i++) {
            JSONObject step = steps.optJSONObject(i);
            String title = step.optString("title").replaceFirst("^\\d+[\\s·、.]+", "");
            addTextSection(target, (i + 1) + " · " + title, step.opt("paragraphs"), false);
        }
    }

    private void openNotebook(JSONObject worked, String thought) {
        if (worked == null) { NotebookActivity.openList(this); return; }
        JSONObject computed = worked.optJSONObject("computed");
        if (computed == null) {
            Toast.makeText(this, "此案例缺少成卦信息，暂不能预填笔记", Toast.LENGTH_LONG).show();
            return;
        }
        String info = caseKind(worked) + " · " + methodLabel(worked.optString("method")) + "\n" + prose(worked.opt("inputs_notes"));
        NotebookActivity.launchCaseDraft(this, worked.optString("title"), worked.optString("scenario"),
            "教学案例", info, computed.optInt("upper"), computed.optInt("lower"), computed.optInt("moving"),
            worked.optString("id"), thought == null ? "" : thought);
    }

    private void addSources(JSONObject record) {
        JSONArray references = record.optJSONArray("source_ids");
        if ((references == null || references.length() == 0) && record.optString("source_note").length() == 0) return;
        final LinearLayout panel = card();
        final LinearLayout details = column();
        if (record.optString("source_note").length() != 0) details.addView(body(record.optString("source_note")));
        if (references != null) for (int i = 0; i < references.length(); i++) {
            final JSONObject reference = find(sources, references.optString(i));
            if (reference == null) continue;
            details.addView(body(reference.optString("title")));
            final String url = reference.optString("url");
            if (url.length() > 0) details.addView(caption(url));
        }
        details.setVisibility(View.GONE);
        final Button toggle = addButton(panel, "出处与校记 · 展开", false, null);
        toggle.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View view) {
                boolean open = details.getVisibility() != View.VISIBLE;
                details.setVisibility(open ? View.VISIBLE : View.GONE);
                toggle.setText(open ? "出处与校记 · 收起" : "出处与校记 · 展开");
            }
        });
        panel.addView(details);
    }

    private void addTextSection(LinearLayout target, String title, Object paragraphs, boolean initiallyFolded) {
        final LinearLayout panel = detachedCard();
        panel.addView(chapterHeading(title));
        final LinearLayout text = column();
        if (paragraphs instanceof JSONArray) {
            JSONArray values = (JSONArray) paragraphs;
            for (int i = 0; i < values.length(); i++) text.addView(body(values.optString(i)));
        } else text.addView(body(prose(paragraphs)));
        String all = prose(paragraphs);
        if (initiallyFolded || all.length() > 550) {
            final String expansionKey = "section_open_" + page + "_" + itemId + "_" + Integer.toHexString(title.hashCode());
            boolean wasExpanded = preferences.getBoolean(expansionKey, false);
            text.setVisibility(wasExpanded ? View.VISIBLE : View.GONE);
            final Button toggle = addButton(panel, wasExpanded ? "收起讲解" : "展开讲解", false, null);
            toggle.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View view) {
                    boolean open = text.getVisibility() != View.VISIBLE;
                    text.setVisibility(open ? View.VISIBLE : View.GONE);
                    toggle.setText(open ? "收起讲解" : "展开讲解");
                    commit(preferences.edit().putBoolean(expansionKey, open));
                }
            });
        }
        panel.addView(text);
        target.addView(panel, cardParams());
    }

    private void buildPage(String title, String subtitle) {
        changingPage = true;
        scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        content = column();
        content.setPadding(dp(18), dp(10), dp(18), dp(24));
        content.setFocusableInTouchMode(true);
        content.setDescendantFocusability(ViewGroup.FOCUS_BEFORE_DESCENDANTS);
        TextView pageTitle = heading(title, 31);
        if (android.os.Build.VERSION.SDK_INT >= 28) pageTitle.setAccessibilityHeading(true);
        pageTitle.setPadding(0, dp(7), 0, dp(4));
        if ("index".equals(page)||"liuyao".equals(page)){
            LinearLayout bar=XiangViews.row(this);
            XiangViews.across(bar,pageTitle,0);
            bar.addView(Ink.iconButton(this,Ink.READ,"易学小辞典",v->DiscoverActivity.terms(this)));
            bar.addView(Ink.iconButton(this,Ink.FIND,"搜索课程与原典",v->MeihuaReferenceActivity.open(this)));
            content.addView(bar);
        }else content.addView(pageTitle);
        if (!subtitle.isEmpty()) content.addView(caption(subtitle));
        scroll.addView(content, new ScrollView.LayoutParams(-1, -2));
        LinearLayout layout = column();
        layout.setFitsSystemWindows(true);
        layout.setBackgroundColor(JianYiUi.PAPER);
        layout.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1f));
        if ("index".equals(page) || "liuyao".equals(page))
            layout.addView(JianYiHome.navigation(this, "study"), params());
        setContentView(layout);
        JianYiUi.applySystemBars(this);
        content.requestFocus();
        JianYiUi.enter(content);
        changingPage = false;
    }

    private void savePosition() {
        if(preferences==null||scroll==null||changingPage)return;
        if("index".equals(page)||"liuyao".equals(page)){
            listOffsets.putInt(listKey(),scroll.getScrollY());return;
        }
        if(itemId.isEmpty())return;
        SharedPreferences.Editor editor = preferences.edit().putInt("scroll_" + page + "_" + itemId, scroll.getScrollY());
        if ("case".equals(page) && caseThought != null) editor.putString("thought_" + itemId, caseThought.getText().toString());
        commit(editor);
    }

    private boolean commit(SharedPreferences.Editor editor) {
        boolean saved;
        try { saved = editor.commit(); }
        catch (RuntimeException error) { saved = false; }
        if (!saved) Toast.makeText(this, "本机保存失败，请检查剩余空间后重试", Toast.LENGTH_LONG).show();
        return saved;
    }

    private void restoreScroll(final int value) {
        final ScrollView target = scroll;
        target.post(new Runnable() {
            @Override public void run() { if (scroll == target) target.scrollTo(0, Math.max(0, value)); }
        });
    }

    private void revealTarget(final View target) {
        final ScrollView parent = scroll;
        target.post(new Runnable() {
            @Override public void run() {
                if (scroll == parent && target.getParent() == content) {
                    int top = Math.max(0, target.getTop() - dp(12));
                    if (JianYiUi.animationsEnabled(LearningActivity.this)) parent.smoothScrollTo(0, top);
                    else parent.scrollTo(0, top);
                }
            }
        });
    }

    private void hideKeyboard() {
        android.view.inputmethod.InputMethodManager manager = (android.view.inputmethod.InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
        if (manager != null && getCurrentFocus() != null) manager.hideSoftInputFromWindow(getCurrentFocus().getWindowToken(), 0);
        content.requestFocus();
    }

    private LinearLayout column() {
        LinearLayout view = new LinearLayout(this);
        view.setOrientation(LinearLayout.VERTICAL);
        return view;
    }
    private LinearLayout row() {
        LinearLayout view = new LinearLayout(this);
        view.setOrientation(LinearLayout.HORIZONTAL);
        view.setBaselineAligned(false);
        view.setGravity(Gravity.CENTER_VERTICAL);
        return view;
    }
    private LinearLayout card() {
        LinearLayout view = detachedCard();
        content.addView(view, cardParams());
        return view;
    }
    private LinearLayout detachedCard() {
        LinearLayout view = column();
        view.setPadding(dp(16), dp(16), dp(16), dp(16));
        view.setBackground(JianYiUi.rounded(this, READING_PAPER, READING_LINE, 16));
        return view;
    }
    private LinearLayout chapterHeading(String title) {
        LinearLayout row = row();
        row.setGravity(Gravity.CENTER_VERTICAL);
        View seal = new View(this);
        seal.setBackgroundColor(VERMILION);
        LinearLayout.LayoutParams mark = new LinearLayout.LayoutParams(dp(3), dp(18));
        mark.rightMargin = dp(10);
        row.addView(seal, mark);
        TextView text = heading(title, 22);
        text.setPadding(0, dp(4), 0, dp(8));
        row.addView(text, new LinearLayout.LayoutParams(0, -2, 1f));
        return row;
    }
    private TextView heading(String value, float size) {
        TextView view = label(value, size, JianYiUi.BOOK_INK, true);
        view.setPadding(0, 0, 0, dp(8));
        return view;
    }
    private TextView body(String value) {
        TextView view = label(value, 17f, JianYiUi.BOOK_INK, false);
        view.setPadding(0, dp(3), 0, dp(9));
        view.setTextIsSelectable(true);
        return view;
    }
    private TextView caption(String value) {
        TextView view = label(value, 14f, JianYiUi.BOOK_MUTED, false);
        view.setPadding(0, dp(5), 0, dp(9));
        return view;
    }
    private TextView sectionLabel(String value) {
        TextView view = heading(value, 23);
        view.setPadding(dp(3), dp(22), dp(3), dp(9));
        return view;
    }
    private TextView label(String value, float size, int color, boolean title) {
        TextView view = new TextView(this);
        view.setText(value == null ? "" : value);
        JianYiUi.textStyle(view, size, title);
        view.setTextColor(color);
        view.setLineSpacing(dp(5), 1.05f);
        return view;
    }
    private Button addButton(LinearLayout parent, String text, boolean primary, View.OnClickListener listener) {
        Button view = new Button(this);
        view.setText(text);
        JianYiUi.skinButton(view, primary);
        view.setOnClickListener(listener);
        LinearLayout.LayoutParams layout = params();
        layout.topMargin = dp(8);
        parent.addView(view, layout);
        return view;
    }
    private void addWeightedButton(LinearLayout parent, String text, boolean primary, View.OnClickListener listener) {
        Button button = new Button(this);
        button.setText(text);
        JianYiUi.skinButton(button, primary);
        button.setOnClickListener(listener);
        LinearLayout.LayoutParams layout = new LinearLayout.LayoutParams(0, -2, 1f);
        layout.setMargins(dp(3), dp(5), dp(3), dp(5));
        parent.addView(button, layout);
    }
    private LinearLayout.LayoutParams params() { return new LinearLayout.LayoutParams(-1, -2); }
    private LinearLayout.LayoutParams cardParams() {
        LinearLayout.LayoutParams layout = params();
        layout.topMargin = dp(12);
        return layout;
    }
    private int dp(float value) { return JianYiUi.dp(this, value); }

    private static JSONObject find(JSONArray array, String id) {
        if (array == null || id == null) return null;
        for (int i = 0; i < array.length(); i++) {
            JSONObject item = array.optJSONObject(i);
            if (item != null && id.equals(item.optString("id"))) return item;
        }
        return null;
    }
    private static int indexOf(JSONArray array, String id) {
        for (int i = 0; i < array.length(); i++) if (id.equals(array.optJSONObject(i).optString("id"))) return i;
        return -1;
    }
    private static boolean contains(JSONArray array, String id) {
        if (array == null) return false;
        for (int i = 0; i < array.length(); i++) if (id.equals(array.optString(i))) return true;
        return false;
    }
    private static String prose(Object value) {
        if (value == null || value == JSONObject.NULL) return "";
        if (value instanceof JSONArray) {
            JSONArray values = (JSONArray) value;
            StringBuilder result = new StringBuilder();
            for (int i = 0; i < values.length(); i++) {
                if (i != 0) result.append("\n\n");
                result.append(values.optString(i));
            }
            return result.toString();
        }
        return String.valueOf(value);
    }
    private static String caseKind(JSONObject worked) {
        String kind = worked.optString("kind");
        return "classic".equals(kind) || "ancient".equals(kind) || "classic_case".equals(kind) || "古籍例".equals(kind)
            ? (worked.has("computed") ? "古籍卦例" : "古籍读例") : "教学示例";
    }
    private static String methodLabel(String method) {
        if ("numbers".equals(method)) return "数字起卦";
        if ("time".equals(method)) return "时间起卦";
        if ("manual".equals(method)) return "按卦象取数";
        return method;
    }
}
