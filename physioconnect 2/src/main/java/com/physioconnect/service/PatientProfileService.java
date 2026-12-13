package com.physioconnect.service;

import com.physioconnect.dto.PatientProfileRequest;
import com.physioconnect.dto.PatientProfileResponse;
import com.physioconnect.entity.Patient;
import com.physioconnect.exception.BadRequestException;
import com.physioconnect.exception.ResourceNotFoundException;
import com.physioconnect.repository.PatientRepository;
import com.physioconnect.repository.UserRepository;
import com.physioconnect.security.UserPrincipal;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PatientProfileService {
    private final PatientRepository patients;
    private final UserRepository users;
    public PatientProfileService(PatientRepository patients, UserRepository users) { this.patients=patients; this.users=users; }

    @Transactional(readOnly=true)
    public PatientProfileResponse get(UserPrincipal principal) {
        Patient patient=patients.findByUserId(principal.getId()).orElseThrow(() -> new ResourceNotFoundException("Patient profile not found"));
        return PatientProfileResponse.from(patient);
    }
    @Transactional
    public PatientProfileResponse update(UserPrincipal principal, PatientProfileRequest request) {
        Patient patient=patients.findByUserId(principal.getId()).orElseThrow(() -> new ResourceNotFoundException("Patient profile not found"));
        String phone=request.phone().trim();
        if(!phone.equals(patient.getUser().getPhone()) && users.existsByPhone(phone))
            throw new BadRequestException("This phone number is already registered");
        if(request.dateOfBirth()!=null && request.dateOfBirth().isAfter(java.time.LocalDate.now()))
            throw new BadRequestException("Date of birth cannot be in the future");
        patient.getUser().setFullName(request.fullName().trim());
        patient.getUser().setPhone(phone);
        patient.setDateOfBirth(request.dateOfBirth());
        patient.setGender(request.gender());
        patient.setAddress(request.address()==null?null:request.address().trim());
        patient.setEmergencyContact(request.emergencyContact()==null?null:request.emergencyContact().trim());
        return PatientProfileResponse.from(patients.save(patient));
    }
}
