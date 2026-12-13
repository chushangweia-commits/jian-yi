package com.jianyi.yixue.app;

import android.app.Activity;
import android.animation.ValueAnimator;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.view.*;
import android.widget.*;
import android.view.animation.LinearInterpolator;
import static com.jianyi.yixue.app.JianYiUi.*;
import static com.jianyi.yixue.app.XiangViews.*;

/** Common visual language for the story, the reading room and the charts. */
final class Ink {
    static final int DARK=0xff113d37,FOG=0xffeaefeb,STONE=0xff6a756d,BRASS=0xff985327;
    static final int HOME=0,CAST=1,STUDY=2,READ=3,DATE=4,EIGHT=5,PEN=6,FIND=7,SET=8,
            PLAY=9,ARROW=10,LEFT=11,MARK=12,OK=13,MAP=14,REPEAT=15,SOUND=16,STAR=17,
            LINEMOVE=18,RIVER=19,LEAF=20,DICE=21,CLOSE=22;
    static SharedPreferences progress(Context a){return a.getSharedPreferences("jianyi_lessons_27",Context.MODE_PRIVATE);}
    static int clamp(int x,int max){return Math.max(0,Math.min(max,x));}
    static boolean narrow(Context a){return a.getResources().getConfiguration().screenWidthDp<345 ||
            a.getResources().getConfiguration().fontScale>1.21f;}
    static TextView serif(Context c,String text,int size,int ink){
        TextView v=type(c,text,size,ink,true);v.setTypeface(Typeface.SERIF,Typeface.BOLD);
        v.setLineSpacing(dp(c,2),1.06f);return v;
    }
    static TextView prose(Context c,String text){
        TextView v=type(c,text,16,INK,false);v.setLineSpacing(dp(c,4),1.19f);return v;
    }
    static TextView meta(Context c,String s){return type(c,s,14,MUTED,false);}
    static class Icon extends View {
        final Paint p=new Paint(3);
        final Path path=new Path();
        final int kind;
        Icon(Context c,int k,int color){
            super(c);kind=k;p.setColor(color);
            setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
        }
        void stroke(Canvas c,float... q){
            path.rewind();path.moveTo(q[0],q[1]);for(int i=2;i<q.length;i+=2)path.lineTo(q[i],q[i+1]);c.drawPath(path,p);
        }
        void box(Canvas c,float l,float t,float r,float b){c.drawRoundRect(l,t,r,b,2.5f,2.5f,p);}
        @Override protected void onDraw(Canvas c){
            c.save();c.scale(getWidth()/24f,getHeight()/24f);
            p.setStrokeCap(Paint.Cap.ROUND);p.setStrokeJoin(Paint.Join.ROUND);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(1.75f);
            switch(kind){
                case HOME: stroke(c,2,11,12,3,22,11);stroke(c,5,9,5,21,19,21,19,9);stroke(c,10,21,10,15,14,15,14,21);break;
                case CAST: stroke(c,3,5,21,5);stroke(c,3,12,9,12);stroke(c,15,12,21,12);stroke(c,3,19,21,19);break;
                case STUDY: path.rewind();path.moveTo(2,4);path.quadTo(7,3,12,6);path.quadTo(17,3,22,4);
                    path.lineTo(22,19);path.quadTo(17,18,12,21);path.quadTo(7,18,2,19);path.close();
                    c.drawPath(path,p);stroke(c,12,6,12,21);break;
                case READ: box(c,3,3,7.5f,21);box(c,8,3,12,21);stroke(c,14,5,18,4,22,20,18,21,14,5);break;
                case DATE: box(c,3,4,21,21);stroke(c,3,9,21,9);stroke(c,8,2,8,6);stroke(c,16,2,16,6);
                    for(int i=0;i<3;i++)stroke(c,8+i*4,13,8+i*4,17);break;
                case EIGHT:for(int j=0;j<8;j++){stroke(c,9.7f,2,14.3f,2);stroke(c,9.7f,4.6f,11,4.6f);stroke(c,13,4.6f,14.3f,4.6f);c.rotate(45,12,12);}
                    c.drawCircle(12,12,3.7f,p);break;
                case PEN: box(c,3,3,18,21);stroke(c,7,9,13,9);stroke(c,7,13,10,13);stroke(c,12,19,14,15,20,9,22,11,16,17,12,19);break;
                case FIND:c.drawCircle(10,10,7,p);stroke(c,15,15,21,21);break;
                case SET:c.drawCircle(12,12,3.5f,p);for(int i=0;i<8;i++){stroke(c,9,4,10,2,14,2,15,4,15.6f,4.2f);c.rotate(45,12,12);}break;
                case PLAY:p.setStyle(Paint.Style.FILL);stroke(c,6,3,21,12,6,21,6,3);break;
                case ARROW:stroke(c,4,12,20,12);stroke(c,14,5,21,12,14,19);break;
                case LEFT:stroke(c,15,4,7,12,15,20);break;
                case MARK:stroke(c,5,21,5,3,19,3,19,21,12,16,5,21);break;
                case OK:stroke(c,3,12,9,18,21,5);break;
                case MAP:stroke(c,2,6,9,3,15,6,22,3,22,18,15,21,9,18,2,21,2,6);
                    stroke(c,9,3,9,18);stroke(c,15,6,15,21);break;
                case REPEAT:c.drawArc(4,4,20,20,34,282,false,p);stroke(c,18,2,18,8,12,8);break;
                case SOUND:for(int i=0;i<5;i++){int k=new int[]{3,7,10,6,3}[i];stroke(c,4+i*4,12-k,4+i*4,12+k);}break;
                case STAR:stroke(c,12,2,15,9,22,12,15,15,12,22,9,15,2,12,9,9,12,2);break;
                case LINEMOVE:stroke(c,2,6,17,6);stroke(c,2,12,8,12);stroke(c,12,12,17,12);stroke(c,2,18,17,18);c.drawCircle(21,12,1.2f,p);break;
                case RIVER:for(int j=0;j<3;j++){path.rewind();path.moveTo(2,7+6*j);path.cubicTo(8,0+6*j,14,12+6*j,22,4+6*j);c.drawPath(path,p);}break;
                case LEAF: path.rewind();path.moveTo(6,18);path.quadTo(0,5,21,3);path.quadTo(20,22,6,18);c.drawPath(path,p);stroke(c,3,21,15,9);break;
                case DICE:box(c,2,3,15,16);stroke(c,8,19,8,21,21,21,21,8,18,8);c.drawCircle(6,7,1,p);c.drawCircle(11,12,1,p);break;
                case CLOSE:stroke(c,5,5,19,19);stroke(c,5,19,19,5);break;
            }c.restore();
        }
    }

    static FrameLayout badge(Context c,int kind,int size,int glyph,int ink,int bg){
        FrameLayout s=new FrameLayout(c);s.setMinimumWidth(dp(c,size));s.setMinimumHeight(dp(c,size));
        if(bg!=0)s.setBackground(rounded(c,bg,0,size*.34f));
        s.addView(new Icon(c,kind,ink),new FrameLayout.LayoutParams(dp(c,glyph),dp(c,glyph),Gravity.CENTER));
        return s;
    }
    static FrameLayout iconButton(Activity a,int shape,String label,View.OnClickListener open){
        FrameLayout s=badge(a,shape,46,23,INK,0);
        link(s,label,open);return s;
    }
    static LinearLayout action(Activity a,int icon,String label,boolean primary,View.OnClickListener open){
        LinearLayout v=row(a);pad(v,9,12);v.setGravity(Gravity.CENTER);v.setMinimumHeight(dp(a,49));
        int ink=primary?WHITE:ACCENT;
        v.setBackground(rounded(a,primary?ACCENT:FOG,0,15));
        if(icon>=0)v.addView(new Icon(a,icon,ink),dp(a,19),dp(a,19));
        TextView title=type(a,label,15,ink,true);title.setGravity(Gravity.CENTER);pad(title,icon<0?0:6,0);
        v.addView(title);link(v,label,open);return v;
    }
    static LinearLayout item(Activity a,int icon,String title,String sub,View.OnClickListener action){
        LinearLayout r=row(a);pad(r,1,12);
        r.addView(badge(a,icon,43,22,ACCENT,TEA));
        LinearLayout text=col(a);
        text.addView(type(a,title,17,INK,true));if(!sub.isEmpty())add(text,meta(a,sub),4);
        across(r,text,12);
        r.addView(new Icon(a,ARROW,MUTED),dp(a,18),dp(a,18));
        link(r,title+"，"+sub,action);return r;
    }
    static void block(LinearLayout v){pad(v,15,15);v.setBackground(rounded(v.getContext(),WHITE,LINE,18));}
    static void appear(View v,int direction){
        if(!animationsEnabled(v.getContext()))return;
        v.animate().cancel();
        v.setAlpha(.3f);v.setTranslationX(dp(v.getContext(),17)*direction);
        v.animate().alpha(1).translationX(0).setDuration(265).setInterpolator(new android.view.animation.DecelerateInterpolator()).start();
    }
    static LinearLayout heading(Activity a,String name,String next,View.OnClickListener open){
        LinearLayout r=row(a);across(r,serif(a,name,21,INK),0);
        if(open!=null){
            TextView target=type(a,next+"  ›",14,ACCENT,true);
            target.setGravity(Gravity.CENTER);target.setMinHeight(dp(a,45));
            link(target,next,open);r.addView(target);
        }
        return r;
    }

    /** Falling petals and snow are independent vector particles, with a short non-looping animation. */
    static final class Scene extends FrameLayout {
        final Drift drift;
        final float aspect;
        Scene(Activity c,int scene,float ratio,boolean shade){
            super(c);aspect=ratio;setBackground(rounded(c,TEA,0,21));setClipToOutline(true);
            addView(new Plate(c,65+scene,ratio,21,false),-1,-2);
            drift=new Drift(c,scene);addView(drift,-1,-1);
            if(shade){
                View shadeView=new View(c);
                shadeView.setBackground(new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
                        new int[]{0x00051e15,0x08051e15,0x37041d1a,0xc805211e,0xef031b18}));
                addView(shadeView,-1,-1);
            }
        }
        @Override protected void onMeasure(int w,int h){
            // A ScrollView may pass a nonzero UNSPECIFIED height. The particle layer
            // must match the illustration, not consume the entire viewport.
            super.onMeasure(w,MeasureSpec.makeMeasureSpec(Math.round(MeasureSpec.getSize(w)/aspect),MeasureSpec.EXACTLY));
        }
    }
    static final class Drift extends YaoViews.Motion {
        final int kind; final Path petal=new Path();
        Drift(Context a,int kind){
            super(a);this.kind=kind;setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
            petal.moveTo(-1,0);petal.cubicTo(-.42f,-.82f,.73f,-.72f,1,0);petal.cubicTo(.74f,.59f,-.22f,.7f,-1,0);
        }
        @Override protected void onAttachedToWindow(){super.onAttachedToWindow(); start();}
        void start(){
            if(animationsEnabled(getContext())&&isShown()){
                replay(5500);if(anim!=null)anim.setInterpolator(new LinearInterpolator());
            }
        }
        @Override protected void onWindowVisibilityChanged(int visibility){
            super.onWindowVisibilityChanged(visibility);
            if(visibility!=VISIBLE&&anim!=null)anim.end();
        }
        @Override protected void onDraw(Canvas c){
            if(phase>=1||phase==0)return;
            float w=getWidth(),h=getHeight();boolean snow=kind==2;
            brush.setColor(snow?WHITE:kind==0?0xfff79287:0xfffbd9a9);
            for(int i=0;i<(snow?27:12);i++){
                float t=phase*(.8f+(i*29%7)*.07f)-(i*7%13)*.026f;
                float y=h*(t+(i*17%23)*.027f-.20f);
                if(y<0||y>h)continue;
                float x=w*((i*79%101)*.01f-.16f*t+.06f*(float)Math.sin(9*t+i*53));
                float size=d(snow?1.1f:3.4f)*(.8f+(i%5)*.15f);
                brush.setAlpha((int)((snow?135:220)*Math.min(1,Math.min(phase*7,(1-phase)*6))));
                if(snow)c.drawCircle(x,y,size,brush);
                else{
                    c.save();c.translate(x,y);c.rotate(240*t+i*47);
                    c.scale(size,size*(.26f+.74f*Math.abs((float)Math.cos(8*t+i*34))));
                    c.drawPath(petal,brush);c.restore();
                }
            }
        }
    }
    static final class Segments extends YaoViews.Motion {
        final int count;int active;float from,to;
        Segments(Context c,int n){super(c);count=n;}
        void move(int index){
            from=from+(to-from)*phase;to=index;active=index;
            if(isAttachedToWindow())replay(315);else {from=to;invalidate();}
        }
        @Override protected void onDraw(Canvas c){
            float pitch=getWidth()/(float)count,x=pitch*(from+(to-from)*phase);
            brush.setColor(LINE);c.drawRect(0,getHeight()-d(1),getWidth(),getHeight(),brush);
            brush.setColor(ACCENT);c.drawRoundRect(x+pitch*.3f,0,x+pitch*.7f,getHeight(),d(2),d(2),brush);
        }
    }
    /** Fixed north. Tween between two bearings along the shorter arc. */
    static final class Compass extends YaoViews.Motion {
        float start,end;final Path needle=new Path();
        Compass(Context c){
            super(c);setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
            needle.moveTo(0,-16);needle.lineTo(5,3);needle.lineTo(0,0);needle.lineTo(-5,3);needle.close();
        }
        void aim(int oldId,int id){
            start=BookPaths.ANGLE[oldId];float target=BookPaths.ANGLE[id];
            end=start+(target-start+540)%360-180;
            if(oldId!=id)post(()->replay(430));
        }
        @Override protected void onDraw(Canvas c){
            float unit=Math.min(getHeight(),getWidth())/48f;
            c.save();c.translate(getWidth()/2f,getHeight()/2f);c.scale(unit,unit);
            brush.setStyle(Paint.Style.STROKE);brush.setStrokeWidth(.85f);brush.setColor(0xff9fb6ab);
            c.drawCircle(0,0,20,brush);
            for(int i=0;i<32;i++){c.drawLine(0,-20,0,i%4==0?-16:-18.4f,brush);c.rotate(11.25f);}
            c.rotate(start+(end-start)*phase);
            brush.setStyle(Paint.Style.FILL);brush.setColor(COPPER);c.drawPath(needle,brush);
            c.rotate(180);brush.setColor(ACCENT);c.drawPath(needle,brush);
            c.drawCircle(0,0,2,brush);c.restore();
        }
    }
    static final class Tabs extends LinearLayout {
        final TextView[] buttons;final Segments indicator;
        Tabs(Activity a,String[] names,java.util.function.IntConsumer choose){
            super(a);setOrientation(VERTICAL);LinearLayout bar=row(a);
            buttons=new TextView[names.length];
            for(int i=0;i<names.length;i++){
                final int step=i;TextView b=type(a,names[i],15,INK,true);
                b.setMinHeight(dp(a,46));b.setGravity(Gravity.CENTER);
                link(b,null,v->choose.accept(step));across(bar,b,0);buttons[i]=b;
            }
            addView(bar,-1,-2);indicator=new Segments(a,names.length);addView(indicator,-1,dp(a,3));
        }
        void select(int current){
            for(int i=0;i<buttons.length;i++){
                buttons[i].setTextColor(i==current?ACCENT:STONE);buttons[i].setSelected(i==current);
            }
            indicator.move(current);
        }
    }

    static final class Deck extends LinearLayout {
        final Activity a;final FrameLayout host;final Tabs tabs;int scene=-1;int progress=-1;
        Deck(Activity a){
            super(a);this.a=a;setOrientation(VERTICAL);
            host=new FrameLayout(a);
            addView(host,-1,-2);
            tabs=new Tabs(a,new String[]{"观梅占","牡丹占","夜叩门"},this::load);
            addView(tabs);
            load(clamp(progress(a).getInt("last_story",0),2));
        }
        @Override public void onWindowFocusChanged(boolean focus){
            super.onWindowFocusChanged(focus);
            if(focus&&scene>=0)load(clamp(progress(a).getInt("last_story",scene),2));
        }
        void load(int id){
            int stage=clamp(progress(a).getInt("stage"+id,0),4);
            if(id==scene&&progress==stage)return;
            int direction=id<scene?-1:1;
            scene=id;progress=stage;
            progress(a).edit().putInt("last_story",id).apply();
            Journey j=Journey.ALL[scene];
            tabs.select(id);
            float font=a.getResources().getConfiguration().fontScale;
            float width=a.getResources().getConfiguration().screenWidthDp-36f;
            float aspect=Math.min(1.49f,width/Math.max(194f,font*168f));
            Scene panel=new Scene(a,id,aspect,true);
            LinearLayout foot=col(a);pad(foot,18,17);
            LinearLayout info=row(a);LinearLayout labels=col(a);
            labels.addView(serif(a,j.scene,27,WHITE));
            add(labels,type(a,j.invitation,14,WHITE,false),4);
            across(info,labels,0);
            if(width/font>216f)info.addView(badge(a,ARROW,38,20,DARK,0xfffbf8e8));
            foot.addView(info);
            panel.addView(foot,new FrameLayout.LayoutParams(-1,-2,Gravity.BOTTOM));
            TextView kicker=type(a,stage==4?"重温故事":stage==0?"梅花易数   /   互动故事":"接着推演  ·  第 "+(stage+1)+" 步",12,WHITE,true);
            kicker.setBackground(rounded(a,0xbc0b2825,0,18));pad(kicker,11,6);
            FrameLayout.LayoutParams tag=new FrameLayout.LayoutParams(-2,-2);
            tag.setMargins(dp(a,14),dp(a,13),0,0);panel.addView(kicker,tag);
            link(panel,j.name+"，"+j.scene+"，"+j.invitation+"，开始推演",v->StoryActivity.open(a,id));
            panel.setOnTouchListener(new OnTouchListener(){
                float sx,sy;boolean drag;
                public boolean onTouch(View v,MotionEvent e){
                    float dx=e.getX()-sx,dy=e.getY()-sy;
                    switch(e.getActionMasked()){
                        case MotionEvent.ACTION_DOWN:sx=e.getX();sy=e.getY();drag=false;return true;
                        case MotionEvent.ACTION_MOVE:
                            if(Math.abs(dx)>dp(a,14)&&Math.abs(dx)>Math.abs(dy)*1.3f){
                                drag=true;v.getParent().requestDisallowInterceptTouchEvent(true);
                            }
                            return true;
                        case MotionEvent.ACTION_UP:
                            if(drag&&Math.abs(dx)>dp(a,38))load((id+(dx<0?1:2))%3);
                            else if(!drag)v.performClick();return true;
                        default:return true;
                    }
                }
            });
            host.removeAllViews();host.addView(panel,-1,-2);
            if(host.isAttachedToWindow())appear(panel,direction);
        }
    }
}
