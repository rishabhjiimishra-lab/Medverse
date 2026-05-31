package com.tcs.medverse.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.tcs.medverse.entity.AuthenticationOfficerProfile;

import java.util.List;

public interface AuthenticationOfficerProfileRepository
        extends JpaRepository<AuthenticationOfficerProfile, String> {

    // ✅ Equivalent of getOfficersByHospital
    List<AuthenticationOfficerProfile> findByHospitalName(String hospitalName);

    // ✅ Equivalent of getOfficersBySpecialization
    List<AuthenticationOfficerProfile> findBySpecialization(String specialization);
    List<AuthenticationOfficerProfile> findBySpecializationIgnoreCase(String specialization);

    // ✅ Optional (exists is already provided by JpaRepository)
    boolean existsByAuthId(String authId);
}
