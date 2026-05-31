package com.tcs.medverse.service;

import com.tcs.medverse.dto.CaseVerificationDto;
import com.tcs.medverse.entity.AuthenticationOfficerProfile;
import com.tcs.medverse.entity.CaseVerification;
import com.tcs.medverse.entity.PublishedCaseEntity;
import com.tcs.medverse.entity.SubmitNewCaseEntity;
import com.tcs.medverse.exception.InvalidRemarksException;
import com.tcs.medverse.exception.OfficerNotFoundException;
import com.tcs.medverse.exception.RecordNotFoundException;
import com.tcs.medverse.repository.AuthenticationOfficerProfileRepository;
import com.tcs.medverse.repository.CaseVerificationRepository;
import com.tcs.medverse.repository.PublishedCaseRepository;
import com.tcs.medverse.repository.SignupRepository;
import com.tcs.medverse.repository.SubmitNewCaseRepository;
import com.tcs.medverse.entity.Signup;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.Base64;
import java.util.List;
import java.util.UUID;

@Service
public class CaseVerificationService {

    private final CaseVerificationRepository repo;
    private final AuthenticationOfficerProfileRepository officerRepo;
    private final SubmitNewCaseRepository caseRepo;
    private final PublishedCaseRepository publishedCaseRepo;
    private final SignupRepository signupRepository;

    public CaseVerificationService(CaseVerificationRepository repo,
                                   AuthenticationOfficerProfileRepository officerRepo,
                                   SubmitNewCaseRepository caseRepo,
                                   PublishedCaseRepository publishedCaseRepo,
                                   SignupRepository signupRepository) {
        this.repo = repo;
        this.officerRepo = officerRepo;
        this.caseRepo = caseRepo;
        this.publishedCaseRepo = publishedCaseRepo;
        this.signupRepository = signupRepository;
    }

    @Transactional
    public void createVerification(CaseVerificationDto dto) {
        SubmitNewCaseEntity caseEntity = caseRepo.findById(dto.getCaseId())
                .orElseThrow(() -> new RuntimeException("Case not found"));

        AuthenticationOfficerProfile auth = officerRepo.findById(dto.getAuthId())
                .orElseThrow(() -> new RuntimeException("Officer not found"));

        CaseVerification verification = new CaseVerification();
        verification.setVerificationId(
                dto.getVerificationId() == null || dto.getVerificationId().isBlank()
                        ? UUID.randomUUID().toString()
                        : dto.getVerificationId()
        );
        verification.setCaseEntity(caseEntity);
        verification.setAuth(auth);
        verification.setApprovalStatus(
                dto.getApprovalStatus() == null || dto.getApprovalStatus().isBlank()
                        ? "UNDER_REVIEW"
                        : dto.getApprovalStatus()
        );
        verification.setRemarks(dto.getRemarks());

        repo.save(verification);
    }

    @Transactional(rollbackFor = {
            RecordNotFoundException.class,
            OfficerNotFoundException.class,
            InvalidRemarksException.class
    })
    public void verifyCase(String id, String status, String remarks)
            throws RecordNotFoundException, OfficerNotFoundException, InvalidRemarksException {

        validateRemarks(remarks);

        CaseVerification cv = repo.findById(id)
                .or(() -> repo.findByCaseEntity_CaseId(id))
                .orElseThrow(() -> new RecordNotFoundException("Verification not found"));

        if (!officerRepo.existsById(cv.getAuth().getAuthId())) {
            throw new OfficerNotFoundException("Officer not found");
        }

        cv.verify(status, remarks);

        SubmitNewCaseEntity submittedCase = cv.getCaseEntity();
        submittedCase.setApprovalStatus(status);
        caseRepo.save(submittedCase);

        if ("APPROVED".equalsIgnoreCase(status)) {
            publishApprovedCase(cv, submittedCase);
        }

        repo.save(cv);
    }

    public SubmitNewCaseEntity getCaseDetails(String caseId) throws RecordNotFoundException {
        return caseRepo.findById(caseId)
                .orElseThrow(() -> new RecordNotFoundException("Case not found"));
    }

    public Page<SubmitNewCaseEntity> getSubmittedCasesByStatus(String status, int page, int size) {
        return caseRepo.findByApprovalStatusIgnoreCaseOrderByCaseIdDesc(status, PageRequest.of(page, size));
    }

    public Page<SubmitNewCaseEntity> getAllSubmittedCases(int page, int size) {
        return caseRepo.findAllByOrderByCaseIdDesc(PageRequest.of(page, size));
    }

    public Page<SubmitNewCaseEntity> getSubmittedCasesForOfficer(String authRefId, String status, int page, int size) {
        Signup signup = signupRepository.findByAuthRefId(authRefId)
                .orElseThrow(() -> new RuntimeException("Officer login not found"));
        AuthenticationOfficerProfile officer = officerRepo.findById(signup.getUserId())
                .orElseThrow(() -> new RuntimeException("Officer profile not found"));

        if (status == null || status.isBlank()) {
            return caseRepo.findByCaseDepartmentIgnoreCaseOrderByCaseIdDesc(
                    officer.getSpecialization(),
                    PageRequest.of(page, size)
            );
        }

        return caseRepo.findByCaseDepartmentIgnoreCaseAndApprovalStatusIgnoreCaseOrderByCaseIdDesc(
                officer.getSpecialization(),
                status,
                PageRequest.of(page, size)
        );
    }

    public CaseVerificationDto getVerificationById(String id) throws RecordNotFoundException {
        CaseVerification cv = repo.findById(id)
                .orElseThrow(() -> new RecordNotFoundException("Not found"));
        return toDTO(cv);
    }

    @Transactional
    public void deleteVerification(String id) throws RecordNotFoundException {
        if (!repo.existsById(id)) {
            throw new RecordNotFoundException("Not found");
        }
        repo.deleteById(id);
    }

    public List<CaseVerificationDto> getByCaseId(String caseId) {
        return repo.findAllByCaseEntity_CaseId(caseId).stream()
                .map(this::toDTO)
                .toList();
    }

    public List<CaseVerificationDto> getByStatus(String status) {
        return repo.findByApprovalStatus(status).stream()
                .map(this::toDTO)
                .toList();
    }

    private void publishApprovedCase(CaseVerification cv, SubmitNewCaseEntity submittedCase) {
        PublishedCaseEntity publishedCase = publishedCaseRepo.findById(submittedCase.getCaseId())
                .orElseGet(PublishedCaseEntity::new);

        publishedCase.setSubmittedCase(submittedCase);
        publishedCase.setCaseId(submittedCase.getCaseId());
        publishedCase.setLearnerId(submittedCase.getLearnerId());
        publishedCase.setAuthOfficerId(cv.getAuth().getAuthId());
        publishedCase.setCaseTitle(submittedCase.getCaseTitle());
        publishedCase.setCaseDisease(submittedCase.getCaseDisease());
        publishedCase.setCaseDepartment(submittedCase.getCaseDepartment());
        publishedCase.setCaseDescription(submittedCase.getCaseDescription());
        publishedCase.setCaseDoc(submittedCase.getCaseDoc() == null ? null : Base64.getEncoder().encodeToString(submittedCase.getCaseDoc()));
        publishedCase.setCaseReviewedDate(LocalDate.now());
        if (publishedCase.getCaseSubmissionDate() == null) {
            publishedCase.setCaseSubmissionDate(LocalDate.now());
        }

        publishedCaseRepo.save(publishedCase);
    }

    private CaseVerificationDto toDTO(CaseVerification cv) {
        CaseVerificationDto dto = new CaseVerificationDto();
        dto.setVerificationId(cv.getVerificationId());
        dto.setCaseId(cv.getCaseEntity().getCaseId());
        dto.setAuthId(cv.getAuth().getAuthId());
        dto.setApprovalStatus(cv.getApprovalStatus());
        dto.setRemarks(cv.getRemarks());
        return dto;
    }

    private void validateRemarks(String remarks) throws InvalidRemarksException {
        if (remarks == null || remarks.trim().isEmpty()) {
            throw new InvalidRemarksException("Remarks cannot be empty");
        }
        if (remarks.trim().length() < 20) {
            throw new InvalidRemarksException("Min 20 chars required");
        }
    }
}
