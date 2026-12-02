package org.example.guiwu.DTO.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
public class AnalyticsOverviewResponse {

    private long userCount;

    private long itemCount;

    private long publishedCount;

    private long matchCount;

    private long claimCount;

    private long completedClaimCount;

    private double claimCompletionRate;

    private double matchRate;

    private List<DailyTrend> trend;

    private List<NameCount> categoryDistribution;

    private List<NameCount> areaDistribution;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class DailyTrend {
        private String date;
        private long items;
        private long claims;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class NameCount {
        private String name;
        private long value;
    }
}
