package com.physioconnect.controller;

import com.physioconnect.dto.ApiResponse;
import com.physioconnect.dto.AppointmentResponse;
import com.physioconnect.dto.DoctorPatientResponse;
import com.physioconnect.security.UserPrincipal;
import com.physioconnect.service.DoctorPatientService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/doctors/me/patients")
@PreAuthorize("hasRole('DOCTOR')")
public class DoctorPatientController {
    private final DoctorPatientService service;
    public DoctorPatientController(DoctorPatientService service) { this.service=service; }
    @GetMapping
    public ResponseEntity<ApiResponse<Page<DoctorPatientResponse>>> patients(
            @AuthenticationPrincipal UserPrincipal principal, Pageable pageable) {
        return ResponseEntity.ok(ApiResponse.success(service.getPatients(principal,pageable)));
    }
    @GetMapping("/{patientId}/appointments")
    public ResponseEntity<ApiResponse<Page<AppointmentResponse>>> history(
            @AuthenticationPrincipal UserPrincipal principal, @PathVariable Long patientId, Pageable pageable) {
        return ResponseEntity.ok(ApiResponse.success(service.getPatientHistory(principal,patientId,pageable)));
    }
}
