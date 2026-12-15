package com.physioconnect.dto;

import jakarta.validation.constraints.NotNull;

public record AdminLocationStatusRequest(
        @NotNull(message = "Active status is required") Boolean active
) {}