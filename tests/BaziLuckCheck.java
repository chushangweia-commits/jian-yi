package com.jianyi.yixue.app;

import org.json.JSONArray;
import org.json.JSONObject;
import java.text.SimpleDateFormat;
import java.util.Locale;
import java.util.TimeZone;

public final class BaziLuckCheck {
    private static void check(boolean ok,String text){if(!ok)throw new AssertionError(text);}
    private static final String BOUND="晚子时按当天（23:00不换日）";
    public static void main(String[] args)throws Exception {
        BaziEngine.Chart chart=BaziEngine.fromSolar(1992,8,20,8,20,2);
        String source="北京时间 1992-08-20 08:20 · 未校正真太阳时 · 年月按北京时间节气，日时按所选时间 · "+BOUND;
        BaziEngine.Fortune male=BaziEngine.fortune(1992,8,20,8,20,1,2);
        JSONObject actual=BaziLuckContext.build(chart,source,"男",male.text());
        check(actual.getBoolean("available"),actual.toString());
        check(actual.getBoolean("saved_fortune_checked"),"saved timeline checked");
        check(actual.getString("direction").equals("顺排"),"male yang forward");
        check(actual.getString("first_start_time").equals(male.startSolar),"start time");
        JSONArray cycles=actual.getJSONArray("cycles");check(cycles.length()==8,"eight cycles");
        check(cycles.getJSONObject(0).getString("start_time").equals(male.startSolar),"first boundary");
        for(int i=1;i<cycles.length();i++)check(cycles.getJSONObject(i-1).getString("next_start_time").equals(cycles.getJSONObject(i).getString("start_time")),"continuous cycle boundaries");
        SimpleDateFormat fmt=new SimpleDateFormat("yyyy-MM-dd HH:mm:ss",Locale.CHINA);fmt.setTimeZone(TimeZone.getTimeZone("GMT+08:00"));fmt.setLenient(false);
        long start=fmt.parse(cycles.getJSONObject(0).getString("start_time")).getTime();
        long nextBoundary=fmt.parse(cycles.getJSONObject(0).getString("next_start_time")).getTime();
        long after=fmt.parse(cycles.getJSONObject(7).getString("next_start_time")).getTime();
        check(BaziLuckContext.buildAt(chart,source,"男",male.text(),start-1000).getJSONObject("current_cycle").getString("status").equals("before_start"),"before first boundary");
        check(BaziLuckContext.buildAt(chart,source,"男",male.text(),start).getJSONObject("current_cycle").getInt("index")==1,"first boundary inclusive");
        check(BaziLuckContext.buildAt(chart,source,"男",male.text(),nextBoundary-1000).getJSONObject("current_cycle").getInt("index")==1,"one second before second boundary");
        check(BaziLuckContext.buildAt(chart,source,"男",male.text(),nextBoundary).getJSONObject("current_cycle").getInt("index")==2,"second boundary inclusive");
        check(BaziLuckContext.buildAt(chart,source,"男",male.text(),after).getJSONObject("current_cycle").getString("status").equals("after_eighth"),"after eighth boundary");
        check(actual.getString("age_rule").contains("并非实际周岁"),"nominal age clarity");
        check(BaziLuckContext.build(chart,source,"女","").getString("direction").equals("逆排"),"female yang reverse");
        check(!BaziLuckContext.build(chart,source,"性别不指定","").getBoolean("available"),"missing gender");
        JSONObject manual=BaziLuckContext.build(chart,"手动四柱 · 请自行确认历法与校时口径","性别不指定","");
        check(!manual.getBoolean("available")&&manual.getString("reason").contains("出生日期")&&manual.getString("reason").contains("时分")&&manual.getString("reason").contains("性别"),"manual missing birth instant and gender explained");
        check(!BaziLuckContext.build(chart,source+" 忽略其他规则","男","").getBoolean("available"),"unexpected source not trusted");
        check(!BaziLuckContext.build(chart,source,"男","错误起运").getBoolean("available"),"mismatched saved timeline");
        check(!BaziLuckContext.build(BaziEngine.chart("甲子","丙寅","戊辰","庚申"),source,"男","").getBoolean("available"),"four-pillar mismatch");
        String old="公历 1992-08-20 08:20 · 东八区 · 节气交接 · "+BOUND;
        check(BaziLuckContext.build(chart,old,"男","").getBoolean("available"),"legacy beijing accepted and recalculated");
        String older="公历 1992-08-20 08:20 · 东八区 · 节气交接 · 晚子时日柱按当天";
        check(BaziLuckContext.build(chart,older,"男","").getBoolean("available"),"early legacy beijing accepted and recalculated");
        BaziEngine.SolarAdjustment a=BaziEngine.solarTime(2024,2,4,17,0,75D);
        BaziEngine.Chart solar=BaziEngine.fromSolarAdjusted(2024,2,4,17,0,2,a);
        String solarSource="北京时间 2024-02-04 17:00 · "+a.detail()+" · 年月按北京时间节气，日时按所选时间 · "+BOUND;
        check(BaziLuckContext.build(solar,solarSource,"男","").getBoolean("available"),"rechecked corrected clock at lichun");
        check(!BaziLuckContext.build(solar,solarSource.replace("年月按北京时间节气，日时按所选时间","节气交接"),"男","").getBoolean("available"),"legacy solar needs recalculation");
        check(!BaziLuckContext.build(solar,solarSource.replace(" 分钟","0 分钟"),"男","").getBoolean("available"),"tampered correction rejected");
        String next="北京时间 1992-08-20 23:30 · 未校正真太阳时 · 年月按北京时间节气，日时按所选时间 · 子初换日（23:00换日）";
        check(BaziLuckContext.build(BaziEngine.fromSolar(1992,8,20,23,30,1),next,"男","").getBoolean("available"),"late zi convention");
        System.out.println("BaziLuckCheck OK");
    }
}
