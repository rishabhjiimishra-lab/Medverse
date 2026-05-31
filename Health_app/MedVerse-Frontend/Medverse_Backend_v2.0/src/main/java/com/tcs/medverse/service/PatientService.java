package com.tcs.medverse.service;

import com.tcs.medverse.dto.PatientRequestDTO;
import com.tcs.medverse.dto.PatientResponseDTO;
import com.tcs.medverse.entity.Patient;
import com.tcs.medverse.entity.Signup;
import com.tcs.medverse.enums.Role;
import com.tcs.medverse.exception.BadRequestException;
import com.tcs.medverse.exception.ResourceNotFoundException;
import com.tcs.medverse.repository.AccessNotificationRepository;
import com.tcs.medverse.repository.PatientRepository;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PatientService {

    private final PatientRepository patientRepo;
    private final AccessNotificationRepository accessRepo;
    private final HealthcareSecurityService healthcareSecurityService;
    private final ProfileImageService profileImageService;

    public PatientService(PatientRepository patientRepo,
                          AccessNotificationRepository accessRepo,
                          HealthcareSecurityService healthcareSecurityService,
                          ProfileImageService profileImageService) {
        this.patientRepo = patientRepo;
        this.accessRepo = accessRepo;
        this.healthcareSecurityService = healthcareSecurityService;
        this.profileImageService = profileImageService;
    }

    @Transactional
    public PatientResponseDTO createMe(Authentication authentication) {
        Signup signup = healthcareSecurityService.currentApprovedUser(authentication, Role.PATIENT);
        if (patientRepo.existsById(signup.getUserId())) {
            throw new BadRequestException("Patient profile already exists");
        }

        Patient patient = new Patient();
        patient.setPatientId(signup.getUserId());
        patient.setEmail(signup.getEmail());
        patient.setName(signup.getName());

        return toResponse(patientRepo.save(patient));
    }

    @Transactional
    public PatientResponseDTO updateProfileImage(Authentication authentication, org.springframework.web.multipart.MultipartFile file) {
        Signup signup = healthcareSecurityService.currentApprovedUser(authentication, Role.PATIENT);
        Patient patient = findPatient(signup.getUserId());
        patient.setProfileImage(profileImageService.toDataUrl(file));
        return toResponse(patientRepo.save(patient));
    }

    @Transactional(readOnly = true)
    public PatientResponseDTO getMe(Authentication authentication) {
        Signup signup = healthcareSecurityService.currentApprovedUser(authentication, Role.PATIENT);
        return toResponse(findPatient(signup.getUserId()));
    }

    @Transactional
    public PatientResponseDTO updateMe(Authentication authentication, PatientRequestDTO request) {
        Signup signup = healthcareSecurityService.currentApprovedUser(authentication, Role.PATIENT);
        Patient patient = findPatient(signup.getUserId());

        if (request.getPatientId() != null
                || request.getEmail() != null
                || request.getName() != null) {
            throw new BadRequestException("patientId, email and name cannot be updated");
        }

        patient.setEmail(signup.getEmail());
        patient.setName(signup.getName());
        patient.setAge(request.getAge());
        patient.setGender(request.getGender());
        patient.setContactNumber(request.getContactNumber());
        patient.setAddress(request.getAddress());
        patient.setState(request.getState());
        patient.setDistrict(request.getDistrict());
        patient.setPincode(request.getPincode());
        patient.setHeight(request.getHeight());
        patient.setWeight(request.getWeight());
        patient.setProfileImage(request.getProfileImage());

        return toResponse(patientRepo.save(patient));
    }

    @Transactional(readOnly = true)
    public PatientResponseDTO getPatientForApprovedDoctor(String patientId, Authentication authentication) {
        Signup doctor = healthcareSecurityService.currentApprovedUser(authentication, Role.DOCTOR);

        boolean hasAccess = accessRepo.findFirstByPatientIdAndDoctorIdAndAccessStatusAndAccessEndedAtIsNull(
                patientId, doctor.getUserId(), "APPROVED"
        ).isPresent();

        if (!hasAccess) {
            throw new BadRequestException("Access denied for this patient");
        }

        return toResponse(findPatient(patientId));
    }

    private Patient findPatient(String patientId) {
        return patientRepo.findById(patientId)
                .orElseThrow(() -> new ResourceNotFoundException("Patient not found with patientId: " + patientId));
    }

    private PatientResponseDTO toResponse(Patient patient) {
        PatientResponseDTO res = new PatientResponseDTO();
        res.setPatientId(patient.getPatientId());
        res.setName(patient.getName());
        res.setAge(patient.getAge());
        res.setGender(patient.getGender());
        res.setContactNumber(patient.getContactNumber());
        res.setAddress(patient.getAddress());
        res.setState(patient.getState());
        res.setDistrict(patient.getDistrict());
        res.setPincode(patient.getPincode());
        res.setHeight(patient.getHeight());
        res.setWeight(patient.getWeight());
        res.setProfileImage(patient.getProfileImage());
        return res;
    }
}
