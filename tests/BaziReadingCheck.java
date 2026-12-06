package com.jianyi.yixue.app;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.Calendar;
import java.util.GregorianCalendar;
import java.util.TimeZone;
import org.json.JSONArray;
import org.json.JSONObject;

/** Synthetic evaluation. --live opts into the same network client used by the application. */
public final class BaziReadingCheck {
    private static JSONObject database;
    private static String key;
    private static int liveCount;
    private static boolean lookupsOnly;
    private static void expect(boolean value, String name) {
        if (!value) throw new AssertionError(name);
    }
    private static JSONArray history(String q, String a) throws Exception {
        return new JSONArray().put(new JSONObject().put("role", "user").put("content", q))
            .put(new JSONObject().put("role", "assistant").put("content", a));
    }
    private static BaziReading reading(BaziEngine.Chart c, JSONObject luck, String q, JSONArray hist) throws Exception {
        return new BaziReading(c, luck, "北京时间", BaziEngine.rules(database,c), q, hist);
    }
    private static String run(BaziReading test, String id) throws Exception {
        if (key == null || (lookupsOnly && !id.equals("普通问题") && !id.equals("缺资料") && !id.equals("节气交界"))) return "";
        String answer = BaziReading.plainAnswer(DeepSeekClient.answer(key, test.messages, null, test.policy));
        liveCount++;
        System.out.println(id + " [" + answer.codePointCount(0, answer.length()) + "字] " + answer);
        return answer;
    }
    public static void main(String[] args) throws Exception {
        database = new JSONObject(new String(Files.readAllBytes(Paths.get("assets/bazi-ziping-rules.json")),StandardCharsets.UTF_8));
        if (args.length > 0 && ("--live".equals(args[0]) || "--live-lookups".equals(args[0]))) {
            lookupsOnly = "--live-lookups".equals(args[0]);
            key = System.getenv("DEEPSEEK_API_KEY");
            if (key == null || key.trim().isEmpty()) throw new IllegalStateException("Missing DEEPSEEK_API_KEY");
        }
        GregorianCalendar ref = new GregorianCalendar(TimeZone.getTimeZone("GMT+08:00"));
        ref.clear(); ref.set(2026, Calendar.JANUARY, 9, 12, 0, 0);
        String source = "公历 1985-08-25 09:17 · 东八区 · 节气交接 · 晚子时按当天（23:00不换日）";
        BaziEngine.Chart c = BaziEngine.fromSolar(1985,8,25,9,17,2);
        JSONObject luck = BaziLuckContext.buildAt(c,source,"女","",ref.getTimeInMillis());
        expect(luck.getBoolean("available"),"synthetic timeline");
        JSONObject current = luck.getJSONObject("current_cycle");
        String name = current.getString("ganzhi");
        JSONObject third = luck.getJSONArray("cycles").getJSONObject(2);
        String y = third.getString("start_time").substring(0,4);
        String firstQ = "我现在做采购，正在考虑转产品。结合当前大运，比较岗位时先看什么？";
        BaziReading first = reading(c,luck,firstQ,new JSONArray());
        expect(first.focus.getJSONArray("对应大运").getJSONObject(0).getString("ganzhi").equals(name),"current cycle");
        expect(first.policy.issue("当前大运是" + name + "，建议先问清转岗后谁负责需求排期。[本机排盘]").isEmpty(), "fixed chart allowed");
        String wrong = name.equals("甲子") ? "乙丑" : "甲子";
        expect(!first.policy.issue("当前大运是"+wrong+"，再看"+name+"。[本机排盘]").isEmpty(),"wrong current rejected");
        expect(!first.policy.issue("日主是"+(c.dayMaster.equals("乙")?"丙":"乙")+"，当前大运为"+name+"。[本机排盘]").isEmpty(),"wrong day stem rejected");
        expect(!first.policy.issue("年柱为"+(c.pillars[0].equals("甲子")?"乙丑":"甲子")+"，当前大运为"+name+"。[本机排盘]").isEmpty(),"wrong year pillar rejected");
        expect(!first.policy.issue("先想好要不要转岗。[本机排盘]").isEmpty(),"missing focused luck");
        expect("丙".equals(c.dayMaster) && "食神".equals(BaziEngine.tenGod(c.dayMaster, "戊"))
            && "正官".equals(BaziEngine.tenGod(c.dayMaster, "癸")), "synthetic chart ten gods");
        expect(!first.policy.issue("当前大运为"+name+"，戊为正官。[本机排盘]").isEmpty(),"reject incorrect ten god");
        expect(first.policy.issue("当前大运为"+name+"，戊为食神，子藏癸为正官。[本机排盘]").isEmpty(),"allow true ten gods");
        String answer = run(first,"当前大运与岗位");
        String turn = y+"年，如果想争取主导项目，我应该观察什么？";
        BaziReading boundary = reading(c,luck,turn,history(firstQ,answer.isEmpty()?"可以先讨论实际分工。[本机排盘]":answer));
        expect(boundary.focus.getJSONArray("对应大运").length()==2,"calendar year crossing a boundary requires two stages");
        String next = run(boundary,"交运年份追问");
        BaziReading cont = reading(c,luck,"那一年交接前后有什么区别？",history(turn,next.isEmpty()?"请分别看交接前后。[本机排盘]":next));
        expect(cont.focus.getJSONArray("对应大运").length()==2,"explicit reference inherits year");
        run(cont,"同年追问");
        BaziReading selected = reading(c,luck,"第三步大运的合作议题？",new JSONArray());
        expect(selected.focus.getJSONArray("对应大运").getJSONObject(0).getInt("index")==3,"indexed stage");
        BaziReading missing = reading(c,BaziLuckContext.build(c,source,"性别不指定",""),"我什么时候起运？",new JSONArray());
        expect(missing.focus.getString("说明").contains("性别"),"explain missing gender");
        JSONObject lookupPayload = new JSONObject(missing.messages.getJSONObject(missing.messages.length()-1).getString("content"));
        expect(lookupPayload.getJSONArray("研习资料").length()==0 && lookupPayload.has("答复范围"),"missing gender asks only for a chart fact");
        expect(!missing.policy.issue("请补选性别并重新排盘。[本机排盘][子平真诠·月令]").isEmpty(),"no irrelevant citation for a factual lookup");
        run(missing,"缺资料");
        BaziReading plain = reading(c,luck,"日主是哪一个字？在这张盘里怎么看？",new JSONArray());
        expect(plain.focus.getJSONArray("对应大运").length()==0,"plain question doesn't demand luck or calibration");
        BaziReading fromTimeline = new BaziReading(c,luck,"北京时间",BaziEngine.rules(database,c),
            "这一运处理合作要注意什么？",history(firstQ,"过去在讨论当前一运。"),3);
        expect(fromTimeline.focus.getJSONArray("对应大运").getJSONObject(0).getInt("index")==3,
            "selected timeline stage survives an edited draft and older context");
        BaziReading followTimeline = new BaziReading(c,luck,"北京时间",BaziEngine.rules(database,c),
            "那一年为什么是两步？",history(y+"年的工作，我要观察什么？","涉及交运。"),3);
        expect(followTimeline.focus.getJSONArray("对应大运").length()==2,
            "year follow-up follows the explicit conversation year");
        BaziReading explicitTime = new BaziReading(c,luck,"北京时间",BaziEngine.rules(database,c),
            "现在的大运，工作上要注意什么？",new JSONArray(),3);
        expect(explicitTime.focus.getJSONArray("对应大运").getJSONObject(0).getString("ganzhi").equals(name),
            "explicit question can override the selected stage");
        expect("日主为丙。".equals(BaziReading.plainAnswer("日主为**丙**。")), "strip markdown delimiters for native text");
        expect(!plain.issue("你的日主是丙，但月令未成格。[本机排盘]").isEmpty(),"focused lookup avoids unrelated pattern judgements");
        expect(!plain.issue("日主为丙，你可以先确认出生时间。[本机排盘]").isEmpty(),"reject unprompted extra calibration");
        expect(reading(c,luck,"把预算从2000元改成2100元，怎么谈？",new JSONArray()).focus.getJSONArray("对应大运").length()==0,"budget is not a year");
        expect(reading(c,luck,"我是1985年出生，我的日主是什么？",new JSONArray()).focus.getJSONArray("对应大运").length()==0,"birth year is not a requested stage");
        expect(reading(c,luck,y+"年1月1日走什么运？",new JSONArray()).focus.getJSONArray("对应大运").length()==1,"particular date in boundary year");
        expect(reading(c,luck,"2001年到2031年都走过哪些大运？",new JSONArray()).focus.getJSONArray("对应大运").length()==4,"year range includes intermediate stages");
        run(plain,"普通问题");
        BaziEngine.SolarAdjustment adjust = BaziEngine.solarTime(2024,2,4,17,0,75);
        BaziEngine.Chart near = BaziEngine.fromSolarAdjusted(2024,2,4,17,0,2,adjust);
        String adjustedSource = "北京时间 2024-02-04 17:00 · "+adjust.detail()+" · 年月按北京时间节气，日时按所选时间 · 晚子时按当天（23:00不换日）";
        JSONObject nearLuck = BaziLuckContext.buildAt(near,adjustedSource,"男","",ref.getTimeInMillis());
        expect(nearLuck.getBoolean("available"),"verified apparent-solar chart near a solar term");
        BaziReading calibrated = new BaziReading(near,nearLuck,"真太阳时（年月按北京时间节气，日时按校正时间）",BaziEngine.rules(database,near),"这张盘的年月是在校正后算的吗？",new JSONArray());
        run(calibrated,"节气交界");
        System.out.println("BaziReadingCheck OK. Online answers reviewed by policy: " + liveCount);
    }
}
