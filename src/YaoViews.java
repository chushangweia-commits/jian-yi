package com.jianyi.yixue.app;

import android.animation.ValueAnimator;
import android.app.Activity;
import android.content.Context;
import android.graphics.*;
import android.view.*;
import android.view.animation.DecelerateInterpolator;
import android.widget.*;
import java.math.BigInteger;
import static com.jianyi.yixue.app.JianYiUi.*;
import static com.jianyi.yixue.app.XiangViews.*;

/** Every chart is drawn bottom first. Animations only interpolate already committed values. */
final class YaoViews {
    private YaoViews() {}
    static final String[] POS={"初爻","二爻","三爻","四爻","五爻","上爻"};
    static final String[] KIND={"老阴","少阳","少阴","老阳"};

    static String kind(int n) {
        return n>=6 && n<=9 ? KIND[n-6] : "待定";
    }
    static String code(int[] values) {
        StringBuilder b=new StringBuilder();
        for (int v:values) b.append(v==0 ? '-' : v==7 || v==9 ? '1':'0');
        return b.toString();
    }

    static abstract class Motion extends View {
        final Paint brush=new Paint(Paint.ANTI_ALIAS_FLAG);
        float phase=1;
        ValueAnimator anim;
        Motion(Context c){ super(c); }
        float d(float v){return dp(getContext(),v);}
        void replay(int duration){replay(duration,0);}
        void replay(int duration,int delay){
            if(anim!=null) anim.cancel();
            phase=1;
            if (animationsEnabled(getContext()) && isAttachedToWindow()) {
                phase=0;
                anim=ValueAnimator.ofFloat(0,1);
                anim.setDuration(duration);
                anim.setStartDelay(delay);
                anim.setInterpolator(new DecelerateInterpolator(1.1f));
                anim.addUpdateListener(a->{phase=(float)a.getAnimatedValue(); invalidate();});
                anim.start();
            }
            invalidate();
        }
        @Override protected void onDetachedFromWindow(){
            if(anim!=null) anim.cancel();
            phase=1;super.onDetachedFromWindow();
        }
    }

    static class Chart extends Motion {
        String bits="------", old=bits;
        int focus=-1, group=0, mask=0;
        
        Chart(Context c){super(c);}
        void set(String value,int which,boolean animate){set(value,which,animate,0);}
        void set(String value,int which,boolean animate,int delay){
            old=bits;bits=value;focus=which-1;
            StringBuilder s=new StringBuilder("自下往上");
            for(int i=0;i<bits.length();i++){
                char b=bits.charAt(i);
                s.append(b=='1'?"，阳":b=='0'?"，阴":"，待定");
            }
            if(which>0)s.append("，标出第 "+which+" 爻");
            setContentDescription(s.toString());
            if(animate)replay(410,delay);
            if(!animate){if(anim!=null)anim.cancel();phase=1;invalidate();}
        }
        @Override protected void onDraw(Canvas canvas){
            int n=bits.length();
            float delta=getHeight()/(n+(n==6?.43f:0f));
            float h=delta*.27f, w=getWidth();
            for(int i=0;i<n;i++){
                float y=getHeight()-delta*(i+.5f+(i>2?.43f:0));
                char cur=bits.charAt(i), prev=old.length()==n?old.charAt(i):'-';
                float r=Math.min(d(2),h*.45f);
                boolean on=group==1 ? i>=1&&i<=3 : group==2 ? i>=2&&i<=4 : group==3 ? i<3 : group==4 ? i>=3 : i==focus || (mask & (1<<i))!=0;
                brush.setColor(cur=='-' ? 0xffc3d3ca : on?0xffc66322 : (group==0 ? ACCENT:0xffa9c1b6));
                if(cur=='-'){
                    canvas.drawRoundRect(0,y-h*.23f,w,y+h*.23f,r,r,brush);
                    continue;
                }
                float t=prev==cur ? 1 : phase;
                float mid=cur=='0'?1:0;
                if(prev!='-')mid=mid*t+(1-t)*(prev=='0'?1:0);
                float gap=w*.09f*mid;
                float edge=prev=='-'? w*.43f*(1-t):0;
                if(gap<.1f)canvas.drawRoundRect(edge,y-h,w-edge,y+h,r,r,brush);
                else{
                    canvas.drawRoundRect(edge,y-h,Math.max(edge,w/2-gap),y+h,r,r,brush);
                    canvas.drawRoundRect(Math.min(w-edge,w/2+gap),y-h,w-edge,y+h,r,r,brush);
                }
            }
        }
    }

    static final class Coins extends Motion {
        private int[] sides;
        Coins(Context c) {
            super(c);
            setContentDescription("三枚铜钱，等待投掷");
        }
        void show(int[] values) {
            sides=values==null?null:values.clone();
            if(values!=null){
                setContentDescription("三枚铜钱 "+values[0]+"、"+values[1]+"、"+values[2]);
                replay(590);
            } else {setContentDescription("投掷或手动录入");invalidate();}
        }
        @Override protected void onDraw(Canvas c){
            float r=Math.min(getWidth()/7.5f,getHeight()*.31f);
            for(int i=0;i<3;i++){
                float x=getWidth()*(i+.5f)/3,y=getHeight()*.59f;
                float t=Math.max(0,Math.min(1,phase*1.16f-i*.08f));
                float lift=(float)Math.sin(Math.PI*t);
                int side=sides==null?0:sides[i];
                brush.setStyle(Paint.Style.FILL);
                brush.setColor(0x2513342d);
                c.drawOval(x-r*.83f,y+r*.80f,x+r*.83f,y+r*1.1f,brush);
                c.save();
                c.translate(x,y-lift*r*.75f);
                c.rotate(lift*(i==1 ? -18:16));
                c.scale(1,Math.max(.13f,Math.abs((float)Math.cos((2+i%2)*Math.PI*t))));
                int dark=side==0?0xffa3b2a9:side==3?0xff724915:0xff104d45;
                int light=side==0?0xfff8fff8:side==3?0xffffdf94:0xff9ed6be;
                brush.setColor(dark);c.drawCircle(0,d(2),r,brush);
                brush.setShader(new LinearGradient(-r,-r,r,r,light,dark,Shader.TileMode.CLAMP));
                c.drawCircle(0,0,r,brush);brush.setShader(null);
                brush.setColor(light);brush.setStyle(Paint.Style.STROKE);brush.setStrokeWidth(d(1));
                c.drawCircle(0,0,r*.87f,brush);
                brush.setStyle(Paint.Style.FILL);brush.setColor(dark);
                c.drawCircle(0,0,r*.67f,brush);
                brush.setColor(0xfffffff3);
                if(side==0)c.drawRect(-r*.26f,-r*.26f,r*.26f,r*.26f,brush);
                else {
                    brush.setTextSize(r*1.03f);
                    brush.setTextAlign(Paint.Align.CENTER);
                    brush.setFakeBoldText(true);
                    c.drawText(String.valueOf(side),0,-(brush.ascent()+brush.descent())/2,brush);
                }
                c.restore();
            }
        }
    }

    /** Shared miniature ledger for six coin casts and the eighteen stalk changes. */
    static final class Ledger extends LinearLayout {
        final Chart chart;
        final TextView detail;
        final Coins coins;
        Ledger(Context c,boolean withCoins){
            super(c);
            setGravity(Gravity.CENTER_VERTICAL);
            setBackground(rounded(c,TEA,0,16));pad(this,13,9);
            chart=new Chart(c);
            addView(chart,dp(c,58),dp(c,76));
            LinearLayout side=col(c);side.setGravity(Gravity.CENTER);
            coins=withCoins?new Coins(c):null;
            if(withCoins)side.addView(coins,new LinearLayout.LayoutParams(-1,dp(c,58)));
            detail=type(c,"",14,ACCENT,true);
            detail.setGravity(Gravity.CENTER);
            detail.setAccessibilityLiveRegion(ACCESSIBILITY_LIVE_REGION_POLITE);
            side.addView(detail);
            across(this,side,10);
        }
        void sync(int[] v,int last,int[] faces){
            chart.set(code(v),last+1,true,faces==null?0:330);
            if(coins!=null)coins.show(faces);
            boolean committed=last>=0&&last<6&&v[last]!=0;
            if(coins!=null){
                if(!committed)detail.setText("每次投三枚，从下往上记");
                else detail.setText(POS[last]+"   "+(faces==null?"":faces[0]+" + "+faces[1]+" + "+faces[2]+" = ")+v[last]+" · "+kind(v[last]));
            }else{
                detail.setText(!committed?"三变成一爻\n从最下方开始":POS[last]+" · "+kind(v[last])+"\n"+(v[last]*4)+" 策 ÷ 4 = "+v[last]);
                if(committed)enter(detail);
            }
        }
    }

    static void numbers(Activity a,LinearLayout holder,String first,String second,Integer hour) {
        holder.removeAllViews();
        BigInteger x=parse(first),y=parse(second);
        String high=x==null?"---":MeihuaEngine.numberTwo(x,BigInteger.ONE).baseCode.substring(3);
        String low=y==null?"---":MeihuaEngine.numberTwo(BigInteger.ONE,y).baseCode.substring(0,3);
        MeihuaEngine.Result r=x!=null && y!=null?MeihuaEngine.numberTwo(x,y,hour):null;
        Chart chart=new Chart(a);
        holder.addView(chart,dp(a,55),dp(a,67));
        LinearLayout notes=col(a);
        String upper=x==null?"—":MeihuaEngine.trigramName(MeihuaEngine.numberTwo(x,BigInteger.ONE).upper);
        String lower=y==null?"—":MeihuaEngine.trigramName(MeihuaEngine.numberTwo(BigInteger.ONE,y).lower);
        String name=r==null?"":(Ink.narrow(a)?"\n":"   ")+Xiang.find(r.baseCode).title;
        notes.addView(type(a,"上"+upper+"  下"+lower+name,16,INK,true));
        String hint="正整数除 8 取卦，余 0 取坤";
        if(r!=null) {
            BigInteger sum=x.add(y).add(BigInteger.valueOf(hour==null?0:hour));
            String formula=sum.toString().length()>9?"合计":x+" + "+y+(hour==null?"":" + "+hour)+" = "+sum;
            hint=formula+"\n除 6 余 "+sum.mod(BigInteger.valueOf(6))+"，"+POS[r.moving-1]+"动";
        }
        add(notes,type(a,hint,14,r==null?MUTED:COPPER,false),4);
        across(holder,notes,13);
        chart.set(low+high,r==null?0:r.moving,false);
        holder.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        if(r!=null){
            link(holder,null,v->DiscoverActivity.lab(a,Xiang.find(r.baseCode).number,r.moving));
            if(holder.isAttachedToWindow())enter(chart);
        }else{
            holder.setOnClickListener(null);holder.setClickable(false);holder.setFocusable(false);
            holder.setOnTouchListener(null);
        }
    }
    private static BigInteger parse(String s) {
        try{return MeihuaEngine.parsePositive(s.trim());}
        catch(IllegalArgumentException e){return null;}
    }

    /** A short, inline replay with a persistent comparison when motion is disabled. */
    static void illustrate(Activity a,LinearLayout parent,String base,String changed,String mutual,int line,int index){
        LinearLayout r=row(a);
        pad(r,12,9); r.setBackground(rounded(a,TEA,0,14));
        Chart before=new Chart(a),after=new Chart(a);
        before.set(base,index==1?0:line,false);
        r.addView(before,dp(a,48),dp(a,60));
        LinearLayout note=col(a);
        TextView action=type(a,index==1?"二至四取下卦":"点此看第 "+line+" 爻",14,ACCENT,true);
        action.setGravity(Gravity.CENTER);
        TextView description=type(a,index==1?"三至五取上卦":base.charAt(line-1)=='1'?"阳变阴":"阴变阳",13,COPPER,false);
        description.setGravity(Gravity.CENTER);
        note.addView(action);add(note,description,3);
        across(r,note,4);
        r.addView(after,dp(a,48),dp(a,60));
        after.set(index==1?mutual:changed,index==1?0:line,false);
        if(index==1){
            before.group=1;after.group=1;
            final boolean[] top={false};
            Runnable paint=()->{
                before.group=top[0]?2:1;
                after.group=top[0]?4:3;
                before.invalidate();after.invalidate();
                action.setText(top[0]?"三至五 → 上卦":"二至四 → 下卦");
                description.setText(top[0]?"点看下卦":"点看上卦");
                if(r.isAttachedToWindow())enter(after);
            };
            paint.run();link(r,null,v->{top[0]=!top[0];paint.run();});
        }else{
            action.setText("第 "+line+" 爻  ·  回放");
            Runnable flip=()->{after.set(base,line,false);after.set(changed,line,true);};
            link(r,null,v->flip.run());
            if(index==2)r.post(flip);
        }
        add(parent,r,4);
    }

    static final class PhaseRing extends Motion {
        final int from,to;
        final float[] xs=new float[5],ys=new float[5];
        PhaseRing(Context c, int start,int result){super(c);from=start;to=result;}
        void locate(float w,float h){
            float radius=Math.min(w,h)*.5f-d(30);
            for(int i=0;i<5;i++){
                double angle=(i*.4-.5)*Math.PI;
                xs[i]=w*.5f+radius*(float)Math.cos(angle);
                ys[i]=h*.5f+radius*(float)Math.sin(angle);
            }
        }
        @Override protected void onAttachedToWindow(){super.onAttachedToWindow();if(to>=0)replay(760);}
        @Override protected void onDraw(Canvas canvas){
            locate(getWidth(),getHeight());
            brush.setStrokeCap(Paint.Cap.ROUND);
            brush.setStrokeWidth(d(1));
            for(int step=1;step<=2;step++){
                brush.setColor(step==1?0xffb9cdc1:0xffdbe4db);
                for(int i=0;i<5;i++)canvas.drawLine(xs[i],ys[i],xs[(i+step)%5],ys[(i+step)%5],brush);
            }
            if(to<0)return;
            float dx=xs[to]-xs[from],dy=ys[to]-ys[from];
            float len=(float)Math.hypot(dx,dy);
            canvas.save();
            canvas.translate(xs[from],ys[from]);
            canvas.rotate((float)Math.toDegrees(Math.atan2(dy,dx)));
            float x=d(24)+phase*(len-d(52));
            brush.setColor((to+5-from)%5==1?ACCENT:COPPER);
            brush.setStrokeWidth(d(3));
            canvas.drawLine(d(24),0,x,0,brush);
            canvas.drawLine(x-d(8),-d(5),x,0,brush);
            canvas.drawLine(x-d(8),d(5),x,0,brush);
            canvas.restore();
        }
    }

    static View phases(Context c,String source,String revealed,String choice,java.util.function.Consumer<String> submit){
        String keys="木火土金水";
        int from=keys.indexOf(source),to=revealed==null?-1:keys.indexOf(revealed);
        int[] colors={0xff276449,0xffac4525,0xff865917,0xff596064,0xff245688};
        PhaseRing diagram=new PhaseRing(c,from,to);
        FrameLayout frame=new FrameLayout(c){
            @Override protected void onLayout(boolean changed,int l,int t,int r,int b){
                super.onLayout(changed,l,t,r,b);
                diagram.locate(r-l,b-t);
                for(int i=0;i<5;i++){
                    View child=getChildAt(i+1);
                    int half=child.getMeasuredWidth()/2;
                    int x=Math.round(diagram.xs[i]),y=Math.round(diagram.ys[i]);
                    child.layout(x-half,y-half,x+half,y+half);
                }
            }
        };
        frame.addView(diagram,-1,-1);
        for(int i=0;i<5;i++){
            String name=keys.substring(i,i+1);
            boolean start=from==i, correct=to==i, wrong=!correct && name.equals(choice);
            TextView node=type(c,name,19,start||correct?WHITE:colors[i],true);
            node.setGravity(Gravity.CENTER);
            node.setBackground(rounded(c,start||correct?colors[i]:wrong?OCHRE:WHITE,wrong?COPPER:colors[i],26));
            if(!start && to<0) link(node,"选择"+name,v->submit.accept(name));
            else node.setContentDescription((start?"起点":correct?"正确答案":wrong?"已选":"")+name);
            frame.addView(node,dp(c,50),dp(c,50));
        }
        return frame;
    }


    /** Guided exercise. The second column only changes on a deliberate tap. */
    static final class Worksheet extends LinearLayout {
        final int[] toss={6,7,8,9,7,8};
        final String base=code(toss);
        int filled;
        final boolean[] flipped=new boolean[6];
        final LinearLayout[] rows=new LinearLayout[6];
        final Chart[] left=new Chart[6],right=new Chart[6];
        final TextView[] marks=new TextView[6];
        final TextView hint,step;
        Worksheet(Context c){
            super(c);setOrientation(VERTICAL);
            TextView sequence=type(c,"6 · 7 · 8 · 9 · 7 · 8",17,ACCENT,true);
            sequence.setContentDescription("从初爻到上爻，6、7、8、9、7、8");
            addView(sequence);
            hint=type(c,"",15,INK,false);
            hint.setAccessibilityLiveRegion(ACCESSIBILITY_LIVE_REGION_POLITE);
            add(this,hint,7);
            for(int i=5;i>=0;i--){
                final int k=i;
                LinearLayout lane=rows[i]=row(c);
                pad(lane,9,3);lane.setMinimumHeight(dp(c,45));
                TextView pos=type(c,POS[i],14,MUTED,false);
                lane.addView(pos,dp(c,43),-2);
                left[i]=new Chart(c);right[i]=new Chart(c);
                lane.addView(left[i],new LinearLayout.LayoutParams(0,dp(c,13),1));
                TextView name=marks[i]=type(c,"",14,ACCENT,true);
                name.setGravity(Gravity.CENTER);lane.addView(name,dp(c,86),-2);
                lane.addView(right[i],new LinearLayout.LayoutParams(0,dp(c,13),1));
                add(this,lane,i==2?6:2);
                link(lane,null,v->{
                    if(filled==k){advance();return;}
                    if(filled<6)return;
                    if(toss[k]==7||toss[k]==8){
                        hint.setText(POS[k]+"是"+kind(toss[k])+"，保持不动。试着找老阴或老阳。");return;
                    }
                    flipped[k]=!flipped[k];refresh(k);
                });
            }
            step=chip(c,"",true,v->advance());
            add(this,step,9);refresh(-1);
        }
        void advance(){
            if(filled<6){filled++;refresh(filled-1);}
            else{filled=0;java.util.Arrays.fill(flipped,false);refresh(-1);}
        }
        void refresh(int k){
            boolean done=flipped[0] && flipped[3];
            if(filled<6)hint.setText("从下往上排。下一笔是"+POS[filled]+"，点数 "+toss[filled]+"。");
            else if(!done)hint.setText("左边是本卦。点老阴、老阳，看右边哪两笔会变。");
            else hint.setText("泽水困 → 水泽节。初爻由阴变阳，四爻由阳变阴。");
            step.setText(filled==6?"重新试排":"落下"+POS[filled]+"   ·   "+toss[filled]);
            for(int i=0;i<6;i++){
                boolean known=filled>i, hot=known&&(toss[i]==6||toss[i]==9);
                String line=known?base.substring(i,i+1):"-";
                left[i].set(line,hot?1:0,i==k);
                right[i].set(filled<6?"-":!flipped[i]?line:"0".equals(line)?"1":"0",flipped[i]?1:0,i==k);
                marks[i].setText(!known?(filled==i?"下一笔":"·"):toss[i]+" "+kind(toss[i])+(flipped[i]?" ✓":""));
                marks[i].setTextColor(hot?COPPER:ACCENT);
                rows[i].setContentDescription(POS[i]+"，"+marks[i].getText()+(known&&filled==6?(flipped[i]?"，已变":"，试变"):""));
                rows[i].setEnabled(filled==6 || filled==i);
                rows[i].setBackground(rounded(getContext(),flipped[i]?OCHRE:i==filled||i==k?TEA:0xfff5f7f3,0,10));
            }
        }
    }

    static void walkThrough(Activity a,LinearLayout parent){
        MeihuaEngine.Result value=MeihuaEngine.numberTwo(BigInteger.valueOf(6),BigInteger.valueOf(3));
        String[] steps={"提问","取数","成卦","判断","复盘"};
        String[] main={"读书会该怎样预习？","第一个数 6，第二个数 3","水火既济 · 三爻动","既济变屯","用事实回看原先的想法"};
        String[] captions={
            "先把期限和目标说清楚。周五读书会前，怎样让大家都带着问题来？",
            "6 取坎，放在上方。3 取离，放在下方。这里不加时支。",
            "水在火上。6 加 3 得 9，除 6 余 3。从下往上数，第三爻在下卦。",
            "三爻变，离变震，上坎为体、下离为用。试着从既济的「已备」想到屯的「起步」，资料发齐了，大家开始读了吗？",
            "周五再看，几人带来了问题？把实际人数与会前估计分开写。若预习没开始，下次先发一个示范问题。"};
        LinearLayout bar=row(a),body=col(a);
        int[] current={0};TextView[] tabs=new TextView[5];
        TextView next=chip(a,"",true,v->{});
        java.util.function.IntConsumer open=i->{
            current[0]=i;
            for(int j=0;j<5;j++)highlight(tabs[j],j==i);
            body.removeAllViews();
            body.addView(type(a,main[i],18,INK,true));
            if(i==0||i==4){
                LinearLayout sample=row(a);
                sample.addView(new CaseIcon(a,i==0?"提问":"复盘"),dp(a,67),dp(a,67));
                across(sample,type(a,i==0?"时间   周五前\n目标   每人提一个问题":"当时   预计 6 人提问\n后来   4 人带着问题来",15,ACCENT,true),12);
                add(body,sample,8);
            }else if(i==1){
                LinearLayout r=row(a);
                for(int j=0;j<2;j++){
                    LinearLayout box=col(a);
                    box.setBackground(rounded(a,TEA,0,11));pad(box,5,10);
                    box.setGravity(Gravity.CENTER);
                    Chart glyph=new Chart(a);
                    glyph.set(j==0?value.baseCode.substring(3):value.baseCode.substring(0,3),0,false);
                    box.addView(glyph,dp(a,54),dp(a,34));
                    box.addView(type(a,j==0?"上卦  6 · 坎":"下卦  3 · 离",15,INK,true));
                    across(r,box,j==0?0:7);
                }
                add(body,r,9);
            }else if(i==2){
                LinearLayout r=row(a);pad(r,14,10);
                r.setBackground(rounded(a,TEA,0,12));
                Chart chart=new Chart(a);
                chart.set(value.baseCode,value.moving,false);
                r.addView(chart,dp(a,55),dp(a,68));
                across(r,type(a,"上坎  ·  下离\n6 + 3 = 9\n除 6 余 3",15,ACCENT,true),16);
                add(body,r,8);
            }else illustrate(a,body,value.baseCode,value.changedCode,value.mutualCode,value.moving,2);
            add(body,type(a,captions[i],16,INK,false),9);
            next.setText(i==4?"从头再走一遍":"下一步   ·   "+steps[i+1]+"  ›");
            if(body.isAttachedToWindow())enter(body);
        };
        for(int i=0;i<5;i++){
            final int pos=i;
            TextView tab=tabs[i]=chip(a,steps[i],i==0,v->open.accept(pos));
            pad(tab,1,6);across(bar,tab,i==0?0:3);
        }
        next.setOnClickListener(v->open.accept((current[0]+1)%5));
        add(parent,bar,10);add(parent,body,14);add(parent,next,13);
        open.accept(0);
    }

    /** Method thumbnails show the input, never the solution of an exercise. */
    static final class CaseIcon extends Motion {
        final String method;
        CaseIcon(Context c,String method){super(c);this.method=method;setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);}
        @Override protected void onDraw(Canvas c){
            c.save();c.scale(getWidth()/72f,getHeight()/72f);
            brush.setStyle(Paint.Style.FILL);
            brush.setColor(TEA);c.drawRoundRect(0,0,72,72,17,17,brush);
            brush.setColor(ACCENT);brush.setStrokeWidth(2.5f);
            brush.setStrokeCap(Paint.Cap.ROUND);brush.setStyle(Paint.Style.STROKE);
            if(method.equals("time") || method.contains("加时") || method.contains("年月")){
                c.drawCircle(36,36,23,brush);
                c.drawLine(36,36,36,20,brush);c.drawLine(36,36,48,42,brush);
                brush.setStyle(Paint.Style.FILL);brush.setColor(COPPER);c.drawCircle(36,36,3.3f,brush);
            }else if(method.equals("numbers")||method.contains("三数")){
                int n=method.equals("numbers")?2:3;
                for(int i=0;i<n;i++){
                    float x=36+(i-(n-1)/2f)*(n==2?27:19);
                    brush.setStyle(Paint.Style.STROKE);brush.setColor(i==n-1?COPPER:ACCENT);
                    float width=n==2?11:8;
                    c.drawRoundRect(x-width,20,x+width,52,5,5,brush);
                    brush.setStyle(Paint.Style.FILL);brush.setTextSize(14);brush.setTextAlign(Paint.Align.CENTER);
                    c.drawText(String.valueOf((char)('a'+i)),x,41,brush);
                }
            }else if(method.contains("字")||method.contains("笔画")||method.contains("部件")){
                brush.setStyle(Paint.Style.FILL);brush.setTextSize(23);brush.setTextAlign(Paint.Align.CENTER);
                c.drawText("日",22,44,brush);brush.setColor(COPPER);c.drawText("月",50,44,brush);
                brush.setStrokeWidth(1.4f);for(int y=13;y<=54;y+=8)c.drawLine(36,y,36,y+4,brush);
            }else if(method.equals("manual") || method.contains("手动") || method.contains("卦")){
                for(int i=0;i<3;i++){
                    int y=20+i*16,x=i==1?26:44;
                    brush.setColor(ACCENT);c.drawLine(14,y,58,y,brush);
                    brush.setStyle(Paint.Style.FILL);brush.setColor(COPPER);c.drawCircle(x,y,5,brush);
                }
            }else{
                c.drawRoundRect(16,12,56,60,5,5,brush);
                c.drawLine(24,23,46,23,brush);c.drawLine(24,32,41,32,brush);
                brush.setColor(COPPER);c.drawLine(32,44,38,50,brush);c.drawLine(38,50,49,39,brush);
            }
            c.restore();
        }
    }

}
