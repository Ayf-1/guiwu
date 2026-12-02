package org.example.guiwu.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.RequiredArgsConstructor;
import org.example.guiwu.DTO.response.AnalyticsOverviewResponse;
import org.example.guiwu.common.ItemConstants;
import org.example.guiwu.entity.Claim;
import org.example.guiwu.entity.LostItem;
import org.example.guiwu.mapper.ClaimMapper;
import org.example.guiwu.mapper.ItemMatchMapper;
import org.example.guiwu.mapper.LostItemMapper;
import org.example.guiwu.mapper.UserMapper;
import org.example.guiwu.util.JwtTokenUtil;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 管理端数据看板。数据量是校园级，直接在 Java 里分组聚合，
 * 不为几张统计图引入额外的分析型数据库。
 */
@Service
@RequiredArgsConstructor
public class AdminAnalyticsService {

    private final UserMapper userMapper;
    private final LostItemMapper itemMapper;
    private final ItemMatchMapper matchMapper;
    private final ClaimMapper claimMapper;

    public AnalyticsOverviewResponse overview() {
        JwtTokenUtil.requireAdmin();

        long userCount = count(userMapper.selectCount(null));
        long itemCount = count(itemMapper.selectCount(null));

        List<LostItem> activeItems = itemMapper.selectList(new LambdaQueryWrapper<LostItem>()
                .in(LostItem::getStatus, ItemConstants.BROWSE_STATUSES));
        long publishedCount = activeItems.size();
        long itemsWithMatch = activeItems.stream()
                .filter(item -> item.getMatchCount() != null && item.getMatchCount() > 0)
                .count();

        long matchCount = count(matchMapper.selectCount(null));
        long claimCount = count(claimMapper.selectCount(null));
        long completedClaimCount = count(claimMapper.selectCount(
                new LambdaQueryWrapper<Claim>()
                        .eq(Claim::getStatus, ItemConstants.CLAIM_COMPLETED)));

        return AnalyticsOverviewResponse.builder()
                .userCount(userCount)
                .itemCount(itemCount)
                .publishedCount(publishedCount)
                .matchCount(matchCount)
                .claimCount(claimCount)
                .completedClaimCount(completedClaimCount)
                .claimCompletionRate(rate(completedClaimCount, claimCount))
                .matchRate(rate(itemsWithMatch, publishedCount))
                .trend(buildTrend())
                .categoryDistribution(distribution(activeItems, LostItem::getCategory))
                .areaDistribution(distribution(activeItems, LostItem::getArea))
                .build();
    }

    private List<AnalyticsOverviewResponse.DailyTrend> buildTrend() {
        LocalDate today = LocalDate.now();
        LocalDate startDate = today.minusDays(6);
        LocalDateTime start = startDate.atStartOfDay();

        List<LostItem> items = itemMapper.selectList(new LambdaQueryWrapper<LostItem>()
                .ge(LostItem::getCreatedAt, start));
        List<Claim> claims = claimMapper.selectList(new LambdaQueryWrapper<Claim>()
                .ge(Claim::getCreatedAt, start));

        Map<LocalDate, Long> itemCounts = items.stream()
                .filter(item -> item.getCreatedAt() != null)
                .collect(Collectors.groupingBy(
                        item -> item.getCreatedAt().toLocalDate(), Collectors.counting()));
        Map<LocalDate, Long> claimCounts = claims.stream()
                .filter(claim -> claim.getCreatedAt() != null)
                .collect(Collectors.groupingBy(
                        claim -> claim.getCreatedAt().toLocalDate(), Collectors.counting()));

        List<AnalyticsOverviewResponse.DailyTrend> trend = new ArrayList<>();
        for (int i = 0; i < 7; i++) {
            LocalDate date = startDate.plusDays(i);
            trend.add(AnalyticsOverviewResponse.DailyTrend.builder()
                    .date(date.format(java.time.format.DateTimeFormatter.ofPattern("MM-dd")))
                    .items(itemCounts.getOrDefault(date, 0L))
                    .claims(claimCounts.getOrDefault(date, 0L))
                    .build());
        }
        return trend;
    }

    private List<AnalyticsOverviewResponse.NameCount> distribution(
            List<LostItem> items, Function<LostItem, String> getter) {
        Map<String, Long> counts = items.stream()
                .map(item -> {
                    String value = getter.apply(item);
                    return StringUtils.hasText(value) ? value : "未填写";
                })
                .collect(Collectors.groupingBy(value -> value, Collectors.counting()));

        return counts.entrySet().stream()
                .sorted(Map.Entry.<String, Long>comparingByValue().reversed())
                .map(entry -> AnalyticsOverviewResponse.NameCount.builder()
                        .name(entry.getKey())
                        .value(entry.getValue())
                        .build())
                .toList();
    }

    private long count(Long value) {
        return value == null ? 0L : value;
    }

    private double rate(long numerator, long denominator) {
        if (denominator == 0) {
            return 0;
        }
        return Math.round(numerator * 10_000.0 / denominator) / 10_000.0;
    }
}
