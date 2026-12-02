package org.example.guiwu.service.match;

/**
 * 一次匹配的得分明细。image 为空表示至少一方没有图片。
 */
public record MatchScore(double total, Double image, double text) {
}
