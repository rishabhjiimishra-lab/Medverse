package com.tcs.medverse.repository;

import com.tcs.medverse.entity.PatientMedicalProfile;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface PatientMedicalProfileRepository extends JpaRepository<PatientMedicalProfile, String> {
}
