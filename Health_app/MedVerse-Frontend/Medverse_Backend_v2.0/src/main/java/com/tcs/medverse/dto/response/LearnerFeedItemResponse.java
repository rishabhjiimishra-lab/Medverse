package com.tcs.medverse.dto.response;

import java.time.LocalDate;

public record LearnerFeedItemResponse(
        String caseId,
        String caseTitle,
        String caseDescription,
        String caseDisease,
        String caseDepartment,
        LocalDate reviewedDate,
        boolean bookmarked
) {}