package com.physioconnect.service;

import com.physioconnect.dto.UserResponse;
import com.physioconnect.entity.User;
import com.physioconnect.entity.enums.Role;
import com.physioconnect.exception.BadRequestException;
import com.physioconnect.exception.ResourceNotFoundException;
import com.physioconnect.repository.DoctorRepository;
import com.physioconnect.repository.UserRepository;
import com.physioconnect.security.UserPrincipal;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;

@Service
public class AdminUserService {
    private final UserRepository userRepository;
    private final DoctorRepository doctorRepository;
    public AdminUserService(UserRepository userRepository, DoctorRepository doctorRepository) {
        this.userRepository = userRepository; this.doctorRepository = doctorRepository;
    }
    @Transactional(readOnly = true)
    public Page<UserResponse> searchUsers(String role, Boolean active, String search, Pageable pageable) {
        List<Role> roles;
        if (role == null || role.isBlank()) roles = List.of(Role.PATIENT, Role.DOCTOR);
        else {
            try {
                Role parsed = Role.valueOf(role.toUpperCase());
                if (parsed == Role.ADMIN) throw new BadRequestException("Administrator accounts cannot be managed here");
                roles = List.of(parsed);
            } catch (IllegalArgumentException ex) { throw new BadRequestException("Role must be PATIENT or DOCTOR"); }
        }
        return userRepository.searchManagedUsers(roles, active, search == null || search.isBlank() ? null : search.trim(), pageable)
                .map(UserResponse::from);
    }
    @Transactional
    public UserResponse setActive(UserPrincipal principal, Long userId, boolean active) {
        if (principal.getId().equals(userId) && !active) throw new BadRequestException("You cannot deactivate your own administrator account");
        User user = userRepository.findById(userId).orElseThrow(() -> new ResourceNotFoundException("User not found"));
        if (user.getRole() == Role.ADMIN) throw new BadRequestException("Administrator accounts cannot be managed here");
        user.setIsActive(active);
        if (user.getRole() == Role.DOCTOR) doctorRepository.findByUserId(userId).ifPresent(doctor -> doctor.setIsApproved(active));
        return UserResponse.from(userRepository.save(user));
    }
}
