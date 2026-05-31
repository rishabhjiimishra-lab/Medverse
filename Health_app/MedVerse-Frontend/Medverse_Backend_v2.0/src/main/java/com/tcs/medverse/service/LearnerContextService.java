package com.tcs.medverse.service;

import com.tcs.medverse.entity.LearnerEntity;
import com.tcs.medverse.entity.Signup;
import com.tcs.medverse.repository.SignupRepository;
import com.tcs.medverse.repository.LearnerRepository;
import com.tcs.medverse.exception.BadRequestException;
import com.tcs.medverse.exception.NotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class LearnerContextService {

    private final SignupRepository signupRepository;
    private final LearnerRepository learnerRepository;

    public Signup getAuthOrThrow(String authRefId) {
        return signupRepository.findByAuthRefId(authRefId)
                .orElseThrow(() -> new NotFoundException("User not found"));
    }

    /**
     * Resolves the Learner row for the logged-in auth user.
     * If missing (existing auth users), it auto-creates a learner profile.
     */
    public LearnerEntity getOrCreateLearnerForAuth(String authRefId) {
        Signup auth = getAuthOrThrow(authRefId);

        if (auth.getEmail() == null || auth.getEmail().isBlank()) {
            throw new BadRequestException("Email missing for learner profile");
        }

        return learnerRepository.findByEmail(auth.getEmail())
                .orElseGet(() -> {
                    LearnerEntity learner = new LearnerEntity();
                    learner.setLearnerId("LEARNER_" + UUID.randomUUID());
                    learner.setEmail(auth.getEmail());
                    learner.setName(auth.getName());
                    learner.setCreatedDate(LocalDateTime.now());
                    return learnerRepository.save(learner);
                });
    }
}