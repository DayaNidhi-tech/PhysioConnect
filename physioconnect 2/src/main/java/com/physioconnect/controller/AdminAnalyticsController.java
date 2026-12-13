package com.physioconnect.controller.admin;

import com.physioconnect.dto.AdminAnalyticsResponse;
import com.physioconnect.dto.ApiResponse;
import com.physioconnect.service.AdminAnalyticsService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/admin/analytics")
@PreAuthorize("hasRole('ADMIN')")
public class AdminAnalyticsController {
    private final AdminAnalyticsService service;
    public AdminAnalyticsController(AdminAnalyticsService service) { this.service=service; }
    @GetMapping
    public ResponseEntity<ApiResponse<AdminAnalyticsResponse>> overview() {
        return ResponseEntity.ok(ApiResponse.success(service.getOverview()));
    }
}
