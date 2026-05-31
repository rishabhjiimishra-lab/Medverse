package com.tcs.medverse.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.tcs.medverse.dto.AuthenticationOfficerProfileDTO;
import com.tcs.medverse.entity.AuthenticationOfficerProfile;
import com.tcs.medverse.repository.AuthenticationOfficerProfileRepository;

import com.tcs.medverse.exception.AuthenticationProfileValidationException;
import com.tcs.medverse.exception.OfficerNotFoundException;



@Service
@Transactional
public class AuthenticationOfficerProfileService {

    private final AuthenticationOfficerProfileRepository repository;

    // ✅ inject repository
    public AuthenticationOfficerProfileService(AuthenticationOfficerProfileRepository repository) {
        this.repository = repository;
    }

    /* ================= GET PROFILE ================= */

    public AuthenticationOfficerProfileDTO getOfficerProfile(String authId)
            throws OfficerNotFoundException {

        AuthenticationOfficerProfile officer = repository.findById(authId)
                .orElseThrow(() -> new OfficerNotFoundException("Officer not found"));

        return new AuthenticationOfficerProfileDTO(
                officer.getAuthId(),
                officer.getName(),
                officer.getEmail(),
                officer.getHospitalName(),
                officer.getSpecialization(),
                officer.getContactNumber(),
                officer.getExperienceYears()
        );
    }

    /* ================= UPDATE PROFILE ================= */

    public void updateOfficerProfile(String authId,
                                     String hospitalName,
                                     String specialization,
                                     String contactNumber,
                                     int experienceYears)
            throws OfficerNotFoundException, AuthenticationProfileValidationException {

        // ✅ fetch from repository
        AuthenticationOfficerProfile officer = repository.findById(authId)
                .orElseThrow(() -> new OfficerNotFoundException("Officer not found"));

        // ✅ validations
        validateTextField(hospitalName, "Hospital name");
        validateTextField(specialization, "Specialization");
        validateContactNumber(contactNumber);
        validateExperienceYears(experienceYears);

        // ✅ update
        officer.setHospitalName(hospitalName.trim());
        officer.setSpecialization(specialization.trim());
        officer.setContactNumber(contactNumber);
        officer.setExperienceYears(experienceYears);

        // ✅ THIS FIXES YOUR ERROR ✅
        repository.save(officer);
    }

    /* ================= VALIDATIONS ================= */

    private void validateTextField(String value, String fieldName)
            throws AuthenticationProfileValidationException {

        if (value == null || value.trim().isEmpty()) {
            throw new AuthenticationProfileValidationException(
                    fieldName + " cannot be null or empty");
        }

        String trimmed = value.trim();
        char prev = 0;

        for (char ch : trimmed.toCharArray()) {
            if (Character.isLetter(ch)) {
                prev = ch;
            } else if (ch == ' ') {
                if (prev == ' ') {
                    throw new AuthenticationProfileValidationException(
                            fieldName + " should not contain consecutive spaces");
                }
                prev = ch;
            } else {
                throw new AuthenticationProfileValidationException(
                        fieldName + " should contain alphabets only");
            }
        }
    }

    private void validateContactNumber(String contactNumber)
            throws AuthenticationProfileValidationException {

        if (contactNumber == null || contactNumber.isEmpty()) {
            throw new AuthenticationProfileValidationException(
                    "Contact number cannot be null or empty");
        }

        if (contactNumber.length() != 10) {
            throw new AuthenticationProfileValidationException(
                    "Contact number must be 10 digits");
        }

        if (contactNumber.charAt(0) < '6' || contactNumber.charAt(0) > '9') {
            throw new AuthenticationProfileValidationException(
                    "Contact number must start with 6–9");
        }

        for (char ch : contactNumber.toCharArray()) {
            if (!Character.isDigit(ch)) {
                throw new AuthenticationProfileValidationException(
                        "Contact number must contain digits only");
            }
        }
    }

    private void validateExperienceYears(int experienceYears)
            throws AuthenticationProfileValidationException {

        if (experienceYears < 0 || experienceYears > 90) {
            throw new AuthenticationProfileValidationException(
                    "Experience must be between 0 and 90");
        }
    }
}