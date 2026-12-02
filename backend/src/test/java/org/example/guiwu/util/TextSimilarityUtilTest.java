package org.example.guiwu.util;

import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TextSimilarityUtilTest {

    @Test
    void splitChineseIntoBigrams() {
        Set<String> tokens = TextSimilarityUtil.tokens("图书馆");

        assertEquals(Set.of("图书", "书馆"), tokens);
    }

    @Test
    void identicalTextScoresOne() {
        assertEquals(1.0, TextSimilarityUtil.jaccard(
                "图书馆捡到校园卡", "图书馆捡到校园卡"), 1e-9);
    }

    @Test
    void similarTextScoresHigherThanUnrelated() {
        double similar = TextSimilarityUtil.jaccard(
                "图书馆三楼捡到蓝色校园卡", "图书馆捡到校园卡");
        double unrelated = TextSimilarityUtil.jaccard(
                "图书馆捡到校园卡", "食堂买了一杯奶茶");

        assertTrue(similar > 0.3, "相似文本得分应该明显高于无关文本，实际=" + similar);
        assertTrue(similar > unrelated);
    }

    @Test
    void latinWordsAreKeptAsTokens() {
        Set<String> tokens = TextSimilarityUtil.tokens("iPhone 15 蓝色");

        assertTrue(tokens.contains("iphone"));
        assertTrue(tokens.contains("15"));
        assertTrue(tokens.contains("蓝色"));
    }

    @Test
    void emptyTextScoresZero() {
        assertEquals(0, TextSimilarityUtil.jaccard("", "校园卡"));
    }
}
