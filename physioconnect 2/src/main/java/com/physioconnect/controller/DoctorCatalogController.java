package com.physioconnect.controller;

import com.physioconnect.dto.ApiResponse;
import com.physioconnect.dto.DoctorCatalogResponse;
import com.physioconnect.service.DoctorCatalogService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/v1/doctors")
public class DoctorCatalogController {
    private final DoctorCatalogService doctorCatalogService;
    public DoctorCatalogController(DoctorCatalogService doctorCatalogService) {
        this.doctorCatalogService = doctorCatalogService;
    }
    @GetMapping
    public ResponseEntity<ApiResponse<List<DoctorCatalogResponse>>> getDoctors(
            @RequestParam(required = false) Long serviceId,
            @RequestParam(required = false) Long locationId
    ) {
        return ResponseEntity.ok(ApiResponse.success(doctorCatalogService.getDoctors(serviceId, locationId)));
    }
    @GetMapping("/{doctorId}")
    public ResponseEntity<ApiResponse<DoctorCatalogResponse>> getDoctor(@PathVariable Long doctorId) {
        return ResponseEntity.ok(ApiResponse.success(doctorCatalogService.getDoctor(doctorId)));
    }
}