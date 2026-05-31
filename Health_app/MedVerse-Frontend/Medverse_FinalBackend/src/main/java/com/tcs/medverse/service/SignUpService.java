package com.tcs.medverse.service;

import com.tcs.medverse.dto.request.SignUpInitRequest;
import com.tcs.medverse.dto.request.OtpVerifyRequest;
import com.tcs.medverse.dto.response.OtpResponse;
import com.tcs.medverse.dto.response.SignupResponse;
import com.tcs.medverse.entity.Signup;
import com.tcs.medverse.enums.AuthStatus;
import com.tcs.medverse.enums.Role;
import com.tcs.medverse.repository.SignupRepository;
import com.tcs.medverse.util.AppUtils;
import com.tcs.medverse.util.OtpService;
import com.tcs.medverse.util.UserIdGenerator;
import com.tcs.medverse.util.RateLimiterService;
import com.tcs.medverse.exception.BadRequestException;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Service
@RequiredArgsConstructor
public class SignUpService {

    private final SignupRepository signupRepository;
    private final PasswordEncoder encoder;
    private final RateLimiterService rateLimiter;
    private final UserIdGenerator userIdGenerator;
    private final OtpService otpService;
    private final EmailService emailService;
    private final Map<String, PendingSignup> pendingSignups = new ConcurrentHashMap<>();

    public OtpResponse initiate(SignUpInitRequest r) {

        if (r.role() == Role.ADMIN) {
            throw new BadRequestException("Admin users cannot be created through public signup");
        }

        if (signupRepository.existsByEmailAndRole(r.email(), r.role())) {
            throw new BadRequestException("Email already registered for this role");
        }

        rateLimiter.checkRequestLimit("SIGNUP:" + r.email());

        String otpRefId = "SIGNUP_" + UUID.randomUUID();
        String otp = AppUtils.generate6DigitOtp();

        pendingSignups.put(otpRefId, new PendingSignup(r.name(), r.email(), r.password(), r.role()));
        otpService.storeOtp(otpRefId, otp);
        emailService.sendOtp(r.email(), otp);

        return new OtpResponse(otpRefId);
    }

    @Transactional
    public SignupResponse verifySignupOtp(OtpVerifyRequest request) {
        rateLimiter.checkRequestLimit("SIGNUP_OTP:" + request.otpRefId());

        PendingSignup pending = pendingSignups.get(request.otpRefId());
        if (pending == null) {
            throw new BadRequestException("Signup request expired or invalid");
        }

        if (request.identifier() != null && !request.identifier().isBlank()
                && !pending.email().equalsIgnoreCase(request.identifier())) {
            throw new BadRequestException("OTP does not match this email");
        }

        String storedOtp = otpService.getOtp(request.otpRefId());
        if (storedOtp == null || !storedOtp.equals(request.otp())) {
            throw new BadRequestException("Invalid OTP");
        }

        if (signupRepository.existsByEmailAndRole(pending.email(), pending.role())) {
            throw new BadRequestException("Email already registered for this role");
        }

        Signup signup = new Signup();
        signup.setUserId(generateUniqueUserId(pending.role()));
        signup.setAuthRefId("AUTH_" + UUID.randomUUID());
        signup.setName(pending.name());
        signup.setEmail(pending.email());
        signup.setPassword(encoder.encode(pending.password()));
        signup.setRole(pending.role());
        signup.setAuthStatus(AuthStatus.PENDING);
        signup.setActive(true);

        Signup saved = signupRepository.save(signup);
        otpService.deleteOtp(request.otpRefId());
        pendingSignups.remove(request.otpRefId());

        System.out.println("[SIGNUP_VERIFIED] email=" + saved.getEmail()
                + " role=" + saved.getRole()
                + " userId=" + saved.getUserId());

        return toResponse(saved);
    }

    private String generateUniqueUserId(Role role) {
        String userId;
        do {
            userId = userIdGenerator.generate(role);
        } while (signupRepository.existsByUserId(userId));
        return userId;
    }

    private SignupResponse toResponse(Signup signup) {
        return new SignupResponse(
                signup.getId(),
                signup.getUserId(),
                signup.getAuthRefId(),
                signup.getName(),
                signup.getEmail(),
                signup.getRole(),
                signup.getAuthStatus(),
                signup.isActive()
        );
    }

    private record PendingSignup(String name, String email, String password, Role role) {}
}