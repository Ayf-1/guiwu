package org.example.guiwu.util;

import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Set;

/**
 * 轻量中文文本相似度：不引入分词器，中文按字符 bigram、英文数字按单词切分，
 * 再计算两个集合的 Jaccard 相似度。
 *
 * <p>例如“图书馆捡到校园卡”会切成“图书、书馆、馆捡、捡到、到校、校园、园卡”。</p>
 */
public final class TextSimilarityUtil {

    private TextSimilarityUtil() {
    }

    public static double jaccard(String textA, String textB) {
        Set<String> tokensA = tokens(textA);
        Set<String> tokensB = tokens(textB);
        if (tokensA.isEmpty() || tokensB.isEmpty()) {
            return 0;
        }

        Set<String> intersection = new HashSet<>(tokensA);
        intersection.retainAll(tokensB);
        if (intersection.isEmpty()) {
            return 0;
        }

        Set<String> union = new HashSet<>(tokensA);
        union.addAll(tokensB);
        return intersection.size() / (double) union.size();
    }

    public static Set<String> tokens(String text) {
        Set<String> tokens = new LinkedHashSet<>();
        if (text == null || text.isBlank()) {
            return tokens;
        }

        StringBuilder han = new StringBuilder();
        StringBuilder latin = new StringBuilder();
        for (int i = 0; i < text.length(); i++) {
            char ch = text.charAt(i);
            if (isHan(ch)) {
                flushLatin(latin, tokens);
                han.append(ch);
            } else if (Character.isLetterOrDigit(ch)) {
                flushHan(han, tokens);
                latin.append(ch);
            } else {
                flushHan(han, tokens);
                flushLatin(latin, tokens);
            }
        }
        flushHan(han, tokens);
        flushLatin(latin, tokens);
        return tokens;
    }

    private static boolean isHan(char ch) {
        return Character.UnicodeScript.of(ch) == Character.UnicodeScript.HAN;
    }

    private static void flushHan(StringBuilder buffer, Set<String> tokens) {
        String run = buffer.toString();
        buffer.setLength(0);
        if (run.isEmpty()) {
            return;
        }
        if (run.length() == 1) {
            tokens.add(run);
            return;
        }
        for (int i = 0; i < run.length() - 1; i++) {
            tokens.add(run.substring(i, i + 2));
        }
    }

    private static void flushLatin(StringBuilder buffer, Set<String> tokens) {
        String word = buffer.toString();
        buffer.setLength(0);
        if (!word.isEmpty()) {
            tokens.add(word.toLowerCase(Locale.ROOT));
        }
    }
}
