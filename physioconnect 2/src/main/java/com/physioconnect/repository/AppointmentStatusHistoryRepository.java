package com.physioconnect.repository;

import com.physioconnect.entity.AppointmentStatusHistory;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface AppointmentStatusHistoryRepository extends JpaRepository<AppointmentStatusHistory,Long> {
    List<AppointmentStatusHistory> findByAppointmentIdOrderByCreatedAtDesc(Long appointmentId);
}
