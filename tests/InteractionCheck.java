package com.jianyi.yixue.app;

import java.math.BigInteger;
import java.util.Arrays;

public final class InteractionCheck {
    static void check(boolean ok,String reason){if(!ok)throw new AssertionError(reason);}
    public static void main(String[] args){
        int[] sample={6,7,8,9,7,8};
        check(YaoViews.code(sample).equals("010110"),"bottom up");
        check(YaoViews.code(new int[]{0,6,7,8,9,0}).equals("-0101-"),"manual holes");
        StringBuilder changed=new StringBuilder(YaoViews.code(sample));
        for(int i=0;i<6;i++)if(sample[i]==6||sample[i]==9)changed.setCharAt(i,sample[i]==6?'1':'0');
        check("110010".equals(changed.toString()),"two changing lines");
        MeihuaEngine.Result two=MeihuaEngine.numberTwo(BigInteger.valueOf(6),BigInteger.valueOf(3));
        check(two.baseCode.equals("101010") && two.changedCode.equals("100010") && two.moving==3,"6 + 3");
        check(MeihuaEngine.numberTwo(BigInteger.valueOf(6),BigInteger.valueOf(3),3).moving==6,"hour branch remainder zero");
        check(Arrays.equals(BaziActivity.parseDate("19920820"),BaziActivity.parseDate("1992-08-20")),"compact date");
        check(Arrays.equals(BaziActivity.parseDate("2000/2/29"),new int[]{2000,2,29}),"leap day");
        for(String bad:new String[]{"19000229","20260229","19920832","20260431","21010203","1992022","","-19920202","1992-2-2-","1992-00-20","18991231"}){
            try{BaziActivity.parseDate(bad);throw new AssertionError(bad);}catch(IllegalArgumentException ok){}
        }
        String[] pillars={"丙寅","庚子","丁卯","乙巳"};
        check(Arrays.equals(BaziEngine.surfaceCounts(pillars),new int[]{3,3,0,1,1}),"eight visible characters");
        check(BaziEngine.surfaceElement(pillars[1],1).equals("水"),"month branch");
        NotebookRecord r=new NotebookRecord();r.upper=6;r.lower=3;r.title="数字起卦 · 上坎下离";r.method="数字起卦";r.question="  相同卦形\n两个问题 ";
        check(NotebookActivity.listTitle(r,"水火既济",false).equals("相同卦形 两个问题"),"question first");
        check(NotebookActivity.listTitle(r,"水火既济",true).equals(r.title),"private");
        r.title="原来的题名";
        check(NotebookActivity.listTitle(r,"水火既济",false).equals(r.title),"custom");
        System.out.println("InteractionCheck OK");
    }
}
