package com.physioconnect.dto;

import com.physioconnect.entity.Patient;

public record DoctorPatientResponse(Long patientId, String fullName, String email, String phone) {
    public static DoctorPatientResponse from(Patient p) {
        return new DoctorPatientResponse(p.getId(),p.getUser().getFullName(),p.getUser().getEmail(),p.getUser().getPhone());
    }
}
