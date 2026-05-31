package com.tcs.medverse.controller;



import com.tcs.medverse.service.EmergencyLookupService;
import com.tcs.medverse.dto.EmergencyLookupSearchResponseDto;
import com.tcs.medverse.dto.PatientDetailsResponseDto;
import com.tcs.medverse.dto.SearchRequestDto;
import com.tcs.medverse.exception.EmergencyLookupDaoException;
import com.tcs.medverse.exception.InvalidSearchInputException;
import com.tcs.medverse.exception.PatientNotFoundException;
import jakarta.validation.Valid;
import org.springframework.http.*;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/emergency")
@CrossOrigin(origins = "*")
public class EmergencyLookupController {

    private final EmergencyLookupService emergencyLookupService;

    public EmergencyLookupController(EmergencyLookupService emergencyLookupService) {
        this.emergencyLookupService = emergencyLookupService;
    }

    @GetMapping(value = "/health", produces = MediaType.TEXT_PLAIN_VALUE)
    public ResponseEntity<String> health() {
        return ResponseEntity.ok("Emergency Lookup API is running");
    }

    @GetMapping(value = "/patients/search", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<EmergencyLookupSearchResponseDto> searchPatients(
            Authentication authentication,
            @RequestParam("q") String q)
            throws InvalidSearchInputException, PatientNotFoundException, EmergencyLookupDaoException {
        return ResponseEntity.ok(emergencyLookupService.search(authentication, q));
    }

    @PostMapping(
            value = "/patients/search",
            consumes = MediaType.APPLICATION_JSON_VALUE,
            produces = MediaType.APPLICATION_JSON_VALUE
    )
    public ResponseEntity<EmergencyLookupSearchResponseDto> searchPost(
            Authentication authentication,
            @Valid @RequestBody SearchRequestDto request)
            throws InvalidSearchInputException, PatientNotFoundException, EmergencyLookupDaoException {
        return ResponseEntity.ok(emergencyLookupService.search(authentication, request.getQuery()));
    }

    @GetMapping(value = "/patients/{patientId}", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<PatientDetailsResponseDto> getEmergencyDetails(
            Authentication authentication,
            @PathVariable String patientId)
            throws PatientNotFoundException, EmergencyLookupDaoException {
        return ResponseEntity.ok(emergencyLookupService.getPatientDetails(authentication, patientId));
    }

    @GetMapping(value = "/me", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<PatientDetailsResponseDto> getMyEmergencyDetails(Authentication authentication)
            throws PatientNotFoundException, EmergencyLookupDaoException {
        return ResponseEntity.ok(emergencyLookupService.getMyEmergencyDetails(authentication));
    }
}
