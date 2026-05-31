package com.tcs.medverse.service;

import com.tcs.medverse.entity.*;
import com.tcs.medverse.dto.*;
import com.tcs.medverse.repository.*;
import com.tcs.medverse.exception.*;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class AdminService {

    private final ProfileRepository profileRepository;
    private final AlertRepository alertRepository;
    private final AdminRepository adminRepository;
    private final SignupRepository signupRepository;
    private final DoctorRepository doctorRepository;
    private final PatientRepository patientRepository;
    private final SupportTicketService supportTicketService;

    /* ================= DASHBOARD ================= */

    public DashboardStatsDto getDashboardStats() {

        long totalProfiles = profileRepository.count();
        long pendingProfiles = profileRepository.countByStatus("PENDING");
        long approvedProfiles = profileRepository.countByStatus("APPROVED");
        long alerts = alertRepository.count();

        return new DashboardStatsDto(
                totalProfiles,
                approvedProfiles,
                0,
                alerts,
                0,
                100.0,
                pendingProfiles,
                supportTicketService.countOpenTickets()
        );
    }

    public List<SupportTicketResponse> getSupportTickets(String status) {
        return supportTicketService.getTickets(status);
    }

    /* ================= PROFILE ================= */

    public List<ProfileApprovalDto> getAllProfiles(String status) {

        List<Profile> list = "all".equalsIgnoreCase(status)
                ? profileRepository.findAll()
                : profileRepository.findByStatus(status.toUpperCase());

        return list.stream()
                .map(this::mapToProfileApprovalDto)
                .collect(Collectors.toList());
    }

    public ProfileDetailDto getProfileDetails(Integer userId) {

        Profile p = profileRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Profile not found"));

        return mapToProfileDetailDto(p);
    }

    public String approveProfile(Integer userId) {

        Profile p = profileRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Profile not found"));

        if ("APPROVED".equalsIgnoreCase(p.getStatus())) {
            return "Profile already approved";
        }

        p.setStatus("APPROVED");
        profileRepository.save(p);

        return "✅ Profile approved successfully";
    }

    public String rejectProfile(Integer userId, String reason) {

        Profile p = profileRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Profile not found"));

        if ("REJECTED".equalsIgnoreCase(p.getStatus())) {
            return "Profile already rejected";
        }

        p.setStatus("REJECTED");
        profileRepository.save(p);

        return "❌ Profile rejected: " + (reason != null ? reason : "No reason provided");
    }

    /* ================= SIGNUP USERS ================= */

    public List<AdminUserResponse> getSignupUsers(String status) {
        List<Signup> users = signupRepository.findAll();
        if (status != null && !"all".equalsIgnoreCase(status)) {
            users = users.stream()
                    .filter(user -> user.getAuthStatus() != null
                            && user.getAuthStatus().name().equalsIgnoreCase(status))
                    .collect(Collectors.toList());
        }
        return users.stream()
                .map(this::mapToAdminUserResponse)
                .collect(Collectors.toList());
    }

    public AdminUserResponse getSignupUser(String userId) {
        Signup signup = signupRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Signup user not found"));
        return mapToAdminUserResponse(signup);
    }

    public String approveSignupUser(String userId) {
        Signup signup = signupRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Signup user not found"));
        signup.setAuthStatus(com.tcs.medverse.enums.AuthStatus.APPROVED);
        signupRepository.save(signup);
        createHealthcareProfileIfRequired(signup);
        return "Signup user approved successfully";
    }

    public String rejectSignupUser(String userId, String reason) {
        Signup signup = signupRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Signup user not found"));
        signup.setAuthStatus(com.tcs.medverse.enums.AuthStatus.REJECTED);
        signupRepository.save(signup);
        return "Signup user rejected" + (reason != null && !reason.isBlank() ? ": " + reason : "");
    }

    /* ================= ALERT ================= */

    public List<AlertDto> getAlerts(String status) {

        List<Alert> list = "all".equalsIgnoreCase(status)
                ? alertRepository.findAll()
                : alertRepository.findByStatus(status.toUpperCase());

        return list.stream()
                .map(this::mapToAlertDto)
                .collect(Collectors.toList());
    }

    public String resolveAlert(Long id) {

        Alert a = alertRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Alert not found"));

        a.setStatus("RESOLVED");
        alertRepository.save(a);

        return "✅ Alert resolved";
    }

    public String deleteAlert(Long id) {

        if (!alertRepository.existsById(id)) {
            throw new ResourceNotFoundException("Alert not found");
        }

        alertRepository.deleteById(id);
        return "🗑️ Alert deleted";
    }

    /* ================= MAPPERS ================= */

    private ProfileApprovalDto mapToProfileApprovalDto(Profile p) {

        ProfileApprovalDto dto = new ProfileApprovalDto();
        dto.setUserId(p.getUserId());
        dto.setName(p.getName());
        dto.setId("ID-" + p.getUserId());
        dto.setRole(p.getRoleType());
        dto.setStatus(p.getStatus());
        dto.setSubmittedAt(p.getSubmittedAt());

        return dto;
    }

    private ProfileDetailDto mapToProfileDetailDto(Profile p) {

        ProfileDetailDto dto = new ProfileDetailDto();
        dto.setUserId(p.getUserId());
        dto.setName(p.getName());
        dto.setEmail(p.getEmail());
        dto.setRole(p.getRoleType());
        dto.setStatus(p.getStatus());
        dto.setDocumentUrl(p.getDocument());
        dto.setSubmittedAt(
                p.getSubmittedAt() != null ? p.getSubmittedAt().toString() : ""
        );

        return dto;
    }

    private AdminUserResponse mapToAdminUserResponse(Signup signup) {
        return new AdminUserResponse(
                signup.getId(),
                signup.getUserId(),
                signup.getAuthRefId(),
                signup.getName(),
                signup.getEmail(),
                signup.getRole(),
                signup.getAuthStatus(),
                signup.isActive(),
                signup.getCreatedAt(),
                signup.getUpdatedAt()
        );
    }

    private void createHealthcareProfileIfRequired(Signup signup) {
        if (signup.getRole() == com.tcs.medverse.enums.Role.DOCTOR
                && !doctorRepository.existsById(signup.getUserId())) {
            Doctor doctor = new Doctor();
            doctor.setDoctorId(signup.getUserId());
            doctorRepository.save(doctor);
            return;
        }

        if (signup.getRole() == com.tcs.medverse.enums.Role.PATIENT
                && !patientRepository.existsById(signup.getUserId())) {
            Patient patient = new Patient();
            patient.setPatientId(signup.getUserId());
            patient.setEmail(signup.getEmail());
            patient.setName(signup.getName());
            patientRepository.save(patient);
        }
    }

    private AlertDto mapToAlertDto(Alert a) {

        AlertDto dto = new AlertDto();
        dto.setId(a.getAlertId());
        dto.setType(a.getType());
        dto.setSeverity(a.getSeverity());
        dto.setDate(a.getDate());
        dto.setStatus(a.getStatus());
        dto.setMessage(a.getMessage());

        return dto;
    }
}
