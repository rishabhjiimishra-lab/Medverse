package com.tcs.medverse.dto.response;

public record LearnerSubmissionDetailResponse(
        String caseId,
        String caseTitle,
        String caseDescription,
        String caseDisease,
        String caseDepartment,
        String approvalStatus,
        String submittedDate,
        byte[] caseDocBase64
) {}