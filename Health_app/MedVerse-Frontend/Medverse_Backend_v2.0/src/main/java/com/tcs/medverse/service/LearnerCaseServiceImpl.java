package com.tcs.medverse.service;

import com.tcs.medverse.dto.request.LearnerSubmitCaseRequest;
import com.tcs.medverse.dto.response.LearnerSubmissionDetailResponse;
import com.tcs.medverse.dto.response.LearnerSubmissionResponse;
import com.tcs.medverse.dto.response.PageResponse;
import com.tcs.medverse.entity.LearnerEntity;
import com.tcs.medverse.entity.AuthenticationOfficerProfile;
import com.tcs.medverse.entity.CaseVerification;
import com.tcs.medverse.entity.SubmitNewCaseEntity;
import com.tcs.medverse.repository.AuthenticationOfficerProfileRepository;
import com.tcs.medverse.repository.CaseVerificationRepository;
import com.tcs.medverse.repository.SubmitNewCaseRepository;
import com.tcs.medverse.exception.ForbiddenException;
import com.tcs.medverse.exception.BadRequestException;
import com.tcs.medverse.exception.NotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class LearnerCaseServiceImpl implements LearnerCaseService {

    private static final DateTimeFormatter SUBMITTED_DATE_FMT =
            DateTimeFormatter.ofPattern("dd MMM yyyy, hh:mm a");

    private final LearnerContextService learnerContextService;
    private final SubmitNewCaseRepository submitNewCaseRepository;
    private final AuthenticationOfficerProfileRepository officerRepository;
    private final CaseVerificationRepository caseVerificationRepository;

    @Override
    public LearnerSubmissionDetailResponse submitCase(String authRefId, LearnerSubmitCaseRequest request) {
        LearnerEntity learner = learnerContextService.getOrCreateLearnerForAuth(authRefId);

        SubmitNewCaseEntity entity = new SubmitNewCaseEntity();
        entity.setLearnerId(learner.getLearnerId());
        entity.setCaseTitle(request.caseTitle());
        entity.setCaseDescription(request.caseDescription());
        entity.setCaseDepartment(request.caseDepartment());
        entity.setCaseDisease(request.caseDisease());
        entity.setCaseDoc(request.caseDocBase64());
        entity.setApprovalStatus("UNDER_REVIEW");
        entity.setSubmittedDate(LocalDateTime.now().format(SUBMITTED_DATE_FMT));

        entity = submitNewCaseRepository.save(entity);
        assignDepartmentOfficer(entity);

        return new LearnerSubmissionDetailResponse(
                entity.getCaseId(),
                entity.getCaseTitle(),
                entity.getCaseDescription(),
                entity.getCaseDisease(),
                entity.getCaseDepartment(),
                entity.getApprovalStatus(),
                entity.getSubmittedDate(),
                entity.getCaseDoc()
        );
    }

    private void assignDepartmentOfficer(SubmitNewCaseEntity submittedCase) {
        if (submittedCase.getCaseDepartment() == null || submittedCase.getCaseDepartment().isBlank()) {
            return;
        }

        List<AuthenticationOfficerProfile> officers =
                officerRepository.findBySpecializationIgnoreCase(submittedCase.getCaseDepartment().trim());
        if (officers.isEmpty()) {
            return;
        }

        AuthenticationOfficerProfile officer = officers.get(0);
        if (caseVerificationRepository.findByCaseEntity_CaseIdAndAuth_AuthId(
                submittedCase.getCaseId(),
                officer.getAuthId()
        ).isPresent()) {
            return;
        }

        CaseVerification verification = new CaseVerification();
        verification.setVerificationId("VER_" + UUID.randomUUID());
        verification.setCaseEntity(submittedCase);
        verification.setAuth(officer);
        verification.setApprovalStatus("UNDER_REVIEW");
        verification.setRemarks("Auto assigned to " + officer.getSpecialization() + " authentication officer");
        caseVerificationRepository.save(verification);
    }

    @Override
    public PageResponse<LearnerSubmissionResponse> listMySubmissions(String authRefId, int page, int size) {
        LearnerEntity learner = learnerContextService.getOrCreateLearnerForAuth(authRefId);

        Page<SubmitNewCaseEntity> result = submitNewCaseRepository.findByLearnerIdOrderByCaseIdDesc(
                learner.getLearnerId(),
                PageRequest.of(page, size)
        );

        List<LearnerSubmissionResponse> content = result.getContent().stream()
                .map(c -> new LearnerSubmissionResponse(
                        c.getCaseId(),
                        c.getCaseTitle(),
                        c.getCaseDisease(),
                        c.getCaseDepartment(),
                        c.getApprovalStatus(),
                        c.getSubmittedDate()
                ))
                .toList();

        return new PageResponse<>(content, result.getNumber(), result.getSize(), result.getTotalElements(), result.getTotalPages());
    }

    @Override
    public LearnerSubmissionDetailResponse getMySubmission(String authRefId, String caseId) {
        LearnerEntity learner = learnerContextService.getOrCreateLearnerForAuth(authRefId);

        SubmitNewCaseEntity entity = submitNewCaseRepository.findById(caseId)
                .orElseThrow(() -> new NotFoundException("Submission not found"));

        if (!learner.getLearnerId().equals(entity.getLearnerId())) {
            throw new ForbiddenException("Not your submission");
        }

        return new LearnerSubmissionDetailResponse(
                entity.getCaseId(),
                entity.getCaseTitle(),
                entity.getCaseDescription(),
                entity.getCaseDisease(),
                entity.getCaseDepartment(),
                entity.getApprovalStatus(),
                entity.getSubmittedDate(),
                entity.getCaseDoc()
        );
    }

    @Override
    public LearnerSubmissionDetailResponse resubmitCase(String authRefId, String caseId, LearnerSubmitCaseRequest request) {
        LearnerEntity learner = learnerContextService.getOrCreateLearnerForAuth(authRefId);

        SubmitNewCaseEntity entity = submitNewCaseRepository.findById(caseId)
                .orElseThrow(() -> new NotFoundException("Submission not found"));


        if (!learner.getLearnerId().equals(entity.getLearnerId())) {
            throw new ForbiddenException("Not your submission");
        }

        if (entity.getApprovalStatus() == null || !entity.getApprovalStatus().equalsIgnoreCase("REJECTED")) {
            throw new BadRequestException("Only REJECTED submissions can be edited & resubmitted");
        }

        entity.setCaseTitle(request.caseTitle());
        entity.setCaseDescription(request.caseDescription());
        entity.setCaseDepartment(request.caseDepartment());
        entity.setCaseDisease(request.caseDisease());
        if (request.caseDocBase64() != null) {
            entity.setCaseDoc(request.caseDocBase64());
        }
        entity.setApprovalStatus("UNDER_REVIEW");
        entity.setSubmittedDate(LocalDateTime.now().format(SUBMITTED_DATE_FMT));

        entity = submitNewCaseRepository.save(entity);

        return new LearnerSubmissionDetailResponse(
                entity.getCaseId(),
                entity.getCaseTitle(),
                entity.getCaseDescription(),
                entity.getCaseDisease(),
                entity.getCaseDepartment(),
                entity.getApprovalStatus(),
                entity.getSubmittedDate(),
                entity.getCaseDoc()
        );
    }

    @Override
    public void deletePendingSubmission(String authRefId, String caseId) {
        LearnerEntity learner = learnerContextService.getOrCreateLearnerForAuth(authRefId);

        SubmitNewCaseEntity entity = submitNewCaseRepository.findById(caseId)
                .orElseThrow(() -> new NotFoundException("Submission not found"));

        if (!learner.getLearnerId().equals(entity.getLearnerId())) {
            throw new ForbiddenException("Not your submission");
        }

        if (entity.getApprovalStatus() == null || !entity.getApprovalStatus().equalsIgnoreCase("UNDER_REVIEW")) {
            throw new BadRequestException("Only PENDING/UNDER_REVIEW submissions can be deleted");
        }

        submitNewCaseRepository.delete(entity);
    }

    @Override
    public String getSubmissionStatus(String authRefId, String caseId) {
        LearnerSubmissionDetailResponse detail = getMySubmission(authRefId, caseId);
        return detail.approvalStatus();
    }
}
