package com.pharmaguard.api.web;

import com.pharmaguard.api.dto.AnalyticsDtos;
import com.pharmaguard.api.service.AnalyticsService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/analytics")
@RequiredArgsConstructor
public class AnalyticsController {

    private final AnalyticsService analyticsService;

    @GetMapping("/dashboard")
    public AnalyticsDtos.Dashboard dashboard() {
        return analyticsService.dashboard();
    }

    @GetMapping("/trends")
    public Map<String, Object> trends() {
        return analyticsService.trendAnalysis();
    }
}
