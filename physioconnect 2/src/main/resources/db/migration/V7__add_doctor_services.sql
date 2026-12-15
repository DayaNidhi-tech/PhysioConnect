CREATE TABLE doctor_services (
    doctor_id BIGINT NOT NULL,
    service_id BIGINT NOT NULL,
    PRIMARY KEY (doctor_id, service_id),
    CONSTRAINT fk_ds_doctor FOREIGN KEY (doctor_id) REFERENCES doctors(doctor_id),
    CONSTRAINT fk_ds_service FOREIGN KEY (service_id) REFERENCES services(service_id)
);

CREATE INDEX idx_doctor_services_service ON doctor_services (service_id);