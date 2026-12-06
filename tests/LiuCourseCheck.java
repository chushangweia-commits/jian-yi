package com.jianyi.yixue.app;

import com.nlf.calendar.Lunar;
import com.nlf.calendar.Solar;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.HashSet;
import java.util.Set;
import org.json.JSONArray;
import org.json.JSONObject;

/** Runs from the app directory, against the exact offline course bundled in the APK. */
public final class LiuCourseCheck {
    private static JSONObject asset(String name) throws Exception {
        return new JSONObject(new String(Files.readAllBytes(Paths.get("assets", name)), StandardCharsets.UTF_8));
    }

    private static void expect(boolean condition, String location) {
        if (!condition) throw new AssertionError(location);
    }

    private static void checkPlate(JSONObject fixture, String id) throws Exception {
        int[] values = new int[6];
        JSONArray rolls = fixture.getJSONArray("lines");
        expect(rolls.length() == 6 && !fixture.getString("question").isEmpty(), id + " fixture");
        for (int i = 0; i < 6; i++) values[i] = rolls.getInt(i);
        Lunar lunar = Solar.fromYmdHms(fixture.getInt("year"), fixture.getInt("month"), fixture.getInt("day"),
            fixture.getInt("hour"), fixture.getInt("minute"), 0).getLunar();
        LiuYaoEngine.Result r = LiuYaoEngine.calculate(values, lunar.getMonthInGanZhiExact(), lunar.getDayInGanZhiExact());
        String trigrams = MeihuaEngine.trigramName(r.upper) + MeihuaEngine.trigramName(r.lower)
            + MeihuaEngine.trigramName(r.changedUpper) + MeihuaEngine.trigramName(r.changedLower);
        StringBuilder movers = new StringBuilder();
        for (LiuYaoEngine.Line line : r.lines) if (line.moving) movers.append(line.position);
        String diagnostic = r.monthGanZhi + r.dayGanZhi + trigrams + r.palace + r.shi + r.ying + movers;
        if ("quiet".equals(id)) {
            expect(diagnostic.equals("戊辰己酉乾乾乾乾乾宫63"), diagnostic);
            expect(r.lines[2].relative.equals("父母") && r.lines[2].branch.equals("辰")
                && r.lines[5].relative.equals("父母") && r.lines[5].monthBroken, id);
        } else if ("one".equals(id)) {
            expect(diagnostic.equals("己巳己卯坎离兑离坎宫364"), diagnostic);
            expect(r.lines[3].relative.equals("父母") && r.lines[3].stemBranch.equals("戊申") && r.kong.equals("申酉"), id);
        } else if ("many".equals(id)) {
            expect(diagnostic.equals("庚午庚戌兑坎坎兑兑宫1414"), diagnostic);
            expect(r.lines[1].darkMovingCandidate && !r.lines[1].moving && r.lines[1].branch.equals("辰"), id);
        } else throw new AssertionError("Unverified sample: " + id);
    }

    public static void main(String[] args) throws Exception {
        Set<String> guides = new HashSet<>();
        for (String file : new String[]{"knowledge-foundation.json", "knowledge-advanced-guides.json"}) {
            JSONArray cards = asset(file).getJSONArray("guides");
            for (int i = 0; i < cards.length(); i++) {
                JSONArray names = cards.getJSONObject(i).getJSONArray("names");
                for (int n = 0; n < names.length(); n++) guides.add(names.getString(n));
            }
        }
        JSONArray units = asset("liuyao-course.json").getJSONArray("units");
        Set<String> ids = new HashSet<>(), prompts = new HashSet<>();
        int samples = 0;
        for (int i = 0; i < units.length(); i++) {
            JSONObject unit = units.getJSONObject(i);
            String id = unit.getString("id");
            expect(ids.add(id) && !unit.getString("title").isEmpty() && !unit.getString("goal").isEmpty(), id);
            expect(unit.getJSONArray("parts").length() >= 3, id);
            JSONObject source = unit.getJSONObject("source");
            expect(source.getString("url").startsWith("https://zh.wikisource.org/wiki/")
                && !source.getString("excerpt").isEmpty() && !source.getString("meaning").isEmpty(), id);
            JSONArray links = unit.getJSONArray("guides");
            expect(links.length() > 0, id);
            for (int j = 0; j < links.length(); j++) expect(guides.contains(links.getString(j)), links.getString(j));
            JSONArray questions = unit.getJSONArray("questions");
            for (int j = 0; j < questions.length(); j++) {
                JSONObject question = questions.getJSONObject(j);
                int answer = question.getInt("correct");
                expect(prompts.add(question.getString("prompt")) && answer >= 0 && answer < question.getJSONArray("options").length()
                    && !question.getString("reason").isEmpty(), id + " question " + j);
            }
            if (unit.has("fixture")) { checkPlate(unit.getJSONObject("fixture"), id); samples++; }
        }
        expect(ids.size() == 9 && samples == 3 && prompts.size() == 18, "course coverage");
        System.out.println("Passed 9 chapters, 18 questions, source links and 3 independently checked sample charts");
    }
}
