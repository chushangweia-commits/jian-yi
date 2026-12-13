package com.jianyi.yixue.app;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.HashSet;
import java.util.Set;
import org.json.JSONArray;
import org.json.JSONObject;

public final class TrigramLessonCheck {
    private static void check(boolean ok, String message) {
        if (!ok) throw new AssertionError(message);
    }

    private static void checkImage(String art) throws Exception {
        Path file = Paths.get("res", "drawable-nodpi", "trigram_" + art + ".webp");
        byte[] bytes = Files.readAllBytes(file);
        check(bytes.length > 1000 && "WEBP".equals(new String(bytes, 8, 4, StandardCharsets.US_ASCII)),
                "offline picture missing: " + art);
    }

    public static void main(String[] args) throws Exception {
        String source = new String(Files.readAllBytes(Paths.get("assets", "bagua-shuogua-reference.json")), StandardCharsets.UTF_8);
        JSONArray book = new JSONObject(source).getJSONArray("trigrams");
        Set<Integer> visited = new HashSet<>();
        Set<String> pictures = new HashSet<>();
        for (int i = 0; i < book.length(); i++) {
            JSONObject row = book.getJSONObject(i);
            int id = row.getInt("trigram_number");
            TrigramLesson lesson = TrigramLesson.forId(id);
            check(visited.add(id) && pictures.add(lesson.art), "duplicate lesson or picture");
            check(lesson.title().startsWith(row.getString("name") + "为"), "catalog position reversed");
            check(lesson.lines.length == 3, "expected three observations");
            for (int n = 0; n < 3; n++) {
                char expected = row.getString("code_bottom_first_01").charAt(n);
                check(lesson.polarity(n).equals(expected == '1' ? "阳" : "阴"), "incorrect polarity in " + lesson.title());
                TrigramLesson.Observation o = lesson.lines[n];
                check(o.x > 0 && o.x < 1 && o.y > 0 && o.y < 1 && !o.detail.isEmpty(), "invalid picture observation");
            }
            checkImage(lesson.art);
        }
        check(visited.size() == 8, "missing trigrams");
        checkImage("xun_wood");
        TrigramLesson fire = TrigramLesson.forId(TrigramLesson.FIRE);
        check(fire.lines[0].x < fire.lines[1].x && fire.lines[1].x < fire.lines[2].x, "fire lines must turn left to right");
        TrigramLesson water = TrigramLesson.forId(TrigramLesson.WATER);
        check(water.lines[0].y > water.lines[1].y && water.lines[1].y > water.lines[2].y, "river must read near bank to far bank");
        check(TrigramLesson.forId(0).id == TrigramLesson.WATER, "fallback on invalid intent");
        System.out.println("TrigramLessonCheck OK");
    }
}
