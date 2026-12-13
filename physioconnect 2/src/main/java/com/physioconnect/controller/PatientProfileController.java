package com.physioconnect.controller;

import com.physioconnect.dto.ApiResponse;
import com.physioconnect.dto.PatientProfileRequest;
import com.physioconnect.dto.PatientProfileResponse;
import com.physioconnect.security.UserPrincipal;
import com.physioconnect.service.PatientProfileService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/patients/me")
@PreAuthorize("hasRole('PATIENT')")
public class PatientProfileController {
    private final PatientProfileService service;
    public PatientProfileController(PatientProfileService service) { this.service=service; }
    @GetMapping
    public ResponseEntity<ApiResponse<PatientProfileResponse>> get(@AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.ok(ApiResponse.success(service.get(principal)));
    }
    @PutMapping
    public ResponseEntity<ApiResponse<PatientProfileResponse>> update(
            @AuthenticationPrincipal UserPrincipal principal, @Valid @RequestBody PatientProfileRequest request) {
        return ResponseEntity.ok(ApiResponse.success(service.update(principal,request)));
    }
}
