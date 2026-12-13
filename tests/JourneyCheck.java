package com.jianyi.yixue.app;

import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.HashSet;
import java.util.Set;
import org.json.*;

public final class JourneyCheck {
    private static JSONObject data(String name)throws Exception{
        return new JSONObject(new String(Files.readAllBytes(Paths.get("assets",name+".json")),StandardCharsets.UTF_8));
    }
    private static void check(boolean ok,String why){if(!ok)throw new AssertionError(why);}
    private static void art(String name)throws Exception{
        check(Files.size(Paths.get("res","drawable-nodpi",name+".webp"))>10000,"plate "+name);
    }
    public static void main(String[]args)throws Exception{
        JSONObject learning=data("meihua-learning");
        JSONArray lessons=learning.getJSONArray("lessons");
        JSONArray cases=learning.getJSONArray("cases");
        String[] source={"觀梅","牡丹","鄰夜"};
        int[] base={49,44,44},change={31,50,57},line={1,5,4};
        check(Journey.ALL.length==3,"case links");
        for(Journey j:Journey.ALL){
            int i=j.id;
            JSONObject worked=cases.getJSONObject(i), reference=worked.getJSONObject("computed");
            MeihuaEngine.Result r=j.result;
            art("tale_"+j.art);
            check(worked.getString("id").equals("C0"+(i+1)),"case ID");
            check(data("classic-fulltext-MEIHUA_1").getJSONArray("sections").getJSONObject(j.section())
                    .getString("title").startsWith(source[i]),"section "+i);
            check(r.baseCode.equals(reference.getString("base_code"))&&r.changedCode.equals(reference.getString("changed_code"))
                    &&r.mutualCode.equals(reference.getString("mutual_code")),"case "+i);
            check(r.bodyTrigram==reference.getInt("body_trigram")&&r.useTrigram==reference.getInt("use_trigram"),"body/use "+i);
            check(Xiang.find(r.baseCode).number==base[i]&&Xiang.find(r.changedCode).number==change[i]
                    &&r.moving==line[i]&&r.moving==(j.total()-1)%6+1,"numbers "+i);
            check(r.upper==(j.upperSum()-1)%8+1&&r.lower==(j.lowerSum()-1)%8+1,"numbers "+i);
        }
        check(Files.size(Paths.get("res/raw/courtyard.wav"))>65536,"sound");
        Set<Integer> seen=new HashSet<>();
        Set<String> notes=new HashSet<>();
        check(BookPaths.ORDER.length==65,"sequence");
        for(int i=0;i<64;i++){
            int n=Journey.promptNumber(i);Xiang h=Xiang.get(n);
            check(seen.add(n)&&n==Journey.promptNumber(i+64),"permutation "+i);
            Set<Integer> options=new HashSet<>();
            for(int k:Journey.options(h))check(options.add(Xiang.get(k).number),"duplicate "+k);
            check(options.contains(n)&&options.size()==3,"answer "+n);
            check(notes.add(BookPaths.ORDER[n])&&BookPaths.ORDER[n].length()>15,"sequence "+n);
            for(int p=1;p<=6;p++){
                String code=Journey.flipped(h.code,p);
                MeihuaEngine.Result engine=MeihuaEngine.fromTrigrams(h.upper,h.lower,p);
                check(code.equals(engine.changedCode)&&Xiang.find(code)!=null&&
                    Journey.flipped(code,p).equals(h.code),"line "+n+"/"+p);
            }
        }
        check(BookPaths.TERMS.length==32,"dictionary");
        Set<String> names=new HashSet<>();
        for(int i=0;i<32;i++){
            BookPaths.Entry e=BookPaths.TERMS[i];
            check(names.add(e.name)&&BookPaths.matches(i,e.name)&&!e.example.isEmpty(),"entry "+i);
            if("LESSON".equals(e.book))check(lessons.getJSONObject(e.section-1).getString("id")
                .equals(BookPaths.lesson(e.section)),"lesson "+i);
            else check(!data("classic-fulltext-"+e.book).getJSONArray("sections").getJSONObject(e.section)
                .getString("title").isEmpty(),"source "+i);
            if(e.image<=64)art("xiang_"+e.image);
            else if(e.image>=71&&e.image<=78)art("trigram_"+TrigramLesson.forId(e.image-70).art);
            else art("tale_"+Journey.ALL[e.image-65].art);
        }
        check(BookPaths.matches(20,"體用")&&BookPaths.matches(1,"陰陽")&&BookPaths.matches(13,"坎 水"),"search");
        JSONArray facts=data("bagua-shuogua-reference").getJSONArray("trigrams");
        int[] bearings={315,0,45,270,-1,90,225,180,135};
        Set<Integer> ids=new HashSet<>();
        for(int i=0;i<BookPaths.GRID.length;i++){
            int n=BookPaths.GRID[i];
            check(ids.add(n)&&(i==4?n==0:BookPaths.ANGLE[n]==bearings[i]),"direction "+i);
        }
        for(int i=0;i<facts.length();i++){
            JSONObject fact=facts.getJSONObject(i);int n=fact.getInt("trigram_number");
            String animal=fact.getString("animal").replace("馬","马").replace("龍","龙").replace("雞","鸡");
            check(BookPaths.ANIMAL[n].equals(animal)&&BookPaths.BODY[n].equals(fact.getString("body"))&&
                BookPaths.FAMILY[n].equals(fact.getString("family").replace("長","长")), "attributes "+n);
            check(BookPaths.matches(n+7,animal+" "+ResultLearning.element(n)),"search by analogy");
        }
        System.out.println("JourneyCheck OK: 3 examples, 64 prompts and notes, 384 transitions, 32 references");
    }
}
