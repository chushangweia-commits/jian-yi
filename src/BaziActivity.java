package com.jianyi.yixue.app;

import android.app.Activity;
import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import android.content.Context;
import android.content.res.ColorStateList;
import android.content.Intent;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.graphics.ColorFilter;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.graphics.drawable.StateListDrawable;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.style.ForegroundColorSpan;
import android.text.style.RelativeSizeSpan;
import android.text.style.TypefaceSpan;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.DatePicker;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.ArrayAdapter;
import android.widget.TextView;
import android.widget.TimePicker;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.json.JSONArray;
import org.json.JSONObject;

/** First-stage Bazi study and manual four-pillars entry. */
public final class BaziActivity extends Activity {
    private static final int SHEET_CARD = 0xfffcf8ef;
    private static final int LUCK_PAPER = 0xfff1e5d3;
    private static final Pattern BIRTH_CAPTION = Pattern.compile(
        "^(?:北京时间|公历) ([0-9]{4}-[0-9]{2}-[0-9]{2} [0-9]{2}:[0-9]{2})");
    private LinearLayout content;private Spinner[] pillars=new Spinner[4];private final Calendar solar=Calendar.getInstance();private TextView solarPreview;private Spinner gender,dayBoundary,solarMode;private EditText birthplace,dateInput,longitude;
    private boolean timeConfirmed,entryFromResult,resultFromArchive;private Button timeButton;private String screen="home";
    private BaziEngine.Chart shownChart;private String shownSource="",shownGender="",shownPlace="",shownFortune="";
    public static void open(Activity a){a.startActivity(new Intent(a,BaziActivity.class));}
    @Override public void onCreate(Bundle b){super.onCreate(b);showHome();}

    private void page(String title) {
        LinearLayout frame = new LinearLayout(this);
        frame.setOrientation(LinearLayout.VERTICAL);
        frame.setBackgroundColor(JianYiUi.PAPER);
        frame.setFitsSystemWindows(true);
        frame.addView(bookHeader(this, title, view -> onBackPressed()));

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(dp(18), dp(14), dp(18), dp(28));
        scroll.addView(content);
        frame.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
        if ("home".equals(screen)) frame.addView(JianYiHome.navigation(this, "bazi"));
        setContentView(frame);
        JianYiUi.applySystemBars(this);
    }

    private void showHome() {
        screen = "home";
        resultFromArchive = false;
        page("八字研习");
        content.addView(heading("八字", 34));
        content.addView(muted("从出生时间排出四柱，查看起运与大运。", 15));
        content.addView(button("新建排盘 · 填写出生时间", true, view -> showSolarEntry()));
        if(hasLast()){try{final BaziEngine.Chart last=lastChart();LinearLayout recent=card("最近命盘");recent.addView(text(last.summary(),16,true));recent.addView(text(lastSource(),13,false));recent.addView(button("继续查看",true,new View.OnClickListener(){public void onClick(View v){openLast("plain");}}));content.addView(recent);}catch(Exception ignored){}}
        content.addView(button("查看已保存的命盘",false,new View.OnClickListener(){public void onClick(View v){showArchive();}}));
        LinearLayout p=card("其他录入方式");p.addView(text("已有核对过的完整四柱时，可手动录入；手动四柱暂不能计算大运。",14,false));p.addView(button("手动录入四柱",false,new View.OnClickListener(){public void onClick(View v){showEntry();}}));content.addView(p);
        content.addView(fourPillarGuide());
        LinearLayout reading=card("解读");reading.addView(text("围绕工作、沟通或生活中的具体问题，结合四柱与《子平真诠》研习。",14,false));Button readLast=button("解读最近命盘",hasLast(),new View.OnClickListener(){public void onClick(View v){openLast("ai");}});readLast.setEnabled(hasLast());reading.addView(readLast);content.addView(reading);
        LinearLayout professional=card("专业盘");professional.addView(text("查看四柱、十神、藏干、月令与本轮规则依据；专业信息与白话结论分开呈现。",14,false));professional.addView(button("查看最近专业盘",false,new View.OnClickListener(){public void onClick(View v){openLast("pro");}}));content.addView(professional);
        LinearLayout study=card("八字学堂");study.addView(text("图解五行、天干阴阳、十神来源、四柱位置与月令入口。",14,false));study.addView(button("开始图解学习",false,new View.OnClickListener(){public void onClick(View v){showLessons();}}));content.addView(study);
        LinearLayout n=card("关于排盘时间");n.addView(text("可直接使用北京时间，也可选择输入出生地经度进行真太阳时校正。两种口径可能在时辰或节气交接附近得到不同结果。",14,false));content.addView(n);
    }
    private void showLessons(){screen="lessons";page("八字基础 · 图解");content.addView(new RelationView(this));
        lesson("01 · 五行关系","木生火、火生土、土生金、金生水、水生木；相克按木克土、土克水、水克火、火克金、金克木。先认关系，再谈十神。","记忆：同我为比劫，我生为食伤，我克为财，克我为官杀，生我为印。" );
        lesson("02 · 天干阴阳","甲丙戊庚壬为阳，乙丁己辛癸为阴。十神正偏由五行关系与阴阳同异共同决定。","同类阴阳相同多称偏，阴阳相异多称正；比劫、食伤另有各自名称。" );
        lesson("03 · 四柱位置","年、月、日、时四柱各由一个天干和一个地支构成。日干称日主，是计算其他干支十神的参照点。","手动排盘只接受六十甲子中的合法干支组合。" );
        lesson("04 · 地支藏干","地支内部含一个或多个天干。界面依次列出藏干和相对日主的十神，第一位作为本气。","藏干是结构信息，不代表其中每个十神都同样有力。" );
        lesson("05 · 月令格局","《子平真诠》以月令为定格入口。本版显示月支本气相对日主的十神，再筛选对应规则。","这里的‘用神’是月令定格之神，不与其他流派的扶抑用神混用。" );
        content.addView(button("进入公历排盘",true,new View.OnClickListener(){public void onClick(View v){showSolarEntry();}}));
    }
    private void lesson(String title,String body,String memory){LinearLayout c=card(title);c.addView(text(body,15,false));TextView m=text(memory,14,true);m.setTextColor(JianYiUi.ACCENT);c.addView(m);content.addView(c);}
    private void showSolarEntry(){showSolarEntry("","","");}
    private void showSolarEntry(String savedSource,String savedGender,String savedPlace){entryFromResult=savedSource!=null&&!savedSource.isEmpty()&&shownChart!=null;screen="entry";page("公历出生时间");
        java.util.regex.Matcher saved=java.util.regex.Pattern.compile("(?:北京时间|公历)\\s*(\\d{4})-(\\d{2})-(\\d{2})\\s+(\\d{2}):(\\d{2})").matcher(savedSource==null?"":savedSource);
        boolean restored=saved.find();timeConfirmed=restored;
        if(restored){try{solar.set(Calendar.DAY_OF_MONTH,1);solar.set(Integer.parseInt(saved.group(1)),Integer.parseInt(saved.group(2))-1,Integer.parseInt(saved.group(3)),Integer.parseInt(saved.group(4)),Integer.parseInt(saved.group(5)));}catch(Exception e){restored=false;timeConfirmed=false;}}
        if(!restored){solar.set(1990,0,1,8,0);}
        dayBoundary=null;solarMode=null;longitude=null;dateInput=null;
        content.addView(text("填写公历出生资料，先查看命盘；想看起运和大运，请在下方选择性别。默认使用北京时间。",15,false));
        LinearLayout pick=card("出生日期和时间");dateInput=new EditText(this);bookInput(dateInput);dateInput.setSingleLine(true);dateInput.setSelectAllOnFocus(true);dateInput.setInputType(android.text.InputType.TYPE_CLASS_DATETIME|android.text.InputType.TYPE_DATETIME_VARIATION_DATE);dateInput.setHint("例如 1992-08-20");pick.addView(dateInput,new LinearLayout.LayoutParams(-1,dp(56)));pick.addView(button("确认输入日期",false,new View.OnClickListener(){public void onClick(View v){applyTypedDate();}}));
        pick.addView(button("也可以打开日历选择",false,new View.OnClickListener(){public void onClick(View v){new DatePickerDialog(BaziActivity.this,new DatePickerDialog.OnDateSetListener(){public void onDateSet(DatePicker d,int y,int m,int day){solar.set(Calendar.DAY_OF_MONTH,1);solar.set(y,m,day);syncDateInput();updateSolarPreview();}},solar.get(Calendar.YEAR),solar.get(Calendar.MONTH),solar.get(Calendar.DAY_OF_MONTH)).show();}}));
        timeButton=button("选择出生时分",false,new View.OnClickListener(){public void onClick(View v){new TimePickerDialog(BaziActivity.this,new TimePickerDialog.OnTimeSetListener(){public void onTimeSet(TimePicker t,int h,int m){solar.set(Calendar.HOUR_OF_DAY,h);solar.set(Calendar.MINUTE,m);timeConfirmed=true;timeButton.setText(String.format(Locale.CHINA,"出生时间 %02d:%02d · 点击修改",h,m));updateSolarPreview();}},solar.get(Calendar.HOUR_OF_DAY),solar.get(Calendar.MINUTE),true).show();}});if(restored)timeButton.setText(String.format(Locale.CHINA,"出生时间 %02d:%02d · 点击修改",solar.get(Calendar.HOUR_OF_DAY),solar.get(Calendar.MINUTE)));pick.addView(timeButton);
        pick.addView(button("不确定出生时间怎么办？",false,new View.OnClickListener(){public void onClick(View v){JianYiUi.showDialog(BaziActivity.this,JianYiUi.dialogBuilder(BaziActivity.this).setTitle("出生时间不确定").setMessage("时柱和起运时间会受到出生时分影响，目前需要确认具体时间后才能生成完整命盘。建议先向家人或出生证明核实，再回来填写。\n\n如果你已经有其他工具核对过的完整四柱，也可以在本页选择“改用手动四柱”；手动盘暂不能计算大运。").setPositiveButton("知道了",null).create());}}));content.addView(pick);
        LinearLayout genderCard=card("是否排起运和大运");genderCard.addView(text("选择性别用于按本版传统排运规则确定顺逆，不改变原局四柱。也可以暂不排大运。",14,false));gender=new Spinner(this);gender.setAdapter(new ArrayAdapter<String>(this,android.R.layout.simple_spinner_dropdown_item,new String[]{"性别不指定（不排大运）","男","女"}));genderCard.addView(gender,new LinearLayout.LayoutParams(-1,dp(52)));content.addView(genderCard);
        solarPreview=text("",15,true);LinearLayout preview=card("排盘前确认");preview.addView(solarPreview);content.addView(preview);
        LinearLayout profile=card("高级设置（选填）");
        profile.addView(text("一般情况保持默认即可：使用北京时间，23:00 后按当天计日。",14,false));
        final LinearLayout advanced=new LinearLayout(this);advanced.setOrientation(LinearLayout.VERTICAL);
        final Button advancedToggle=button("查看时间口径和出生地",false,null);
        boolean showAdvanced=savedSource!=null&&(savedSource.contains("23:00换日")||BaziInputContext.timeBasis(savedSource).equals("apparent_solar")||(savedPlace!=null&&!savedPlace.isEmpty()));
        advanced.setVisibility(showAdvanced?View.VISIBLE:View.GONE);if(showAdvanced)advancedToggle.setText("收起高级设置");
        advancedToggle.setOnClickListener(new View.OnClickListener(){public void onClick(View v){boolean open=advanced.getVisibility()!=View.VISIBLE;advanced.setVisibility(open?View.VISIBLE:View.GONE);advancedToggle.setText(open?"收起高级设置":"查看时间口径和出生地");}});profile.addView(advancedToggle);
        advanced.addView(text("换日口径",14,true));dayBoundary=new Spinner(this);dayBoundary.setAdapter(new ArrayAdapter<String>(this,android.R.layout.simple_spinner_dropdown_item,new String[]{"晚子时按当天（23:00不换日）","子初换日（23:00换日）"}));dayBoundary.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener(){public void onItemSelected(android.widget.AdapterView<?> p,View v,int pos,long id){updateSolarPreview();}public void onNothingSelected(android.widget.AdapterView<?> p){}});advanced.addView(dayBoundary,new LinearLayout.LayoutParams(-1,dp(52)));
        birthplace=new EditText(this);bookInput(birthplace);birthplace.setHint("出生地（选填，例如：浙江杭州）");birthplace.setSingleLine(true);advanced.addView(birthplace,new LinearLayout.LayoutParams(-1,dp(56)));
        advanced.addView(text("排盘时间",14,true));solarMode=new Spinner(this);solarMode.setAdapter(new ArrayAdapter<String>(this,android.R.layout.simple_spinner_dropdown_item,new String[]{"使用标准北京时间","按经度校正真太阳时"}));advanced.addView(solarMode,new LinearLayout.LayoutParams(-1,dp(52)));
        longitude=new EditText(this);bookInput(longitude);longitude.setHint("填写出生地经度，例如杭州 120.16");longitude.setSingleLine(true);longitude.setInputType(android.text.InputType.TYPE_CLASS_NUMBER|android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL|android.text.InputType.TYPE_NUMBER_FLAG_SIGNED);advanced.addView(longitude,new LinearLayout.LayoutParams(-1,dp(56)));
        final TextView solarHelp=text("选用真太阳时时，请填写出生地经度。出生地文字不会自动换算经度；接近时辰或节气交接时，两种时间口径可能影响排盘。",13,false);advanced.addView(solarHelp);advanced.addView(text("本版按输入的北京时间计算；海外出生或涉及历史夏令时时，请先确认并换算时间。",13,false));
        solarMode.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener(){public void onItemSelected(android.widget.AdapterView<?> p,View v,int pos,long id){longitude.setVisibility(pos==1?View.VISIBLE:View.GONE);solarHelp.setVisibility(pos==1?View.VISIBLE:View.GONE);updateSolarPreview();}public void onNothingSelected(android.widget.AdapterView<?> p){}});longitude.addTextChangedListener(new android.text.TextWatcher(){public void beforeTextChanged(CharSequence s,int start,int count,int after){}public void onTextChanged(CharSequence s,int start,int before,int count){updateSolarPreview();}public void afterTextChanged(android.text.Editable e){}});profile.addView(advanced);content.addView(profile);
        content.addView(button("使用此公历时间排盘",true,new View.OnClickListener(){public void onClick(View v){showSolarChart();}}));
        if(savedSource!=null&&savedSource.contains("23:00换日"))dayBoundary.setSelection(1);
        if("男".equals(savedGender))gender.setSelection(1);else if("女".equals(savedGender))gender.setSelection(2);
        if(savedPlace!=null)birthplace.setText(savedPlace);
        if(BaziInputContext.timeBasis(savedSource).equals("apparent_solar")){java.util.regex.Matcher lm=java.util.regex.Pattern.compile("经度\\s*(-?\\d+(?:\\.\\d+)?)").matcher(savedSource);if(lm.find()){longitude.setText(lm.group(1));solarMode.setSelection(1);}}
        content.addView(button("改用手动四柱",false,new View.OnClickListener(){public void onClick(View v){showEntry();}}));if(restored)syncDateInput();else dateInput.setText("");updateSolarPreview();dateInput.addTextChangedListener(new android.text.TextWatcher(){public void beforeTextChanged(CharSequence s,int start,int count,int after){}public void onTextChanged(CharSequence s,int start,int before,int count){String current=String.format(Locale.CHINA,"%04d-%02d-%02d",solar.get(Calendar.YEAR),solar.get(Calendar.MONTH)+1,solar.get(Calendar.DAY_OF_MONTH));if(!current.equals(s.toString()))solarPreview.setText("日期已修改。点击“确认输入日期”刷新预览；点击排盘时也会自动确认。");}public void afterTextChanged(android.text.Editable e){}});
    }
    private void syncDateInput(){if(dateInput!=null)dateInput.setText(String.format(Locale.CHINA,"%04d-%02d-%02d",solar.get(Calendar.YEAR),solar.get(Calendar.MONTH)+1,solar.get(Calendar.DAY_OF_MONTH)));}
    private boolean applyDate(boolean notify){try{String raw=dateInput.getText().toString().trim();String[] p=raw.split("[-/.]");if(p.length!=3)throw new IllegalArgumentException();int y=Integer.parseInt(p[0]),m=Integer.parseInt(p[1]),d=Integer.parseInt(p[2]);if(y<1900||y>2100)throw new IllegalArgumentException();Calendar check=(Calendar)solar.clone();check.setLenient(false);check.set(Calendar.DAY_OF_MONTH,1);check.set(Calendar.YEAR,y);check.set(Calendar.MONTH,m-1);check.set(Calendar.DAY_OF_MONTH,d);check.getTime();solar.set(Calendar.DAY_OF_MONTH,1);solar.set(y,m-1,d);syncDateInput();updateSolarPreview();if(notify)android.widget.Toast.makeText(this,"日期已应用",android.widget.Toast.LENGTH_SHORT).show();return true;}catch(Exception e){android.widget.Toast.makeText(this,"请输入1900至2100年的有效日期，例如 1992-08-20。",android.widget.Toast.LENGTH_LONG).show();return false;}}
    private void applyTypedDate(){applyDate(true);}
    private int sect(){return dayBoundary!=null&&dayBoundary.getSelectedItemPosition()==1?1:2;}
    private String boundaryLabel(){return sect()==1?"子初换日（23:00换日）":"晚子时按当天（23:00不换日）";}
    private BaziEngine.SolarAdjustment adjustment(){if(solarMode==null||solarMode.getSelectedItemPosition()==0)return null;return BaziEngine.solarTime(solar.get(Calendar.YEAR),solar.get(Calendar.MONTH)+1,solar.get(Calendar.DAY_OF_MONTH),solar.get(Calendar.HOUR_OF_DAY),solar.get(Calendar.MINUTE),Double.parseDouble(longitude.getText().toString().trim()));}
    private void updateSolarPreview(){if(solarPreview==null)return;try{int y=solar.get(Calendar.YEAR),m=solar.get(Calendar.MONTH)+1,d=solar.get(Calendar.DAY_OF_MONTH),h=solar.get(Calendar.HOUR_OF_DAY),minute=solar.get(Calendar.MINUTE);if(dateInput!=null&&!String.format(Locale.CHINA,"%04d-%02d-%02d",y,m,d).equals(dateInput.getText().toString())){solarPreview.setText("请填写出生日期并应用；点击排盘时也会自动应用。");return;}if(!timeConfirmed){solarPreview.setText("日期已选择，请确认出生时分后查看四柱预览。");return;}BaziEngine.SolarAdjustment a=adjustment();BaziEngine.Chart c=BaziEngine.fromSolarAdjusted(y,m,d,h,minute,sect(),a);String adjust=a==null?"\n使用北京时间":"\n"+a.detail();solarPreview.setText(String.format(Locale.CHINA,"北京时间 %04d-%02d-%02d %02d:%02d%s\n四柱预览　%s　%s　%s　%s\n换日　%s",y,m,d,h,minute,adjust,c.pillars[0],c.pillars[1],c.pillars[2],c.pillars[3],boundaryLabel()));}catch(Exception e){solarPreview.setText("请填写有效出生地经度（-180 至 180），再查看校时预览。");}}
    private void showSolarChart(){if(!applyDate(false))return;if(!timeConfirmed){android.widget.Toast.makeText(this,"请先选择并确认出生时分。",android.widget.Toast.LENGTH_LONG).show();return;}try{int y=solar.get(Calendar.YEAR),m=solar.get(Calendar.MONTH)+1,d=solar.get(Calendar.DAY_OF_MONTH),h=solar.get(Calendar.HOUR_OF_DAY),minute=solar.get(Calendar.MINUTE);BaziEngine.SolarAdjustment a=adjustment();String source=String.format(Locale.CHINA,"北京时间 %04d-%02d-%02d %02d:%02d · %s · 年月按北京时间节气，日时按所选时间 · %s",y,m,d,h,minute,a==null?"未校正真太阳时":a.detail(),boundaryLabel());String g=String.valueOf(gender.getSelectedItem()),fortune="";if(gender.getSelectedItemPosition()>0)fortune=BaziEngine.fortune(y,m,d,h,minute,gender.getSelectedItemPosition()==1?1:0,sect()).text();renderChart(BaziEngine.fromSolarAdjusted(y,m,d,h,minute,sect(),a),source,g,birthplace.getText().toString().trim(),fortune);}catch(Exception e){android.widget.Toast.makeText(this,"排盘未完成，请检查日期、时间和经度。",android.widget.Toast.LENGTH_LONG).show();}}
    private void showEntry(){screen="manual";page("手动四柱录入");content.addView(text("按年、月、日、时依次选择已核对的四柱；本功能用于研习，不会反推出生时间。",15,false));
        String[] labels={"年柱","月柱","日柱","时柱"};String[] cycle=BaziEngine.cycle();
        for(int i=0;i<4;i++){LinearLayout row=card(labels[i]);Spinner s=new Spinner(this);ArrayAdapter<String> adapter=new ArrayAdapter<String>(this,android.R.layout.simple_spinner_dropdown_item,cycle);s.setAdapter(adapter);s.setSelection(new int[]{0,2,4,6}[i]);pillars[i]=s;row.addView(s,new LinearLayout.LayoutParams(-1,dp(52)));content.addView(row);}
        content.addView(button("生成本机排盘",true,new View.OnClickListener(){public void onClick(View v){showChart();}}));
    }
    private void showChart(){try{final BaziEngine.Chart chart=BaziEngine.chart(value(0),value(1),value(2),value(3));String warning=BaziInputContext.manualWarnings(chart.pillars);if(!warning.isEmpty()){JianYiUi.showDialog(this,JianYiUi.dialogBuilder(this).setTitle("请核对手动四柱").setMessage(warning+"\n\n若这是你有意录入的研习盘，可以继续；也可返回修改。").setNegativeButton("返回修改",null).setPositiveButton("仍然继续",new android.content.DialogInterface.OnClickListener(){public void onClick(android.content.DialogInterface d,int w){showManualResult(chart);}}).create());return;}showManualResult(chart);}catch(Exception e){android.widget.Toast.makeText(this,"四柱未能生成，请重新选择。",android.widget.Toast.LENGTH_LONG).show();}}
    private void showManualResult(BaziEngine.Chart chart){try{renderChart(chart,"手动四柱 · 请自行确认历法与校时口径","性别不指定","");}catch(Exception e){android.widget.Toast.makeText(this,"四柱未能生成，请重新选择。",android.widget.Toast.LENGTH_LONG).show();}}
    private void renderChart(final BaziEngine.Chart c,final String source,final String genderValue,final String place)throws Exception{renderChart(c,source,genderValue,place,"");}
    private void renderChart(BaziEngine.Chart chart, String source, String genderValue, String place,
                             String fortune) throws Exception {
        shownChart = chart;
        shownSource = source;
        shownGender = genderValue;
        shownPlace = place;
        shownFortune = fortune;
        screen = "result";
        saveLast(chart, source, genderValue, place, fortune);

        page("八字命盘");
        content.addView(heading("八字", 34));
        content.addView(muted(birthCaption(source, genderValue), 14));

        JSONObject luckData = BaziLuckContext.build(chart, source, genderValue, fortune);
        if (luckData.optBoolean("available")) {
            addLuckOverview(chart, source, genderValue, place, luckData);
        } else {
            LinearLayout luck = card("起运与大运");
            luck.addView(text(luckData.optString("reason", "请补充出生资料后重新排盘。"), 14, false));
            luck.addView(button("补充出生资料", false, view -> showSolarEntry(source, genderValue, place)));
            content.addView(luck);
        }

        LinearLayout plate = card("你的四柱");
        LinearLayout pillarsRow = new LinearLayout(this);
        String[] names = {"年柱", "月柱", "日柱", "时柱"};
        for (int i = 0; i < 4; i++) {
            pillarsRow.addView(pillarCell(names[i], chart.pillars[i], i == 2), pillarWeight(i));
        }
        plate.addView(pillarsRow);
        plate.addView(muted("每柱上方是天干，下方是地支。日柱的天干“" + chart.dayMaster + "”叫日主。", 14));
        plate.addView(button("查看四柱与专业依据", false, view -> {
            try {
                showProfessional(chart, source, genderValue, place, fortune);
            } catch (Exception unavailable) {
                android.widget.Toast.makeText(this, "专业依据暂时无法读取。", android.widget.Toast.LENGTH_SHORT).show();
            }
        }));
        content.addView(plate);
        content.addView(button("问 AI 一个具体问题", !luckData.optBoolean("available"),
            view -> BaziAiActivity.open(this, chart, source, genderValue, place)));

        LinearLayout clues = card("从哪里看起");
        List<BaziEngine.Insight> insights = BaziEngine.insights(chart);
        for (BaziEngine.Insight insight : insights) {
            TextView label = text(insight.title, 15, true);
            label.setTextColor(JianYiUi.SEAL);
            clues.addView(label);
            clues.addView(text(insight.summary, 15, false));
            clues.addView(muted(insight.meaning, 14));
        }
        LinearLayout evidence = new LinearLayout(this);
        evidence.setOrientation(LinearLayout.VERTICAL);
        evidence.setVisibility(View.GONE);
        for (BaziEngine.Insight insight : insights) {
            evidence.addView(text(insight.title, 15, true));
            evidence.addView(text(insight.evidence, 14, false));
            evidence.addView(muted(insight.boundary, 14));
        }
        Button evidenceButton = button("查看判断依据", false, view -> {
            boolean open = evidence.getVisibility() != View.VISIBLE;
            evidence.setVisibility(open ? View.VISIBLE : View.GONE);
            ((Button)view).setText(open ? "收起判断依据" : "查看判断依据");
        });
        clues.addView(evidenceButton);
        clues.addView(evidence);
        content.addView(clues);
        LinearLayout example = card("通用思考示例");
        example.addView(text(exampleForGod(chart.monthGod), 15, false));
        example.addView(muted("这是一条通用示例。", 14));
        content.addView(example);

        LinearLayout input = card("排盘资料");
        input.addView(text(source, 14, false));
        if (BaziInputContext.needsSolarRecalculation(source)) {
            input.addView(text("旧版真太阳时排盘的节气交接口径已调整。出生在节气交接附近时，可以重新核对出生时间和经度。", 14, true));
        }
        if (!place.isEmpty()) input.addView(muted("出生地 " + place, 14));
        if ("男".equals(genderValue) || "女".equals(genderValue)) {
            input.addView(muted("排运用性别 " + genderValue, 14));
        }
        input.addView(button("重新选择公历时间", false, view -> showSolarEntry(source, genderValue, place)));
        input.addView(button("手动校正四柱", false, view -> showEntry()));
        content.addView(input);
    }

    private static String birthCaption(String source, String genderValue) {
        Matcher matcher = BIRTH_CAPTION.matcher(source);
        if (!matcher.find()) return source.startsWith("手动四柱") ? "手动四柱" : "已保存命盘";
        String genderLabel = "男".equals(genderValue) || "女".equals(genderValue) ? "　" + genderValue : "";
        String basis = BaziInputContext.timeBasis(source);
        String clock = "apparent_solar".equals(basis) ? "含真太阳时校正"
            : "unknown".equals(basis) ? "旧版记录" : "北京时间";
        return matcher.group(1) + genderLabel + "　" + clock;
    }

    private void addLuckOverview(BaziEngine.Chart chart, String source, String genderValue, String place,
                                 JSONObject data) {
        JSONObject now = data.optJSONObject("current_cycle");
        int currentIndex = currentStep(data);
        LinearLayout hero = card(null);
        FrameLayout banner = new FrameLayout(this);
        banner.setBackgroundColor(LUCK_PAPER);
        LinearLayout.LayoutParams bannerSize = new LinearLayout.LayoutParams(-1, -2);
        bannerSize.topMargin = dp(12);
        banner.setLayoutParams(bannerSize);
        banner.addView(new LuckRings(this), new FrameLayout.LayoutParams(-1,-1));
        hero.setBackgroundColor(android.graphics.Color.TRANSPARENT);
        TextView label = text(currentIndex > 0 ? "当前大运" : "起运与大运", 14, true);
        label.setTextColor(JianYiUi.SEAL);
        hero.addView(label);
        if (currentIndex > 0) {
            hero.addView(heading(now.optString("ganzhi"), 40));
            hero.addView(text(dateOnly(now.optString("start_time")) + " 至 " + dateOnly(now.optString("next_start_time")) + "交运前",
                15, true));
        } else if (now != null) {
            hero.addView(text(now.optString("description"), 15, false));
        }
        addDivider(hero, JianYiUi.PAPER_LINE, 6);
        hero.addView(muted("首次交运 " + data.optString("first_start_time"), 14));
        hero.addView(muted(startOffset(data), 14));
        banner.addView(hero);
        content.addView(banner);

        LinearLayout timeline = new LinearLayout(this);
        timeline.setOrientation(LinearLayout.VERTICAL);
        timeline.setPadding(0, dp(17), 0, dp(3));
        timeline.addView(heading("大运时间轴", 21));

        JSONArray cycles = data.optJSONArray("cycles");
        if (cycles != null && cycles.length() > 0) {
            int active = currentIndex > 0 ? currentIndex - 1
                : now != null && "after_eighth".equals(now.optString("status")) ? cycles.length() - 1 : 0;
            int count = Math.min(3, cycles.length());
            int start = Math.max(0, Math.min(active - 1, cycles.length() - count));
            LinearLayout markers = new LinearLayout(this);
            markers.setPadding(0, dp(8), 0, 0);
            timeline.addView(markers);
            LinearLayout focus = new LinearLayout(this);
            focus.setOrientation(LinearLayout.VERTICAL);
            Button[] stages = new Button[count];
            for (int i = 0; i < count; i++) {
                int slot = i;
                JSONObject cycle = cycles.optJSONObject(start + i);
                if (cycle == null) continue;
                Button stage = stageButton(cycle, cycle.optInt("index") == currentIndex);
                LinearLayout.LayoutParams size = new LinearLayout.LayoutParams(0, -2, 1f);
                if (i > 0) size.leftMargin = dp(4);
                markers.addView(stage, size);
                stages[i] = stage;
                stage.setOnClickListener(view -> {
                    for (int j = 0; j < stages.length; j++) {
                        if (stages[j] != null) stages[j].setSelected(j == slot);
                    }
                    showStageFocus(focus, chart, source, genderValue, place, cycle);
                });
            }
            timeline.addView(focus);
            Button selected = stages[active - start];
            if (selected != null) selected.performClick();
        }
        timeline.addView(button("查看完整大运", false,
            view -> showLuckTimeline(chart, source, genderValue, place, data)));
        content.addView(timeline);
    }

    private Button stageButton(JSONObject cycle, boolean current) {
        String start = cycle.optString("start_time");
        String firstLine = start.length() >= 4 ? start.substring(0,4) + " 起" : "第" + cycle.optInt("index") + "步";
        String ganzhi = cycle.optString("ganzhi");
        String label = firstLine + "\n" + ganzhi + (current ? "（当前）" : "");
        SpannableString styled = new SpannableString(label);
        styled.setSpan(new RelativeSizeSpan(.78f), 0, firstLine.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        styled.setSpan(new ForegroundColorSpan(JianYiUi.BOOK_MUTED), 0, firstLine.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        styled.setSpan(new TypefaceSpan("serif"), firstLine.length()+1, firstLine.length()+1+ganzhi.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        if (current) {
            styled.setSpan(new RelativeSizeSpan(.72f), firstLine.length()+1+ganzhi.length(), label.length(),
                Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        }
        Button button = new Button(this);
        button.setAllCaps(false);
        button.setTextSize(16);
        button.setText(styled);
        button.setMinHeight(dp(60));
        button.setMinimumHeight(dp(60));
        button.setPadding(dp(4),dp(11),dp(4),dp(4));
        button.setElevation(0f);
        button.setStateListAnimator(null);
        button.setGravity(Gravity.CENTER);
        button.setBackground(new RippleDrawable(ColorStateList.valueOf(0x2293382e), new StageRail(this), null));
        button.setTextColor(new ColorStateList(new int[][] {{android.R.attr.state_selected},{}},
            new int[] {JianYiUi.SEAL, JianYiUi.BOOK_INK}));
        button.setContentDescription((current ? "当前大运，" : "") + ganzhi + "，" + cycleWindow(cycle));
        return button;
    }

    private void showStageFocus(LinearLayout target, BaziEngine.Chart chart, String source, String gender,
                                String place, JSONObject cycle) {
        String ganzhi = cycle.optString("ganzhi");
        String tenGod = cycle.optString("stem_ten_god");
        target.removeAllViews();
        TextView timing = text(ganzhi + "大运　" + cycleWindow(cycle), 14, true);
        timing.setPadding(0, dp(6), 0, dp(2));
        timing.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        target.addView(timing);
        if (!tenGod.isEmpty() && !ganzhi.isEmpty()) {
            target.addView(muted("运干“" + ganzhi.substring(0, 1) + "”相对日主是" + tenGod
                + "。可从" + plainTheme(tenGod) + "切入提问。", 14));
        }
        target.addView(button("问 AI 这一运", true,
            view -> BaziAiActivity.openStage(this, chart, source, gender, place, cycle.optInt("index"))));
    }

    private void showLuckTimeline(BaziEngine.Chart chart, String source, String genderValue, String place,
                                  JSONObject data) {
        screen = "luck";
        page("大运时间轴");
        content.addView(heading("完整大运", 32));
        content.addView(muted("首次交运 " + data.optString("first_start_time") + "（北京时间）", 15));
        content.addView(muted("按交运时刻切换。点选任一步，查看这一阶段的排盘依据。", 14));

        JSONObject now = data.optJSONObject("current_cycle");
        int currentIndex = currentStep(data);
        if (now != null && currentIndex < 0) {
            content.addView(text(now.optString("description"), 14, false));
        }
        JSONArray cycles = data.optJSONArray("cycles");
        if (cycles == null) return;
        for (int i = 0; i < cycles.length(); i++) {
            JSONObject cycle = cycles.optJSONObject(i);
            if (cycle == null) continue;
            boolean current = cycle.optInt("index") == currentIndex;
            String label = cycle.optString("ganzhi") + "大运" + (current ? "（当前）" : "");
            LinearLayout row = card(label);
            row.addView(muted(cycleWindow(cycle), 14));
            row.addView(button("查看这一运", false, view -> {
                LinearLayout focus = new LinearLayout(this);
                focus.setOrientation(LinearLayout.VERTICAL);
                focus.setPadding(dp(18),dp(4),dp(18),dp(14));
                showStageFocus(focus, chart, source, genderValue, place, cycle);
                JianYiUi.showDialog(this, JianYiUi.dialogBuilder(this)
                    .setTitle(label).setView(focus).setNegativeButton("关闭",null).create());
            }));
            content.addView(row);
        }
    }

    private static int currentStep(JSONObject data) {
        JSONObject current = data.optJSONObject("current_cycle");
        return current != null && "within_cycle".equals(current.optString("status")) ? current.optInt("index", -1) : -1;
    }

    static String cycleWindow(JSONObject cycle) {
        return cycle.optString("start_time") + " 至 " + cycle.optString("next_start_time") + "前";
    }

    private static String dateOnly(String time) {
        return time.length() >= 10 ? time.substring(0, 10).replace('-', '.') : time;
    }

    private static String startOffset(JSONObject data) {
        JSONObject offset = data.optJSONObject("start_offset");
        if (offset == null) return data.optString("direction");
        StringBuilder age = new StringBuilder();
        String[] keys = {"years","months","days","hours"};
        String[] units = {"年","个月","天","小时"};
        for (int i = 0; i < keys.length; i++) {
            int value = offset.optInt(keys[i]);
            if (value > 0) age.append(value).append(units[i]);
        }
        if (age.length() == 0) age.append("0小时");
        return "出生后约" + age + "起运　" + data.optString("direction");
    }

    private String plainTheme(String god){if("比肩".equals(god))return "自主选择、同伴关系与边界";if("劫财".equals(god))return "竞争合作与资源分配";if("食神".equals(god))return "技能输出、表达与生活节奏";if("伤官".equals(god))return "表达创新，以及如何与规则相处";if("正财".equals(god))return "稳定执行、现实安排与资源管理";if("偏财".equals(god))return "机会判断、资源调度与行动效率";if("正官".equals(god))return "责任、秩序与长期规则";if("七杀".equals(god))return "压力、行动力与约束的平衡";if("正印".equals(god))return "学习积累、支持系统与安全感";return "独立学习、信息吸收与方法选择";}
    private String exampleForGod(String god){if("比肩".equals(god)||"劫财".equals(god))return "例如和别人合作时，可以先写下：哪些事自己决定，哪些事需要共同商量；再核对任务和资源怎么分。";if("食神".equals(god)||"伤官".equals(god))return "例如准备展示一个新想法时，可以先做小样给熟悉的人看，再根据反馈调整表达和节奏。";if("正财".equals(god)||"偏财".equals(god))return "例如面对一项工作或新机会时，可以把所需时间、已有资源和最担心的问题写下来，再比较不同选择。";if("正官".equals(god)||"七杀".equals(god))return "例如同时承担几项任务时，可以先区分必须完成的事项和可以协商的事项，再安排优先级。";return "例如想学习新知识时，可以先选择一个小目标，比较独自研究和请人指导各自需要的时间。";}
    private void saveLast(BaziEngine.Chart c,String source,String genderValue,String place,String fortune){BaziArchive.migrateRecent(this);BaziArchive.save(this,c,source,genderValue,place,fortune);android.content.SharedPreferences.Editor e=getSharedPreferences("jianyi_bazi_last_v1",MODE_PRIVATE).edit();for(int i=0;i<4;i++)e.putString("p"+i,c.pillars[i]);e.putString("source",source).putString("gender",genderValue).putString("place",place).putString("fortune",fortune).apply();}
    private void showArchive(){screen="archive";page("我的命盘");content.addView(heading("我的命盘", 30));content.addView(muted("命盘与卦例可一起备份。", 14));try{List<BaziArchive.Record> records=BaziArchive.list(this);if(records.isEmpty())content.addView(text("还没有保存的命盘。完成一次排盘后会自动保存在这里。",15,false));for(final BaziArchive.Record r:records){LinearLayout row=card(r.label.isEmpty()?"未命名命盘":r.label);row.addView(text("四柱　"+r.pillars[0]+"　"+r.pillars[1]+"　"+r.pillars[2]+"　"+r.pillars[3],16,true));row.addView(text(r.source,14,false));if(!r.place.isEmpty())row.addView(text("出生地　"+r.place,13,false));if(!r.gender.startsWith("性别不指定")&&!r.gender.isEmpty())row.addView(text("性别　"+r.gender,13,false));row.addView(button("查看命盘",true,new View.OnClickListener(){public void onClick(View v){try{resultFromArchive=true;renderChart(BaziEngine.chart(r.pillars[0],r.pillars[1],r.pillars[2],r.pillars[3]),r.source,r.gender,r.place,r.fortune);}catch(Exception e){android.widget.Toast.makeText(BaziActivity.this,"命盘暂时无法打开，原记录仍保留。",android.widget.Toast.LENGTH_LONG).show();}}}));row.addView(button("设置称呼",false,new View.OnClickListener(){public void onClick(View v){renameChart(r);}}));content.addView(row);}}catch(Exception e){content.addView(text("命盘列表暂时无法读取，原记录仍保留。",15,false));}}
    private void renameChart(final BaziArchive.Record r){final EditText name=new EditText(this);bookInput(name);name.setSingleLine(true);name.setHint("例如：自己、家人");name.setText(r.label);name.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(64)});JianYiUi.showDialog(this,JianYiUi.dialogBuilder(this).setTitle("给命盘设置称呼").setView(name).setNegativeButton("取消",null).setPositiveButton("保存",new android.content.DialogInterface.OnClickListener(){public void onClick(android.content.DialogInterface d,int w){try{BaziArchive.rename(BaziActivity.this,r.id,name.getText().toString());showArchive();}catch(Exception e){android.widget.Toast.makeText(BaziActivity.this,"称呼未能保存，原命盘仍保留。",android.widget.Toast.LENGTH_LONG).show();}}}).create());}
    private boolean hasLast(){return getSharedPreferences("jianyi_bazi_last_v1",MODE_PRIVATE).contains("p0");}
    private String lastSource(){return getSharedPreferences("jianyi_bazi_last_v1",MODE_PRIVATE).getString("source","已保存四柱");}
    private BaziEngine.Chart lastChart(){android.content.SharedPreferences p=getSharedPreferences("jianyi_bazi_last_v1",MODE_PRIVATE);return BaziEngine.chart(p.getString("p0",""),p.getString("p1",""),p.getString("p2",""),p.getString("p3",""));}
    private void openLast(String mode){if(!hasLast()){android.widget.Toast.makeText(this,"请先完成一次排盘。",android.widget.Toast.LENGTH_SHORT).show();return;}try{android.content.SharedPreferences p=getSharedPreferences("jianyi_bazi_last_v1",MODE_PRIVATE);BaziEngine.Chart c=lastChart();String s=p.getString("source","已保存四柱"),g=p.getString("gender","性别不指定"),place=p.getString("place",""),fortune=p.getString("fortune","");if("ai".equals(mode))BaziAiActivity.open(this,c,s,g,place);else if("pro".equals(mode))showProfessional(c,s,g,place,fortune);else renderChart(c,s,g,place,fortune);}catch(Exception e){android.widget.Toast.makeText(this,"最近命盘无法读取，请重新排盘。",android.widget.Toast.LENGTH_LONG).show();}}
    private void showProfessional(final BaziEngine.Chart c,final String source,final String genderValue,final String place)throws Exception{showProfessional(c,source,genderValue,place,"");}
    private void showProfessional(final BaziEngine.Chart c,final String source,final String genderValue,final String place,final String fortune)throws Exception{shownChart=c;shownSource=source;shownGender=genderValue;shownPlace=place;shownFortune=fortune;screen="professional";page("专业依据");content.addView(heading("四柱与依据", 30));content.addView(muted(c.summary(), 14));LinearLayout table=card("十神与藏干");String[] pos={"年柱","月柱","日柱","时柱"};for(int i=0;i<4;i++)table.addView(text(pos[i]+"　"+c.pillars[i]+"　"+c.stemGods[i]+"\n藏干　"+c.hiddenGods[i],15,i==2));content.addView(table);LinearLayout structure=card("五行与干支关系");structure.addView(text("表层五行　"+c.elementSummary,16,true));structure.addView(text("只统计四个天干与四个地支主五行，不含藏干权重，也不作为旺衰评分。",13,false));for(String relation:c.relationships)structure.addView(text("• "+relation,14,false));content.addView(structure);final org.json.JSONObject verifiedLuck=BaziLuckContext.build(c,source,genderValue,fortune);if(verifiedLuck.optBoolean("available")){LinearLayout luck=card("起运与大运");luck.addView(text("首次交运："+verifiedLuck.optString("first_start_time")+" · "+verifiedLuck.optString("direction"),14,true));luck.addView(text("按本机选用的口径计算；交运时刻和完整八步大运请查看时间轴。",13,false));luck.addView(button("查看大运时间轴",false,new View.OnClickListener(){public void onClick(View v){showLuckTimeline(c,source,genderValue,place,verifiedLuck);}}));content.addView(luck);}LinearLayout basis=card("月令入口");basis.addView(text("月支 "+c.pillars[1].substring(1)+" · 本气 "+c.monthMain+" · 相对日主为「"+c.monthGod+"」",17,true));basis.addView(text("这里用于核对分析依据，不直接等同于人生结论。",14,false));content.addView(basis);List<BaziEngine.Rule> rules=BaziEngine.rules(this,c);for(BaziEngine.Rule r:rules){LinearLayout rc=card(r.id+" · "+r.title);rc.addView(text(r.text,14,false));rc.addView(text("出处："+r.source,12,false));content.addView(rc);}content.addView(button("返回白话解读",true,new View.OnClickListener(){public void onClick(View v){try{renderChart(c,source,genderValue,place,fortune);}catch(Exception e){}}}));}
    private String value(int i){return String.valueOf(pillars[i].getSelectedItem());}
    /** A small diagram uses ordinary text views so it remains selectable by accessibility services. */
    private LinearLayout fourPillarGuide(){
        LinearLayout c=card("一图认识四柱");
        c.addView(text("出生的年、月、日、时，各用一组干支表示。",14,false));
        LinearLayout row=new LinearLayout(this);row.setOrientation(LinearLayout.HORIZONTAL);
        String[] names={"年柱","月柱","日柱","时柱"};
        for(int i=0;i<4;i++)row.addView(pillarCell(names[i],null,i==2),pillarWeight(i));
        c.addView(row);c.addView(text("每柱上下两个字，合称八字；日柱上方的字叫日主。",13,false));return c;
    }
    private LinearLayout.LayoutParams pillarWeight(int index){
        LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,-2,1);p.topMargin=dp(8);p.bottomMargin=dp(8);if(index>0)p.leftMargin=dp(4);return p;
    }
    private LinearLayout pillarCell(String label,String pair,boolean day){
        LinearLayout cell=new LinearLayout(this);cell.setOrientation(LinearLayout.VERTICAL);cell.setGravity(Gravity.CENTER);cell.setPadding(dp(2),dp(8),dp(2),dp(8));
        android.graphics.drawable.GradientDrawable paper=new android.graphics.drawable.GradientDrawable();paper.setColor(day?0xfff5e7dc:SHEET_CARD);paper.setCornerRadius(dp(2));paper.setStroke(dp(1),day?0xffbe8a79:JianYiUi.PAPER_LINE);cell.setBackground(paper);
        TextView heading=text(label,13,true);heading.setGravity(Gravity.CENTER);heading.setTextColor(day?JianYiUi.SEAL:JianYiUi.BOOK_MUTED);cell.addView(heading);
        if(pair!=null&&pair.length()>=2){
            TextView stem=text(pair.substring(0,1),25,true);stem.setGravity(Gravity.CENTER);stem.setTypeface(android.graphics.Typeface.SERIF,android.graphics.Typeface.BOLD);if(day)stem.setTextColor(JianYiUi.SEAL);cell.addView(stem);
            TextView branch=text(pair.substring(1,2),25,true);branch.setGravity(Gravity.CENTER);branch.setTypeface(android.graphics.Typeface.SERIF,android.graphics.Typeface.BOLD);cell.addView(branch);
            TextView caption=text(day?"日主在上":"天干、地支",12,false);caption.setGravity(Gravity.CENTER);caption.setTextColor(day?JianYiUi.SEAL:JianYiUi.BOOK_MUTED);cell.addView(caption);
            cell.setContentDescription(label+"，天干"+pair.substring(0,1)+"，地支"+pair.substring(1,2)+(day?"，天干为日主":""));
        }else{
            TextView stem=text(day?"日主":"天干",14,day);stem.setGravity(Gravity.CENTER);if(day)stem.setTextColor(JianYiUi.SEAL);cell.addView(stem);
            TextView branch=text("地支",14,false);branch.setGravity(Gravity.CENTER);cell.addView(branch);
        }
        return cell;
    }
    private LinearLayout card(String title) {
        return bookCard(this, title);
    }

    static LinearLayout bookCard(Activity activity, String title) {
        LinearLayout card = new LinearLayout(activity);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(JianYiUi.dp(activity, 14), JianYiUi.dp(activity, 11),
            JianYiUi.dp(activity, 14), JianYiUi.dp(activity, 12));
        card.setBackground(JianYiUi.rounded(activity, SHEET_CARD, JianYiUi.PAPER_LINE, 4));
        LinearLayout.LayoutParams size = new LinearLayout.LayoutParams(-1, -2);
        size.topMargin = JianYiUi.dp(activity, 10);
        card.setLayoutParams(size);
        if (title != null) card.addView(bookHeading(activity, title, 20));
        return card;
    }

    private TextView heading(String title, int size) {
        return bookHeading(this, title, size);
    }

    static TextView bookHeading(Activity activity, String title, int size) {
        TextView heading = bookText(activity, title, size, true);
        heading.setTypeface(Typeface.create("serif", Typeface.BOLD));
        if (android.os.Build.VERSION.SDK_INT >= 28) heading.setAccessibilityHeading(true);
        return heading;
    }

    private TextView text(String value, int size, boolean bold) {
        return bookText(this, value, size, bold);
    }

    static TextView bookText(Activity activity, String value, int size, boolean bold) {
        TextView view = new TextView(activity);
        view.setText(value);
        view.setTextSize(size);
        view.setTextColor(JianYiUi.BOOK_INK);
        view.setLineSpacing(JianYiUi.dp(activity, 1), 1.13f);
        view.setTypeface(Typeface.create("sans-serif", bold ? Typeface.BOLD : Typeface.NORMAL));
        view.setPadding(0, JianYiUi.dp(activity, 2), 0, JianYiUi.dp(activity, 2));
        return view;
    }

    private TextView muted(String value, int size) {
        TextView view = text(value, size, false);
        view.setTextColor(JianYiUi.BOOK_MUTED);
        return view;
    }

    static LinearLayout bookHeader(Activity activity, String title, View.OnClickListener onBack) {
        LinearLayout header = new LinearLayout(activity);
        header.setOrientation(LinearLayout.VERTICAL);
        header.setBackgroundColor(JianYiUi.PAPER);
        LinearLayout row = new LinearLayout(activity);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(JianYiUi.dp(activity, 8), 0, JianYiUi.dp(activity, 8), 0);
        header.addView(row);
        Button back = bookButton(activity, "返回", false, onBack);
        back.setBackground(new RippleDrawable(ColorStateList.valueOf(0x2593382e), null,
            JianYiUi.rounded(activity, JianYiUi.PAPER, 0, 4)));
        int side = JianYiUi.dp(activity, 70);
        row.addView(back, new LinearLayout.LayoutParams(side, JianYiUi.dp(activity, 48)));
        TextView name = bookHeading(activity, title, 18);
        name.setGravity(Gravity.CENTER);
        row.addView(name, new LinearLayout.LayoutParams(0, -2, 1f));
        row.addView(new View(activity), new LinearLayout.LayoutParams(side, 1));
        View rule = new View(activity);
        rule.setBackgroundColor(JianYiUi.PAPER_LINE);
        header.addView(rule, new LinearLayout.LayoutParams(-1, JianYiUi.dp(activity, 1)));
        return header;
    }

    private Button button(String label, boolean primary, View.OnClickListener click) {
        return bookButton(this, label, primary, click);
    }

    static Button bookButton(Activity activity, String label, boolean primary, View.OnClickListener click) {
        Button button = new Button(activity);
        JianYiUi.skinButton(button, primary);
        button.setText(label);
        button.setOnClickListener(click);
        button.setPadding(JianYiUi.dp(activity, 10), JianYiUi.dp(activity, 8),
            JianYiUi.dp(activity, 10), JianYiUi.dp(activity, 8));
        int[] disabled = {-android.R.attr.state_enabled};
        button.setTextColor(new ColorStateList(new int[][] {disabled, {}},
            new int[] {0xff777065, primary ? 0xfffff8ee : JianYiUi.SEAL}));
        StateListDrawable backgrounds = new StateListDrawable();
        backgrounds.addState(disabled, JianYiUi.rounded(activity, 0xffeee6da, JianYiUi.PAPER_LINE, 4));
        backgrounds.addState(new int[] {}, JianYiUi.rounded(activity,
            primary ? JianYiUi.SEAL : SHEET_CARD, JianYiUi.SEAL, 4));
        button.setBackground(new RippleDrawable(ColorStateList.valueOf(primary ? 0x33ffffff : 0x2593382e),
            backgrounds, JianYiUi.rounded(activity, SHEET_CARD, 0, 4)));
        LinearLayout.LayoutParams size = new LinearLayout.LayoutParams(-1, -2);
        size.topMargin = JianYiUi.dp(activity, 8);
        button.setLayoutParams(size);
        return button;
    }

    static void bookInput(EditText input) {
        JianYiUi.styleInput(input);
        Context activity = input.getContext();
        StateListDrawable states = new StateListDrawable();
        states.addState(new int[] {android.R.attr.state_focused},
            JianYiUi.rounded(activity, SHEET_CARD, JianYiUi.SEAL, 4));
        states.addState(new int[] {},
            JianYiUi.rounded(activity, SHEET_CARD, JianYiUi.PAPER_LINE, 4));
        input.setBackground(states);
    }

    private void addDivider(LinearLayout root, int color, int space) {
        View rule = new View(this);
        rule.setBackgroundColor(color);
        LinearLayout.LayoutParams size = new LinearLayout.LayoutParams(-1, dp(1));
        size.topMargin = dp(space);
        size.bottomMargin = dp(4);
        root.addView(rule, size);
    }

    private static final class LuckRings extends View {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);

        LuckRings(Context context) {
            super(context);
            setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        }

        @Override protected void onDraw(Canvas canvas) {
            float unit = getResources().getDisplayMetrics().density;
            paint.setStyle(Paint.Style.STROKE);
            paint.setColor(0x267b613d);
            paint.setStrokeWidth(unit);
            for (int i = 1; i <= 5; i++) {
                canvas.drawCircle(getWidth() - 28 * unit, 37 * unit, 12 * unit * i, paint);
            }
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(JianYiUi.SEAL);
            canvas.drawRect(0, 0, getWidth(), 2 * unit, paint);
        }
    }

    private static final class StageRail extends Drawable {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final float density;
        private boolean selected;

        StageRail(Context context) { density = context.getResources().getDisplayMetrics().density; }

        @Override public boolean isStateful() { return true; }

        @Override protected boolean onStateChange(int[] states) {
            boolean active = false;
            for (int state : states) if (state == android.R.attr.state_selected) active = true;
            if (active == selected) return false;
            selected = active;
            invalidateSelf();
            return true;
        }

        @Override public void draw(Canvas canvas) {
            Rect area = getBounds();
            if (selected) {
                paint.setColor(LUCK_PAPER);
                canvas.drawRect(area.left, area.top + density * 5, area.right, area.bottom, paint);
            }
            paint.setColor(selected ? JianYiUi.SEAL : 0xff897b65);
            float y = area.top + density * 4;
            float height = selected ? density * 2 : density;
            canvas.drawRect(area.left, y, area.right, y + height, paint);
            canvas.drawCircle(area.left + density * 13, y, density * (selected ? 4 : 3), paint);
        }

        @Override public void setAlpha(int alpha) { paint.setAlpha(alpha); }
        @Override public void setColorFilter(ColorFilter filter) { paint.setColorFilter(filter); }
        @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
    }
    private int dp(int n){return Math.round(n*getResources().getDisplayMetrics().density);}
    @Override public void onBackPressed(){if("home".equals(screen)){finish();return;}if(("professional".equals(screen)||"luck".equals(screen)||("entry".equals(screen)&&entryFromResult))&&shownChart!=null){try{renderChart(shownChart,shownSource,shownGender,shownPlace,shownFortune);return;}catch(Exception ignored){}}if("result".equals(screen)&&resultFromArchive){showArchive();return;}showHome();}

    private static final class RelationView extends View {
        Paint p=new Paint(1);String[] names={"木","火","土","金","水"};int[] colors={0xff3d8b68,0xffc65348,0xffb78a43,0xff8a8f94,0xff3d70a8};
        RelationView(Context c){super(c);setMinimumHeight(Math.round(280*c.getResources().getDisplayMetrics().density));}
        protected void onDraw(Canvas c){super.onDraw(c);float w=getWidth(),h=getHeight(),cx=w/2,cy=h/2,r=Math.min(w,h)*.34f;p.setStrokeWidth(4);p.setTextAlign(Paint.Align.CENTER);p.setTextSize(Math.min(w,h)*.075f);
            float[] x=new float[5],y=new float[5];for(int i=0;i<5;i++){double a=-Math.PI/2+i*Math.PI*2/5;x[i]=cx+(float)Math.cos(a)*r;y[i]=cy+(float)Math.sin(a)*r;}
            p.setStyle(Paint.Style.STROKE);p.setColor(0xff789088);for(int i=0;i<5;i++)c.drawLine(x[i],y[i],x[(i+1)%5],y[(i+1)%5],p);p.setStrokeWidth(2);p.setColor(0xffb27868);for(int i=0;i<5;i++)c.drawLine(x[i],y[i],x[(i+2)%5],y[(i+2)%5],p);
            p.setStyle(Paint.Style.FILL);for(int i=0;i<5;i++){p.setColor(colors[i]);c.drawCircle(x[i],y[i],Math.min(w,h)*.09f,p);p.setColor(0xffffffff);c.drawText(names[i],x[i],y[i]-((p.ascent()+p.descent())/2),p);}p.setColor(JianYiUi.MUTED);p.setTextSize(Math.min(w,h)*.047f);c.drawText("外圈相生 · 内线相克",cx,cy-((p.ascent()+p.descent())/2),p);}
    }
}
