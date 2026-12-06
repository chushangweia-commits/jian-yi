package com.jianyi.yixue.app;

import java.util.HashSet;

/** Host-side checks for the deterministic part of the manual four-pillars engine. */
public final class BaziEngineCheck {
    private static void expect(boolean value, String message) {
        if (!value) throw new AssertionError(message);
    }

    public static void main(String[] args) throws Exception {
        String[] cycle = BaziEngine.cycle();
        expect(cycle.length == 60, "cycle length");
        expect(new HashSet<String>(java.util.Arrays.asList(cycle)).size() == 60, "cycle uniqueness");
        expect("甲子".equals(cycle[0]) && "癸亥".equals(cycle[59]), "cycle endpoints");

        BaziEngine.Chart a = BaziEngine.chart("甲子", "丙寅", "戊辰", "庚申");
        expect("戊".equals(a.dayMaster) && "土".equals(a.dayElement), "day master A");
        expect("甲".equals(a.monthMain) && "七杀".equals(a.monthGod), "month order A");
        expect("庚(食神)、壬(偏财)、戊(比肩)".equals(a.hiddenGods[3]), "hidden stems A");

        BaziEngine.Chart b = BaziEngine.chart("乙丑", "丁卯", "辛酉", "癸巳");
        expect("辛".equals(b.dayMaster) && "金".equals(b.dayElement), "day master B");
        expect("乙".equals(b.monthMain) && "偏财".equals(b.monthGod), "month order B");

        boolean rejected = false;
        try { BaziEngine.chart("甲丑", "丙寅", "戊辰", "庚申"); }
        catch (IllegalArgumentException expected) { rejected = true; }
        expect(rejected, "invalid ganzhi rejected");
        expect("壬申".equals(BaziEngine.civilYearGanZhi(1992)), "1992 year label");
        BaziEngine.Chart solar = BaziEngine.fromSolar(1992, 8, 20, 8, 20);
        expect("壬申".equals(solar.pillars[0]), "solar year pillar");
        expect("戊申".equals(solar.pillars[1]), "solar month pillar");
        expect("戊辰".equals(solar.pillars[2]), "solar day pillar");
        expect("丙辰".equals(solar.pillars[3]), "solar time pillar");
        expect(solar.evidence().contains("月柱戊申") && solar.evidence().contains("日柱戊辰"), "chart-specific evidence");
        expect(solar.evidence().contains("月令本气庚未见于四柱天干"), "month exposure evidence");
        expect("木0 · 火1 · 土4 · 金2 · 水1".equals(solar.elementSummary), "surface element count");
        java.util.List<BaziEngine.Insight> insights=BaziEngine.insights(solar);
        expect(insights.size()==4,"four plain-language insights");
        expect(insights.get(0).evidence.contains("月柱戊申"),"month insight evidence");
        expect(insights.get(1).boundary.contains("不自动等于"),"exposure boundary");
        BaziEngine.Chart dayOnly=BaziEngine.chart("甲子","丁卯","乙丑","丙子");
        BaziEngine.Insight dayOnlyInsight=BaziEngine.insights(dayOnly).get(1);
        expect(dayOnlyInsight.summary.contains("与日柱上方的字相同")&&dayOnlyInsight.summary.contains("年、月、时柱上方没有同字"),"day-only explanation");
        expect(dayOnlyInsight.meaning.contains("不计入")&&!dayOnly.json().getBoolean("month_main_exposed")&&dayOnly.json().getBoolean("month_main_matches_day_master"),"day-only is not independent exposed match");
        expect(dayOnly.evidence().contains("仅与日干相同"),"day-only professional evidence");
        BaziEngine.Chart otherOnly=BaziEngine.chart("乙丑","丁卯","辛酉","癸巳");
        expect(BaziEngine.insights(otherOnly).get(1).summary.contains("年柱的上方")&&otherOnly.json().getBoolean("month_main_exposed")&&!otherOnly.json().getBoolean("month_main_matches_day_master"),"year-only exposed match");
        BaziEngine.Chart both=BaziEngine.chart("乙丑","丁卯","乙丑","丙子");
        expect(BaziEngine.insights(both).get(1).summary.contains("年柱的上方")&&BaziEngine.insights(both).get(1).summary.contains("日柱上方也是这个字"),"day and year reported separately");
        expect(both.json().getBoolean("month_main_exposed")&&both.json().getBoolean("month_main_matches_day_master"),"both match flags");
        BaziEngine.Chart none=BaziEngine.chart("甲子","丁卯","辛酉","癸巳");
        expect(BaziEngine.insights(none).get(1).summary.contains("没有出现在四柱上方")&&!none.json().getBoolean("month_main_exposed")&&!none.json().getBoolean("month_main_matches_day_master"),"no match reported correctly");
        expect(insights.get(2).summary.contains("未直接出现的是木"),"surface distribution translation");
        expect(insights.get(3).question.length()>0,"suggested question");
        BaziEngine.Chart relations = BaziEngine.chart("甲子", "己丑", "丙午", "辛未");
        expect(relations.relationships.toString().contains("年柱与月柱天干相合（甲己合）"), "stem combination");
        expect(relations.relationships.toString().contains("年柱与日柱地支六冲（子午）"), "branch clash");
        BaziEngine.Chart late2=BaziEngine.fromSolar(1992,8,20,23,30,2),late1=BaziEngine.fromSolar(1992,8,20,23,30,1);
        expect(!late2.pillars[2].equals(late1.pillars[2]), "Zi-hour boundary changes day pillar");
        BaziEngine.Fortune male=BaziEngine.fortune(1992,8,20,8,20,1,2),female=BaziEngine.fortune(1992,8,20,8,20,0,2);
        expect(male.cycles.size()==8&&female.cycles.size()==8,"eight luck cycles");
        expect(male.forward!=female.forward,"gender changes luck direction");
        expect(male.startSolar.length()==19&&male.cycles.get(0).contains("—"),"luck timeline fields");
        BaziEngine.SolarAdjustment hz=BaziEngine.solarTime(1992,8,20,8,20,120.16D);
        expect(hz.correctionMinutes>-20&&hz.correctionMinutes<20,"Hangzhou correction range");
        BaziEngine.SolarAdjustment west=BaziEngine.solarTime(1992,8,20,0,10,75D);
        expect(west.day==19,"solar correction crosses previous date");
        boolean badLongitude=false;try{BaziEngine.solarTime(1992,8,20,8,20,181D);}catch(IllegalArgumentException expected){badLongitude=true;}expect(badLongitude,"longitude validation");
        System.out.println("BaziEngineCheck OK");
    }
}
