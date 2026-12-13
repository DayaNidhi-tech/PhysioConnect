package com.physioconnect.service;

import com.physioconnect.dto.AdminLocationRequest;
import com.physioconnect.dto.LocationResponse;
import com.physioconnect.entity.Location;
import com.physioconnect.exception.BadRequestException;
import com.physioconnect.exception.ResourceNotFoundException;
import com.physioconnect.repository.LocationRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class LocationManagementService {

    private final LocationRepository locationRepository;

    public LocationManagementService(LocationRepository locationRepository) {
        this.locationRepository = locationRepository;
    }

    @Transactional(readOnly = true)
    public List<LocationResponse> getActiveLocations() {
        return locationRepository.findByIsActiveTrue()
                .stream()
                .map(LocationResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<LocationResponse> getAllLocations() {
        return locationRepository.findAll().stream().map(LocationResponse::from).toList();
    }

    @Transactional
    public LocationResponse updateLocation(Long id, AdminLocationRequest request) {
        validateHours(request.openingTime(), request.closingTime());
        Location location = findLocation(id);
        location.setName(request.name().trim());
        location.setAddressLine(request.addressLine().trim());
        location.setCity(request.city().trim());
        location.setState(request.state().trim());
        location.setPincode(request.pincode().trim());
        location.setOpeningTime(request.openingTime());
        location.setClosingTime(request.closingTime());
        return LocationResponse.from(locationRepository.save(location));
    }

    @Transactional
    public LocationResponse updateStatus(Long id, boolean active) {
        Location location = findLocation(id);
        location.setIsActive(active);
        return LocationResponse.from(locationRepository.save(location));
    }

    private Location findLocation(Long id) {
        return locationRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Location not found"));
    }

    private void validateHours(java.time.LocalTime opening, java.time.LocalTime closing) {
        if (opening == null || closing == null || !closing.isAfter(opening)) {
            throw new BadRequestException("Closing time must be after opening time");
        }
    }

    @Transactional
    public LocationResponse createLocation(AdminLocationRequest request) {
        validateHours(request.openingTime(), request.closingTime());
        Location location = Location.builder()
                .name(request.name().trim())
                .addressLine(request.addressLine().trim())
                .city(request.city().trim())
                .state(request.state().trim())
                .pincode(request.pincode().trim())
                .openingTime(request.openingTime())
                .closingTime(request.closingTime())
                .isActive(true)
                .build();

        return LocationResponse.from(locationRepository.save(location));
    }
}
