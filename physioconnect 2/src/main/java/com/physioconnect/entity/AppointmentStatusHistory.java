package com.physioconnect.entity;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDateTime;

@Entity
@Table(name="appointment_status_history")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class AppointmentStatusHistory {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY)
    @Column(name="history_id")
    private Long id;
    @ManyToOne(fetch=FetchType.LAZY)
    @JoinColumn(name="appointment_id",nullable=false)
    private Appointment appointment;
    @Column(name="previous_status",length=30)
    private String previousStatus;
    @Column(name="new_status",length=30)
    private String newStatus;
    @Column(name="action",nullable=false,length=40)
    private String action;
    @Column(name="actor_user_id")
    private Long actorUserId;
    @Column(name="notes",length=1000)
    private String notes;
    @Column(name="created_at",nullable=false,updatable=false)
    private LocalDateTime createdAt;
    @PrePersist protected void onCreate(){createdAt=LocalDateTime.now();}
}
