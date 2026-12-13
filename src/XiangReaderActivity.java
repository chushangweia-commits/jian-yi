package com.jianyi.yixue.app;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.graphics.Typeface;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.animation.DecelerateInterpolator;
import android.widget.*;
import static com.jianyi.yixue.app.JianYiUi.*;
import static com.jianyi.yixue.app.XiangViews.*;

/** A reading is independent of its caller. Swapping trigrams never alters a cast or saved record. */
public final class XiangReaderActivity extends Activity {
    private Xiang selected;
    private ScrollView scroll;
    private LinearLayout page;
    private TextView order;
    private int[] group;
    private boolean marked = true;

    static void open(Activity activity, int number) {
        activity.startActivity(new Intent(activity, XiangReaderActivity.class).putExtra("number", number));
    }

    static void water(Activity activity) {
        activity.startActivity(new Intent(activity, XiangReaderActivity.class).putExtra("number",4)
            .putExtra("water",true));
    }

    @Override protected void attachBaseContext(Context base) {
        super.attachBaseContext(JianYiUi.withReadingScale(base));
    }

    @Override protected void onSaveInstanceState(Bundle state) {
        state.putInt("number", selected.number);
        state.putBoolean("marked",marked);
        state.putInt("offset", scroll.getScrollY());
        super.onSaveInstanceState(state);
    }

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        applySystemBars(this);
        int n = state == null ? getIntent().getIntExtra("number",1) : state.getInt("number",1);
        if (state!=null) marked=state.getBoolean("marked",true);
        if (getIntent().getBooleanExtra("water",false)) group = new int[]{4,5,40};
        LinearLayout root = col(this);
        root.setBackgroundColor(PAPER);
        root.setFitsSystemWindows(true);
        LinearLayout bar = row(this);
        pad(bar,13,2);
        TextView back = type(this,"‹  返回",16,ACCENT,true);
        back.setGravity(Gravity.CENTER_VERTICAL);
        back.setMinHeight(dp(this,48));
        link(back,null,v -> finish());
        bar.addView(back,weight());
        order = type(this,"",14,MUTED,true);
        order.setGravity(Gravity.CENTER);
        bar.addView(order);
        TextView sources = type(this,"读图依据",14,ACCENT,true);
        sources.setGravity(Gravity.END | Gravity.CENTER_VERTICAL);
        sources.setMinHeight(dp(this,48));
        link(sources,null,v -> sources());
        bar.addView(sources,weight());
        root.addView(bar);
        scroll = new ScrollView(this);
        scroll.setVerticalScrollBarEnabled(false);
        page = col(this);
        page.setPadding(dp(this,18),dp(this,4),dp(this,18),dp(this,32));
        scroll.addView(page, -1,-2);
        root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1f));
        setContentView(root);
        show(Xiang.get(n),false);
        if (state != null) scroll.post(() -> scroll.scrollTo(0,state.getInt("offset",0)));
    }

    private View half(Xiang h, boolean upper) {
        int id = upper ? h.upper : h.lower;
        String element = upper ? h.above : h.below;
        String name = MeihuaEngine.trigramName(id);
        String prefix = upper ? "上卦" : "下卦";
        LinearLayout side = row(this);
        pad(side,10,10);
        side.setBackground(rounded(this, upper ? TEA : OCHRE,0,14));
        int ink=upper ? ACCENT : 0xff884623;
        side.addView(new Lines(this,upper ? h.code.substring(3) : h.code.substring(0,3),ink,0),
            dp(this,26),dp(this,20));
        LinearLayout labels = col(this);
        pad(labels,9,0);
        labels.addView(type(this,prefix,12,ink,false));
        add(labels,type(this,name+" · "+element,16,ink,true),2);
        side.addView(labels,weight());
        side.addView(type(this,"›",18,ink,false));
        link(side,prefix+" "+name+"，取"+element+"，查看"+name+"卦",v -> TrigramGalleryActivity.open(this,id));
        return side;
    }

    private void show(Xiang h, boolean swap) {
        selected = h;
        order.setText("第 "+h.label()+" 卦");
        page.removeAllViews();
        scroll.scrollTo(0,0);
        if (group!=null) {
            LinearLayout options = row(this);
            String[] labels = {"蒙 · 泉","需 · 云","解 · 雨"};
            for (int i=0;i<group.length;i++) {
                final int n = group[i];
                across(options, chip(this,labels[i],n==h.number,v -> {
                    if (selected.number != n) show(Xiang.get(n),false);
                }),i==0?0:7);
            }
            add(page,options,1);
        }
        LinearLayout head = row(this);
        TextView heading = type(this,h.title,31,INK,true);
        if (android.os.Build.VERSION.SDK_INT>=28) heading.setAccessibilityHeading(true);
        head.addView(heading,weight());
        head.addView(new Lines(this,h.code,ACCENT,0),dp(this,37),dp(this,42));
        add(page,head,group == null ? 0 : 13);
        Annotated art = new Annotated(this,h,marked);
        art.setOnClickListener(v -> {
            marked=!marked;
            art.display(marked,true);
        });
        add(page,art,13);
        LinearLayout pair = row(this);
        View first=half(h,true), second=half(h,false);
        across(pair,first,0);
        across(pair,second,9);
        add(page,pair,10);
        if (swap && animationsEnabled(this)) {
            pair.post(() -> {
                int d = second.getLeft() - first.getLeft();
                first.setTranslationX(d);
                second.setTranslationX(-d);
                for (View view : new View[]{first,second})
                    view.animate().translationX(0).setDuration(335).setInterpolator(new DecelerateInterpolator()).start();
            });
        }
        TextView look=type(this,h.observation,18,INK,false);
        look.setLineSpacing(dp(this,4),1.16f);
        add(page,look,15);
        LinearLayout actions = row(this);
        if (group==null && h.upper != h.lower) {
            Xiang other = h.swap();
            android.content.res.Configuration cfg = getResources().getConfiguration();
            String label = (cfg.screenWidthDp-45)/2f < (6+other.name.length())*14*cfg.fontScale+10
                ? "上下互换" : "上下互换 · "+other.name;
            across(actions,chip(this,label,true,v -> show(other,true)),0);
        } else {
            across(actions,chip(this,group==null ? "再看"+MeihuaEngine.trigramName(h.upper)+"卦" : "看坎的三爻",
                true,v -> TrigramGalleryActivity.open(this,group == null ? h.upper : 6)),0);
        }
        across(actions,chip(this,"卦辞与六爻",false,v -> StudyModules.showClassicByCode(this,h.code)),9);
        add(page,actions,15);
        add(page,Ink.item(this,Ink.LINEMOVE,"试变一爻","选一行，比较变前与变后的象",
            v->DiscoverActivity.lab(this,h.number)),6);
        LinearLayout classic = col(this);
        classic.setBackground(rounded(this,WHITE,LINE,16));
        pad(classic,15,15);
        classic.addView(type(this,"《大象传》",14,ACCENT,true));
        TextView verse = type(this,StudyModules.imageText(this,h.number),20,INK,true);
        verse.setTypeface(Typeface.SERIF);
        verse.setLineSpacing(dp(this,5),1.16f);
        verse.setTextIsSelectable(true);
        add(classic,verse,7);
        add(classic,rule(this),14);
        add(classic,type(this,"从景象想到人事",14,COPPER,true),13);
        TextView reflection = type(this,h.reflection,17,INK,false);
        reflection.setLineSpacing(dp(this,4),1.2f);
        add(classic,reflection,7);
        add(page,classic,3);
        add(page,Ink.item(this,Ink.MAP,"序卦串读",BookPaths.ORDER[h.number],
            v->DiscoverActivity.sequence(this,h.number)),8);
        add(page,chip(this,"阅读"+h.name+"卦详解",false,v -> StudyModules.showDetailedByCode(this,h.code)),12);
        if (group == null && (h.upper==6 || h.lower==6)) {
            add(page,entry(this,Xiang.get(h.number == 4 ? 5 : 4),"坎的三种样子","山脚的泉、天上的云、落下的雨",
                v -> water(this)),7);
        } else if (group != null) {
            add(page,entry(this,h.swap(),"上下互换 · "+h.swap().title,"看相同的两卦换个位置",v ->
                open(this,h.swap().number)),7);
        }
        if (group == null) {
            LinearLayout next = row(this);
            if (h.number>1) across(next,chip(this,"‹  "+Xiang.get(h.number-1).title,false,v ->
                show(Xiang.get(h.number-1),false)),0);
            if (h.number<64) across(next,chip(this,Xiang.get(h.number+1).title+"  ›",false,v ->
                show(Xiang.get(h.number+1),false)),h.number==1?0:8);
            add(page,next,14);
        }
        enter(page);
        if (group != null) {
            for (int n:group) if(n!=h.number) Plate.prepare(this,n);
        } else if (h.upper!=h.lower) {
            Plate.prepare(this,h.swap().number);
        }
    }

    private void sources() {
        JianYiUi.showDialog(this,dialogBuilder(this).setTitle("这幅图怎么读")
            .setMessage("点图片可显示或隐藏标注。先找上下卦，再找它们之间的动作。水在山脚是泉，在天上聚成云，遇雷落下便是雨。图中上下卦按卦形排列，画里的景物未必各占一半。\n\n"
                +"《系辞上》第八章谈怎样观察事物取象，《说卦》第十一章列举一卦所取的多种物象。随全卦辨认云、雨、泉的读法参照《周易孔义集说》卷十七。\n\n"
                +"《大象传》引文沿用本地底本，出处见“卦辞与六爻”中的来源与校记。插图和白话是帮助理解的一种读法。上下互换只供对照，与动爻产生的变卦不同。")
            .setPositiveButton("读《说卦》",(d,w) -> MeihuaReferenceActivity.openFullTextSection(this,"SHUOGUA",10))
            .setNeutralButton("读《系辞》",(d,w) -> MeihuaReferenceActivity.openFullTextSection(this,"XICI_UP",7))
            .setNegativeButton("关闭",null).create());
    }
}
