package com.jianyi.yixue.app;

public final class UiHelpersCheck {
    private static void check(boolean value, String message) { if (!value) throw new AssertionError(message); }
    private static boolean near(float a, float b) { return Math.abs(a - b) < 0.001f; }

    public static void main(String[] args) {
        // Reading size multiplies the system font scale, never lowers it, and stops at 1.6.
        check(near(JianYiUi.readingFontScale(1f, 0), 1f), "standard keeps the system scale");
        check(near(JianYiUi.readingFontScale(1f, 1), 1.15f), "larger on a default system scale");
        check(near(JianYiUi.readingFontScale(1f, 2), 1.3f), "largest on a default system scale");
        check(near(JianYiUi.readingFontScale(1.3f, 2), 1.6f), "combined scale is capped at 1.6");
        check(near(JianYiUi.readingFontScale(2f, 2), 2f), "a system scale above the cap is left alone");
        check(near(JianYiUi.readingFontScale(0f, 1), 1.15f), "invalid system scale falls back to 1");
        check(near(JianYiUi.readingFontScale(1f, 9), 1.3f), "index is clamped high");
        check(near(JianYiUi.readingFontScale(1f, -4), 1f), "index is clamped low");

        // AI entry labels ask for setup until a key exists, and never change once it does.
        check("AI 解卦（先设置）".equals(JianYiUi.aiLabel(false, "AI 解卦（需联网）")), "needs-network suffix replaced");
        check("问 AI 这一运（先设置）".equals(JianYiUi.aiLabel(false, "问 AI 这一运")), "suffix added when missing");
        check("AI 解卦（需联网）".equals(JianYiUi.aiLabel(true, "AI 解卦（需联网）")), "label kept with a key");
        check("问 AI 这一运".equals(JianYiUi.aiLabel(true, "问 AI 这一运")), "plain label kept with a key");
        String[] number = OfflineSearchIndex.catalogTerms("第 ０１ 卦");
        check(OfflineSearchIndex.matchesHexagram(1, "乾为天", number), "find exact padded fullwidth ordinal");
        check(!OfflineSearchIndex.matchesHexagram(11, "地天泰", number), "number one excludes number eleven");
        String[] combined = OfflineSearchIndex.catalogTerms("第６３卦 既濟");
        check(OfflineSearchIndex.matchesHexagram(63, "水火既济", combined), "number and traditional title");
        check(!OfflineSearchIndex.matchesHexagram(64, "火水未济", combined), "requires every term");
        System.out.println("UiHelpersCheck OK");
    }
}
