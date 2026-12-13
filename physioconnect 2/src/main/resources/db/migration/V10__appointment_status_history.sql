CREATE TABLE appointment_status_history (
    history_id BIGINT AUTO_INCREMENT PRIMARY KEY,
    appointment_id BIGINT NOT NULL,
    previous_status VARCHAR(30) NULL,
    new_status VARCHAR(30) NULL,
    action VARCHAR(40) NOT NULL,
    actor_user_id BIGINT NULL,
    notes VARCHAR(1000) NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_appointment_history_appointment
        FOREIGN KEY (appointment_id) REFERENCES appointments(appointment_id),
    INDEX idx_appointment_history_created (appointment_id, created_at)
);
