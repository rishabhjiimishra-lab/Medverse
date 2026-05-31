package com.tcs.medverse.controller;

import com.tcs.medverse.dto.ApiResponse;
import com.tcs.medverse.dto.PatientRequestDTO;
import com.tcs.medverse.dto.PatientResponseDTO;
import com.tcs.medverse.service.PatientService;
import org.springframework.http.ResponseEntity;
import org.springframework.http.MediaType;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping({"/api/v1/patient", "/api/patient"})
public class PatientController {

    private final PatientService service;

    public PatientController(PatientService service) {
        this.service = service;
    }

    @PostMapping("/me")
    public ResponseEntity<ApiResponse<PatientResponseDTO>> createMe(Authentication authentication) {
        return ResponseEntity.ok(ApiResponse.success("Patient profile created successfully", service.createMe(authentication)));
    }

    @GetMapping("/me")
    public ResponseEntity<ApiResponse<PatientResponseDTO>> getMe(Authentication authentication) {
        return ResponseEntity.ok(ApiResponse.success("Patient profile fetched successfully", service.getMe(authentication)));
    }

    @PutMapping("/me")
    public ResponseEntity<ApiResponse<PatientResponseDTO>> updateMe(
            Authentication authentication,
            @RequestBody PatientRequestDTO request
    ) {
        return ResponseEntity.ok(ApiResponse.success("Patient profile updated successfully", service.updateMe(authentication, request)));
    }

    @PostMapping(value = "/me/image", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ApiResponse<PatientResponseDTO>> updateProfileImage(
            Authentication authentication,
            @RequestPart("file") MultipartFile file
    ) {
        return ResponseEntity.ok(ApiResponse.success("Patient profile image updated successfully", service.updateProfileImage(authentication, file)));
    }

    @GetMapping("/{patientId}")
    public ResponseEntity<PatientResponseDTO> getPatient(
            @PathVariable String patientId,
            Authentication authentication
    ) {
        return ResponseEntity.ok(service.getPatientForApprovedDoctor(patientId, authentication));
    }
}
