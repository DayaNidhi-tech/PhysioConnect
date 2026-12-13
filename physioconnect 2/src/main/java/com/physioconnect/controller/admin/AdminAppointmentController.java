package com.physioconnect.controller.admin;

import com.physioconnect.dto.ApiResponse;
import com.physioconnect.dto.AppointmentResponse;
import com.physioconnect.security.UserPrincipal;
import com.physioconnect.service.AppointmentService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/admin/appointments")
@PreAuthorize("hasRole('ADMIN')")
public class AdminAppointmentController {
    private final AppointmentService appointmentService;
    public AdminAppointmentController(AppointmentService appointmentService) { this.appointmentService=appointmentService; }

    @PatchMapping("/{id}/cancel")
    public ResponseEntity<ApiResponse<AppointmentResponse>> cancel(
            @AuthenticationPrincipal UserPrincipal principal, @PathVariable Long id,
            @RequestBody(required=false) CancelRequest request) {
        return ResponseEntity.ok(ApiResponse.success(appointmentService.adminCancelAppointment(
                principal,id,request==null?null:request.reason())));
    }
    public record CancelRequest(String reason) {}
}
