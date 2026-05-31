package com.tcs.medverse.controller;

import com.tcs.medverse.dto.AuthenticationOfficerProfileDTO;
import com.tcs.medverse.dto.CaseVerificationDto;
import com.tcs.medverse.entity.CaseVerification;
import com.tcs.medverse.entity.SubmitNewCaseEntity;
import com.tcs.medverse.exception.AuthenticationProfileValidationException;
import com.tcs.medverse.exception.InvalidRemarksException;
import com.tcs.medverse.exception.OfficerNotFoundException;
import com.tcs.medverse.exception.RecordNotFoundException;
import com.tcs.medverse.service.AuthenticationOfficerProfileService;
import com.tcs.medverse.service.CaseVerificationService;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;


@RestController
@RequestMapping("/api/v1/authofficer")
public class AuthenticationOfficerController {

    private final CaseVerificationService caseService;
    private final AuthenticationOfficerProfileService officerService;

    @Autowired
    public AuthenticationOfficerController(CaseVerificationService caseService,
                                           AuthenticationOfficerProfileService officerService) {
        this.caseService = caseService;
        this.officerService = officerService;
    }

    /* =========================================================
       ✅ CASE VERIFICATION APIs (DTO BASED)
    ========================================================= */

    // ✅ 1. Create Verification
    @PostMapping("/verifications")
    public ResponseEntity<String> createVerification(
            @RequestBody CaseVerificationDto dto) {

        caseService.createVerification(dto); // ✅ just call service

        return ResponseEntity.ok("Verification created successfully");
    }
    @GetMapping("/case/{caseId}")
    public ResponseEntity<SubmitNewCaseEntity> getCaseDetails(
            @PathVariable String caseId)
            throws RecordNotFoundException {

        return ResponseEntity.ok(caseService.getCaseDetails(caseId));
    }

    @GetMapping("/cases")
    public ResponseEntity<Page<SubmitNewCaseEntity>> getSubmittedCases(
            Authentication authentication,
            @RequestParam(required = false) String status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {

        if (authentication != null && authentication.getPrincipal() != null) {
            return ResponseEntity.ok(caseService.getSubmittedCasesForOfficer(
                    (String) authentication.getPrincipal(),
                    status,
                    page,
                    size
            ));
        }

        return ResponseEntity.ok(status == null || status.isBlank()
                ? caseService.getAllSubmittedCases(page, size)
                : caseService.getSubmittedCasesByStatus(status, page, size));
    }

    // ✅ 2. Verify Case
    @PutMapping("/verifications/{verificationId}/verify")
    public ResponseEntity<String> verifyCase(
            @PathVariable String verificationId,
            @RequestParam String status,
            @RequestParam String remarks)
            throws RecordNotFoundException, OfficerNotFoundException, InvalidRemarksException {

        caseService.verifyCase(verificationId, status, remarks);
        return ResponseEntity.ok("Case verified successfully");
    }

//    // ✅ 3. Get Verification by ID (DTO)
//    @GetMapping("/verifications/{verificationId}")
//    public ResponseEntity<CaseVerificationDto> getVerification(
//            @PathVariable String verificationId)
//            throws RecordNotFoundException {
//
//        return ResponseEntity.ok(caseService.getVerificationById(verificationId));
//    }

//    // ✅ 4. Delete Verification
//    @DeleteMapping("/verifications/{verificationId}")
//    public ResponseEntity<String> deleteVerification(
//            @PathVariable String verificationId)
//            throws RecordNotFoundException {
//
//        caseService.deleteVerification(verificationId);
//        return ResponseEntity.ok("Verification deleted successfully");
//    }

    // ✅ 5. Get by Case ID (DTO List)
    @GetMapping("/verifications/case/{caseId}")
    public ResponseEntity<List<CaseVerificationDto>> getByCaseId(
            @PathVariable String caseId) {

        return ResponseEntity.ok(caseService.getByCaseId(caseId));
    }

    // ✅ 6. Get by Status (DTO List)
    @GetMapping("/verifications/status/{status}")
    public ResponseEntity<List<CaseVerificationDto>> getByStatus(
            @PathVariable String status) {

        return ResponseEntity.ok(caseService.getByStatus(status));
    }

    /* =========================================================
       ✅ AUTHENTICATION OFFICER APIs
    ========================================================= */

    @GetMapping("/officer/{authId}")
    public ResponseEntity<AuthenticationOfficerProfileDTO> getOfficerProfile(
            @PathVariable String authId)
            throws OfficerNotFoundException {

        return ResponseEntity.ok(officerService.getOfficerProfile(authId));
    }

    @PatchMapping("/officer/update/{authId}")
    public ResponseEntity<String> updateOfficerProfile(
            @PathVariable String authId,
            @RequestBody AuthenticationOfficerProfileDTO dto)
            throws OfficerNotFoundException, AuthenticationProfileValidationException {

        officerService.updateOfficerProfile(
                authId,
                dto.getHospitalName(),
                dto.getSpecialization(),
                dto.getContactNumber(),
                dto.getExperienceYears()
        );

        return ResponseEntity.ok("Profile updated successfully");
    }
}
