package com.tcs.medverse.controller;

import com.tcs.medverse.service.DoctorProfileService;
import com.tcs.medverse.dto.ApiResponse;
import com.tcs.medverse.dto.DoctorProfileDto;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/doctorprofile")
@Validated
public class DoctorProfileController {

    private final DoctorProfileService doctorProfileService;

    public DoctorProfileController(DoctorProfileService doctorProfileService) {
        this.doctorProfileService = doctorProfileService;
    }

    // Create doctor profile after signup
    @PostMapping
    public ResponseEntity<ApiResponse<DoctorProfileDto>> create(
            Authentication authentication
    ) {

        DoctorProfileDto response = doctorProfileService.create(authentication);

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Doctor profile created successfully", response));
    }

    // Get doctor profile by doctorId
    @GetMapping("/me")
    public ResponseEntity<ApiResponse<DoctorProfileDto>> getByDoctorId(
            Authentication authentication
    ) {

        DoctorProfileDto response = doctorProfileService.getMe(authentication);

        return ResponseEntity.ok(
                ApiResponse.success("Doctor profile fetched successfully", response)
        );
    }

    // Update doctor profile
    @PutMapping("/me")
    public ResponseEntity<ApiResponse<DoctorProfileDto>> update(
            Authentication authentication,
            @Valid @RequestBody DoctorProfileDto request
    ) {

        DoctorProfileDto response = doctorProfileService.update(authentication, request);

        return ResponseEntity.ok(
                ApiResponse.success("Doctor profile updated successfully", response)
        );
    }

    @Deprecated
    @PostMapping("/{doctorId}")
    public ResponseEntity<ApiResponse<DoctorProfileDto>> createLegacy(
            @PathVariable String doctorId,
            Authentication authentication
    ) {
        return create(authentication);
    }

    @Deprecated
    @GetMapping("/{doctorId}")
    public ResponseEntity<ApiResponse<DoctorProfileDto>> getLegacy(
            @PathVariable String doctorId,
            Authentication authentication
    ) {
        return getByDoctorId(authentication);
    }

    @Deprecated
    @PutMapping("/{doctorId}")
    public ResponseEntity<ApiResponse<DoctorProfileDto>> updateLegacy(
            @PathVariable String doctorId,
            @Valid @RequestBody DoctorProfileDto request,
            Authentication authentication
    ) {
        return update(authentication, request);
    }
}
