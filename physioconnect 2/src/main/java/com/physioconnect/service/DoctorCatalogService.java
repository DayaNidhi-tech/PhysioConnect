package com.physioconnect.service;

import com.physioconnect.dto.DoctorCatalogResponse;
import com.physioconnect.entity.Doctor;
import com.physioconnect.exception.ResourceNotFoundException;
import com.physioconnect.repository.DoctorRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;

@Service
public class DoctorCatalogService {
    private final DoctorRepository doctorRepository;
    public DoctorCatalogService(DoctorRepository doctorRepository) {
        this.doctorRepository = doctorRepository;
    }

    @Transactional(readOnly = true)
    public List<DoctorCatalogResponse> getDoctors(Long serviceId, Long locationId) {
        return doctorRepository.findAll().stream()
                .filter(this::isPubliclyBookable)
                .filter(doctor -> serviceId == null || doctor.getServices() != null
                        && doctor.getServices().stream().anyMatch(service -> service.getId().equals(serviceId)))
                .filter(doctor -> locationId == null || doctor.getLocations() != null
                        && doctor.getLocations().stream().anyMatch(location -> location.getId().equals(locationId)))
                .map(DoctorCatalogResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public DoctorCatalogResponse getDoctor(Long doctorId) {
        Doctor doctor = doctorRepository.findById(doctorId)
                .filter(this::isPubliclyBookable)
                .orElseThrow(() -> new ResourceNotFoundException("Doctor not found"));
        return DoctorCatalogResponse.from(doctor);
    }

    private boolean isPubliclyBookable(Doctor doctor) {
        return Boolean.TRUE.equals(doctor.getUser().getIsActive())
                && Boolean.TRUE.equals(doctor.getIsApproved());
    }
}