package com.physioconnect.dto;

import com.physioconnect.entity.AppointmentStatusHistory;
import java.time.LocalDateTime;

public record AppointmentHistoryResponse(
        Long historyId,String previousStatus,String newStatus,String action,
        Long actorUserId,String notes,LocalDateTime createdAt
) {
    public static AppointmentHistoryResponse from(AppointmentStatusHistory h) {
        return new AppointmentHistoryResponse(h.getId(),h.getPreviousStatus(),h.getNewStatus(),
                h.getAction(),h.getActorUserId(),h.getNotes(),h.getCreatedAt());
    }
}
