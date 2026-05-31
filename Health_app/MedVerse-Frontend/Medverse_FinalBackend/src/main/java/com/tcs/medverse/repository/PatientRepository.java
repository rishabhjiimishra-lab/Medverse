package com.tcs.medverse.repository;



//import com.medverse.emergencylookup.entity.Patient;
import com.tcs.medverse.entity.Patient;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface PatientRepository extends JpaRepository<Patient, String> {

    @Query("""
        SELECT p FROM Patient p
        WHERE LOWER(p.patientId) LIKE LOWER(CONCAT('%', :q, '%'))
           OR LOWER(p.name) LIKE LOWER(CONCAT('%', :q, '%'))
           OR LOWER(COALESCE(p.district,'')) LIKE LOWER(CONCAT('%', :q, '%'))
           OR LOWER(COALESCE(p.state,'')) LIKE LOWER(CONCAT('%', :q, '%'))
           OR LOWER(COALESCE(p.address,'')) LIKE LOWER(CONCAT('%', :q, '%'))
           OR COALESCE(p.contactNumber,'') LIKE CONCAT('%', :q, '%')
           OR (p.pincode IS NOT NULL AND STR(p.pincode) LIKE CONCAT('%', :q, '%'))
        ORDER BY p.name ASC
    """)
    List<Patient> searchPatients(@Param("q") String q);
}