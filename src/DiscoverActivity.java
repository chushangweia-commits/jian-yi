package com.jianyi.yixue.app;

import android.app.Activity;
import android.content.*;
import android.os.Bundle;
import android.text.*;
import android.view.*;
import android.widget.*;
import static com.jianyi.yixue.app.JianYiUi.*;
import static com.jianyi.yixue.app.XiangViews.*;
import static com.jianyi.yixue.app.Ink.*;

/** Small offline tools. Keep each reader on the Android back stack, including its scroll position. */
public final class DiscoverActivity extends Activity {
    private static void launch(Activity a,String mode,int key,int pos){
        a.startActivity(new Intent(a,DiscoverActivity.class).putExtra("mode",mode)
            .putExtra("key",key).putExtra("pos",pos));
    }
    static void terms(Activity a){launch(a,"list",0,0);}
    static void term(Activity a,int index){launch(a,"entry",index,0);}
    static void quiz(Activity a){launch(a,"quiz",0,0);}
    static void lab(Activity a,int n){lab(a,n,0);}
    static void lab(Activity a,int n,int pos){launch(a,"lab",n,pos);}
    static void sequence(Activity a,int n){launch(a,"sequence",n,0);}
    @Override protected void attachBaseContext(Context base){super.attachBaseContext(withReadingScale(base));}
    private String mode,query="";
    private int key,pos,category,answer;
    private SharedPreferences prefs;
    private LinearLayout page,foot,body;
    private ScrollView scroll;
    private TextView button;
    private boolean stars,expanded;
    private Tabs tabs;
    private int saved;
    private TextView count;
    private int flags(){return prefs.getInt("gloss_marks",0);}
    private boolean starred(int i){return (flags()&(1<<i))!=0;}
    @Override protected void onCreate(Bundle state){
        super.onCreate(state);applySystemBars(this);
        prefs=progress(this);
        mode=getIntent().getStringExtra("mode");if(mode==null)mode="list";
        key=state==null?getIntent().getIntExtra("key",0):state.getInt("key");
        pos=clamp(state==null?getIntent().getIntExtra("pos",0):state.getInt("pos"),6);
        if(state!=null){
            query=state.getString("query","");category=state.getInt("category");
            answer=state.getInt("answer");stars=state.getBoolean("stars");expanded=state.getBoolean("map");
        }
        LinearLayout root=col(this);root.setBackgroundColor(PAPER);root.setFitsSystemWindows(true);
        root.setFocusableInTouchMode(true);
        LinearLayout nav=row(this);pad(nav,6,2);
        nav.addView(iconButton(this,LEFT,"返回",v->finish()));
        String title;
        switch(mode){
            case "lab":title="一爻之变";break;
            case "sequence":title="序卦串读";break;
            case "quiz":title="看图猜卦";break;
            case "entry":title="词条详解";break;
            default:title="易学小辞典";
        }
        TextView heading=serif(this,title,20,INK);
        pad(heading,5,0);across(nav,heading,0);
        button=type(this,"",15,ACCENT,true);
        button.setMinHeight(dp(this,46));pad(button,10,0);button.setGravity(Gravity.CENTER);
        nav.addView(button);root.addView(nav);
        scroll=new ScrollView(this);scroll.setVerticalScrollBarEnabled(false);
        page=col(this);pad(page,18,12);scroll.addView(page,-1,-2);
        root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
        foot=row(this);pad(foot,15,10);foot.setVisibility(View.GONE);root.addView(foot);
        setContentView(root);root.requestFocus();
        switch(mode){
            case "entry":showEntry();break;
            case "lab":showLab();break;
            case "sequence":
                if(key==0)key=prefs.getInt("read_pair",1);
                drawSequence(0);break;
            case "quiz":
                if(state==null)key=clamp(prefs.getInt("quiz_at",0),63);
                drawQuiz();break;
            default:showList();
        }
        if(state!=null)scroll.post(()->scroll.scrollTo(0,state.getInt("y")));
    }
    @Override protected void onSaveInstanceState(Bundle out){
        super.onSaveInstanceState(out);
        out.putInt("key",key);out.putInt("pos",pos);out.putString("query",query);
        out.putInt("category",category);out.putBoolean("stars",stars);out.putBoolean("map",expanded);
        out.putInt("answer",answer);out.putInt("y",scroll.getScrollY());
    }
    @Override protected void onResume(){
        super.onResume();
        if("list".equals(mode)&&saved!=flags())filter(false);
    }
    private void toolbar(String caption,View.OnClickListener tap){
        button.setText(caption);link(button,caption,tap);
    }
    private void showList(){
        LinearLayout search=row(this);
        EditText input=new EditText(this);input.setHint("搜体用、动爻、火、河岸…");
        input.setContentDescription("搜索词条和例子");input.setSingleLine();
        input.setFilters(new InputFilter[]{new InputFilter.LengthFilter(48)});
        styleInput(input);input.setText(query);input.setSelection(query.length());
        across(search,input,0);
        View clear=iconButton(this,CLOSE,"清除检索",v->input.setText(""));
        search.addView(clear);clear.setVisibility(query.isEmpty()?View.GONE:View.VISIBLE);page.addView(search);
        tabs=new Tabs(this,new String[]{"全部","入门","八卦","卦变","梅花"},i->{category=i;filter(true);});
        add(page,tabs,9);
        count=meta(this,"");count.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);add(page,count,13);
        body=col(this);add(page,body,4);
        input.addTextChangedListener(new TextWatcher(){
            public void beforeTextChanged(CharSequence s,int start,int n,int after){}
            public void onTextChanged(CharSequence s,int start,int before,int n){}
            public void afterTextChanged(Editable s){
                query=s.toString();clear.setVisibility(query.isEmpty()?View.GONE:View.VISIBLE);filter(false);
            }
        });
        filter(false);
    }
    private void filter(boolean animate){
        saved=flags();tabs.select(category);
        toolbar(stars?"退出收藏":"我的收藏",v->{stars=!stars;filter(true);});
        body.removeAllViews();int n=0;
        for(int i=0;i<BookPaths.TERMS.length;i++){
            if((stars&&!starred(i))||(category!=0&&i/8!=category-1)||!BookPaths.matches(i,query))continue;
            final int id=i;BookPaths.Entry t=BookPaths.TERMS[i];
            if(n++>0)body.addView(rule(this));
            LinearLayout r=row(this);pad(r,0,13);
            r.addView(new Plate(this,t.image,1,11,true),dp(this,61),dp(this,61));
            LinearLayout words=col(this);words.addView(type(this,t.name,17,INK,true));
            TextView desc=meta(this,t.brief);desc.setMaxLines(2);desc.setEllipsize(TextUtils.TruncateAt.END);
            add(words,desc,4);across(r,words,12);
            r.addView(new Icon(this,starred(i)?MARK:ARROW,starred(i)?BRASS:MUTED),dp(this,19),dp(this,19));
            link(r,t.name+"，"+t.brief+(starred(i)?"，已收藏":""),v->term(this,id));
            body.addView(r);
        }
        count.setText((stars?"收藏中  ·  ":"")+n+" 个词条");
        if(n==0){
            if(stars&&saved==0)add(body,prose(this,"打开任一词条，点右上方的「收藏」，就能在这里复习。"),18);
            else add(body,prose(this,"没有匹配的词条。可以换个词，或去课程、古籍和案例中搜索。"),18);
            add(body,action(this,stars?READ:FIND,stars?"查看全部词条":"去全库搜索",true,v->{
                if(stars){stars=false;category=0;recreateList();}
                else MeihuaReferenceActivity.open(this,query.trim());
            }),15);
        }
        if(animate){scroll.scrollTo(0,0);appear(body,1);}
    }
    private void recreateList(){query="";page.removeAllViews();showList();scroll.scrollTo(0,0);}
    private void markButton(){
        toolbar(starred(key)?"已收藏 ✓":"＋ 收藏",v->{
            prefs.edit().putInt("gloss_marks",flags()^(1<<key)).apply();markButton();
            button.announceForAccessibility(button.getText());
        });
    }
    private void showEntry(){showEntry(0);}
    private void showEntry(int previous){
        key=clamp(key,BookPaths.TERMS.length-1);
        BookPaths.Entry t=BookPaths.TERMS[key];markButton();
        page.addView(type(this,BookPaths.shelf(key)+"    /    图解词条",14,BRASS,true));
        LinearLayout heading=row(this);across(heading,serif(this,t.name,26,INK),0);
        if(t.image<=64)heading.addView(new Lines(this,Xiang.get(t.image).code,ACCENT,0),dp(this,36),dp(this,39));
        if(t.image>=71){
            StringBuilder bits=new StringBuilder();
            for(int b:MeihuaEngine.trigramBits(t.image-70))bits.append(b);
            heading.addView(new Lines(this,bits.toString(),ACCENT,0),dp(this,39),dp(this,30));
        }
        add(page,heading,6);add(page,prose(this,t.brief),10);
        add(page,new Plate(this,t.image,1.87f,17,false),15);
        add(page,prose(this,t.example),15);
        if(key>=8&&key<16)attributePanel(key-7,previous);
        if(t.image<=64){
            Xiang h=Xiang.get(t.image);
            if(key>=16&&key<=20&&key!=17)
                add(page,item(this,LINEMOVE,"试变一爻",key==18?"从既济第三爻看起":"从"+h.title+"看起",
                    v->lab(this,key==18?63:h.number,key==18?3:key==19||key==20?1:0)),8);
            else add(page,item(this,MAP,"图读"+h.title,h.above+"在上，"+h.below+"在下",v->XiangReaderActivity.open(this,h.number)),8);
        }else if(t.image>=71){
            final int id=t.image-70;
            add(page,item(this,EIGHT,"拆开"+MeihuaEngine.trigramName(id)+"卦","对着实景，逐爻观察",v->TrigramGalleryActivity.open(this,id)),8);
        }else add(page,item(this,PLAY,"走进"+Journey.ALL[t.image-65].scene,"跟着古例一步步试",v->StoryActivity.open(this,t.image-65)),8);
        page.addView(rule(this));
        boolean lesson=t.book.equals("LESSON");
        String source=lesson?"第 "+t.section+" 课":t.book.equals("SHUOGUA")?"《说卦传》第七章":
            t.book.equals("XICI_UP")?"《系辞上》第八章":t.book.equals("XICI_DOWN")?"《系辞下》第二章":
            "《梅花易数》"+(t.book.equals("MEIHUA_2")?"卷二":"卷一");
        page.addView(item(this,READ,lesson?"接着读课程":"查看原文",source,v->{
            if(lesson)LearningActivity.fromGuide(this,BookPaths.lesson(t.section));
            else MeihuaReferenceActivity.openFullTextSection(this,t.book,t.section);
        }));
    }
    private void attributePanel(int id,int previous){
        LinearLayout leaf=col(this);block(leaf);pad(leaf,11,13);
        LinearLayout title=narrow(this)?col(this):row(this);
        TextView name=type(this,Journey.trigram(id)+"卦类象",18,INK,true);
        if(narrow(this))title.addView(name);else across(title,name,0);
        title.addView(meta(this,"先天数 "+id+"   ·   五行属"+ResultLearning.element(id)));
        leaf.addView(title);
        LinearLayout r=row(this);
        String[] attributes={BookPaths.BODY[id],BookPaths.ANIMAL[id],BookPaths.FAMILY[id]};
        String[] headers={"身体","动物","家人"};
        for(int i=0;i<3;i++){
            LinearLayout cell=col(this);cell.setGravity(Gravity.CENTER);pad(cell,2,9);
            cell.setBackground(rounded(this,FOG,0,11));
            TextView label=meta(this,headers[i]);label.setGravity(Gravity.CENTER);
            cell.addView(label);TextView value=type(this,attributes[i],17,DARK,true);
            value.setGravity(Gravity.CENTER);add(cell,value,3);across(r,cell,i==0?0:6);
        }
        add(leaf,r,9);
        String own=id==6?"豕指猪。":id==5?"股指大腿。":id==3?"雉指野鸡。":"";
        add(leaf,meta(this,own+"类象见《说卦》第八至十章。"),9);
        add(leaf,rule(this),12);
        add(leaf,type(this,"后天方位   ·   "+BookPaths.DIRECTION[id],17,INK,true),13);
        add(leaf,meta(this,"上北下南，点其他卦切换对照。"),3);
        for(int i=0;i<3;i++){
            LinearLayout line=row(this);line.setGravity(Gravity.CENTER);
            for(int x=0;x<3;x++){
                int other=BookPaths.GRID[i*3+x];
                if(other==0){
                    Compass compass=new Compass(this);compass.aim(previous==0?id:previous,id);
                    LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,dp(this,53),1);
                    lp.leftMargin=dp(this,5);line.addView(compass,lp);continue;
                }
                boolean active=other==id;
                LinearLayout cell=col(this);pad(cell,0,5);
                cell.setMinimumHeight(dp(this,53));cell.setGravity(Gravity.CENTER);
                cell.setBackground(rounded(this,active?ACCENT:FOG,0,11));cell.setSelected(active);
                String simple=Journey.trigram(other);
                TextView symbol=type(this,simple,16,active?WHITE:INK,true);
                TextView bearing=type(this,BookPaths.DIRECTION[other],13,active?WHITE:MUTED,false);
                symbol.setGravity(Gravity.CENTER);bearing.setGravity(Gravity.CENTER);
                cell.addView(symbol);cell.addView(bearing);
                link(cell,simple+"卦，"+BookPaths.DIRECTION[other],v->{
                    if(other==id)return;
                    int y=scroll.getScrollY()-leaf.getTop();
                    key=other+7;page.removeAllViews();showEntry(id);
                    page.post(()->{
                        View newCard=page.findViewWithTag("compass");
                        if(newCard!=null)scroll.scrollTo(0,newCard.getTop()+y);
                    });
                    button.announceForAccessibility(TrigramLesson.forId(other).title()+"，"+BookPaths.attributes(other));
                });
                across(line,cell,x==0?0:5);
            }
            add(leaf,line,i==0?10:5);
        }
        leaf.setTag("compass");add(page,leaf,14);
        add(page,item(this,MAP,"核对五行","《梅花易数》卷一 · 八宫所属五行",
            v->MeihuaReferenceActivity.openFullTextSection(this,"MEIHUA_1",3)),6);
    }
    private void drawSequence(int direction){
        key=Math.max(1,Math.min(key,64));
        prefs.edit().putInt("read_pair",key).apply();
        toolbar(expanded?"回到串读":"选卦",v->{expanded=!expanded;drawSequence(0);});
        page.removeAllViews();foot.removeAllViews();foot.setVisibility(expanded?View.GONE:View.VISIBLE);
        scroll.scrollTo(0,0);
        if(expanded){
            for(int i=1;i<=64;){
                if(i==1||i==31)add(page,serif(this,i==1?"上经 · 乾至离":"下经 · 咸至未济",19,INK),i==1?0:17);
                LinearLayout r=row(this);
                int start=i,cols=narrow(this)?3:4;
                for(int j=0;j<cols;j++){
                    if(i>64||(start<=30&&i==31)){across(r,new Space(this),5);continue;}
                    final int n=i++;Xiang h=Xiang.get(n);
                    TextView b=chip(this,h.label()+" "+h.name,n==key,v->{key=n;expanded=false;drawSequence(1);});
                    pad(b,1,7);across(r,b,j==0?0:5);
                }
                add(page,r,6);
            }
            return;
        }
        Xiang h=Xiang.get(key);
        boolean start=key==1||key==31;
        Xiang prev=Xiang.get(start?key:key-1);
        page.addView(type(this,(key<=30?"上经":"下经")+"   /   第 "+h.label()+" 卦",14,BRASS,true));
        add(page,serif(this,start?"从"+h.name+"开始":"从"+prev.name+"到"+h.name,27,INK),5);
        if(start)add(page,cover(this,key,h.label(),h.title,"看图解  ›",v->XiangReaderActivity.open(this,h.number)),14);
        else{
            LinearLayout pair=row(this);pair.setGravity(Gravity.TOP);
            across(pair,tile(this,prev,"前一卦 · "+prev.label(),v->XiangReaderActivity.open(this,prev.number)),0);
            across(pair,tile(this,h,"这一卦 · "+h.label(),v->XiangReaderActivity.open(this,h.number)),11);
            add(page,pair,14);
        }
        LinearLayout note=col(this);block(note);
        note.addView(type(this,"《序卦传》  ·  白话串讲",14,ACCENT,true));
        add(note,prose(this,BookPaths.ORDER[key]),6);add(page,note,18);
        add(page,item(this,READ,"细读"+h.title,h.observation,v->XiangReaderActivity.open(this,h.number)),5);
        page.addView(rule(this));
        page.addView(item(this,LINEMOVE,"试变一爻","比较变前与变后的两幅图",v->lab(this,h.number)));
        add(page,meta(this,"串讲依据《序卦传》的排列思路编写，生活例子是辅助联想。卦序和动爻变化是两种读法。"),8);
        across(foot,action(this,LEFT,key==1?"末卦":"上一卦",false,v->{key=key==1?64:key-1;drawSequence(-1);}),0);
        across(foot,action(this,ARROW,key==64?"回到乾":("下一卦"+(narrow(this)?"":" · "+Xiang.get(key+1).name)),true,
            v->{key=key==64?1:key+1;drawSequence(1);}),9);
        if(direction!=0)appear(page,direction);
    }
    @Override public void onBackPressed(){
        if(expanded){expanded=false;drawSequence(0);}else super.onBackPressed();
    }
    private void drawQuiz(){
        final Xiang h=Xiang.get(Journey.promptNumber(key));
        toolbar("学取象",v->term(this,0));
        page.removeAllViews();foot.removeAllViews();scroll.scrollTo(0,0);
        count=meta(this,"");page.addView(count);
        add(page,serif(this,"这幅图藏着哪一卦？",23,INK),6);
        Annotated art=new Annotated(this,h,false);
        art.setContentDescription("场景描述，"+h.observation);
        add(page,art,13);
        LinearLayout picks=col(this);add(page,picks,6);
        LinearLayout note=col(this);note.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        add(page,note,11);
        int[] ids=Journey.options(h);
        java.util.function.IntConsumer select=choice->{
            boolean ok=choice==h.number,done=choice!=0;
            answer=choice;
            long solved=prefs.getLong("seen_pics",0);
            if(ok){solved|=1L<<(h.number-1);prefs.edit().putLong("seen_pics",solved).apply();}
            count.setText("第 "+(key+1)+" / 64 题     ·     已认出 "+Long.bitCount(solved)+" 幅");
            if(done){
                art.display(true,true);art.setContentDescription(h.title+"，"+h.observation);
            }
            for(int i=0;i<ids.length;i++){
                LinearLayout box=(LinearLayout)picks.getChildAt(i);
                boolean right=done&&ids[i]==h.number,wrong=done&&choice==ids[i]&&!ok;
                box.setSelected(choice==ids[i]);box.setEnabled(!ok);
                box.setBackground(rounded(this,right?TEA:wrong?OCHRE:WHITE,right?ACCENT:wrong?BRASS:LINE,14));
                TextView status=(TextView)box.getChildAt(2);
                status.setText(right?"答案":wrong?"再试":"");status.setTextColor(right?ACCENT:BRASS);
                box.setContentDescription(Xiang.get(ids[i]).title+status.getText());
            }
            note.removeAllViews();foot.removeAllViews();
            foot.setVisibility(done?View.VISIBLE:View.GONE);
            if(!done){note.addView(meta(this,"留意景物的上下位置，再看看旁边的卦形。"));return;}
            note.addView(type(this,ok?"认出来了  ·  "+h.title:"再看一眼  ·  "+h.title,17,ok?ACCENT:BRASS,true));
            add(note,prose(this,h.observation),5);
            if(!ok){
                Xiang wrong=Xiang.get(choice);
                String clue=(wrong.number==h.swap().number)?"两种景物正好上下颠倒了。":
                    (wrong.lower==h.lower?"再留意上面的景物。":"再留意下面的景物。");
                add(note,meta(this,"你选的"+wrong.title+"取"+wrong.above+"和"+wrong.below+"。"+clue),8);
            }
            across(foot,action(this,READ,"读图解",false,v->XiangReaderActivity.open(this,h.number)),0);
            if(ok){
                across(foot,action(this,ARROW,key==63?"再练一轮":"下一幅",true,v->{
                    key=(key+1)%64;answer=0;prefs.edit().putInt("quiz_at",key).apply();
                    drawQuiz();appear(page,1);
                }),9);
                Plate.prepare(this,Journey.promptNumber(key+1));
            }else across(foot,action(this,REPEAT,"重试",true,v->{answer=0;drawQuiz();}),9);
            appear(note,1);
            if(note.isAttachedToWindow()&&narrow(this))note.post(()->{
                if(note.isShown())note.requestRectangleOnScreen(new android.graphics.Rect(0,0,note.getWidth(),note.getHeight()),!animationsEnabled(this));
            });
        };
        for(int id:ids){
            Xiang candidate=Xiang.get(id);LinearLayout box=row(this);pad(box,15,11);box.setMinimumHeight(dp(this,54));
            box.addView(new Lines(this,candidate.code,ACCENT,0),dp(this,26),dp(this,29));
            across(box,type(this,candidate.title,17,INK,true),16);
            box.addView(type(this,"",14,ACCENT,true));link(box,candidate.title,v->select.accept(id));add(picks,box,7);
        }
        select.accept(answer);
    }
    private void showLab(){
        final Xiang h=Xiang.get(Math.max(1,clamp(key,64)));
        toolbar("查动爻",v->term(this,19));
        page.addView(type(this,"第 "+h.label()+" 卦    /    每次只变一爻",14,BRASS,true));
        TextView title=serif(this,h.title,23,INK);add(page,title,6);
        add(page,meta(this,"从下往上数。点一行，右边就换成相反的阴阳。"),6);
        StoryActivity.LineBoard chart=new StoryActivity.LineBoard(this,h);add(page,chart,13);
        LinearLayout result=col(this);result.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        add(page,result,12);
        chart.choose=p->{
            pos=p;chart.setLine(p);result.removeAllViews();
            if(p==0){
                title.setText(h.title);
                result.addView(entry(this,h,"先看本卦的象",h.observation,v->XiangReaderActivity.open(this,h.number)));
                return;
            }
            Xiang changed=Xiang.find(Journey.flipped(h.code,p));
            title.setText(h.title+" → "+changed.title);
            boolean upper=p>3;
            String delta=h.code.charAt(p-1)=='1'?"阳变阴":"阴变阳";
            String change=Journey.trigram(upper?h.upper:h.lower)+"变"+Journey.trigram(upper?changed.upper:changed.lower);
            result.addView(type(this,YaoViews.POS[p-1]+delta+"，"+(upper?"上":"下")+change+"，"+(upper?"下":"上")+"卦不动。",16,ACCENT,true));
            LinearLayout pair=row(this);pair.setGravity(Gravity.TOP);
            across(pair,tile(this,h,"本卦 · 图解",v->XiangReaderActivity.open(this,h.number)),0);
            across(pair,tile(this,changed,"变卦 · 图解",v->XiangReaderActivity.open(this,changed.number)),11);
            add(result,pair,12);add(result,prose(this,changed.observation),11);
            add(result,action(this,REPEAT,"还原本卦",false,v->chart.choose.accept(0)),12);
            appear(result,1);
        };
        chart.choose.accept(pos);
    }
}
