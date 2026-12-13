package com.jianyi.yixue.app;

import android.app.Activity;
import android.content.*;
import android.graphics.*;
import android.media.MediaPlayer;
import android.os.Bundle;
import android.view.*;
import android.widget.*;
import java.util.function.IntConsumer;
import static com.jianyi.yixue.app.JianYiUi.*;
import static com.jianyi.yixue.app.XiangViews.*;
import static com.jianyi.yixue.app.Ink.*;

public final class StoryActivity extends Activity {
    static void open(Activity a,int id){a.startActivity(new Intent(a,StoryActivity.class).putExtra("story",id));}
    @Override protected void attachBaseContext(Context base){super.attachBaseContext(withReadingScale(base));}
    Journey j;
    int stage;
    int chosen=-1;
    boolean solved;
    private ScrollView scroll;
    private LinearLayout body,foot;
    private TextView name;
    private Segments rail;
    private MediaPlayer sound;
    private Pulse rhythm;
    private TextView[] steps;
    private SharedPreferences prefs;

    @Override protected void onCreate(Bundle state){
        super.onCreate(state);applySystemBars(this);
        prefs=progress(this);
        LinearLayout frame=col(this);frame.setFitsSystemWindows(true);frame.setBackgroundColor(PAPER);
        LinearLayout nav=row(this);pad(nav,6,2);
        nav.addView(iconButton(this,LEFT,"退出故事",v->finish()));
        name=serif(this,"",18,INK);name.setGravity(Gravity.CENTER);across(nav,name,0);
        nav.addView(iconButton(this,STUDY,"读原文",v->source()));
        frame.addView(nav);
        LinearLayout tabs=row(this);steps=new TextView[4];
        String[] titles={"看线索","取卦数","变一爻","再读象"};
        for(int i=0;i<4;i++){
            final int k=i;
            steps[i]=type(this,titles[i],14,INK,true);steps[i].setGravity(Gravity.CENTER);
            steps[i].setMinHeight(dp(this,40));
            link(steps[i],null,v->{
                if(k<=prefs.getInt("stage"+j.id,0)&&k!=stage)move(k);
            });
            across(tabs,steps[i],0);
        }
        frame.addView(tabs);
        rail=new Segments(this,4);frame.addView(rail,-1,dp(this,3));
        scroll=new ScrollView(this);scroll.setFillViewport(true);scroll.setVerticalScrollBarEnabled(false);
        body=col(this);pad(body,18,15);
        scroll.addView(body,-1,-2);
        frame.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
        foot=row(this);pad(foot,16,9);frame.addView(rule(this));frame.addView(foot);
        setContentView(frame);
        int id=state==null?getIntent().getIntExtra("story",0):state.getInt("story");
        j=Journey.ALL[clamp(id,2)];
        int s=prefs.getInt("stage"+j.id,0);
        stage=state==null?(s==4?0:clamp(s,3)):clamp(state.getInt("stage"),3);
        if(state!=null){solved=state.getBoolean("solved");chosen=state.getInt("choice",-1);}
        drawStep(1);
        if(state!=null)scroll.post(()->scroll.scrollTo(0,state.getInt("scroll")));
    }
    @Override protected void onSaveInstanceState(Bundle out){
        super.onSaveInstanceState(out);out.putInt("story",j.id);out.putInt("stage",stage);
        out.putInt("choice",chosen);out.putBoolean("solved",solved);out.putInt("scroll",scroll.getScrollY());
    }
    @Override public void onBackPressed(){if(stage==0)finish();else move(stage-1);}
    @Override protected void onPause(){stopSound();super.onPause();}
    private void stopSound(){
        if(sound!=null){sound.release();sound=null;}
        if(rhythm!=null)rhythm.stop();
    }
    private void move(int step){
        int prev=stage;
        chosen=-1;solved=false;stage=step;drawStep(step>prev?1:-1);
    }
    private void source(){MeihuaReferenceActivity.openFullTextSection(this,"MEIHUA_1",j.section());}
    private void keep(int max){
        prefs.edit().putInt("last_story",j.id).putInt("stage"+j.id,Math.max(max,prefs.getInt("stage"+j.id,0))).apply();
    }
    void drawStep(int direction){
        stopSound();rhythm=null;
        name.setText(j.name+"   ·   "+(stage+1)+" / 4");
        int reached=prefs.getInt("stage"+j.id,0);
        keep(stage==3?4:stage);
        for(int i=0;i<4;i++){
            steps[i].setSelected(stage==i);steps[i].setEnabled(i<=Math.max(reached,stage));
            steps[i].setTextColor(i==stage?ACCENT:i<stage?BRASS:MUTED);
        }
        rail.move(stage);
        body.removeAllViews();
        if(stage==0)observe();
        else if(stage==1)calculate();
        else if(stage==2)change();
        else finishStory();
        refreshFoot();
        scroll.scrollTo(0,0);
        if(body.isAttachedToWindow())appear(body,direction);
    }
    void refreshFoot(){
        foot.removeAllViews();
        if(stage>0)foot.addView(iconButton(this,LEFT,"上一步",v->move(stage-1)));
        if(!solved&&stage<3){
            TextView tips=type(this,stage==2?"点卦画中要改变的那一爻":"选一个答案，看看理由",15,MUTED,false);
            tips.setMinHeight(dp(this,49));tips.setGravity(Gravity.CENTER);across(foot,tips,0);
        }else{
            String[] caption={"看看怎样取数","找出动爻","读懂这一变","下一则 · "+Journey.ALL[(j.id+1)%3].name};
            across(foot,action(this,ARROW,caption[stage],true,v->{
                if(stage<3)move(stage+1);
                else{j=Journey.ALL[(j.id+1)%3];move(0);}
            }),0);
        }
    }
    void observe(){
        Scene art=new Scene(this,j.id,1.94f,false);
        art.setContentDescription(j.scene);
        body.addView(art,-1,-2);
        add(body,type(this,j.when,14,BRASS,true),12);
        add(body,prose(this,j.observed),7);
        if(j.bySound()){
            rhythm=new Pulse(this);
            LinearLayout listen=row(this);listen.setBackground(rounded(this,TEA,0,15));pad(listen,12,7);
            listen.addView(new Icon(this,SOUND,ACCENT),dp(this,22),dp(this,22));
            TextView caption=type(this,"听门声",15,ACCENT,true);pad(caption,9,3);listen.addView(caption);
            listen.addView(rhythm,new LinearLayout.LayoutParams(0,dp(this,40),1));
            link(listen,"播放两组门声",v->{
                stopSound();caption.setText("再听一次");
                rhythm.play();
                listen.setContentDescription("先一声，停顿后五声。再听一次");
                try{
                    int res=getResources().getIdentifier("courtyard","raw",getPackageName());
                    sound=MediaPlayer.create(this,res);
                    if(sound!=null){
                        sound.setOnCompletionListener(m->{if(m==sound){sound.release();sound=null;}});
                        sound.start();
                    }
                }catch(RuntimeException unavailable){stopSound();}
            });
            add(body,listen,10);
        }
        add(body,serif(this,j.question,21,INK),16);
        choices(j.choices,j.correct,j.reason,j.bySound()?"把停顿当作分界，听听哪一组更长。":j.id==0?"两只鸟引人注目，但原书写下的日期还有用处。":"客人先开了口。想一想这和争枝的故事有什么不同。",null);
    }
    void choices(String[] choices,int answer,String yes,String no,Runnable reveal){
        LinearLayout box=col(this);add(body,box,8);
        TextView[] buttons=new TextView[choices.length];
        TextView note=prose(this,"");note.setVisibility(View.GONE);note.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        IntConsumer pick=i->{
            if(solved&&i!=answer)return;
            chosen=i;solved=i==answer;
            for(int k=0;k<buttons.length;k++){
                TextView b=buttons[k];boolean active=k==i;
                b.setSelected(active);b.setEnabled(!solved||active);
                b.setBackground(rounded(this,active?(solved?TEA:OCHRE):WHITE,active?(solved?ACCENT:BRASS):LINE,14));
                b.setTextColor(active?(solved?ACCENT:BRASS):INK);
                b.setText((active?(solved?"✓   ":"再想想   "):"")+choices[k]);
            }
            note.setVisibility(View.VISIBLE);note.setText(solved?yes:no);note.setTextColor(solved?ACCENT:BRASS);
            if(solved&&reveal!=null)reveal.run();
            if(note.isAttachedToWindow()){
                enter(note);refreshFoot();note.post(()->{
                    if(note.isShown())note.requestRectangleOnScreen(new Rect(0,0,note.getWidth(),note.getHeight()),!animationsEnabled(this));
                });
            }
        };
        for(int i=0;i<buttons.length;i++){
            final int k=i;
            TextView b=buttons[i]=type(this,choices[i],16,INK,true);
            b.setMinHeight(dp(this,50));pad(b,14,11);b.setGravity(Gravity.CENTER_VERTICAL);
            b.setBackground(rounded(this,WHITE,LINE,14));
            link(b,null,v->pick.accept(k));add(box,b,6);
        }
        add(body,note,10);
        if(chosen>=0&&chosen<choices.length)pick.accept(chosen);
    }
    void calculate(){
        add(body,type(this,j.when,14,BRASS,true),1);
        add(body,serif(this,j.bySound()?"两组门声，各取一卦":"先把年月日加起来",23,INK),8);
        LinearLayout card=col(this);block(card);add(body,card,14);
        card.addView(type(this,j.formula(),19,INK,true));
        Counter dots=new Counter(this,j);card.addView(dots,-1,dp(this,j.bySound()?78:110));
        card.addView(meta(this,j.bySound()?"前为上，后为下。时数留给动爻。":"每排八点，最后一排有几点，就看先天数的第几卦。"));
        add(body,serif(this,j.bySound()?"前一声取乾，后五声取什么？":"上卦应该取哪个？",20,INK),17);
        add(body,meta(this,"乾一   兑二   离三   震四\n巽五   坎六   艮七   坤八"),6);
        choices(j.id==0?new String[]{"二 · 兑为泽","三 · 离为火"}:j.id==1?
                new String[]{"五 · 巽为风","一 · 乾为天"}:new String[]{"五 · 巽为风","六 · 坎为水"},
                j.id==1?1:0,(j.bySound()?"":Journey.count(j.upperSum(),8)+"，上卦是"+Journey.trigram(j.result.upper)+"。")+j.lower(),
                j.bySound()?"只数后面的一组，别把两组加在一起。":"先不加时辰。试着把最后一排的点数出来。",dots::replayCount);
        if(j.bySound())add(body,item(this,SOUND,"声音怎样取数？","读原书的「声音占例」",v->MeihuaReferenceActivity.openFullTextSection(this,"MEIHUA_1",16)),9);
        else add(body,item(this,EIGHT,"为什么要除以八？","读原书的「卦以八除」",v->MeihuaReferenceActivity.openFullTextSection(this,"MEIHUA_1",11)),9);
    }
    void change(){
        MeihuaEngine.Result r=j.result;Xiang base=Xiang.find(r.baseCode),changed=Xiang.find(r.changedCode);
        body.addView(type(this,"上"+Journey.trigram(r.upper)+"  ·  下"+Journey.trigram(r.lower),15,BRASS,true));
        add(body,serif(this,base.title+"，哪一爻动？",23,INK),6);
        add(body,prose(this,j.motion()+"从底部往上数，余几就点第几爻。"),8);
        TextView hint=prose(this,"左边是原卦，点一行，看右边怎样变。");
        hint.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        LineBoard board=new LineBoard(this,base);
        add(body,board,12);add(body,hint,10);
        board.choose=p->{
            chosen=p;
            solved=p==r.moving;
            if(solved){
                board.setLine(p);hint.setTextColor(ACCENT);
                hint.setText(YaoViews.POS[p-1]+(r.baseCode.charAt(p-1)=='1'?"由阳变阴":"由阴变阳")+"，"+base.name+"变"+changed.name+"。另外五爻保持不动。");
            }else{
                board.setLine(0);hint.setTextColor(BRASS);
                hint.setText("这里是"+YaoViews.POS[p-1]+"。再看余数 "+(j.total()%6)+"，最下面是初爻。");
            }
            refreshFoot();
            if(hint.isAttachedToWindow()){
                enter(hint);
                if(narrow(this))hint.post(()->{
                    if(hint.isShown())hint.requestRectangleOnScreen(new Rect(0,0,hint.getWidth(),hint.getHeight()),!animationsEnabled(this));
                });
            }
        };
        if(chosen>=1&&chosen<=6)board.choose.accept(chosen);
    }
    void finishStory(){
        MeihuaEngine.Result r=j.result;
        Xiang base=Xiang.find(r.baseCode),changed=Xiang.find(r.changedCode);
        body.addView(serif(this,base.title+"  →  "+changed.title,23,INK));
        LinearLayout duo=row(this);
        across(duo,tile(this,base,"本卦",v->XiangReaderActivity.open(this,base.number)),0);
        across(duo,tile(this,changed,"变卦",v->XiangReaderActivity.open(this,changed.number)),9);
        add(body,duo,12);
        add(body,type(this,"从画面回到故事",17,BRASS,true),14);
        add(body,prose(this,j.after),7);
        LinearLayout split=col(this);block(split);
        String half=r.moving>3?"上卦":"下卦";
        split.addView(type(this,YaoViews.POS[r.moving-1]+"动，"+half+"为用",17,INK,true));
        add(split,meta(this,"体  "+Journey.trigram(r.bodyTrigram)+"    ·    用  "+Journey.trigram(r.useTrigram)+"    ·    互卦  "+Xiang.find(r.mutualCode).title),7);
        YaoViews.illustrate(this,split,r.baseCode,r.changedCode,r.mutualCode,r.moving,1);
        add(body,split,12);
        add(body,prose(this,j.lesson),15);
        add(body,item(this,READ,"体和用怎么分？","从动爻的位置看两卦的关系",v->DiscoverActivity.term(this,20)),7);
        add(body,item(this,STUDY,"对照原文","《梅花易数》卷一 · "+j.name,v->source()),7);
        add(body,item(this,MAP,"完整案例与推演依据","逐步核算，再看原书如何联想",v->LearningActivity.fromGuide(this,"C0"+(j.id+1))),0);
        add(body,item(this,LEAF,"再读「占卜论理诀」","同一个象，为什么能有多种读法？",v->MeihuaReferenceActivity.openFullTextSection(this,"MEIHUA_2",3)),0);
        add(body,action(this,REPEAT,"从头试一次",false,v->move(0)),7);
    }
    static final class Pulse extends YaoViews.Motion {
        final int[] ms={180,1260,1640,2020,2400,2780};
        boolean played;
        Pulse(Context c){super(c);}
        void play(){played=true;replay(3350);if(anim!=null)anim.setInterpolator(new android.view.animation.LinearInterpolator());}
        void stop(){if(anim!=null)anim.cancel();phase=1;invalidate();}
        @Override protected void onDraw(Canvas c){
            float w=getWidth(),y=getHeight()/2f;
            brush.setStrokeCap(Paint.Cap.ROUND);brush.setStrokeWidth(d(3));
            brush.setColor(0xffadccc2);c.drawLine(d(6),y,w-d(6),y,brush);
            if(!played)return;
            for(int i=0;i<6;i++){
                float t=(phase*3350-ms[i])/230f;if(t<0)continue;
                float x=w*(.1f+ms[i]/3350f*.92f);
                float h=d(8)+d(7)*Math.max(0,1-t);
                brush.setColor(ACCENT);c.drawLine(x,y-h,x,y+h,brush);
                if(t<1){
                    brush.setStrokeWidth(d(1));brush.setStyle(Paint.Style.STROKE);
                    brush.setAlpha((int)(200*(1-t)));c.drawCircle(x,y,d(16)*t,brush);
                    brush.setStyle(Paint.Style.FILL);brush.setStrokeWidth(d(3));
                }
            }
        }
    }
    static final class Counter extends YaoViews.Motion {
        final Journey story;
        Counter(Context c,Journey j){super(c);story=j;setContentDescription(j.bySound()?"前后两组门声":j.upperSum()+" 个点，每排八个");}
        @Override protected void onAttachedToWindow(){super.onAttachedToWindow();replayCount();}
        void replayCount(){replay(1150);}
        @Override protected void onDraw(Canvas c){
            int n=story.bySound()?6:story.upperSum(),rows=story.bySound()?2:(n+7)/8;
            float pitch=getWidth()/8f,dy=getHeight()/(rows+1f);
            for(int i=0;i<n;i++){
                int row=story.bySound()?(i==0?0:1):i/8,col=story.bySound()?Math.max(0,i-1):i%8;
                float t=Math.max(0,Math.min(1,(n+2)*phase-i));
                float x=pitch*(col+.5f),y=dy*(1+row)+d(4)*(1-t);
                brush.setColor(row==rows-1?COPPER:ACCENT);
                c.drawCircle(x,y,Math.min(d(5.5f),dy*.31f)*t,brush);
            }
        }
    }
    static class LineBoard extends LinearLayout {
        final Xiang base;
        final YaoViews.Chart[] marks=new YaoViews.Chart[6];
        final LinearLayout[] rows=new LinearLayout[6];
        final TextView[] labels=new TextView[6];
        IntConsumer choose;
        LineBoard(Activity a,Xiang h){
            super(a);base=h;setOrientation(VERTICAL);block(this);pad(this,11,10);
            LinearLayout title=row(a);
            for(String s:new String[]{"本卦","爻位","变后"}){
                TextView t=type(a,s,14,MUTED,false);t.setGravity(Gravity.CENTER);across(title,t,0);
            }
            add(this,title,3);
            for(int i=5;i>=0;i--){
                final int p=i+1;
                LinearLayout lane=rows[i]=row(a);lane.setMinimumHeight(dp(a,45));pad(lane,11,3);
                YaoViews.Chart old=new YaoViews.Chart(a),fresh=marks[i]=new YaoViews.Chart(a);
                String bit=h.code.substring(i,i+1);
                old.set(bit,0,false);fresh.set(bit,0,false);
                lane.addView(old,new LinearLayout.LayoutParams(0,dp(a,13),1));
                TextView t=labels[i]=type(a,YaoViews.POS[i],15,INK,true);
                t.setGravity(Gravity.CENTER);across(lane,t,0);
                lane.addView(fresh,new LinearLayout.LayoutParams(0,dp(a,13),1));
                link(lane,YaoViews.POS[i]+("1".equals(bit)?"，阳爻":"，阴爻"),v->{if(choose!=null)choose.accept(p);});
                add(this,lane,i==2?8:1);
            }
        }
        void setLine(int pos){
            String code=pos==0?base.code:Journey.flipped(base.code,pos);
            for(int i=0;i<6;i++){
                boolean changed=i+1==pos;
                String bit=code.substring(i,i+1);
                rows[i].setSelected(changed);
                rows[i].setBackground(rounded(getContext(),changed?OCHRE:i%2==0?0xfff4f7f3:WHITE,0,10));
                labels[i].setTextColor(changed?BRASS:INK);
                if(changed)marks[i].set(base.code.substring(i,i+1),0,false);
                marks[i].set(bit,changed?1:0,changed);
                rows[i].setContentDescription(YaoViews.POS[i]+(changed?"，已经变为":"，")+("1".equals(bit)?"阳爻":"阴爻"));
            }
        }
    }
}
