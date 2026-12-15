package com.physioconnect.service;

import com.physioconnect.dto.LocationResponse;
import com.physioconnect.entity.Location;
import com.physioconnect.exception.ResourceNotFoundException;
import com.physioconnect.repository.LocationRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class AdminLocationService {
    private final LocationRepository locationRepository;

    public AdminLocationService(LocationRepository locationRepository) {
        this.locationRepository = locationRepository;
    }

    @Transactional(readOnly = true)
    public List<LocationResponse> getAllLocations() {
        return locationRepository.findAll().stream().map(LocationResponse::from).toList();
    }

    @Transactional
    public LocationResponse updateStatus(Long id, boolean active) {
        Location location = locationRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Service location not found"));
        location.setIsActive(active);
        return LocationResponse.from(locationRepository.save(location));
    }
}