package com.jianyi.yixue.app;

public final class AiMeihuaPolicyCheck {
    private static void expect(boolean value,String message){if(!value)throw new AssertionError(message);}
    public static void main(String[] args){
        AiAnswerPolicy.Policy first=AiAnswerPolicy.meihuaInitial("用生体","水雷屯","山地剥","水地比","初九");
        String good="结论：合作可推进，先确认条件。体用：用生体，外部有助力。互变：山地剥提示过程有损耗，水地比提示后续重协作。卦爻：水雷屯初九提示起步有难，宜稳住根基。[梅花易数·体用][周易·本卦动爻]";
        expect(first.issue(good).isEmpty(),"valid initial reading");
        expect(!first.issue(good.replace("山地剥","过程")).isEmpty(),"mutual hexagram required");
        expect(!first.issue(good.replace("初九","动爻")).isEmpty(),"actual moving line required");
        expect(!first.issue("背景："+good).isEmpty(),"answer starts with conclusion");
        expect(!first.issue(good.replace("互变：","卦爻：")).isEmpty(),"section order required");
        AiAnswerPolicy.Policy followup=AiAnswerPolicy.meihua("用生体");
        expect(followup.issue("先确认合作条件，再决定下一步。[周易·本卦动爻]").isEmpty(),"follow-up can cite relevant basis without repeating full reading");
        expect(!followup.issue("先看世爻。[周易·本卦动爻]").isEmpty(),"other system blocked");
        StringBuilder longAnswer=new StringBuilder();for(int i=0;i<400;i++)longAnswer.append("卦");
        expect(followup.issue(longAnswer+"[周易·本卦动爻]").isEmpty(),"follow-up permits over 200 characters");
        for(int i=0;i<610;i++)longAnswer.append("卦");
        expect(!followup.issue(longAnswer+"[周易·本卦动爻]").isEmpty(),"follow-up rejects over 1000 characters");
        expect(!AiAnswerPolicy.LIUYAO.issue(new String(new char[201]).replace('\0','卦')).isEmpty(),"other systems keep 200 character limit");
        System.out.println("AiMeihuaPolicyCheck OK");
    }
}
