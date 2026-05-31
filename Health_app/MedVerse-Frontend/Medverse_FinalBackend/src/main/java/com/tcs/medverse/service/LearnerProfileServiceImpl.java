package com.tcs.medverse.service;

import com.tcs.medverse.dto.request.LearnerProfileUpdateRequest;
import com.tcs.medverse.dto.response.LearnerProfileResponse;
import com.tcs.medverse.dto.response.LearnerProfileStatsResponse;
import com.tcs.medverse.entity.LearnerEntity;
import com.tcs.medverse.repository.BookmarkRepository;
import com.tcs.medverse.repository.LearnerRepository;
import com.tcs.medverse.repository.SubmitNewCaseRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class LearnerProfileServiceImpl implements LearnerProfileService {

    private final LearnerContextService learnerContextService;
    private final LearnerRepository learnerRepository;
    private final SubmitNewCaseRepository submitNewCaseRepository;
    private final BookmarkRepository bookmarkRepository;

    @Override
    public LearnerProfileResponse getMyProfile(String authRefId) {
        LearnerEntity learner = learnerContextService.getOrCreateLearnerForAuth(authRefId);
        return new LearnerProfileResponse(
                learner.getLearnerId(),
                learner.getName(),
                learner.getEmail(),
                learner.getInstitution()
        );
    }

    @Override
    public LearnerProfileResponse updateMyProfile(String authRefId, LearnerProfileUpdateRequest request) {
        LearnerEntity learner = learnerContextService.getOrCreateLearnerForAuth(authRefId);

        if (request.name() != null) {
            learner.setName(request.name());
        }
        if (request.institution() != null) {
            learner.setInstitution(request.institution());
        }

        learner = learnerRepository.save(learner);
        return new LearnerProfileResponse(
                learner.getLearnerId(),
                learner.getName(),
                learner.getEmail(),
                learner.getInstitution()
        );
    }

    @Override
    public LearnerProfileStatsResponse getMyStats(String authRefId) {
        LearnerEntity learner = learnerContextService.getOrCreateLearnerForAuth(authRefId);

        long bookmarksCount = bookmarkRepository.countByLearnerId(learner.getLearnerId());
        long submissionsCount = submitNewCaseRepository.countByLearnerId(learner.getLearnerId());
        long approved = submitNewCaseRepository.countByLearnerIdAndApprovalStatusIgnoreCase(learner.getLearnerId(), "APPROVED");
        long pending = submitNewCaseRepository.countByLearnerIdAndApprovalStatusIgnoreCase(learner.getLearnerId(), "UNDER_REVIEW");
        long rejected = submitNewCaseRepository.countByLearnerIdAndApprovalStatusIgnoreCase(learner.getLearnerId(), "REJECTED");

        return new LearnerProfileStatsResponse(bookmarksCount, submissionsCount, approved, pending, rejected);
    }
}