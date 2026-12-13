package com.physioconnect.controller.admin;

import com.physioconnect.dto.ApiResponse;
import com.physioconnect.dto.UserResponse;
import com.physioconnect.security.UserPrincipal;
import com.physioconnect.service.AdminUserService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/admin/users")
@PreAuthorize("hasRole('ADMIN')")
public class AdminUserController {
    private final AdminUserService adminUserService;
    public AdminUserController(AdminUserService adminUserService) { this.adminUserService = adminUserService; }
    @GetMapping
    public ResponseEntity<ApiResponse<Page<UserResponse>>> search(
            @RequestParam(required = false) String role, @RequestParam(required = false) Boolean active,
            @RequestParam(required = false) String search, Pageable pageable) {
        return ResponseEntity.ok(ApiResponse.success(adminUserService.searchUsers(role, active, search, pageable)));
    }
    @PatchMapping("/{userId}/activate")
    public ResponseEntity<ApiResponse<UserResponse>> activate(@AuthenticationPrincipal UserPrincipal principal, @PathVariable Long userId) {
        return ResponseEntity.ok(ApiResponse.success(adminUserService.setActive(principal, userId, true)));
    }
    @PatchMapping("/{userId}/deactivate")
    public ResponseEntity<ApiResponse<UserResponse>> deactivate(@AuthenticationPrincipal UserPrincipal principal, @PathVariable Long userId) {
        return ResponseEntity.ok(ApiResponse.success(adminUserService.setActive(principal, userId, false)));
    }
}
