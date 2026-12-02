package org.example.guiwu.controller;

import jakarta.annotation.Resource;
import org.example.guiwu.DTO.response.AnalyticsOverviewResponse;
import org.example.guiwu.common.Result;
import org.example.guiwu.service.AdminAnalyticsService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/analytics")
public class AdminAnalyticsController {

    @Resource
    private AdminAnalyticsService adminAnalyticsService;

    @GetMapping("/overview")
    public Result<AnalyticsOverviewResponse> overview() {
        return Result.ok(adminAnalyticsService.overview());
    }
}
