package com.tcs.medverse.service;


import com.tcs.medverse.dto.*;
import com.tcs.medverse.exception.*;
import com.tcs.medverse.dto.response.*;
import com.tcs.medverse.dto.request.*;
import com.tcs.medverse.service.*;
import com.tcs.medverse.repository.*;
import com.tcs.medverse.entity.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.security.core.Authentication;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;

@Service
public class MedicalProfileUpdateService {

    private final MedicalProfileUpdateRepository medicalRepository;
    private final PatientMedicalProfileRepository profileRepository;
    private final AccessNotificationRepository accessRepository;
    private final HealthcareSecurityService healthcareSecurityService;

    public MedicalProfileUpdateService(
            MedicalProfileUpdateRepository medicalRepository,
            PatientMedicalProfileRepository profileRepository,
            AccessNotificationRepository accessRepository,
            HealthcareSecurityService healthcareSecurityService
    ) {
        this.medicalRepository = medicalRepository;
        this.profileRepository = profileRepository;
        this.accessRepository = accessRepository;
        this.healthcareSecurityService = healthcareSecurityService;
    }

    @Transactional
    public MedicalProfileUpdateResponse create(Authentication authentication, MedicalProfileUpdateCreateRequest request) {

        Signup doctor = healthcareSecurityService.currentApprovedUser(authentication, com.tcs.medverse.enums.Role.DOCTOR);
        request.setDoctorId(doctor.getUserId());

        validatePatientId(request.getPatientId());
        validateDoctorId(request.getDoctorId());
        validateDisease(request.getDisease());
        validateBloodGroup(request.getBloodGroup());

        AccessNotification access = validateApprovedAccess(
                request.getSessionId(),
                request.getPatientId(),
                request.getDoctorId()
        );

        LocalDateTime now = LocalDateTime.now();

        MedicalProfileUpdate entity = new MedicalProfileUpdate();

        entity.setSessionId(request.getSessionId());
        entity.setPatientId(request.getPatientId());
        entity.setDoctorId(request.getDoctorId());
        entity.setBloodGroup(request.getBloodGroup());
        entity.setAllergies(request.getAllergies());
        entity.setChronicConditions(request.getChronicConditions());
        entity.setCurrentMedication(request.getCurrentMedication());
        entity.setDisease(request.getDisease());
        entity.setMedicalReports(request.getMedicalReports());
        entity.setFindings(request.getFindings());
        entity.setDateOfUpdate(now);
        entity.setCreatedAt(now);
        entity.setUpdatedAt(null);

        MedicalProfileUpdate saved = medicalRepository.save(entity);

        upsertPatientMedicalProfile(request, now);

        endAccessAfterMedicalUpdate(access, request.getDoctorId());

        return mapToMedicalUpdateResponse(saved);
    }

    @Transactional(readOnly = true)
    public MedicalProfileUpdateResponse getById(Authentication authentication, Integer updateId) {

        MedicalProfileUpdate entity = medicalRepository.findById(updateId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Medical profile update not found with updateId: " + updateId
                ));

        assertCanViewMedicalUpdate(authentication, entity);

        return mapToMedicalUpdateResponse(entity);
    }

    @Transactional(readOnly = true)
    public List<MedicalProfileUpdateResponse> getPreviousRecordsForDoctor(
            Authentication authentication,
            String sessionId,
            String patientId
    ) {

        Signup doctor = healthcareSecurityService.currentApprovedUser(authentication, com.tcs.medverse.enums.Role.DOCTOR);
        String doctorId = doctor.getUserId();

        validatePatientId(patientId);
        validateDoctorId(doctorId);

        AccessNotification access = validateApprovedAccess(sessionId, patientId, doctorId);

        if (!Boolean.TRUE.equals(access.getCanViewPreviousRecords())) {
            throw new BadRequestException(
                    "Patient has not granted permission to view previous medical records"
            );
        }

        return medicalRepository.findByPatientIdOrderByDateOfUpdateDesc(patientId)
                .stream()
                .map(this::mapToMedicalUpdateResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public PatientMedicalRecordResponse getCompletePatientMedicalRecord(
            Authentication authentication,
            String sessionId,
            String patientId
    ) {

        Signup doctor = healthcareSecurityService.currentApprovedUser(authentication, com.tcs.medverse.enums.Role.DOCTOR);
        String doctorId = doctor.getUserId();

        validatePatientId(patientId);
        validateDoctorId(doctorId);

        AccessNotification access = validateApprovedAccess(sessionId, patientId, doctorId);

        if (!Boolean.TRUE.equals(access.getCanViewPreviousRecords())) {
            throw new BadRequestException(
                    "Patient has not granted permission to view previous medical records"
            );
        }

        PatientMedicalProfile profile = profileRepository.findById(patientId)
                .orElse(null);

        List<MedicalProfileUpdateResponse> history =
                medicalRepository.findByPatientIdOrderByDateOfUpdateDesc(patientId)
                        .stream()
                        .map(this::mapToMedicalUpdateResponse)
                        .toList();

        PatientMedicalRecordResponse response = new PatientMedicalRecordResponse();
        response.setCurrentProfile(
                profile != null ? mapToPatientProfileResponse(profile) : null
        );
        response.setPreviousRecords(history);

        return response;
    }

    @Transactional(readOnly = true)
    public PatientMedicalRecordResponse getMyCompleteMedicalRecord(Authentication authentication) {

        Signup patient = healthcareSecurityService.currentApprovedUser(authentication, com.tcs.medverse.enums.Role.PATIENT);
        String patientId = patient.getUserId();

        PatientMedicalProfile profile = profileRepository.findById(patientId)
                .orElse(null);

        List<MedicalProfileUpdateResponse> history =
                medicalRepository.findByPatientIdOrderByDateOfUpdateDesc(patientId)
                        .stream()
                        .map(this::mapToMedicalUpdateResponse)
                        .toList();

        PatientMedicalRecordResponse response = new PatientMedicalRecordResponse();
        response.setCurrentProfile(profile != null ? mapToPatientProfileResponse(profile) : null);
        response.setPreviousRecords(history);
        return response;
    }

    @Transactional(readOnly = true)
    public List<MedicalProfileUpdateResponse> getBySessionId(Authentication authentication, String sessionId) {

        AccessNotification access = accessRepository.findById(sessionId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Access notification not found with sessionId: " + sessionId
                ));
        assertAccessParticipant(authentication, access);

        return medicalRepository.findBySessionIdOrderByDateOfUpdateDesc(sessionId)
                .stream()
                .map(this::mapToMedicalUpdateResponse)
                .toList();
    }

    @Transactional
    public MedicalProfileUpdateResponse update(
            Authentication authentication,
            Integer updateId,
            MedicalProfileUpdateUpdateRequest request
    ) {

        MedicalProfileUpdate existing = medicalRepository.findById(updateId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Medical profile update not found with updateId: " + updateId
                ));

        Signup doctor = healthcareSecurityService.currentApprovedUser(authentication, com.tcs.medverse.enums.Role.DOCTOR);

        if (!Objects.equals(existing.getDoctorId(), doctor.getUserId())) {
            throw new BadRequestException("Doctors can only update records they created");
        }

        validateApprovedAccess(
                existing.getSessionId(),
                existing.getPatientId(),
                existing.getDoctorId()
        );

        if (request.getBloodGroup() != null) {
            validateBloodGroup(request.getBloodGroup());
            existing.setBloodGroup(request.getBloodGroup());
        }

        if (request.getAllergies() != null) {
            existing.setAllergies(request.getAllergies());
        }

        if (request.getChronicConditions() != null) {
            existing.setChronicConditions(request.getChronicConditions());
        }

        if (request.getCurrentMedication() != null) {
            existing.setCurrentMedication(request.getCurrentMedication());
        }

        if (request.getDisease() != null) {
            validateDisease(request.getDisease());
            existing.setDisease(request.getDisease());
        }

        if (request.getMedicalReports() != null) {
            existing.setMedicalReports(request.getMedicalReports());
        }

        if (request.getFindings() != null) {
            existing.setFindings(request.getFindings());
        }

        existing.setUpdatedAt(LocalDateTime.now());

        MedicalProfileUpdate updated = medicalRepository.save(existing);

        return mapToMedicalUpdateResponse(updated);
    }

    @Transactional
    public void delete(Authentication authentication, Integer updateId) {

        healthcareSecurityService.currentApprovedUser(authentication, com.tcs.medverse.enums.Role.ADMIN);

        MedicalProfileUpdate existing = medicalRepository.findById(updateId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Medical profile update not found with updateId: " + updateId
                ));

        medicalRepository.delete(existing);
    }

    private void upsertPatientMedicalProfile(
            MedicalProfileUpdateCreateRequest request,
            LocalDateTime now
    ) {

        PatientMedicalProfile profile = profileRepository.findById(request.getPatientId())
                .orElseGet(() -> {
                    PatientMedicalProfile p = new PatientMedicalProfile();
                    p.setPatientId(request.getPatientId());
                    p.setCreatedAt(now);
                    return p;
                });

        if (request.getBloodGroup() != null) {
            validateBloodGroup(request.getBloodGroup());
            profile.setBloodGroup(request.getBloodGroup());
        }

        if (request.getAllergies() != null) {
            profile.setAllergies(request.getAllergies());
        }

        if (request.getChronicConditions() != null) {
            profile.setChronicConditions(request.getChronicConditions());
        }

        if (request.getCurrentMedication() != null) {
            profile.setCurrentMedication(request.getCurrentMedication());
        }

        if (request.getMedicalReports() != null) {
            profile.setMedicalReports(request.getMedicalReports());
        }

        profile.setLastDisease(request.getDisease());
        profile.setLastFindings(request.getFindings());
        profile.setLastUpdatedByDoctorId(request.getDoctorId());
        profile.setLastUpdatedSessionId(request.getSessionId());
        profile.setLastUpdatedAt(now);
        profile.setUpdatedAt(now);

        profileRepository.save(profile);
    }

    private AccessNotification validateApprovedAccess(
            String sessionId,
            String patientId,
            String doctorId
    ) {

        AccessNotification access = accessRepository.findById(sessionId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Access notification not found with sessionId: " + sessionId
                ));

        if (!Objects.equals(access.getPatientId(), patientId)) {
            throw new BadRequestException("Patient ID does not match the access session");
        }

        if (!Objects.equals(access.getDoctorId(), doctorId)) {
            throw new BadRequestException("Doctor ID does not match the access session");
        }

        if (!"APPROVED".equalsIgnoreCase(access.getAccessStatus())) {
            throw new BadRequestException("Access is not approved for this session");
        }

        if (access.getAccessEndedAt() != null || "COMPLETED".equalsIgnoreCase(access.getAccessStatus())) {
            throw new BadRequestException("Access session has already ended");
        }

        if (access.getExpiresAt() != null && access.getExpiresAt().isBefore(LocalDateTime.now())) {
            access.setAccessStatus("EXPIRED");
            accessRepository.save(access);
            throw new BadRequestException("Access session has expired");
        }

        return access;
    }

    private void endAccessAfterMedicalUpdate(AccessNotification access, String doctorId) {

        access.setAccessStatus("COMPLETED");
        access.setAccessEndedAt(LocalDateTime.now());
        access.setEndedBy(doctorId);
        access.setEndReason("Doctor completed current visit update");

        accessRepository.save(access);
    }

    private void assertCanViewMedicalUpdate(Authentication authentication, MedicalProfileUpdate entity) {
        Signup signup = healthcareSecurityService.currentUser(authentication);

        if (signup.getRole() == com.tcs.medverse.enums.Role.PATIENT
                && Objects.equals(signup.getUserId(), entity.getPatientId())) {
            return;
        }

        if (signup.getRole() == com.tcs.medverse.enums.Role.DOCTOR
                && Objects.equals(signup.getUserId(), entity.getDoctorId())) {
            return;
        }

        if (signup.getRole() == com.tcs.medverse.enums.Role.ADMIN) {
            return;
        }

        throw new BadRequestException("Access denied for this medical record");
    }

    private void assertAccessParticipant(Authentication authentication, AccessNotification access) {
        Signup signup = healthcareSecurityService.currentUser(authentication);
        if (signup.getRole() == com.tcs.medverse.enums.Role.ADMIN) {
            return;
        }
        if (signup.getRole() == com.tcs.medverse.enums.Role.PATIENT
                && Objects.equals(signup.getUserId(), access.getPatientId())) {
            return;
        }
        if (signup.getRole() == com.tcs.medverse.enums.Role.DOCTOR
                && Objects.equals(signup.getUserId(), access.getDoctorId())) {
            return;
        }
        throw new BadRequestException("Access denied for this session");
    }

    private void validatePatientId(String value) {
        if (value == null || !value.matches("PAT\\d{5}")) {
            throw new BadRequestException("Patient ID must match PAT + 5 digits");
        }
    }

    private void validateDoctorId(String value) {
        if (value == null || !value.matches("DOC\\d{5}")) {
            throw new BadRequestException("Doctor ID must match DOC + 5 digits");
        }
    }

    private void validateDisease(String disease) {
        if (disease == null || disease.isBlank()) {
            throw new BadRequestException("Disease is required");
        }
    }

    private void validateBloodGroup(String bloodGroup) {

        if (bloodGroup == null || bloodGroup.isBlank()) {
            return;
        }

        if (!(bloodGroup.equals("A+")
                || bloodGroup.equals("A-")
                || bloodGroup.equals("B+")
                || bloodGroup.equals("B-")
                || bloodGroup.equals("AB+")
                || bloodGroup.equals("AB-")
                || bloodGroup.equals("O+")
                || bloodGroup.equals("O-"))) {

            throw new BadRequestException(
                    "Blood group must be one of A+, A-, B+, B-, AB+, AB-, O+, O-"
            );
        }
    }

    private MedicalProfileUpdateResponse mapToMedicalUpdateResponse(MedicalProfileUpdate entity) {

        MedicalProfileUpdateResponse response = new MedicalProfileUpdateResponse();

        response.setUpdateId(entity.getUpdateId());
        response.setSessionId(entity.getSessionId());
        response.setPatientId(entity.getPatientId());
        response.setDoctorId(entity.getDoctorId());
        response.setBloodGroup(entity.getBloodGroup());
        response.setAllergies(entity.getAllergies());
        response.setChronicConditions(entity.getChronicConditions());
        response.setCurrentMedication(entity.getCurrentMedication());
        response.setDisease(entity.getDisease());
        response.setMedicalReports(entity.getMedicalReports());
        response.setFindings(entity.getFindings());
        response.setDateOfUpdate(toString(entity.getDateOfUpdate()));
        response.setCreatedAt(toString(entity.getCreatedAt()));
        response.setUpdatedAt(toString(entity.getUpdatedAt()));

        return response;
    }

    private PatientMedicalProfileResponse mapToPatientProfileResponse(PatientMedicalProfile entity) {

        PatientMedicalProfileResponse response = new PatientMedicalProfileResponse();

        response.setPatientId(entity.getPatientId());
        response.setBloodGroup(entity.getBloodGroup());
        response.setAllergies(entity.getAllergies());
        response.setChronicConditions(entity.getChronicConditions());
        response.setCurrentMedication(entity.getCurrentMedication());
        response.setMedicalReports(entity.getMedicalReports());
        response.setLastDisease(entity.getLastDisease());
        response.setLastFindings(entity.getLastFindings());
        response.setLastUpdatedByDoctorId(entity.getLastUpdatedByDoctorId());
        response.setLastUpdatedSessionId(entity.getLastUpdatedSessionId());
        response.setLastUpdatedAt(toString(entity.getLastUpdatedAt()));
        response.setCreatedAt(toString(entity.getCreatedAt()));
        response.setUpdatedAt(toString(entity.getUpdatedAt()));

        return response;
    }

    private String toString(LocalDateTime value) {
        return value != null ? value.toString() : null;
    }
}
