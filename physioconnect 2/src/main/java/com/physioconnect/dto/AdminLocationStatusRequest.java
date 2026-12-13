package com.physioconnect.dto;

import jakarta.validation.constraints.NotNull;

public record AdminLocationStatusRequest(@NotNull Boolean active) {
}
