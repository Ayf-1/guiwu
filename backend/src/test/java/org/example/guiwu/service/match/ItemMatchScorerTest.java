package org.example.guiwu.service.match;

import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ItemMatchScorerTest {

    private static final LocalDateTime TIME = LocalDateTime.of(2026, 12, 1, 10, 0);

    @Test
    void identicalItemsScoreOne() {
        MatchScore score = ItemMatchScorer.score(
                123L, 123L,
                "图书馆捡到校园卡", "图书馆捡到校园卡",
                "证件卡类", "证件卡类",
                "图书馆", "图书馆",
                TIME, TIME);

        assertEquals(1.0, score.total(), 1e-9);
        assertEquals(1.0, score.image(), 1e-9);
        assertTrue(ItemMatchScorer.isCandidate(score));
    }

    @Test
    void withoutImageWeightsAreRedistributed() {
        MatchScore score = ItemMatchScorer.score(
                null, null,
                "图书馆捡到校园卡", "图书馆捡到校园卡",
                "证件卡类", "证件卡类",
                "图书馆", "图书馆",
                TIME, TIME);

        assertNull(score.image());
        assertEquals(1.0, score.total(), 1e-9);
    }

    @Test
    void unrelatedItemsAreBelowThreshold() {
        MatchScore score = ItemMatchScorer.score(
                null, null,
                "图书馆捡到校园卡", "食堂买了一杯奶茶",
                "证件卡类", "其他",
                "图书馆", "食堂",
                TIME, TIME.minusDays(60));

        assertFalse(ItemMatchScorer.isCandidate(score));
    }

    @Test
    void timeGapReducesScore() {
        MatchScore recent = ItemMatchScorer.score(
                null, null, "校园卡", "校园卡", "证件卡类", "证件卡类", "图书馆", "图书馆",
                TIME, TIME.minusDays(3));
        MatchScore old = ItemMatchScorer.score(
                null, null, "校园卡", "校园卡", "证件卡类", "证件卡类", "图书馆", "图书馆",
                TIME, TIME.minusDays(20));

        assertTrue(recent.total() > old.total());
    }
}
