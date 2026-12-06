package com.jianyi.yixue.app;

public final class BaziUpgradeCheck {
    private static void expect(boolean ok,String message){if(!ok)throw new AssertionError(message);}
    public static void main(String[] args){
        expect("beijing_standard".equals(BaziInputContext.timeBasis("北京时间 1992-08-20 · 未校正真太阳时")),"standard is selected, not missing");
        expect("apparent_solar".equals(BaziInputContext.timeBasis("北京时间 1992 · 经度 120.16° · 真太阳时 08:37")),"corrected basis");
        expect("manual_four_pillars".equals(BaziInputContext.timeBasis("手动四柱 · 请自行确认历法与校时口径")),"manual basis");
        expect("unknown".equals(BaziInputContext.timeBasis("已保存四柱")),"unknown legacy basis");
        expect(BaziInputContext.needsSolarRecalculation("经度 120 · 真太阳时 08:37"),"old corrected chart needs review");
        expect(!BaziInputContext.needsSolarRecalculation("经度 120 · 真太阳时 08:37 · 年月按北京时间节气"),"new corrected chart distinguished");
        expect(!BaziInputContext.storageKey("甲子","时间1","男","杭州").equals(BaziInputContext.storageKey("甲子","时间2","男","杭州")),"separate conversation contexts");
        expect(BaziInputContext.manualWarnings(new String[]{"甲子","丙寅","甲子","甲子"}).isEmpty(),"valid manual month and hour");
        expect(BaziInputContext.manualWarnings(new String[]{"甲子","戊寅","甲子","乙丑"}).contains("年柱"),"warn inconsistent month stem");
        expect(BaziInputContext.manualWarnings(new String[]{"甲子","丙寅","甲子","丙寅"}).isEmpty(),"valid day and hour");
        expect(BaziInputContext.manualWarnings(new String[]{"甲子","丙寅","甲子","乙丑"}).isEmpty(),"valid hour stem");
        expect(BaziInputContext.manualWarnings(new String[]{"甲子","丙寅","甲子","丙子"}).contains("日柱"),"warn inconsistent hour stem");
        BaziEngine.Chart dailyMatch=BaziEngine.chart("丙子","丙寅","甲子","丙寅");
        expect(dailyMatch.evidence().contains("仅与日干相同"),"day master is not separate exposed stem");
        expect(BaziEngine.insights(dailyMatch).get(1).boundary.contains("日干"),"exposure boundary");
        BaziEngine.SolarAdjustment adjustment=BaziEngine.solarTime(2024,2,4,17,0,75D);
        BaziEngine.Chart real=BaziEngine.fromSolar(2024,2,4,17,0,2);
        BaziEngine.Chart local=BaziEngine.fromSolar(adjustment.year,adjustment.month,adjustment.day,adjustment.hour,adjustment.minute,2);
        BaziEngine.Chart combined=BaziEngine.fromSolarAdjusted(2024,2,4,17,0,2,adjustment);
        expect(!real.pillars[0].equals(local.pillars[0]),"fixture crosses lichun");
        expect(combined.pillars[0].equals(real.pillars[0])&&combined.pillars[1].equals(real.pillars[1]),"solar terms use actual instant");
        expect(combined.pillars[2].equals(local.pillars[2])&&combined.pillars[3].equals(local.pillars[3]),"day/hour use chosen solar clock");
        boolean rejected=false;try{BaziEngine.solarTime(2024,2,4,17,0,Double.NaN);}catch(IllegalArgumentException e){rejected=true;}expect(rejected,"reject nonfinite longitude");
        AiAnswerPolicy.Policy first=AiAnswerPolicy.bazi("丙寅","甲子");
        expect(first.issue("这段时间可以先评估具体的工作机会。盘中月柱可作为观察线索。[本机排盘]").isEmpty(),"natural response does not require fixed headings");
        expect(!first.issue("可以先评估具体的工作机会。").isEmpty(),"first answer still requires basis label");
        expect(first.issue("先说结论：先核对岗位职责。为什么这样说：盘中信息可作为观察线索。你可以怎么做：先列出选择条件。[本机排盘][子平真诠·月令]").isEmpty(),"initial does not require missing solar time");
        expect(first.issue("先说结论：可先明确岗位要求。为什么这样说：以本盘为参考。你可以怎么做：比较两个选择。[本机排盘]").isEmpty(),"do not force an unused classical-source label");
        expect(!first.issue("先说结论：先核对岗位职责。为什么这样说：input_profile 是内部资料。你可以怎么做：核对条件。[本机排盘][子平真诠·月令]").isEmpty(),"internal technical field must not be shown to user");
        expect(AiAnswerPolicy.baziFollowup().issue("先和对方明确分工。[本机排盘]").isEmpty(),"follow-up does not force initial headings");
        System.out.println("BaziUpgradeCheck OK");
    }
}
