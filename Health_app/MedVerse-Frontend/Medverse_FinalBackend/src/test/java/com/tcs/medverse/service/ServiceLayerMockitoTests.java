package com.tcs.medverse.service;

import com.tcs.medverse.dto.PatientRequestDTO;
import com.tcs.medverse.dto.AccessNotificationCreateRequest;
import com.tcs.medverse.dto.AccessNotificationDecisionRequest;
import com.tcs.medverse.dto.MedicalProfileUpdateCreateRequest;
import com.tcs.medverse.dto.request.DeviceRegisterRequest;
import com.tcs.medverse.dto.request.LoginRequest;
import com.tcs.medverse.dto.request.LearnerProfileUpdateRequest;
import com.tcs.medverse.entity.AccessNotification;
import com.tcs.medverse.entity.AuthenticationOfficerProfile;
import com.tcs.medverse.entity.DeviceInfoEntity;
import com.tcs.medverse.entity.LearnerEntity;
import com.tcs.medverse.entity.MedicalProfileUpdate;
import com.tcs.medverse.entity.Patient;
import com.tcs.medverse.entity.PatientMedicalProfile;
import com.tcs.medverse.entity.Signup;
import com.tcs.medverse.enums.AuthStatus;
import com.tcs.medverse.enums.Role;
import com.tcs.medverse.exception.AuthenticationProfileValidationException;
import com.tcs.medverse.exception.BadRequestException;
import com.tcs.medverse.exception.DeviceLimitExceededException;
import com.tcs.medverse.exception.ForbiddenException;
import com.tcs.medverse.exception.ResourceNotFoundException;
import com.tcs.medverse.exception.UnauthorizedException;
import com.tcs.medverse.repository.AccessNotificationRepository;
import com.tcs.medverse.repository.AuthTokenRepository;
import com.tcs.medverse.repository.AuthenticationOfficerProfileRepository;
import com.tcs.medverse.repository.BookmarkRepository;
import com.tcs.medverse.repository.DeviceInfoRepository;
import com.tcs.medverse.repository.DoctorRepository;
import com.tcs.medverse.repository.LearnerRepository;
import com.tcs.medverse.repository.LoginRepository;
import com.tcs.medverse.repository.MedicalProfileUpdateRepository;
import com.tcs.medverse.repository.PatientMedicalProfileRepository;
import com.tcs.medverse.repository.PatientRepository;
import com.tcs.medverse.repository.SignupRepository;
import com.tcs.medverse.repository.SubmitNewCaseRepository;
import com.tcs.medverse.security.JwtService;
import com.tcs.medverse.util.RateLimiterService;
import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestFactory;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.function.Executable;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.web.multipart.MultipartFile;

import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ServiceLayerMockitoTests {

    @Test
    void patientProfileImageUploadPersistsValidatedDataUrl() {
        PatientRepository patientRepository = mock(PatientRepository.class);
        AccessNotificationRepository accessRepository = mock(AccessNotificationRepository.class);
        SignupRepository signupRepository = mock(SignupRepository.class);
        ProfileImageService imageService = new ProfileImageService();
        HealthcareSecurityService securityService = new HealthcareSecurityService(signupRepository);
        PatientService patientService = new PatientService(patientRepository, accessRepository, securityService, imageService);

        Signup patientSignup = signup("AUTH_PAT", "PAT12345", Role.PATIENT, AuthStatus.APPROVED);
        Patient patient = patient("PAT12345");
        MultipartFile image = new MockMultipartFile("file", "avatar.png", "image/png", "hello".getBytes(StandardCharsets.UTF_8));

        when(signupRepository.findByAuthRefId("AUTH_PAT")).thenReturn(Optional.of(patientSignup));
        when(patientRepository.findById("PAT12345")).thenReturn(Optional.of(patient));
        when(patientRepository.save(any(Patient.class))).thenAnswer(invocation -> invocation.getArgument(0));

        var response = patientService.updateProfileImage(authentication("AUTH_PAT", Role.PATIENT), image);

        assertEquals("PAT12345", response.getPatientId());
        assertTrue(response.getProfileImage().startsWith("data:image/png;base64,"));
        verify(patientRepository).save(patient);
    }

    @Test
    void deviceRegistrationRejectsFourthDeviceForSameUser() {
        DeviceInfoRepository repository = mock(DeviceInfoRepository.class);
        DeviceService service = new DeviceService(repository);
        Signup signup = signup("AUTH_DOC", "DOC12345", Role.DOCTOR, AuthStatus.APPROVED);
        signup.setId("signup-id");

        when(repository.countByAuth_Id("signup-id")).thenReturn(3L);
        when(repository.findByDeviceId("device-4")).thenReturn(Optional.empty());

        assertThrows(DeviceLimitExceededException.class,
                () -> service.registerWithAuth(deviceRequest("device-4"), signup));
        verify(repository, never()).save(any());
    }

    @Test
    void learnerProfileUpdateOnlyChangesEditableFields() {
        LearnerContextService contextService = mock(LearnerContextService.class);
        LearnerRepository learnerRepository = mock(LearnerRepository.class);
        SubmitNewCaseRepository submitRepository = mock(SubmitNewCaseRepository.class);
        BookmarkRepository bookmarkRepository = mock(BookmarkRepository.class);
        LearnerProfileServiceImpl service = new LearnerProfileServiceImpl(
                contextService, learnerRepository, submitRepository, bookmarkRepository
        );
        LearnerEntity learner = new LearnerEntity();
        learner.setLearnerId("LRN12345");
        learner.setName("Old Name");
        learner.setEmail("learner@example.com");
        learner.setInstitution("Old College");

        when(contextService.getOrCreateLearnerForAuth("AUTH_LRN")).thenReturn(learner);
        when(learnerRepository.save(any(LearnerEntity.class))).thenAnswer(invocation -> invocation.getArgument(0));

        var response = service.updateMyProfile("AUTH_LRN", new LearnerProfileUpdateRequest("New Name", "New College"));

        assertEquals("New Name", response.name());
        assertEquals("New College", response.institution());
        assertEquals("learner@example.com", response.email());
    }

    @TestFactory
    Stream<DynamicTest> profileImageValidationMatrix() {
        ProfileImageService service = new ProfileImageService();
        List<MultipartFile> invalidFiles = new ArrayList<>();
        invalidFiles.add(null);
        invalidFiles.add(new MockMultipartFile("file", "empty.png", "image/png", new byte[0]));
        invalidFiles.add(new MockMultipartFile("file", "avatar.gif", "image/gif", "x".getBytes(StandardCharsets.UTF_8)));
        invalidFiles.add(new MockMultipartFile("file", "avatar.txt", "text/plain", "x".getBytes(StandardCharsets.UTF_8)));
        invalidFiles.add(new MockMultipartFile("file", "avatar.bin", null, "x".getBytes(StandardCharsets.UTF_8)));
        invalidFiles.add(new MockMultipartFile("file", "large.png", "image/png", new byte[(2 * 1024 * 1024) + 1]));

        return IntStream.range(0, 180).mapToObj(index -> DynamicTest.dynamicTest(
                "profile image validation rejects invalid file variant " + index,
                () -> assertThrows(BadRequestException.class, () -> service.toDataUrl(invalidFiles.get(index % invalidFiles.size())))
        ));
    }

    @TestFactory
    Stream<DynamicTest> authenticationOfficerValidationMatrix() {
        AuthenticationOfficerProfileRepository repository = mock(AuthenticationOfficerProfileRepository.class);
        AuthenticationOfficerProfileService service = new AuthenticationOfficerProfileService(repository);
        AuthenticationOfficerProfile officer = new AuthenticationOfficerProfile(
                "AOF12345", "officer@example.com", "Officer Name", "City Hospital", "Cardiology", "9876543210", 5
        );
        when(repository.findById("AOF12345")).thenReturn(Optional.of(officer));

        List<Executable> invalidCalls = List.of(
                () -> service.updateOfficerProfile("AOF12345", "", "Cardiology", "9876543210", 5),
                () -> service.updateOfficerProfile("AOF12345", "City  Hospital", "Cardiology", "9876543210", 5),
                () -> service.updateOfficerProfile("AOF12345", "City1", "Cardiology", "9876543210", 5),
                () -> service.updateOfficerProfile("AOF12345", "City Hospital", "", "9876543210", 5),
                () -> service.updateOfficerProfile("AOF12345", "City Hospital", "Cardiology", "1234567890", 5),
                () -> service.updateOfficerProfile("AOF12345", "City Hospital", "Cardiology", "98765A3210", 5),
                () -> service.updateOfficerProfile("AOF12345", "City Hospital", "Cardiology", "987654321", 5),
                () -> service.updateOfficerProfile("AOF12345", "City Hospital", "Cardiology", "9876543210", -1),
                () -> service.updateOfficerProfile("AOF12345", "City Hospital", "Cardiology", "9876543210", 91)
        );

        return IntStream.range(0, 180).mapToObj(index -> DynamicTest.dynamicTest(
                "auth officer validation rejects invalid profile variant " + index,
                () -> assertThrows(AuthenticationProfileValidationException.class, invalidCalls.get(index % invalidCalls.size()))
        ));
    }

    @TestFactory
    Stream<DynamicTest> healthcareSecurityAuthorizationMatrix() {
        SignupRepository repository = mock(SignupRepository.class);
        HealthcareSecurityService service = new HealthcareSecurityService(repository);

        Signup pendingDoctor = signup("AUTH_PENDING_DOC", "DOC12345", Role.DOCTOR, AuthStatus.PENDING);
        Signup approvedPatient = signup("AUTH_PATIENT", "PAT12345", Role.PATIENT, AuthStatus.APPROVED);
        when(repository.findByAuthRefId("AUTH_PENDING_DOC")).thenReturn(Optional.of(pendingDoctor));
        when(repository.findByAuthRefId("AUTH_PATIENT")).thenReturn(Optional.of(approvedPatient));
        when(repository.findByAuthRefId("AUTH_MISSING")).thenReturn(Optional.empty());

        List<Runnable> invalidCalls = List.of(
                () -> service.currentApprovedUser(null, Role.DOCTOR),
                () -> service.currentApprovedUser(authentication("AUTH_MISSING", Role.DOCTOR), Role.DOCTOR),
                () -> service.currentApprovedUser(authentication("AUTH_PENDING_DOC", Role.DOCTOR), Role.DOCTOR),
                () -> service.currentApprovedUser(authentication("AUTH_PATIENT", Role.PATIENT), Role.DOCTOR)
        );

        return IntStream.range(0, 120).mapToObj(index -> DynamicTest.dynamicTest(
                "healthcare security rejects invalid actor variant " + index,
                () -> {
                    Runnable call = invalidCalls.get(index % invalidCalls.size());
                    if (index % invalidCalls.size() == 0) {
                        assertThrows(UnauthorizedException.class, call::run);
                    } else if (index % invalidCalls.size() == 1) {
                        assertThrows(ResourceNotFoundException.class, call::run);
                    } else {
                        assertThrows(ForbiddenException.class, call::run);
                    }
                }
        ));
    }

    @TestFactory
    Stream<DynamicTest> patientProfileUpdateMatrix() {
        PatientRepository patientRepository = mock(PatientRepository.class);
        AccessNotificationRepository accessRepository = mock(AccessNotificationRepository.class);
        SignupRepository signupRepository = mock(SignupRepository.class);
        PatientService service = new PatientService(
                patientRepository, accessRepository, new HealthcareSecurityService(signupRepository), new ProfileImageService()
        );
        Signup patientSignup = signup("AUTH_PAT", "PAT12345", Role.PATIENT, AuthStatus.APPROVED);
        when(signupRepository.findByAuthRefId("AUTH_PAT")).thenReturn(Optional.of(patientSignup));
        when(patientRepository.findById("PAT12345")).thenAnswer(invocation -> Optional.of(patient("PAT12345")));
        when(patientRepository.save(any(Patient.class))).thenAnswer(invocation -> invocation.getArgument(0));

        return IntStream.range(0, 80).mapToObj(index -> DynamicTest.dynamicTest(
                "patient profile update maps editable fields " + index,
                () -> {
                    PatientRequestDTO request = new PatientRequestDTO();
                    request.setAge(18 + (index % 70));
                    request.setGender(index % 2 == 0 ? "MALE" : "FEMALE");
                    request.setContactNumber("99999999" + String.format("%02d", index % 100));
                    request.setAddress("Address " + index);
                    request.setState("State");
                    request.setDistrict("District");
                    request.setPincode(560000 + index);
                    request.setHeight(150.0 + index);
                    request.setWeight(50.0 + index);
                    request.setProfileImage("profile-" + index + ".png");

                    var response = service.updateMe(authentication("AUTH_PAT", Role.PATIENT), request);

                    assertEquals(request.getAge(), response.getAge());
                    assertEquals(request.getGender(), response.getGender());
                    assertEquals(request.getProfileImage(), response.getProfileImage());
                }
        ));
    }

    @Test
    void validProfileImagesReturnDataUrlForSupportedTypes() {
        ProfileImageService service = new ProfileImageService();
        List<String> contentTypes = List.of("image/png", "image/jpeg", "image/webp");

        for (String contentType : contentTypes) {
            String dataUrl = service.toDataUrl(new MockMultipartFile(
                    "file", "avatar", contentType, "image-content".getBytes(StandardCharsets.UTF_8)
            ));
            assertTrue(dataUrl.startsWith("data:" + contentType + ";base64,"));
        }
    }

    @Test
    void deviceRegistrationReturnsExistingDeviceForSameUser() {
        DeviceInfoRepository repository = mock(DeviceInfoRepository.class);
        DeviceService service = new DeviceService(repository);
        Signup signup = signup("AUTH_PAT", "PAT12345", Role.PATIENT, AuthStatus.APPROVED);
        signup.setId("signup-id");
        DeviceInfoEntity existing = new DeviceInfoEntity();
        existing.setDeviceId("device-1");
        existing.setDeviceRefId("DEVICE_EXISTING");
        existing.setAuth(signup);

        when(repository.countByAuth_Id("signup-id")).thenReturn(1L);
        when(repository.findByDeviceId("device-1")).thenReturn(Optional.of(existing));

        var response = service.registerWithAuth(deviceRequest("device-1"), signup);

        assertEquals("DEVICE_EXISTING", response.deviceRefId());
        verify(repository, never()).save(existing);
    }

    @Test
    void authenticationOfficerProfileMapsEntityToDto() {
        AuthenticationOfficerProfileRepository repository = mock(AuthenticationOfficerProfileRepository.class);
        AuthenticationOfficerProfileService service = new AuthenticationOfficerProfileService(repository);
        when(repository.findById("AOF12345")).thenReturn(Optional.of(new AuthenticationOfficerProfile(
                "AOF12345", "officer@example.com", "Officer Name", "City Hospital", "Cardiology", "9876543210", 5
        )));

        var dto = service.getOfficerProfile("AOF12345");

        assertEquals("AOF12345", dto.getAuthId());
        assertEquals("Officer Name", dto.getName());
        assertEquals("City Hospital", dto.getHospitalName());
    }

    @Test
    void learnerStatsAggregatesRepositoryCounts() {
        LearnerContextService contextService = mock(LearnerContextService.class);
        LearnerRepository learnerRepository = mock(LearnerRepository.class);
        SubmitNewCaseRepository submitRepository = mock(SubmitNewCaseRepository.class);
        BookmarkRepository bookmarkRepository = mock(BookmarkRepository.class);
        LearnerProfileServiceImpl service = new LearnerProfileServiceImpl(
                contextService, learnerRepository, submitRepository, bookmarkRepository
        );
        LearnerEntity learner = new LearnerEntity();
        learner.setLearnerId("LRN12345");

        when(contextService.getOrCreateLearnerForAuth("AUTH_LRN")).thenReturn(learner);
        when(bookmarkRepository.countByLearnerId("LRN12345")).thenReturn(3L);
        when(submitRepository.countByLearnerId("LRN12345")).thenReturn(5L);
        when(submitRepository.countByLearnerIdAndApprovalStatusIgnoreCase("LRN12345", "APPROVED")).thenReturn(2L);
        when(submitRepository.countByLearnerIdAndApprovalStatusIgnoreCase("LRN12345", "UNDER_REVIEW")).thenReturn(1L);
        when(submitRepository.countByLearnerIdAndApprovalStatusIgnoreCase("LRN12345", "REJECTED")).thenReturn(2L);

        var stats = service.getMyStats("AUTH_LRN");

        assertEquals(3L, stats.bookmarksCount());
        assertEquals(5L, stats.submissionsCount());
        assertEquals(2L, stats.approvedSubmissions());
        assertEquals(1L, stats.pendingSubmissions());
        assertEquals(2L, stats.rejectedSubmissions());
    }

    @Test
    void rejectedSignupCannotReceiveWorkspaceToken() {
        SignupRepository signupRepository = mock(SignupRepository.class);
        DeviceInfoRepository deviceRepository = mock(DeviceInfoRepository.class);
        AuthTokenRepository authTokenRepository = mock(AuthTokenRepository.class);
        LoginRepository loginRepository = mock(LoginRepository.class);
        DeviceService deviceService = mock(DeviceService.class);
        JwtService jwtService = mock(JwtService.class);
        PasswordEncoder passwordEncoder = mock(PasswordEncoder.class);
        RateLimiterService rateLimiter = mock(RateLimiterService.class);
        LoginService service = new LoginService(
                signupRepository,
                deviceRepository,
                authTokenRepository,
                loginRepository,
                deviceService,
                jwtService,
                passwordEncoder,
                rateLimiter
        );
        Signup pendingDoctor = signup("AUTH_PENDING_DOC", "DOC12345", Role.DOCTOR, AuthStatus.REJECTED);

        when(signupRepository.findByUserId("DOC12345")).thenReturn(Optional.of(pendingDoctor));

        assertThrows(ForbiddenException.class, () -> service.login(
                new LoginRequest("DOC12345", "Password@123", "device-1", "WEB", "Chrome", "Windows", "1.0")
        ));
        verify(deviceService, never()).registerWithAuth(any(), any());
        verify(jwtService, never()).generateAccessToken(anyString(), anyString(), any());
    }

    @Test
    void patientDecisionControlsPreviousRecordPermission() {
        AccessNotificationRepository accessRepository = mock(AccessNotificationRepository.class);
        SignupRepository signupRepository = mock(SignupRepository.class);
        PatientRepository patientRepository = mock(PatientRepository.class);
        DoctorRepository doctorRepository = mock(DoctorRepository.class);
        SimpMessagingTemplate messagingTemplate = mock(SimpMessagingTemplate.class);
        AccessNotificationService service = new AccessNotificationService(
                accessRepository,
                signupRepository,
                patientRepository,
                doctorRepository,
                new HealthcareSecurityService(signupRepository),
                messagingTemplate
        );
        AccessNotification pending = access("SESSION123", "PAT12345", "DOC12345", "PENDING", false);
        AccessNotificationDecisionRequest request = new AccessNotificationDecisionRequest();
        request.setDecision("APPROVE");
        request.setAllowPreviousMedicalRecords(true);

        when(signupRepository.findByAuthRefId("AUTH_PAT")).thenReturn(Optional.of(signup("AUTH_PAT", "PAT12345", Role.PATIENT, AuthStatus.APPROVED)));
        when(signupRepository.findByUserId("PAT12345")).thenReturn(Optional.of(signup("AUTH_PAT", "PAT12345", Role.PATIENT, AuthStatus.APPROVED)));
        when(signupRepository.findByUserId("DOC12345")).thenReturn(Optional.of(signup("AUTH_DOC", "DOC12345", Role.DOCTOR, AuthStatus.APPROVED)));
        when(accessRepository.findById("SESSION123")).thenReturn(Optional.of(pending));
        when(accessRepository.save(any(AccessNotification.class))).thenAnswer(invocation -> invocation.getArgument(0));

        var response = service.decide(authentication("AUTH_PAT", Role.PATIENT), "SESSION123", request);

        assertEquals("APPROVED", response.getAccessStatus());
        assertTrue(response.getCanViewPreviousRecords());
        assertNotNull(pending.getRespondedAt());
        verify(messagingTemplate).convertAndSendToUser("AUTH_PAT", "/queue/access-notifications", response);
        verify(messagingTemplate).convertAndSendToUser("AUTH_DOC", "/queue/access-notifications", response);
    }

    @Test
    void doctorMedicalUpdateRequiresApprovedSessionAndCompletesIt() {
        MedicalProfileUpdateRepository medicalRepository = mock(MedicalProfileUpdateRepository.class);
        PatientMedicalProfileRepository profileRepository = mock(PatientMedicalProfileRepository.class);
        AccessNotificationRepository accessRepository = mock(AccessNotificationRepository.class);
        SignupRepository signupRepository = mock(SignupRepository.class);
        MedicalProfileUpdateService service = new MedicalProfileUpdateService(
                medicalRepository,
                profileRepository,
                accessRepository,
                new HealthcareSecurityService(signupRepository)
        );
        AccessNotification approved = access("SESSION123", "PAT12345", "DOC12345", "APPROVED", true);
        MedicalProfileUpdateCreateRequest request = new MedicalProfileUpdateCreateRequest();
        request.setSessionId("SESSION123");
        request.setPatientId("PAT12345");
        request.setBloodGroup("O+");
        request.setAllergies("Penicillin");
        request.setChronicConditions("Asthma");
        request.setCurrentMedication("Inhaler");
        request.setDisease("Respiratory infection");
        request.setFindings("Stable");

        when(signupRepository.findByAuthRefId("AUTH_DOC")).thenReturn(Optional.of(signup("AUTH_DOC", "DOC12345", Role.DOCTOR, AuthStatus.APPROVED)));
        when(accessRepository.findById("SESSION123")).thenReturn(Optional.of(approved));
        when(medicalRepository.save(any(MedicalProfileUpdate.class))).thenAnswer(invocation -> {
            MedicalProfileUpdate saved = invocation.getArgument(0);
            saved.setUpdateId(77);
            return saved;
        });
        when(profileRepository.findById("PAT12345")).thenReturn(Optional.empty());
        when(profileRepository.save(any(PatientMedicalProfile.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(accessRepository.save(any(AccessNotification.class))).thenAnswer(invocation -> invocation.getArgument(0));

        var response = service.create(authentication("AUTH_DOC", Role.DOCTOR), request);

        assertEquals(77, response.getUpdateId());
        assertEquals("DOC12345", response.getDoctorId());
        assertEquals("COMPLETED", approved.getAccessStatus());
        assertEquals("DOC12345", approved.getEndedBy());
        assertNotNull(approved.getAccessEndedAt());
    }

    @Test
    void doctorCannotReadPreviousRecordsWithoutPatientConsent() {
        MedicalProfileUpdateRepository medicalRepository = mock(MedicalProfileUpdateRepository.class);
        PatientMedicalProfileRepository profileRepository = mock(PatientMedicalProfileRepository.class);
        AccessNotificationRepository accessRepository = mock(AccessNotificationRepository.class);
        SignupRepository signupRepository = mock(SignupRepository.class);
        MedicalProfileUpdateService service = new MedicalProfileUpdateService(
                medicalRepository,
                profileRepository,
                accessRepository,
                new HealthcareSecurityService(signupRepository)
        );

        when(signupRepository.findByAuthRefId("AUTH_DOC")).thenReturn(Optional.of(signup("AUTH_DOC", "DOC12345", Role.DOCTOR, AuthStatus.APPROVED)));
        when(accessRepository.findById("SESSION123")).thenReturn(Optional.of(access("SESSION123", "PAT12345", "DOC12345", "APPROVED", false)));

        assertThrows(BadRequestException.class,
                () -> service.getPreviousRecordsForDoctor(authentication("AUTH_DOC", Role.DOCTOR), "SESSION123", "PAT12345"));
        verify(medicalRepository, never()).findByPatientIdOrderByDateOfUpdateDesc(anyString());
    }

    private static DeviceRegisterRequest deviceRequest(String deviceId) {
        return new DeviceRegisterRequest(deviceId, "WEB", "Chrome", "Windows", "1.0", null, null, null, null);
    }

    private static AccessNotification access(String sessionId, String patientId, String doctorId, String status, boolean canViewPrevious) {
        AccessNotification access = new AccessNotification();
        access.setSessionId(sessionId);
        access.setPatientId(patientId);
        access.setDoctorId(doctorId);
        access.setDoctorName("Doctor User");
        access.setAccessStatus(status);
        access.setCanViewPreviousRecords(canViewPrevious);
        access.setAssignedDate(LocalDateTime.now().minusMinutes(5));
        access.setNotifiedAt(LocalDateTime.now().minusMinutes(5));
        access.setExpiresAt(LocalDateTime.now().plusDays(1));
        access.setRead(false);
        return access;
    }

    private static Signup signup(String authRefId, String userId, Role role, AuthStatus status) {
        Signup signup = new Signup();
        signup.setId("ID_" + userId);
        signup.setAuthRefId(authRefId);
        signup.setUserId(userId);
        signup.setName(role.name() + " User");
        signup.setEmail(userId.toLowerCase() + "@example.com");
        signup.setPassword("encoded");
        signup.setRole(role);
        signup.setAuthStatus(status);
        signup.setActive(true);
        return signup;
    }

    private static Patient patient(String patientId) {
        Patient patient = new Patient();
        patient.setPatientId(patientId);
        patient.setName("Patient Name");
        patient.setEmail("patient@example.com");
        return patient;
    }

    private static UsernamePasswordAuthenticationToken authentication(String authRefId, Role role) {
        return new UsernamePasswordAuthenticationToken(
                authRefId,
                null,
                List.of(new SimpleGrantedAuthority("ROLE_" + role.name()))
        );
    }
}
