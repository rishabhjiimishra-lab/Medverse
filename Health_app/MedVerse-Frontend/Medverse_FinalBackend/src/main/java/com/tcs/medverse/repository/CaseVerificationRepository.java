package com.tcs.medverse.repository;
import java.util.*;
import com.tcs.medverse.entity.CaseVerification;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface CaseVerificationRepository
        extends JpaRepository<CaseVerification, String> {

    List<CaseVerification> findByApprovalStatus(String status);

    List<CaseVerification> findAllByCaseEntity_CaseId(String caseId);

    Optional<CaseVerification> findByCaseEntity_CaseId(String caseId);

    Optional<CaseVerification> findByCaseEntity_CaseIdAndAuth_AuthId(String caseId, String authId);
}
