package com.jianyi.yixue.app;

import java.nio.file.Files;
import java.nio.file.Paths;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.Set;
import java.util.Arrays;
import org.json.JSONArray;
import org.json.JSONObject;

/** The diagrams, classical verses, examples and the real casting engine must all agree. */
public final class XiangCheck {
    private static JSONObject data(String f) throws Exception {
        return new JSONObject(new String(Files.readAllBytes(Paths.get("assets", f+".json")), StandardCharsets.UTF_8));
    }
    private static void check(boolean ok,String why) {
        if (!ok) throw new AssertionError(why);
    }
    public static void main(String[] args) throws Exception {
        JSONArray catalog = data("hexagrams").getJSONArray("hexagrams");
        JSONArray originals = data("zhouyi-classics").getJSONArray("hexagrams");
        Set<Integer> art = new HashSet<>();
        Set<String> copy = new HashSet<>();
        int pairs=0;
        for(int n=1;n<=64;n++) {
            JSONObject e=catalog.getJSONObject(n-1), source=originals.getJSONObject(n-1);
            Xiang h=Xiang.get(n);
            check(n==h.number && n==e.getInt("number") && n==source.getInt("number"),"order "+n);
            check(e.getString("full_name").equals(h.title) && e.getString("short_name").equals(h.name),"name "+n);
            check(e.getString("code").equals(h.code) && source.getString("code").equals(h.code)
                && !source.getString("image").isEmpty(), "classic "+n);
            check(MeihuaEngine.fromTrigrams(h.upper,h.lower,1).baseCode.equals(h.code),"bit order "+n);
            check(Xiang.find(h.code)==h && h==h.swap().swap(),"lookup "+n);
            check(h.swap().lower==h.upper && h.swap().upper==h.lower,"exchanged trigrams "+n);
            check(h.marks().length>=1 && h.marks().length<=2,"mark count "+n);
            for(Xiang.Mark m:h.marks())
                check(!m.text.isEmpty() && m.x>0 && m.x<100 && m.y>0 && m.y<100,"mark position "+n);
            if (h!=h.swap()) pairs++;
            check(h.above.length()>0 && h.below.length()>0 && copy.add(h.observation)
                && copy.add(h.reflection) && h.observation.length()>10 && h.reflection.length()>10,"note "+n);
            byte[] bytes=Files.readAllBytes(Paths.get("res","drawable-nodpi","xiang_"+n+".webp"));
            check(bytes.length>10000 && new String(bytes,8,4,StandardCharsets.US_ASCII).equals("WEBP")
                && art.add(Arrays.hashCode(bytes)), "art "+n);
        }
        check(pairs==56 && Xiang.get(63).swap().number==64 && Xiang.get(35).swap().number==36,"pairs");
        check(Xiang.get(4).below.equals("泉") && Xiang.get(5).above.equals("云")
            && Xiang.get(40).below.equals("雨"),"water");
        JSONArray cases=data("meihua-learning").getJSONArray("cases");
        int computed=0;
        for(int i=0;i<cases.length();i++) {
            JSONObject ex=cases.getJSONObject(i).optJSONObject("computed");
            if(ex==null) continue;
            ++computed;
            MeihuaEngine.Result r=MeihuaEngine.fromTrigrams(ex.getInt("upper"),ex.getInt("lower"),ex.getInt("moving"));
            check(r.baseCode.equals(ex.getString("base_code")) && r.changedCode.equals(ex.getString("changed_code"))
                  && r.mutualCode.equals(ex.getString("mutual_code")),"case "+i);
        }
        check(computed==38,"worked examples");
        check(MeihuaEngine.time(7,9,5,11).baseCode.equals(Xiang.get(20).code),"lesson 08");
        System.out.println("XiangCheck OK: 64 plates, 56 swaps, 38 worked charts");
    }
}
