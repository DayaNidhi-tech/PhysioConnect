package com.physioconnect.dto;

import com.physioconnect.entity.enums.Gender;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;

public record PatientProfileRequest(
        @NotBlank @Size(min=2,max=150) String fullName,
        @NotBlank @Pattern(regexp="^\\+?[0-9]{10,15}$") String phone,
        LocalDate dateOfBirth,
        Gender gender,
        @Size(max=255) String address,
        @Pattern(regexp="^$|^\\+?[0-9]{10,15}$") String emergencyContact
) {}
