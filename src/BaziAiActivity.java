package com.jianyi.yixue.app;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.InputFilter;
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
import org.json.JSONArray;
import org.json.JSONObject;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Optional online explanation for one immutable manual Bazi chart. */
public final class BaziAiActivity extends Activity {
    @Override protected void attachBaseContext(android.content.Context base) { super.attachBaseContext(JianYiUi.withReadingScale(base)); }
    private static final int MAX_ROUNDS=8;private final ExecutorService worker=Executors.newSingleThreadExecutor();
    private LinearLayout content;private ScrollView scroll;private View newestAnswer;private EditText input;private TextView status,counter;private Button send;private BaziEngine.Chart chart;private List<BaziEngine.Rule> rules;private JSONArray history=new JSONArray();private JSONObject luckData;private boolean busy;private int generation;private DeepSeekClient.Cancellation cancellation;private String source,gender,birthplace;private String draft="",mode="chat",pendingSuggestion="";private boolean historyLoadFailed;
    public static void open(Activity activity, BaziEngine.Chart chart, String source, String gender,
                            String birthplace) {
        launch(activity, chart, source, gender, birthplace, -1);
    }

    public static void openStage(Activity activity, BaziEngine.Chart chart, String source, String gender,
                                 String birthplace, int stageIndex) {
        launch(activity, chart, source, gender, birthplace, stageIndex);
    }

    private static void launch(Activity activity, BaziEngine.Chart chart, String source, String gender,
                               String birthplace, int stageIndex) {
        Intent intent = new Intent(activity, BaziAiActivity.class);
        for (int i = 0; i < 4; i++) intent.putExtra("p" + i, chart.pillars[i]);
        intent.putExtra("source", source).putExtra("gender", gender).putExtra("birthplace", birthplace);
        intent.putExtra("bazi_stage", stageIndex);
        activity.startActivity(intent);
    }

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        try {
            chart = BaziEngine.chart(extra(0), extra(1), extra(2), extra(3));
            source = safe("source");
            gender = safe("gender");
            birthplace = safe("birthplace");
            rules = BaziEngine.rules(this, chart);
            load();
            loadLuckData();
            JSONObject stage = selectedStage();
            if (stage != null) {
                String suggested = "请结合我的命盘，聊聊" + stage.optString("ganzhi") + "大运（"
                    + BaziActivity.cycleWindow(stage) + "）。有哪些值得结合实际情况观察的方面？";
                if (draft.isEmpty()) {
                    draft = suggested;
                    saveDraft();
                } else if (!draft.contains(suggested)) {
                    pendingSuggestion = suggested;
                }
            }
            show();
        } catch (Exception unavailable) {
            finish();
        }
    }

    private JSONObject selectedStage() {
        int index = getIntent().getIntExtra("bazi_stage", -1);
        if (index < 1 || luckData == null || !luckData.optBoolean("available")) return null;
        JSONArray cycles = luckData.optJSONArray("cycles");
        if (cycles == null || index > cycles.length()) return null;
        JSONObject cycle = cycles.optJSONObject(index - 1);
        return cycle != null && cycle.optInt("index") == index ? cycle : null;
    }

    private String extra(int n){return getIntent().getStringExtra("p"+n);}
    private String safe(String key){String v=getIntent().getStringExtra(key);return v==null?"":v;}
    private void show() {
        mode = "chat";
        input = null;
        newestAnswer = null;
        page();
        content.addView(heading("白话解读", 32));

        JSONObject stage = selectedStage();
        LinearLayout basis = card(stage != null ? "所选大运" : "解读所用命盘");
        if (stage != null) {
            TextView selected = text(stage.optString("ganzhi") + "大运", 20, true);
            selected.setTextColor(JianYiUi.SEAL);
            basis.addView(selected);
            basis.addView(muted(BaziActivity.cycleWindow(stage) + "（北京时间）", 14));
        }
        basis.addView(text("年 " + chart.pillars[0] + "　月 " + chart.pillars[1] + "　日 " + chart.pillars[2]
            + "　时 " + chart.pillars[3], 15, true));
        if (stage == null && luckData != null && luckData.optBoolean("available")) {
            JSONObject now = luckData.optJSONObject("current_cycle");
            if (now != null && "within_cycle".equals(now.optString("status"))) {
                basis.addView(muted("当前大运 " + now.optString("ganzhi") + "　" + BaziActivity.cycleWindow(now), 14));
            } else if (now != null) {
                basis.addView(muted(now.optString("description"), 14));
            }
        }
        if (luckData == null || !luckData.optBoolean("available")) {
            basis.addView(muted(luckData == null ? "大运资料暂时无法核对。"
                : luckData.optString("reason", "请补充出生资料后重新排盘。"), 14));
        }
        content.addView(basis);
        addUtilityActions();

        for (int i = 0; i < history.length(); i++) {
            JSONObject row = history.optJSONObject(i);
            if (row == null) continue;
            boolean user = "user".equals(row.optString("role"));
            LinearLayout bubble = card(user ? "你问" : "白话解读");
            TextView body = text(row.optString("content"), 16, false);
            body.setTextIsSelectable(true);
            bubble.addView(body);
            if (!user) {
                newestAnswer = bubble;
                bubble.addView(muted("AI 生成  " + count(row.optString("content")) + " / 1000 字", 13));
                bubble.addView(button("查看排盘依据", false, view -> showRules()));
            }
            content.addView(bubble);
        }
        if(historyLoadFailed){content.addView(text("当前对话未能读取，原记录未改变；请返回后重试。",14,false));return;}
        if(history.length()>=MAX_ROUNDS*2){if(hasLegacy())content.addView(button("查看旧版对话记录",false,new View.OnClickListener(){public void onClick(View v){showLegacy();}}));content.addView(button("查看历史对话",false,new View.OnClickListener(){public void onClick(View v){showArchives();}}));content.addView(text("当前对话已完成 8 轮。可保留这段对话并开始新的讨论。",14,false));content.addView(button("保留记录并开始新对话",true,new View.OnClickListener(){public void onClick(View v){startNewConversation();}}));status=text("",13,false);content.addView(status);return;}
        LinearLayout composer=card(history.length()==0?"你想聊什么？":"继续追问");input=new EditText(this);BaziActivity.bookInput(input);input.setMinLines(2);input.setMaxLines(4);input.setGravity(Gravity.TOP);input.setInputType(InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_FLAG_MULTI_LINE);input.setFilters(new InputFilter[]{new AiReadingActivity.UnicodeQuestionFilter()});input.setHint("例如：我正在考虑换工作，该从哪些方面评估？");input.setText(draft);composer.addView(input);
        if(!pendingSuggestion.isEmpty()){final LinearLayout suggestedBlock=new LinearLayout(this);suggestedBlock.setOrientation(LinearLayout.VERTICAL);suggestedBlock.addView(text("已保留之前写的问题。你刚选的提问：",13,true));suggestedBlock.addView(text(pendingSuggestion,14,false));suggestedBlock.addView(button("添加这个问题",false,new View.OnClickListener(){public void onClick(View v){if(appendSuggestion(pendingSuggestion)){pendingSuggestion="";suggestedBlock.setVisibility(View.GONE);}}}));composer.addView(suggestedBlock);}

        counter=text(count(draft)+" / 500字",12,false);composer.addView(counter);input.addTextChangedListener(new TextWatcher(){public void beforeTextChanged(CharSequence s,int st,int c,int a){}public void onTextChanged(CharSequence s,int st,int b,int c){int n=count(String.valueOf(s));counter.setText(n+" / 500字");counter.setTextColor(n>500?0xffa33c35:JianYiUi.MUTED);draft=String.valueOf(s);saveDraft();}public void afterTextChanged(Editable e){}});
        composer.addView(muted("发送时，问题、命盘、排盘口径、可核对的出生时分、大运和本段对话会发给 DeepSeek，按你的账号计费。格式不符可能重试一次。", 14));
        send=button("获取白话解读",true,new View.OnClickListener(){public void onClick(View v){if(busy)cancel("本次请求已停止，问题已保留。");else send();}});composer.addView(send);content.addView(composer);status=text(AiSettings.hasKey(this)?"只在点击后联网，每次回答不超过1000字。":"尚未配置 API Key，可点击上方“AI 设置”。",13,false);content.addView(status);
        LinearLayout examples=card("不知道怎么问？");
        examples.addView(text("选择示例会添加到已有问题后面，你也可以修改。",13,false));examples.addView(quick("起运与大运","我什么时候起运？请结合我的命盘，说明目前大运值得留意的方向。"));examples.addView(quick("工作与选择","我在考虑工作方向，怎样结合我的实际优势和现实条件做选择？"));examples.addView(quick("合作与沟通","我和同事合作时怎样安排分工和沟通，减少误会？"));examples.addView(quick("学习与节奏","我想安排学习计划，怎样找到适合自己的节奏？"));
        content.addView(examples);
        if (history.length() > 0) content.addView(button("保留记录并开始新对话", false, view -> startNewConversation()));
        if(hasLegacy())content.addView(button("查看旧版对话记录",false,new View.OnClickListener(){public void onClick(View v){showLegacy();}}));
        content.addView(button("查看历史对话",false,new View.OnClickListener(){public void onClick(View v){showArchives();}}));

    }
    private void showRules(){keepDraft();mode="rules";page();content.addView(heading("命盘与参考资料", 29));content.addView(text("这里展示当前命盘及可供参考的资料，不能视为对 AI 回答每句话的逐条核验。旧回答可能使用过不同版本的资料。",14,false));content.addView(text(chart.summary(),15,true));if(luckData!=null&&luckData.optBoolean("available")){LinearLayout lc=card("本机起运与大运");lc.addView(text(luckDisplay(),14,false));content.addView(lc);}content.addView(text("目前未计算流年；大运和原局之间的完整关系也尚未由本机核定。",13,false));for(BaziEngine.Rule r:rules){LinearLayout c=card(r.id+" · "+r.title);c.addView(text(r.text,15,false));c.addView(text("出处："+r.source,12,false));content.addView(c);}content.addView(button("返回白话解读",true,new View.OnClickListener(){public void onClick(View v){show();}}));}
    private void send(){if(busy)return;final String q=input.getText().toString().trim();if(q.length()==0||count(q)>500){status.setText("请填写1至500字的问题。");return;}if(!AiSettings.hasKey(this)){keepDraft();status.setText("AI 解读尚未开启。设置完成后返回，当前输入会保留。");AiReadingActivity.settings(this);return;}keepDraft();
        final BaziReading reading;
        try {
            loadLuckData();
            JSONObject stage = selectedStage();
            reading = new BaziReading(chart, luckData, BaziInputContext.display(BaziInputContext.timeBasis(source)),
                rules, q, history, stage == null ? -1 : stage.getInt("index"));
        }catch(Exception e){status.setText("排盘资料未能整理，请返回重试。");return;}busy=true;input.setEnabled(false);send.setText("停止本次研习");status.setText("正在结合固定命盘与校订规则回答…");final int request=++generation;final DeepSeekClient.Cancellation token=new DeepSeekClient.Cancellation();cancellation=token;
        worker.submit(new Runnable(){public void run(){try{String key=AiSettings.readKey(getApplicationContext());final String answer=BaziReading.plainAnswer(DeepSeekClient.answer(key,reading.messages,token,reading.policy));runOnUiThread(new Runnable(){public void run(){if(request!=generation||token.isCancelled()||isFinishing())return;busy=false;cancellation=null;String oldHistory=history.toString();String oldDraft=draft;try{JSONArray updated=new JSONArray(oldHistory);updated.put(new JSONObject().put("role","user").put("content",q));updated.put(new JSONObject().put("role","assistant").put("content",answer));if(!prefs().edit().putString(storageKey(),updated.toString()).putString(draftKey(),"").commit())throw new IllegalStateException();history=updated;draft="";show();scroll.post(new Runnable(){public void run(){if(newestAnswer!=null)scroll.smoothScrollTo(0,newestAnswer.getTop());}});}catch(Exception e){prefs().edit().putString(storageKey(),oldHistory).putString(draftKey(),oldDraft).commit();draft=oldDraft;show();LinearLayout unsaved=card("回答已收到，暂未保存");TextView selectable=text(answer,16,false);selectable.setTextIsSelectable(true);unsaved.addView(selectable);content.addView(unsaved);status.setText("本机保存失败，请复制回答和问题后重试。");}}});}catch(final Exception e){runOnUiThread(new Runnable(){public void run(){if(request!=generation||isFinishing())return;busy=false;cancellation=null;show();status.setText(e instanceof DeepSeekClient.ApiException?e.getMessage():"研习未完成，请检查网络、密钥或余额。问题已保留。");}});}}});
    }
    private void loadLuckData(){try{BaziArchive.migrateRecent(this);BaziArchive.Record saved=BaziArchive.find(this,storageKey());luckData=BaziLuckContext.build(chart,source,gender,saved==null?"":saved.fortune);}catch(Exception e){try{luckData=new JSONObject().put("available",false).put("reason","原命盘数据暂时无法核对，请重新打开或重新排盘。");}catch(Exception ignored){luckData=null;}}}
    private String luckSummary(){if(luckData==null||!luckData.optBoolean("available"))return "大运暂未提供。";StringBuilder out=new StringBuilder(luckData.optString("direction"));JSONObject offset=luckData.optJSONObject("start_offset");if(offset!=null)out.append(" · 出生后约 ").append(offset.optInt("years")).append(" 年 ").append(offset.optInt("months")).append(" 个月 ").append(offset.optInt("days")).append(" 天 ").append(offset.optInt("hours")).append(" 小时起运");out.append("\n首次交运：").append(luckData.optString("first_start_time"));JSONObject current=luckData.optJSONObject("current_cycle");if(current!=null&&"within_cycle".equals(current.optString("status")))out.append("\n当前大运：").append(current.optString("ganzhi")).append("（以本机时间计算）");return out.toString();}
    private String luckDisplay(){if(luckData==null||!luckData.optBoolean("available"))return "本机暂未提供大运。";StringBuilder out=new StringBuilder(luckSummary()).append("\n\n");JSONArray cycles=luckData.optJSONArray("cycles");if(cycles!=null)for(int i=0;i<cycles.length();i++){JSONObject x=cycles.optJSONObject(i);if(x!=null)out.append(x.optInt("index")).append(" · ").append(x.optString("ganzhi")).append("　").append(x.optString("start_time")).append(" 至 ").append(x.optString("next_start_time")).append("前\n");}out.append("交运按计算时间切换；年份和虚岁仅作索引。");return out.toString();}
    private String storageKey(){return BaziInputContext.storageKey(chart.key(),source,gender,birthplace);}
    private android.content.SharedPreferences prefs(){return getSharedPreferences("jianyi_bazi_ai_v1",MODE_PRIVATE);}
    private String draftKey(){return "draft_"+storageKey();}
    private String sessionsKey(){return "sessions_"+storageKey();}
    private void load(){try{BaziArchive.restoreChats(this,storageKey());draft=prefs().getString(draftKey(),"");String raw=prefs().getString(storageKey(),"");if(raw.length()>0){JSONArray a=new JSONArray(raw);if(a.length()>MAX_ROUNDS*2||a.length()%2!=0)throw new IllegalArgumentException();history=a;}}catch(Exception ignored){historyLoadFailed=true;}}
    private void saveDraft(){if(chart!=null&&draft!=null&&draft.length()<=1000)prefs().edit().putString(draftKey(),draft).apply();}
    private void keepDraft(){if("chat".equals(mode)&&input!=null){draft=input.getText().toString();saveDraft();}}
    private void startNewConversation(){keepDraft();if(busy||historyLoadFailed)return;String raw=prefs().getString(sessionsKey(),"[]"),oldHistory=history.toString();try{JSONArray sessions=new JSONArray(raw);if(history.length()>0&&sessions.length()>=100){if(status!=null)status.setText("当前命盘的历史对话已达到 100 段，现有记录已保留。");return;}if(history.length()>0)sessions.put(new JSONObject().put("history",new JSONArray(oldHistory)).put("saved_at",System.currentTimeMillis()));if(!prefs().edit().putString(sessionsKey(),sessions.toString()).putString(storageKey(),"[]").commit())throw new IllegalStateException();history=new JSONArray();show();}catch(Exception e){prefs().edit().putString(sessionsKey(),raw).putString(storageKey(),oldHistory).commit();if(status!=null)status.setText("历史对话未能保存，请备份当前记录后重试。");}}
    private void showArchives(){keepDraft();mode="archives";page();content.addView(heading("历史对话", 29));try{final JSONArray sessions=new JSONArray(prefs().getString(sessionsKey(),"[]"));if(sessions.length()==0)content.addView(text("暂时没有归档对话。完成 8 轮后开始新对话，旧记录会保存在这里。",14,false));for(int i=sessions.length()-1;i>=0;i--){final int index=i;JSONObject session=sessions.getJSONObject(i);JSONArray rows=session.getJSONArray("history");String first=rows.length()>0?rows.getJSONObject(0).optString("content"):"未命名对话";if(count(first)>32)first=first.substring(0,first.offsetByCodePoints(0,32))+"…";String when=new java.text.SimpleDateFormat("yyyy-MM-dd HH:mm",java.util.Locale.CHINA).format(new java.util.Date(session.optLong("saved_at")));LinearLayout c=card(when);c.addView(text(first,15,false));c.addView(text((rows.length()/2)+" 轮问答",13,false));c.addView(button("查看这段对话",false,new View.OnClickListener(){public void onClick(View v){showArchive(sessions,index);}}));content.addView(c);}}catch(Exception e){content.addView(text("历史记录暂时无法读取，原数据未改变。",14,false));}content.addView(button("返回当前对话",true,new View.OnClickListener(){public void onClick(View v){show();}}));}
    private void showArchive(JSONArray sessions,int index){mode="archive_detail";page();content.addView(heading("历史对话", 29));try{JSONArray rows=sessions.getJSONObject(index).getJSONArray("history");for(int i=0;i<rows.length();i++){JSONObject row=rows.getJSONObject(i);LinearLayout bubble=card("user".equals(row.optString("role"))?"你问":"简易 · 白话解读");TextView body=text(row.optString("content"),15,false);body.setTextIsSelectable(true);bubble.addView(body);content.addView(bubble);}}catch(Exception e){content.addView(text("历史记录暂时无法读取，原数据未改变。",14,false));}content.addView(button("返回历史对话",true,new View.OnClickListener(){public void onClick(View v){showArchives();}}));}
    private boolean hasLegacy(){return getSharedPreferences("jianyi_bazi_ai_v1",MODE_PRIVATE).contains(chart.key());}
    private void showLegacy(){keepDraft();mode="legacy";page();content.addView(heading("旧版对话", 29));content.addView(text("旧版记录只按四柱保存，无法确认当时的出生资料和时间口径，因此不会自动带入新对话。原记录保留在本机。",14,false));try{JSONArray old=new JSONArray(getSharedPreferences("jianyi_bazi_ai_v1",MODE_PRIVATE).getString(chart.key(),"[]"));for(int i=0;i<old.length();i++){JSONObject row=old.optJSONObject(i);if(row==null)continue;LinearLayout bubble=card("user".equals(row.optString("role"))?"你问":"旧版 AI 解读");bubble.addView(text(row.optString("content"),15,false));content.addView(bubble);}}catch(Exception e){content.addView(text("旧记录暂时无法读取，原数据未改变。",14,false));}content.addView(button("返回当前对话",true,new View.OnClickListener(){public void onClick(View v){show();}}));}
    private void page() {
        LinearLayout frame = new LinearLayout(this);
        frame.setOrientation(LinearLayout.VERTICAL);
        frame.setBackgroundColor(JianYiUi.PAPER);
        frame.setFitsSystemWindows(true);
        frame.addView(BaziActivity.bookHeader(this, "八字解读", view -> onBackPressed()));
        scroll = new ScrollView(this);
        content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(dp(18), dp(14), dp(18), dp(28));
        scroll.addView(content);
        frame.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));
        setContentView(frame);
        JianYiUi.applySystemBars(this);
    }

    private void addUtilityActions() {
        LinearLayout actions = new LinearLayout(this);
        Button references = button("排盘依据", false, view -> showRules());
        actions.addView(references, new LinearLayout.LayoutParams(0, -2, 1f));
        Button settings = button("AI 设置", false, view -> {
            keepDraft();
            AiReadingActivity.settings(this);
        });
        LinearLayout.LayoutParams size = new LinearLayout.LayoutParams(0, -2, 1f);
        size.leftMargin = dp(8);
        actions.addView(settings, size);
        actions.setPadding(0,dp(8),0,0);
        content.addView(actions);
    }

    private LinearLayout card(String title) {
        return BaziActivity.bookCard(this, title);
    }
    private boolean appendSuggestion(String question){if(busy||input==null||question==null||question.isEmpty())return false;String old=input.getText().toString();String next=old.trim().isEmpty()?question:old+(old.endsWith("\n")?"":"\n")+question;if(count(next)>500){android.widget.Toast.makeText(this,"当前问题加上所选问题会超过 500 字，原内容已保留。",android.widget.Toast.LENGTH_LONG).show();return false;}input.setText(next);input.setSelection(input.length());return true;}
    private Button quick(String label,final String question){return button(label,false,new View.OnClickListener(){public void onClick(View v){appendSuggestion(question);}});}
    private TextView heading(String title, int size) {
        return BaziActivity.bookHeading(this, title, size);
    }

    private TextView text(String value, int size, boolean bold) {
        return BaziActivity.bookText(this, value, size, bold);
    }

    private TextView muted(String value, int size) {
        TextView label = text(value, size, false);
        label.setTextColor(JianYiUi.BOOK_MUTED);
        return label;
    }

    private Button button(String label, boolean primary, View.OnClickListener click) {
        return BaziActivity.bookButton(this, label, primary, click);
    }
    private int dp(int n){return Math.round(n*getResources().getDisplayMetrics().density);}private int count(String s){return s==null?0:s.codePointCount(0,s.length());}
    private void cancel(String message){if(!busy)return;generation++;busy=false;if(cancellation!=null)cancellation.cancel();cancellation=null;if(input!=null)input.setEnabled(true);if(send!=null)send.setText("获取白话解读");if(status!=null)status.setText(message);}
    private void hideKeyboard(){View v=getCurrentFocus();if(v!=null)((InputMethodManager)getSystemService(Context.INPUT_METHOD_SERVICE)).hideSoftInputFromWindow(v.getWindowToken(),0);}
    @Override public void onBackPressed(){if(busy)cancel("已停止请求，问题已保留。");if("archive_detail".equals(mode)){showArchives();return;}if(!"chat".equals(mode)){show();return;}keepDraft();super.onBackPressed();}
    @Override protected void onResume(){super.onResume();if("chat".equals(mode)&&status!=null&&!busy)status.setText(AiSettings.hasKey(this)?"只在点击后联网，每次回答不超过1000字。":"尚未配置 API Key，可点击上方“AI 设置”。");}
    @Override protected void onStop(){keepDraft();cancel("已停止后台请求，问题已保留。");super.onStop();}@Override protected void onDestroy(){cancel("");worker.shutdownNow();super.onDestroy();}
}
