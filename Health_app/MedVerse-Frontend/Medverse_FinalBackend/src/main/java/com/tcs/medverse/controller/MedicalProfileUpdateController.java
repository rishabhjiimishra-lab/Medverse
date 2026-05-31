package com.tcs.medverse.controller;

import com.tcs.medverse.dto.ApiResponse;
import com.tcs.medverse.dto.MedicalProfileUpdateCreateRequest;
import com.tcs.medverse.dto.MedicalProfileUpdateResponse;
import com.tcs.medverse.dto.MedicalProfileUpdateUpdateRequest;
import com.tcs.medverse.dto.PatientMedicalRecordResponse;
import com.tcs.medverse.service.MedicalProfileUpdateService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/editpatientprofile")
public class MedicalProfileUpdateController {

    private final MedicalProfileUpdateService medicalProfileUpdateService;

    public MedicalProfileUpdateController(MedicalProfileUpdateService medicalProfileUpdateService) {
        this.medicalProfileUpdateService = medicalProfileUpdateService;
    }

    @PostMapping
    public ResponseEntity<ApiResponse<MedicalProfileUpdateResponse>> create(
            Authentication authentication,
            @Valid @RequestBody MedicalProfileUpdateCreateRequest request
    ) {
        MedicalProfileUpdateResponse response = medicalProfileUpdateService.create(authentication, request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Medical profile update created successfully", response));
    }

    @GetMapping("/{updateId}")
    public ResponseEntity<ApiResponse<MedicalProfileUpdateResponse>> getById(
            Authentication authentication,
            @PathVariable Integer updateId
    ) {
        MedicalProfileUpdateResponse response = medicalProfileUpdateService.getById(authentication, updateId);
        return ResponseEntity.ok(ApiResponse.success("Fetched successfully", response));
    }

    @GetMapping("/patient/{patientId}")
    public ResponseEntity<ApiResponse<List<MedicalProfileUpdateResponse>>> getPreviousRecordsForDoctor(
            Authentication authentication,
            @PathVariable String patientId,
            @RequestParam String sessionId
    ) {
        List<MedicalProfileUpdateResponse> response =
                medicalProfileUpdateService.getPreviousRecordsForDoctor(authentication, sessionId, patientId);
        return ResponseEntity.ok(ApiResponse.success("Fetched patient medical records successfully", response));
    }

    @GetMapping("/record/{patientId}")
    public ResponseEntity<ApiResponse<PatientMedicalRecordResponse>> getCompletePatientMedicalRecord(
            Authentication authentication,
            @PathVariable String patientId,
            @RequestParam String sessionId
    ) {
        PatientMedicalRecordResponse response =
                medicalProfileUpdateService.getCompletePatientMedicalRecord(authentication, sessionId, patientId);
        return ResponseEntity.ok(ApiResponse.success("Fetched complete patient medical record successfully", response));
    }

    @GetMapping("/me/record")
    public ResponseEntity<ApiResponse<PatientMedicalRecordResponse>> getMyCompleteMedicalRecord(
            Authentication authentication
    ) {
        PatientMedicalRecordResponse response = medicalProfileUpdateService.getMyCompleteMedicalRecord(authentication);
        return ResponseEntity.ok(ApiResponse.success("Fetched own medical record successfully", response));
    }

    @GetMapping("/session/{sessionId}")
    public ResponseEntity<ApiResponse<List<MedicalProfileUpdateResponse>>> getBySessionId(
            Authentication authentication,
            @PathVariable String sessionId
    ) {
        List<MedicalProfileUpdateResponse> response =
                medicalProfileUpdateService.getBySessionId(authentication, sessionId);
        return ResponseEntity.ok(ApiResponse.success("Fetched session medical updates successfully", response));
    }

    @PutMapping("/{updateId}")
    public ResponseEntity<ApiResponse<MedicalProfileUpdateResponse>> update(
            Authentication authentication,
            @PathVariable Integer updateId,
            @RequestBody MedicalProfileUpdateUpdateRequest request
    ) {
        MedicalProfileUpdateResponse response = medicalProfileUpdateService.update(authentication, updateId, request);
        return ResponseEntity.ok(ApiResponse.success("Medical profile update updated successfully", response));
    }

    @DeleteMapping("/{updateId}")
    public ResponseEntity<ApiResponse<Void>> delete(
            Authentication authentication,
            @PathVariable Integer updateId
    ) {
        medicalProfileUpdateService.delete(authentication, updateId);
        return ResponseEntity.ok(ApiResponse.success("Medical profile update deleted successfully", null));
    }
}
