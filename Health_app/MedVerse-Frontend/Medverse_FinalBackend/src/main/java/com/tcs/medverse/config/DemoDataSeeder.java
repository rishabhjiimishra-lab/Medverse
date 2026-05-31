package com.tcs.medverse.config;

import com.tcs.medverse.entity.AccessNotification;
import com.tcs.medverse.entity.AuthenticationOfficerProfile;
import com.tcs.medverse.entity.CaseVerification;
import com.tcs.medverse.entity.Doctor;
import com.tcs.medverse.entity.LearnerEntity;
import com.tcs.medverse.entity.MedicalProfileUpdate;
import com.tcs.medverse.entity.Patient;
import com.tcs.medverse.entity.PatientMedicalProfile;
import com.tcs.medverse.entity.Signup;
import com.tcs.medverse.entity.SubmitNewCaseEntity;
import com.tcs.medverse.enums.AuthStatus;
import com.tcs.medverse.enums.Role;
import com.tcs.medverse.repository.AccessNotificationRepository;
import com.tcs.medverse.repository.AuthenticationOfficerProfileRepository;
import com.tcs.medverse.repository.CaseVerificationRepository;
import com.tcs.medverse.repository.DoctorRepository;
import com.tcs.medverse.repository.LearnerRepository;
import com.tcs.medverse.repository.MedicalProfileUpdateRepository;
import com.tcs.medverse.repository.PatientMedicalProfileRepository;
import com.tcs.medverse.repository.PatientRepository;
import com.tcs.medverse.repository.SignupRepository;
import com.tcs.medverse.repository.SubmitNewCaseRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.LocalDateTime;

@Configuration
@RequiredArgsConstructor
@Profile("!api-test")
@ConditionalOnProperty(name = "medverse.demo-data.enabled", havingValue = "true", matchIfMissing = true)
public class DemoDataSeeder {

    private static final String DEMO_PASSWORD = "Password@123";

    private final SignupRepository signupRepository;
    private final PatientRepository patientRepository;
    private final DoctorRepository doctorRepository;
    private final LearnerRepository learnerRepository;
    private final AuthenticationOfficerProfileRepository officerRepository;
    private final PatientMedicalProfileRepository patientMedicalProfileRepository;
    private final AccessNotificationRepository accessNotificationRepository;
    private final MedicalProfileUpdateRepository medicalProfileUpdateRepository;
    private final SubmitNewCaseRepository submitNewCaseRepository;
    private final CaseVerificationRepository caseVerificationRepository;
    private final PasswordEncoder passwordEncoder;

    @Bean
    CommandLineRunner seedDemoData() {
        return args -> {
            seedSignups();
            seedHealthcareProfiles();
            seedLearningProfiles();
            seedClinicalCases();
            printDemoLogins();
        };
    }

    private void seedSignups() {
        saveSignup("DOC00001", "AUTH_DEMO_DOC", "Dr Asha Mehta", "doctor@medverse.com", Role.DOCTOR);
        saveSignup("PAT00001", "AUTH_DEMO_PAT", "Riya Sharma", "patient@medverse.com", Role.PATIENT);
        saveSignup("LRN00001", "AUTH_DEMO_LRN", "Arjun Rao", "learner@medverse.com", Role.LEARNER);
        saveSignup("OFF00001", "AUTH_DEMO_OFF_CARD", "Nisha Verma", "cardiology.officer@medverse.com", Role.AUTHOFFICER);
        saveSignup("OFF00002", "AUTH_DEMO_OFF_NEURO", "Kabir Sethi", "neurology.officer@medverse.com", Role.AUTHOFFICER);
    }

    private void saveSignup(String userId, String authRefId, String name, String email, Role role) {
        Signup signup = signupRepository.findByUserId(userId).orElseGet(Signup::new);
        signup.setUserId(userId);
        signup.setAuthRefId(authRefId);
        signup.setName(name);
        signup.setEmail(email);
        signup.setPassword(passwordEncoder.encode(DEMO_PASSWORD));
        signup.setRole(role);
        signup.setAuthStatus(AuthStatus.APPROVED);
        signup.setActive(true);
        signupRepository.save(signup);
    }

    private void seedHealthcareProfiles() {
        Doctor doctor = doctorRepository.findById("DOC00001").orElseGet(Doctor::new);
        doctor.setDoctorId("DOC00001");
        doctor.setDesignation("Consultant Cardiologist");
        doctor.setDepartment("Cardiology");
        doctor.setPhoneNumber("9876543210");
        doctor.setYearsOfExperience(12);
        doctor.setHospitalName("MedVerse City Hospital");
        doctorRepository.save(doctor);

        Patient patient = patientRepository.findById("PAT00001").orElseGet(Patient::new);
        patient.setPatientId("PAT00001");
        patient.setName("Riya Sharma");
        patient.setEmail("patient@medverse.com");
        patient.setAge(34);
        patient.setGender("Female");
        patient.setContactNumber("9876501234");
        patient.setAddress("42 Lotus Residency");
        patient.setDistrict("Pune");
        patient.setState("Maharashtra");
        patient.setPincode(411001);
        patient.setHeight(164.0);
        patient.setWeight(61.5);
        patientRepository.save(patient);

        LocalDateTime now = LocalDateTime.now();
        PatientMedicalProfile profile = patientMedicalProfileRepository.findById("PAT00001")
                .orElseGet(PatientMedicalProfile::new);
        profile.setPatientId("PAT00001");
        profile.setBloodGroup("B+");
        profile.setAllergies("Penicillin sensitivity");
        profile.setChronicConditions("Stage 1 hypertension");
        profile.setCurrentMedication("Amlodipine 5mg once daily");
        profile.setMedicalReports("ECG normal sinus rhythm; lipid profile borderline high LDL");
        profile.setLastDisease("Hypertension review");
        profile.setLastFindings("Blood pressure stable with medication adherence");
        profile.setLastUpdatedByDoctorId("DOC00001");
        profile.setLastUpdatedSessionId("SES_DEMO_APPROVED");
        profile.setLastUpdatedAt(now.minusDays(4));
        profile.setCreatedAt(now.minusMonths(2));
        profile.setUpdatedAt(now.minusDays(4));
        patientMedicalProfileRepository.save(profile);

        seedAccess("SES_DEMO_APPROVED", "APPROVED", true, now.minusHours(2), now.plusDays(2),
                "Approved demo access for updating Riya's latest cardiac follow-up.");
        seedAccess("SES_DEMO_PENDING", "PENDING", false, now.minusMinutes(20), now.plusDays(1),
                "Please approve access for a live consent notification test.");

        if (medicalProfileUpdateRepository.findAll().stream()
                .noneMatch(update -> "SES_DEMO_APPROVED".equals(update.getSessionId()))) {
            MedicalProfileUpdate update = new MedicalProfileUpdate();
            update.setSessionId("SES_DEMO_APPROVED");
            update.setPatientId("PAT00001");
            update.setDoctorId("DOC00001");
            update.setBloodGroup("B+");
            update.setAllergies("Penicillin sensitivity");
            update.setChronicConditions("Stage 1 hypertension");
            update.setCurrentMedication("Amlodipine 5mg once daily");
            update.setDisease("Hypertension review");
            update.setMedicalReports("ECG stable; advised sodium reduction and follow-up in 4 weeks");
            update.setFindings("No acute chest pain, BP 128/84, pulse 76");
            update.setDateOfUpdate(now.minusDays(4));
            update.setCreatedAt(now.minusDays(4));
            update.setUpdatedAt(now.minusDays(4));
            medicalProfileUpdateRepository.save(update);
        }
    }

    private void seedAccess(String sessionId, String status, boolean previousRecords, LocalDateTime notifiedAt,
                            LocalDateTime expiresAt, String message) {
        AccessNotification access = accessNotificationRepository.findById(sessionId).orElseGet(AccessNotification::new);
        access.setSessionId(sessionId);
        access.setPatientId("PAT00001");
        access.setDoctorId("DOC00001");
        access.setDoctorName("Dr Asha Mehta");
        access.setAssignedDate(notifiedAt);
        access.setAccessStatus(status);
        access.setConsentId("CONSENT_" + sessionId);
        access.setNotificationType("ACCESS_REQUEST");
        access.setRead(false);
        access.setNotifiedAt(notifiedAt);
        access.setRequestMessage(message);
        access.setRespondedAt("APPROVED".equals(status) ? notifiedAt.plusMinutes(8) : null);
        access.setAccessDurationDays(3);
        access.setExpiresAt(expiresAt);
        access.setReminderCount(0);
        access.setCanViewPreviousRecords(previousRecords);
        access.setAccessEndedAt(null);
        accessNotificationRepository.save(access);
    }

    private void seedLearningProfiles() {
        LearnerEntity learner = learnerRepository.findById("LRN00001").orElseGet(LearnerEntity::new);
        learner.setLearnerId("LRN00001");
        learner.setName("Arjun Rao");
        learner.setEmail("learner@medverse.com");
        learner.setInstitution("MedVerse Medical College");
        learner.setCreatedDate(LocalDateTime.now().minusMonths(1));
        learnerRepository.save(learner);

        saveOfficer("OFF00001", "Nisha Verma", "cardiology.officer@medverse.com", "Cardiology", 9);
        saveOfficer("OFF00002", "Kabir Sethi", "neurology.officer@medverse.com", "Neurology", 7);
    }

    private void saveOfficer(String authId, String name, String email, String specialization, int experience) {
        AuthenticationOfficerProfile officer = officerRepository.findById(authId)
                .orElseGet(AuthenticationOfficerProfile::new);
        officer.setAuthId(authId);
        officer.setName(name);
        officer.setEmail(email);
        officer.setHospitalName("MedVerse Review Board");
        officer.setSpecialization(specialization);
        officer.setContactNumber("9876543211");
        officer.setExperienceYears(experience);
        officerRepository.save(officer);
    }

    private void seedClinicalCases() {
        SubmitNewCaseEntity cardioCase = saveCase(
                "CASE_CARDIO_001",
                "LRN00001",
                "Early stage hypertension with lifestyle risk factors",
                "Patient presents with repeated elevated readings, mild headaches, and family history of cardiac disease.",
                "Cardiology",
                "Hypertension",
                "UNDER_REVIEW"
        );
        saveVerification("VER_CARDIO_001", cardioCase, "OFF00001", "UNDER_REVIEW");

        SubmitNewCaseEntity neuroCase = saveCase(
                "CASE_NEURO_001",
                "LRN00001",
                "Transient migraine aura differential",
                "Case compares migraine aura with early warning signs requiring neurological review.",
                "Neurology",
                "Migraine",
                "UNDER_REVIEW"
        );
        saveVerification("VER_NEURO_001", neuroCase, "OFF00002", "UNDER_REVIEW");
    }

    private SubmitNewCaseEntity saveCase(String caseId, String learnerId, String title, String description,
                                         String department, String disease, String status) {
        SubmitNewCaseEntity submittedCase = submitNewCaseRepository.findById(caseId).orElseGet(SubmitNewCaseEntity::new);
        submittedCase.setCaseId(caseId);
        submittedCase.setLearnerId(learnerId);
        submittedCase.setCaseTitle(title);
        submittedCase.setCaseDescription(description);
        submittedCase.setCaseDepartment(department);
        submittedCase.setCaseDisease(disease);
        submittedCase.setApprovalStatus(status);
        submittedCase.setSubmittedDate("18 May 2026, 09:00 AM");
        return submitNewCaseRepository.save(submittedCase);
    }

    private void saveVerification(String verificationId, SubmitNewCaseEntity submittedCase, String authId, String status) {
        AuthenticationOfficerProfile officer = officerRepository.findById(authId).orElseThrow();
        CaseVerification verification = caseVerificationRepository.findById(verificationId).orElseGet(CaseVerification::new);
        verification.setVerificationId(verificationId);
        verification.setCaseEntity(submittedCase);
        verification.setAuth(officer);
        verification.setApprovalStatus(status);
        verification.setRemarks("Demo case routed to " + officer.getSpecialization() + " review queue");
        caseVerificationRepository.save(verification);
    }

    private void printDemoLogins() {
        System.out.println("[DEMO_LOGINS_READY] password=" + DEMO_PASSWORD);
        System.out.println("[DEMO_LOGIN] doctor DOC00001 / " + DEMO_PASSWORD);
        System.out.println("[DEMO_LOGIN] patient PAT00001 / " + DEMO_PASSWORD);
        System.out.println("[DEMO_LOGIN] learner LRN00001 / " + DEMO_PASSWORD);
        System.out.println("[DEMO_LOGIN] auth officer OFF00001 / " + DEMO_PASSWORD + " (Cardiology)");
        System.out.println("[DEMO_LOGIN] auth officer OFF00002 / " + DEMO_PASSWORD + " (Neurology)");
    }
}
