package com.tcs.medverse.dto.request;

import jakarta.validation.constraints.Size;

public record LearnerProfileUpdateRequest(
        @Size(max = 150)
        String name,
        @Size(max = 150)
        String institution
) {}