package com.jianyi.yixue.app;

import java.util.Arrays;

public final class CastNotebookCheck {
    private static void check(boolean value, String message) { if (!value) throw new AssertionError(message); }
    public static void main(String[] args) throws Exception {
        String named="初爻：6（动）\n二爻：7（静）\n三爻：8（静）\n四爻：9（动）\n五爻：7（静）\n上爻：8（静）\n十八变记录\n第1爻 · 第1变：49策";
        check(Arrays.equals(NotebookActivity.dayanValues(named),new int[]{6,7,8,9,7,8}),"named values");
        String numbered="第1爻：6\n第2爻：7\n第3爻：8\n第4爻：9\n第5爻：7\n第6爻：8";
        check(Arrays.equals(NotebookActivity.dayanValues(numbered),new int[]{6,7,8,9,7,8}),"numbered values");
        check(NotebookActivity.dayanValues("初爻：6") == null,"partial rejected");
        check(NotebookActivity.dayanValues(named+"\n初爻：9") == null,"duplicate rejected");
        NotebookRecord r=new NotebookRecord();r.method="大衍筮法";r.info=named;
        check("初爻、四爻动".equals(NotebookActivity.movingSummary(r)),"multiple moving");
        r.info=named.replace("初爻：6", "初爻：7").replace("四爻：9", "四爻：8");
        check("无动爻".equals(NotebookActivity.movingSummary(r)),"no moving");
        r.method="六爻排盘";r.info="初爻 青龙 父母 ━━━━━━ ○\n二爻 朱雀 妻财 ━━━━━━\n三爻 勾陈 兄弟 ━━━━━━\n四爻 螣蛇 官鬼 ━━━━━━ ○\n五爻 白虎 子孙 ━━━━━━\n上爻 玄武 父母 ━━━━━━";
        check("初爻、四爻动".equals(NotebookActivity.movingSummary(r)),"liuyao multiple moving");
        check("无动爻".equals(NotebookActivity.movingSummary(withoutMoves(r))),"liuyao no moving");
        java.lang.reflect.Method safe = AiReadingContext.class.getDeclaredMethod("safeMethod", String.class);
        safe.setAccessible(true);
        check("手动排盘".equals(safe.invoke(null, "手动排盘")),"manual method retained");
        check("测字起卦".equals(safe.invoke(null, "测字起卦 · 字")),"character method retained without character");
        AiReadingActivity.UnicodeQuestionFilter filter = new AiReadingActivity.UnicodeQuestionFilter();
        StringBuilder many = new StringBuilder(); for(int i=0;i<499;i++)many.append('字');
        android.text.Spanned dest = new SpannedText(many.toString());
        CharSequence filtered=filter.filter("😀好",0,3,dest,499,499);
        check("😀".contentEquals(filtered),"emoji is not split and counts as one");
        check(filter.filter("好",0,1,new SpannedText(many.toString()+"字"),500,500).length()==0,"500 maximum");
        System.out.println("CastNotebookCheck passed");
    }
    private static NotebookRecord withoutMoves(NotebookRecord r){NotebookRecord c=r.copy();c.info=c.info.replace(" ○", "");return c;}
    static final class SpannedText implements android.text.Spanned {
        final String value; SpannedText(String s){value=s;}
        public int length(){return value.length();} public char charAt(int i){return value.charAt(i);}
        public CharSequence subSequence(int a,int b){return value.subSequence(a,b);}
        public <T>T[] getSpans(int a,int b,Class<T> c){return null;}
        public int getSpanStart(Object o){return -1;} public int getSpanEnd(Object o){return -1;}
        public int getSpanFlags(Object o){return 0;} public int nextSpanTransition(int a,int b,Class c){return b;}
    }
}
