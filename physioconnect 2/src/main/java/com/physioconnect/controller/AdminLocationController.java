package com.physioconnect.controller;

import com.physioconnect.dto.AdminLocationStatusRequest;
import com.physioconnect.dto.ApiResponse;
import com.physioconnect.dto.LocationResponse;
import com.physioconnect.service.AdminLocationService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/admin/locations")
@PreAuthorize("hasRole('ADMIN')")
public class AdminLocationController {
    private final AdminLocationService adminLocationService;

    public AdminLocationController(AdminLocationService adminLocationService) {
        this.adminLocationService = adminLocationService;
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<LocationResponse>>> getAllLocations() {
        return ResponseEntity.ok(ApiResponse.success(adminLocationService.getAllLocations()));
    }

    @PatchMapping("/{id}/status")
    public ResponseEntity<ApiResponse<LocationResponse>> updateStatus(
            @PathVariable Long id,
            @Valid @RequestBody AdminLocationStatusRequest request
    ) {
        return ResponseEntity.ok(ApiResponse.success(
                adminLocationService.updateStatus(id, request.active())
        ));
    }
}