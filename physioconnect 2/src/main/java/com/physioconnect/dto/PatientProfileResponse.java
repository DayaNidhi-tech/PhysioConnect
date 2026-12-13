package com.physioconnect.dto;

import com.physioconnect.entity.Patient;
import com.physioconnect.entity.enums.Gender;
import java.time.LocalDate;

public record PatientProfileResponse(
        Long patientId, Long userId, String fullName, String email, String phone,
        LocalDate dateOfBirth, Gender gender, String address, String emergencyContact
) {
    public static PatientProfileResponse from(Patient p) {
        return new PatientProfileResponse(p.getId(), p.getUser().getId(), p.getUser().getFullName(),
                p.getUser().getEmail(), p.getUser().getPhone(), p.getDateOfBirth(),
                p.getGender(), p.getAddress(), p.getEmergencyContact());
    }
}
