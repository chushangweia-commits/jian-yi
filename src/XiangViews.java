package com.jianyi.yixue.app;

import android.app.Activity;
import android.content.Context;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.util.LruCache;
import android.view.*;
import android.view.animation.DecelerateInterpolator;
import android.widget.*;
import java.lang.ref.WeakReference;
import java.util.concurrent.Executors;
import java.util.concurrent.ExecutorService;

import static com.jianyi.yixue.app.JianYiUi.*;

/** Native drawing and local illustrations shared by the reader, courses and casts. */
final class XiangViews {
    static final int TEA = 0xffe1eee7, COPPER = 0xffa55120, OCHRE = 0xfff7ebd8;
    private static final ExecutorService DECODER = Executors.newFixedThreadPool(2);
    private static final LruCache<Integer, Bitmap> CACHE = new LruCache<Integer, Bitmap>(12582912) {
        @Override protected int sizeOf(Integer key, Bitmap b) { return b.getByteCount(); }
    };
    private XiangViews() {}

    static LinearLayout col(Context c) {
        LinearLayout v = new LinearLayout(c);
        v.setOrientation(LinearLayout.VERTICAL);
        return v;
    }
    static LinearLayout row(Context c) {
        LinearLayout v = new LinearLayout(c);
        v.setGravity(Gravity.CENTER_VERTICAL);
        v.setBaselineAligned(false);
        return v;
    }
    static TextView type(Context c, String s, int size, int color, boolean heavy) {
        TextView v = new TextView(c);
        v.setText(s);
        v.setTextColor(color);
        v.setTextSize(size);
        v.setIncludeFontPadding(false);
        v.setLineSpacing(dp(c, 2), 1.09f);
        v.setTypeface(Typeface.create(heavy ? "sans-serif-medium" : "sans-serif", heavy ? 1 : 0));
        return v;
    }
    static void pad(View v, int x, int y) {
        int a = dp(v.getContext(), x), b = dp(v.getContext(), y);
        v.setPadding(a, b, a, b);
    }
    static LinearLayout.LayoutParams weight() { return new LinearLayout.LayoutParams(0, -2, 1); }
    static void add(LinearLayout stack, View child, int gap) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
        p.topMargin = dp(stack.getContext(), gap);
        stack.addView(child, p);
    }
    static void across(LinearLayout r, View child, int gap) {
        LinearLayout.LayoutParams p = weight();
        p.leftMargin = dp(r.getContext(), gap);
        r.addView(child, p);
    }
    static void link(View v, String description, View.OnClickListener action) {
        if (description != null) v.setContentDescription(description);
        v.setOnClickListener(action);
        v.setFocusable(true);
        pressFeedback(v);
    }
    static TextView chip(Context c, String s, boolean selected, View.OnClickListener action) {
        TextView v = type(c, s, 14, INK, true);
        pad(v, 5, 9);
        v.setGravity(Gravity.CENTER);
        v.setMinHeight(dp(c, 46));
        highlight(v, selected);
        link(v, null, action);
        return v;
    }
    static void highlight(TextView v, boolean active) {
        v.setSelected(active);
        v.setTextColor(active ? WHITE : ACCENT);
        v.setBackground(rounded(v.getContext(),active ? ACCENT : TEA,0,13));
    }

    /** A lightweight line diagram. All encodings, including the lower trigram, start at the bottom. */
    static class Lines extends View {
        final String code;
        final int main, moving;
        final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        Lines(Context c, String s, int ink, int moving) {
            super(c);
            code = s;
            main = ink;
            this.moving = moving;
            StringBuilder a = new StringBuilder("自下而上");
            for (int i = 0; i < s.length(); i++) a.append(s.charAt(i)=='1' ? "，阳" : "，阴");
            setContentDescription(a.toString());
        }
        @Override protected void onDraw(Canvas canvas) {
            int n = code.length();
            float dy = getHeight() / (n + (n == 6 ? .36f : 0f)), width = getWidth();
            for (int i = 0; i < n; i++) {
                float y = getHeight() - dy * (i + .5f + (i >= 3 ? .36f : 0));
                paint.setColor(i+1 == moving ? 0xffc46722 : main);
                float hh = dy*.29f;
                boolean full = code.charAt(i) == '1';
                canvas.drawRoundRect(0,y-hh, full ? width : .42f*width,y+hh,hh*.35f,hh*.35f,paint);
                if (!full) canvas.drawRoundRect(.58f*width,y-hh,width,y+hh,hh*.35f,hh*.35f,paint);
            }
        }
    }

    static final class Plate extends ImageView {
        private final float ratio;
        private final int key;
        Plate(Context c, int number, float ratio, int corner, boolean small) {
            super(c);
            this.ratio = ratio;
            this.key = number + (small ? 100 : 0);
            setScaleType(ScaleType.CENTER_CROP);
            setBackground(rounded(c, TEA, 0, corner));
            setClipToOutline(true);
            setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
            Bitmap cached = CACHE.get(key);
            if (cached != null) setImageBitmap(cached);
            else {
                Bitmap preview=CACHE.get(small ? number : number+100);
                if (preview != null) setImageBitmap(preview);
                decode(new WeakReference<>(this), c.getApplicationContext(), number, small, key);
            }
        }
        /** Warm just the next related plates, never retain an activity or a list of views. */
        static void prepare(Context c, int number) {
            if (CACHE.get(number)==null) decode(null,c.getApplicationContext(),number,false,number);
        }
        @Override protected void onMeasure(int w, int h) {
            int wide = MeasureSpec.getSize(w);
            setMeasuredDimension(wide, MeasureSpec.getMode(h) == MeasureSpec.EXACTLY
                ? MeasureSpec.getSize(h) : Math.round(wide / ratio));
        }
        private static void decode(WeakReference<Plate> target, Context c, int number, boolean small, int key) {
            DECODER.execute(() -> {
                if (target != null && target.get() == null) return;
                Bitmap b = CACHE.get(key);
                if (b == null) {
                    String resource=number>=71&&number<=78?"trigram_"+TrigramLesson.forId(number-70).art:
                            number>=65&&number<=67?"tale_"+Journey.ALL[number-65].art:"xiang_"+number;
                    int id = c.getResources().getIdentifier(resource,"drawable",c.getPackageName());
                    if (id == 0) return;
                    BitmapFactory.Options options = new BitmapFactory.Options();
                    options.inSampleSize = small ? 2 : 1;
                    b = BitmapFactory.decodeResource(c.getResources(), id, options);
                    if (b == null) return;
                    CACHE.put(key, b);
                }
                if (target == null) return;
                final Bitmap result = b;
                Plate view = target.get();
                if (view != null) view.post(() -> {
                    Plate current = target.get();
                    if (current != null && current.key == key) {
                        current.setImageBitmap(result);
                        if (current.getParent() instanceof Annotated)
                            ((Annotated)current.getParent()).ink.invalidate();
                    }
                });
            });
        }
    }

    static final class Annotated extends FrameLayout {
        final Xiang h;
        final View ink;
        @Override protected void onMeasure(int w,int h) {
            super.onMeasure(w,MeasureSpec.makeMeasureSpec(Math.round(MeasureSpec.getSize(w)/1.57f),MeasureSpec.EXACTLY));
        }
        Annotated(Activity a, Xiang item, boolean visible) {
            super(a);
            h=item;
            final Plate image=new Plate(a,h.number,1.57f,20,false);
            addView(image,new FrameLayout.LayoutParams(-1,-2));
            ink=new View(a) {
                final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
                final Xiang.Mark[] marks=h.marks();
                @Override protected void onDraw(Canvas canvas) {
                    if (image.getDrawable()==null) return;
                    float d=getResources().getDisplayMetrics().density;
                    float font=13*d*Math.min(1.32f,getResources().getConfiguration().fontScale);
                    p.setTextSize(font);
                    p.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));
                    float hh=font*.60f+5*d;
                    for (Xiang.Mark m:marks) {
                        float x=m.x*getWidth()*.01f, y=m.y*getHeight()*.01f;
                        float box=p.measureText(m.text)+18*d;
                        float gap=Math.min(33*d,getWidth()*.095f);
                        boolean right=m.x<50;
                        float left=right ? x+gap : x-gap-box;
                        left=Math.max(7*d,Math.min(getWidth()-box-7*d,left));
                        float end=right ? left : left+box;
                        p.setColor(0x8004201a);
                        p.setStrokeWidth(2.4f*d);
                        canvas.drawLine(x,y,end,y,p);
                        p.setColor(WHITE);
                        p.setStrokeWidth(d);
                        canvas.drawLine(x,y,end,y,p);
                        p.setColor(0xd4092823);
                        canvas.drawCircle(x,y,5*d,p);
                        canvas.drawRoundRect(left,y-hh,left+box,y+hh,hh,hh,p);
                        p.setColor(WHITE);
                        canvas.drawCircle(x,y,3.1f*d,p);
                        canvas.drawText(m.text,left+9*d,y-(p.ascent()+p.descent())*.5f,p);
                    }
                }
            };
            ink.setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
            addView(ink,new FrameLayout.LayoutParams(-1,-1));
            setFocusable(true);
            display(visible,false);
        }
        void display(boolean visible, boolean animate) {
            ink.animate().cancel();
            if (animate && animationsEnabled(getContext())) {
                ink.animate().alpha(visible?1f:0f).setDuration(200).start();
            } else ink.setAlpha(visible?1f:0f);
            StringBuilder s=new StringBuilder(h.title+"图");
            if (visible) for (Xiang.Mark m:h.marks()) s.append("，").append(m.text);
            setContentDescription(s+(visible?"，点按隐藏标注":"，点按显示标注"));
        }
    }

    static View cover(Activity a, int number, String tag, String title, String line, View.OnClickListener click) {
        Xiang h = Xiang.get(number);
        FrameLayout frame = new FrameLayout(a);
        frame.setBackground(rounded(a, ACCENT, 0, 22));
        frame.setClipToOutline(true);
        android.content.res.Configuration cfg = a.getResources().getConfiguration();
        boolean large = (cfg.screenWidthDp - 36) / cfg.fontScale < 245;
        Plate p = new Plate(a, number, large ? 1.22f : 1.53f, 0, false);
        p.setBackgroundColor(ACCENT);
        frame.addView(p, new FrameLayout.LayoutParams(-1, -2));
        LinearLayout overlay = col(a);
        overlay.setGravity(Gravity.BOTTOM);
        overlay.setPadding(dp(a,18),dp(a,72),dp(a,18),dp(a,17));
        overlay.setBackground(new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
            new int[]{0x000d231e,0x29072421,0xdb061e1c}));
        TextView t = type(a,title,28,WHITE,true);
        t.setShadowLayer(6,0,2,0x90091915);
        overlay.addView(t);
        add(overlay,type(a,line,14,WHITE,false),6);
        frame.addView(overlay,new FrameLayout.LayoutParams(-1,-1));
        TextView badge = type(a, tag, 13, WHITE, true);
        badge.setBackground(rounded(a,0xb514352f,0,20));
        pad(badge,11,6);
        FrameLayout.LayoutParams bp = new FrameLayout.LayoutParams(-2,-2, Gravity.TOP | Gravity.START);
        bp.setMargins(dp(a,14),dp(a,14),0,0);
        frame.addView(badge,bp);
        FrameLayout.LayoutParams fp = new FrameLayout.LayoutParams(dp(a,31),dp(a,37),Gravity.END | Gravity.BOTTOM);
        fp.setMargins(0,0,dp(a,20),dp(a,22));
        if ((cfg.screenWidthDp-36)/cfg.fontScale >= 300 && title.length() <= 5 && line.length() <= 13)
            frame.addView(new Lines(a,h.code,WHITE,0),fp);
        link(frame, tag+"，"+title+"，"+line,click);
        return frame;
    }
    static View tile(Activity a, Xiang h, String label, View.OnClickListener click) {
        LinearLayout card = col(a);
        card.addView(new Plate(a,h.number,1.67f,15,true),new LinearLayout.LayoutParams(-1,-2));
        LinearLayout r = row(a);
        r.addView(type(a,h.title,17,INK,true),weight());
        android.content.res.Configuration cfg = a.getResources().getConfiguration();
        if ((cfg.screenWidthDp-48)/2f >= 68*cfg.fontScale+28)
            r.addView(new Lines(a,h.code,ACCENT,0),dp(a,21),dp(a,24));
        add(card,r,8);
        add(card,type(a,label,13,MUTED,false),3);
        link(card,h.title+"，"+label,click);
        return card;
    }

    static View entry(Activity a, Xiang h, String title, String hint, View.OnClickListener click) {
        LinearLayout r = row(a);
        pad(r,0,9);
        r.addView(new Plate(a,h.number,1.4f,12,true),dp(a,81),dp(a,62));
        LinearLayout names = col(a);
        pad(names,12,0);
        names.addView(type(a,title,17,INK,true));
        add(names,type(a,hint,13,MUTED,false),4);
        r.addView(names,weight());
        r.addView(type(a,"›",22,ACCENT,false));
        link(r,null,click);
        return r;
    }

    static void describe(Activity a, LinearLayout parent, String code) {
        Xiang h = Xiang.find(code);
        if (h != null) add(parent,entry(a,h,h.title+" · 观象",h.observation,v ->
            XiangReaderActivity.open(a,h.number)),6);
    }

    /** Shows all patterns side by side. A selection changes the picture and its explanation only. */
    static void compare(Activity a, LinearLayout parent, String base, String mutual, String changed, int moving) {
        Xiang[] items = {Xiang.find(base), Xiang.find(mutual), Xiang.find(changed)};
        if (items[0]==null || items[1]==null || items[2]==null) return;
        String[] names = {"本卦","互卦","变卦"};
        LinearLayout rail = row(a);
        rail.setGravity(Gravity.TOP);
        LinearLayout detail = col(a);
        detail.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        java.util.function.IntConsumer choose = index -> {
            Xiang h = items[index];
            for (int i=0;i<3;i++) {
                View tab = rail.getChildAt(i);
                tab.setSelected(i==index);
                tab.setBackground(rounded(a,i==index ? TEA : WHITE,i==index ? ACCENT : LINE,14));
            }
            detail.removeAllViews();
            String rule = index==1 ? "取二至四爻为下卦，三至五爻为上卦。" :
                "从下往上数，第 " + moving + " 爻" + (index==0 ? "动。" :
                    (h.code.charAt(moving-1)=='1' ? "由阴变阳。" : "由阳变阴。"));
            detail.addView(type(a,rule,14,COPPER,true));
            YaoViews.illustrate(a,detail,base,changed,mutual,moving,index);
            Plate scene=new Plate(a,h.number,1.76f,15,false);
            add(detail,scene,10);
            LinearLayout head = row(a);
            head.addView(type(a,h.title,19,INK,true),weight());
            head.addView(type(a,"图解  ›",14,ACCENT,true));
            add(detail,head,10);
            add(detail,type(a,h.observation,16,INK,false),5);
            link(detail,names[index]+"，"+h.title+"。"+rule+h.observation+"打开图解",v ->
                XiangReaderActivity.open(a,h.number));
            if (detail.isAttachedToWindow()) enter(scene);
        };
        for (int i=0;i<3;i++) {
            final int index=i;
            Xiang h=items[i];
            LinearLayout tab=col(a);
            tab.setGravity(Gravity.CENTER_HORIZONTAL);
            pad(tab,2,10);
            TextView caption=type(a,names[i],13,ACCENT,true);
            caption.setGravity(Gravity.CENTER);
            tab.addView(caption);
            LinearLayout.LayoutParams fp=new LinearLayout.LayoutParams(dp(a,43),dp(a,53));
            fp.setMargins(0,dp(a,7),0,dp(a,6));
            tab.addView(new Lines(a,h.code,INK,i==1 ? 0 : moving),fp);
            TextView txt=type(a,h.name,17,INK,true);
            txt.setGravity(Gravity.CENTER);
            tab.addView(txt);
            link(tab,names[i]+" "+h.title,v -> choose.accept(index));
            across(rail,tab,i==0 ? 0 : 7);
        }
        add(parent,rail,6);
        add(parent,detail,12);
        choose.accept(0);
        Plate.prepare(a,items[1].number);
        Plate.prepare(a,items[2].number);
    }
}
