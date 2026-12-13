package com.jianyi.yixue.app;

import java.math.BigInteger;

/** Teaching examples are reproducible from the same arithmetic as the calculator. */
final class Journey {
    final int id,year,month,day,hour;
    final String art,name,scene,invitation,when,observed,question,reason,after,lesson;
    final String[] choices;
    final int correct;
    final MeihuaEngine.Result result;
    private Journey(int id,String art,String name,String scene,String invitation,
                    int year,int month,int day,int hour,String when,String observed,String question,
                    String[] choices,int correct,String reason,String after,String lesson){
        this.id=id;this.art=art;this.name=name;this.scene=scene;this.invitation=invitation;
        this.year=year;this.month=month;this.day=day;this.hour=hour;this.when=when;this.observed=observed;
        this.question=question;this.choices=choices;this.correct=correct;this.reason=reason;
        this.after=after;this.lesson=lesson;
        result=bySound()?MeihuaEngine.numberTwo(BigInteger.ONE,BigInteger.valueOf(5),hour)
                :MeihuaEngine.time(year,month,day,hour);
    }
    boolean bySound(){return year==0;}
    int section(){return 28+id;}
    int upperSum(){return bySound()?1:year+month+day;}
    int lowerSum(){return bySound()?5:upperSum()+hour;}
    int total(){return bySound()?1+5+hour:lowerSum();}
    static String trigram(int id){return MeihuaEngine.trigramName(id);}
    static String count(int n,int div){
        int m=n%div;
        return n+" ÷ "+div+" 余 "+m+(m==0?"，取 "+div:"");
    }
    String formula(){
        return bySound()?"前一组 1 声，后一组 5 声":year+" ＋ "+month+" ＋ "+day+" ＝ "+upperSum();
    }
    String lower(){
        return bySound()?"1 声取乾在上，5 声取巽在下。":
            "再加时数 "+hour+" 得 "+lowerSum()+"，"+count(lowerSum(),8)+"，下卦是"+trigram(result.lower)+"。";
    }
    String motion(){
        return (bySound()?"1 ＋ 5 ＋ 酉时 10 ＝ 16。":"")+count(total(),6)+"。";
    }
    static final Journey[] ALL={
        new Journey(0,"plum","观梅占","两雀争枝","两只雀，为什么不用二起卦？",
          5,12,17,9,"辰年  ·  十二月十七  ·  申时",
          "梅枝一颤，两只争枝的雀一同坠下。书里的人看到这一幕，才起了疑问。",
          "原书用什么数来起卦？",new String[]{"眼前两只雀","当时的年月日时"},1,
          "争枝是起念的缘由。这则故事采用时间法，辰从子顺数是 5，申是 9。",
          "一枝容不下两只鸟，关系就要变。回看泽火革，水火相遇能改变对方。鸟落是所见，「革」是读者联想到的变化。",
          "古书继而推想园中人事。换一座庭院、换一个问题，即便仍得革卦，也要重新找证据。"),
        new Journey(1,"peony","牡丹占","花开正盛","花并没动，为什么也能起卦？",
          6,3,16,4,"巳年  ·  三月十六  ·  卯时",
          "满园牡丹正盛，客人忽然发问，眼前这片花开也有数可寻吗？",
          "这一次，什么引出了故事？",new String[]{"客人的提问","数清了所有花瓣"},0,
          "静物也有被问起的时刻。这一例仍按时间取数，巳是 6，卯是 4。",
          "上乾下巽，天之下有风。风扫过花瓣，先想到的是相遇。读到原书里的具体推断时，试着找一找它还用了哪些联想。",
          "这一例和叩门例都得到天风姤。这里是五爻动，叩门是四爻动。相同的卦名能通向不同的故事。"),
        new Journey(2,"knock","邻夜扣门","雪夜叩门","隔着门，只凭声音怎样取数？",
          0,0,0,10,"冬日傍晚  ·  酉时",
          "屋外有人来借东西。先别猜借什么，留意门声中间那一段停顿。",
          "停顿之前和之后，各响了几声？",new String[]{"先五声，再一声","先一声，再五声"},1,
          "停顿把六声分成两组。前一组定上卦，后一组定下卦。酉时的 10 只加入动爻的计算。",
          "原书让父子听见同一组声音，却想到不同的东西。再回到现场，时辰和邻人的处境会怎样改变你的猜测？",
          "读这个故事，可以先列出两种可能，再问哪一条现场线索能帮你区分它们。留下不确定的地方也很重要。")
    };

    static String flipped(String code,int pos){
        if(pos<1||pos>6||code.length()!=6)throw new IllegalArgumentException("line must be 1..6");
        char[] chars=code.toCharArray();chars[pos-1]=chars[pos-1]=='0'?'1':'0';return new String(chars);
    }

    static int[] options(Xiang x){
        int first=x.upper%8+1;
        Xiang other=x.upper==x.lower?Xiang.find(MeihuaEngine.fromTrigrams(first,x.lower,1).baseCode):x.swap();
        Xiang third=Xiang.find(flipped(x.code,1+x.number%3));
        int at=(x.number*37+x.lower*7+x.upper)%3;
        int[] ids=new int[3];ids[at]=x.number;ids[(at+1)%3]=other.number;ids[(at+2)%3]=third.number;
        return ids;
    }
    static int promptNumber(int position){
        // A full cycle, with a familiar scene first. Step 23 is coprime with 64.
        return (3+23*(position%64))%64+1;
    }
}
