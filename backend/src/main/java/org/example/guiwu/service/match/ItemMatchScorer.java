package org.example.guiwu.service.match;

import org.example.guiwu.util.ImageHashUtil;
import org.example.guiwu.util.TextSimilarityUtil;
import org.springframework.util.StringUtils;

import java.time.Duration;
import java.time.LocalDateTime;

/**
 * 把图像相似度、文本相似度、分类、区域、时间合成为一个 0–1 的匹配分。
 *
 * <p>有图片时：图片 0.5 + 文本 0.3 + 分类 0.1 + 区域 0.05 + 时间 0.05。
 * 没有图片时去掉图片权重，其余按比例重新分配。</p>
 */
public final class ItemMatchScorer {

    /** 低于该分数不作为候选展示 */
    public static final double THRESHOLD = 0.55;

    private ItemMatchScorer() {
    }

    public static MatchScore score(Long hashA, Long hashB,
                                   String textA, String textB,
                                   String categoryA, String categoryB,
                                   String areaA, String areaB,
                                   LocalDateTime timeA, LocalDateTime timeB) {
        Double imageScore = (hashA != null && hashB != null)
                ? ImageHashUtil.similarity(hashA, hashB)
                : null;
        double textScore = TextSimilarityUtil.jaccard(textA, textB);
        double categoryScore = sameText(categoryA, categoryB) ? 1.0 : 0.0;
        double areaScore = sameText(areaA, areaB) ? 1.0 : 0.0;
        double timeScore = timeScore(timeA, timeB);

        double total;
        if (imageScore != null) {
            total = 0.5 * imageScore
                    + 0.3 * textScore
                    + 0.1 * categoryScore
                    + 0.05 * areaScore
                    + 0.05 * timeScore;
        } else {
            total = 0.6 * textScore
                    + 0.2 * categoryScore
                    + 0.1 * areaScore
                    + 0.1 * timeScore;
        }

        return new MatchScore(round(total), imageScore == null ? null : round(imageScore), round(textScore));
    }

    public static boolean isCandidate(MatchScore score) {
        return score.total() >= THRESHOLD;
    }

    private static boolean sameText(String a, String b) {
        if (!StringUtils.hasText(a) || !StringUtils.hasText(b)) {
            return false;
        }
        return a.equals(b);
    }

    /**
     * 7 天内 1 分，30 天内 0.5 分，更久或时间缺失给 0 分。
     */
    private static double timeScore(LocalDateTime timeA, LocalDateTime timeB) {
        if (timeA == null || timeB == null) {
            return 0;
        }
        long days = Math.abs(Duration.between(timeA, timeB).toDays());
        if (days <= 7) {
            return 1.0;
        }
        if (days <= 30) {
            return 0.5;
        }
        return 0;
    }

    private static double round(double value) {
        return Math.round(value * 10_000) / 10_000.0;
    }
}
