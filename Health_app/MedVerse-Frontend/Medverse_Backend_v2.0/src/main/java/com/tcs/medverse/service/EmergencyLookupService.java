package com.tcs.medverse.service;


//import com.medverse.emergencylookup.dto.response.*;
//import com.medverse.emergencylookup.entity.EmergencyLookupView;
//import com.medverse.emergencylookup.entity.Patient;
//import com.medverse.emergencylookup.exception.*;
//import com.medverse.emergencylookup.repository.EmergencyLookupViewRepository;
//import com.medverse.emergencylookup.repository.PatientRepository;

import com.tcs.medverse.dto.*;
import com.tcs.medverse.exception.*;
import com.tcs.medverse.dto.response.*;
import com.tcs.medverse.dto.request.*;
import com.tcs.medverse.service.*;
import com.tcs.medverse.repository.*;
import com.tcs.medverse.entity.*;
import org.springframework.dao.DataAccessException;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

@Service
public class EmergencyLookupService {

    private final PatientRepository patientRepository;
    private final EmergencyLookupViewRepository viewRepository;
    private final HealthcareSecurityService healthcareSecurityService;
    private final PatientMedicalProfileRepository patientMedicalProfileRepository;

    private static final String SPECIAL_CHAR_PATTERN = ".*[^a-zA-Z0-9\\s-].*";

    public EmergencyLookupService(PatientRepository patientRepository,
                             EmergencyLookupViewRepository viewRepository,
                             HealthcareSecurityService healthcareSecurityService,
                             PatientMedicalProfileRepository patientMedicalProfileRepository) {
        this.patientRepository = patientRepository;
        this.viewRepository = viewRepository;
        this.healthcareSecurityService = healthcareSecurityService;
        this.patientMedicalProfileRepository = patientMedicalProfileRepository;
    }

    public EmergencyLookupSearchResponseDto search(Authentication authentication, String q)
            throws InvalidSearchInputException, PatientNotFoundException, EmergencyLookupDaoException {

        healthcareSecurityService.currentApprovedUser(authentication, com.tcs.medverse.enums.Role.DOCTOR);
        validateSearchInput(q);
        String trimmed = q.trim();

        try {
            List<Patient> matches = patientRepository.searchPatients(trimmed);

            if (matches == null || matches.isEmpty()) {
                throw new PatientNotFoundException("No patient found for given search input: " + q);
            }

            EmergencyLookupSearchResponseDto resp = new EmergencyLookupSearchResponseDto();

            if (matches.size() > 1) {
                resp.setResultType(EmergencyLookupSearchResponseDto.MULTIPLE);
                resp.setMessage("Multiple patients found. Please select one patient from the list.");

                List<PatientSummaryResponseDto> list = matches.stream()
                        .map(this::toSummaryResponse)
                        .collect(Collectors.toList());

                resp.setPatients(list);
                resp.setPatientDetails(null);
                return resp;
            }

            String patientId = matches.get(0).getPatientId();
            PatientDetailsResponseDto details = getPatientDetailsForSystem(patientId);

            resp.setResultType(EmergencyLookupSearchResponseDto.SINGLE);
            resp.setMessage("Patient found successfully.");
            resp.setPatientDetails(details);
            resp.setPatients(null);
            return resp;

        } catch (DataAccessException ex) {
            throw new EmergencyLookupDaoException("Database error occurred while searching patients.", ex);
        }
    }

    public PatientDetailsResponseDto getPatientDetails(Authentication authentication, String patientId)
            throws PatientNotFoundException, EmergencyLookupDaoException {

        com.tcs.medverse.entity.Signup signup = healthcareSecurityService.currentUser(authentication);

        if (signup.getRole() == com.tcs.medverse.enums.Role.PATIENT) {
            healthcareSecurityService.currentApprovedUser(authentication, com.tcs.medverse.enums.Role.PATIENT);
            if (!signup.getUserId().equals(patientId)) {
                throw new ForbiddenException("Patients can only view their own emergency details");
            }
        } else {
            healthcareSecurityService.currentApprovedUser(authentication, com.tcs.medverse.enums.Role.DOCTOR);
        }

        return getPatientDetailsForSystem(patientId);
    }

    public PatientDetailsResponseDto getMyEmergencyDetails(Authentication authentication)
            throws PatientNotFoundException, EmergencyLookupDaoException {

        com.tcs.medverse.entity.Signup patient =
                healthcareSecurityService.currentApprovedUser(authentication, com.tcs.medverse.enums.Role.PATIENT);
        return getPatientDetailsForSystem(patient.getUserId());
    }

    private PatientDetailsResponseDto getPatientDetailsForSystem(String patientId)
            throws PatientNotFoundException, EmergencyLookupDaoException {

        if (patientId == null || patientId.trim().isEmpty()) {
            throw new PatientNotFoundException("Invalid patient id.");
        }

        try {
            EmergencyLookupView v = viewRepository.findById(patientId.trim()).orElse(null);

            if (v != null) {
                return toDetailsResponse(v);
            }

            Patient patient = patientRepository.findById(patientId.trim())
                    .orElseThrow(() -> new PatientNotFoundException("No patient found with patient id: " + patientId));
            PatientMedicalProfile profile = patientMedicalProfileRepository.findById(patientId.trim()).orElse(null);

            return toDetailsResponse(patient, profile);

        } catch (DataAccessException ex) {
            throw new EmergencyLookupDaoException("Database error occurred while fetching patient details.", ex);
        }
    }

    private PatientSummaryResponseDto toSummaryResponse(Patient p) {
        PatientSummaryResponseDto s = new PatientSummaryResponseDto();
        s.setPatientId(p.getPatientId());
        s.setName(p.getName());
        s.setDistrict(p.getDistrict());
        s.setState(p.getState());
        s.setPincode(p.getPincode());
        return s;
    }

    private PatientDetailsResponseDto toDetailsResponse(EmergencyLookupView v) {
        PatientDetailsResponseDto d = new PatientDetailsResponseDto();
        d.setPatientId(v.getPatientId());
        d.setName(v.getName());
        d.setAge(v.getAge());
        d.setGender(v.getGender());
        d.setBloodGroup(v.getBloodGroup());
        d.setContactNumber(v.getContactNumber());
        d.setAddress(v.getAddress());
        d.setDistrict(v.getDistrict());
        d.setState(v.getState());
        d.setPincode(v.getPincode());
        d.setAllergies(v.getAllergies());
        d.setChronicConditions(v.getChronicConditions());
        d.setCurrentMedication(v.getCurrentMedication());
        return d;
    }

    private PatientDetailsResponseDto toDetailsResponse(Patient p, PatientMedicalProfile profile) {
        PatientDetailsResponseDto d = new PatientDetailsResponseDto();
        d.setPatientId(p.getPatientId());
        d.setName(p.getName());
        d.setAge(p.getAge());
        d.setGender(p.getGender());
        d.setContactNumber(p.getContactNumber());
        d.setAddress(p.getAddress());
        d.setDistrict(p.getDistrict());
        d.setState(p.getState());
        d.setPincode(p.getPincode());
        if (profile != null) {
            d.setBloodGroup(profile.getBloodGroup());
            d.setAllergies(profile.getAllergies());
            d.setChronicConditions(profile.getChronicConditions());
            d.setCurrentMedication(profile.getCurrentMedication());
        }
        return d;
    }

    private void validateSearchInput(String input) throws InvalidSearchInputException {
        if (input == null || input.trim().isEmpty()) {
            throw new InvalidSearchInputException("Search input cannot be empty.");
        }

        String trimmed = input.trim();
        boolean isNumeric = trimmed.matches("\\d+");

        if (!isNumeric && trimmed.length() < 2) {
            throw new InvalidSearchInputException("Search input should contain at least 2 characters.");
        }

        if (trimmed.length() > 100) {
            throw new InvalidSearchInputException("Search input should not exceed 100 characters.");
        }

        char first = trimmed.charAt(0);
        if (!Character.isLetterOrDigit(first)) {
            throw new InvalidSearchInputException("Search cannot start with special characters");
        }

        if (trimmed.matches(SPECIAL_CHAR_PATTERN)) {
            throw new InvalidSearchInputException("Special Characters Not Allowed");
        }
    }
}
