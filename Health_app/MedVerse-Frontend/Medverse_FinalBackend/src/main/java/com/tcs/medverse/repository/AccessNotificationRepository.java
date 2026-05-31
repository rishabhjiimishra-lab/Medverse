package com.tcs.medverse.repository;

import com.tcs.medverse.entity.AccessNotification;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface AccessNotificationRepository extends JpaRepository<AccessNotification, String> {

    // ✅ Existing
    List<AccessNotification> findByDoctorIdOrderByNotifiedAtDesc(String doctorId);

    List<AccessNotification> findByPatientIdOrderByNotifiedAtDesc(String patientId);

    List<AccessNotification> findByDoctorIdAndReadFalseOrderByNotifiedAtDesc(String doctorId);

    List<AccessNotification> findByPatientIdAndReadFalseOrderByNotifiedAtDesc(String patientId);

    List<AccessNotification> findByAccessStatusOrderByNotifiedAtDesc(String accessStatus);

    List<AccessNotification> findByNotificationTypeOrderByNotifiedAtDesc(String notificationType);

    // ✅ ✅ ADD THIS (IMPORTANT)
    List<AccessNotification> findByPatientIdAndDoctorIdAndAccessStatus(
            String patientId,
            String doctorId,
            String accessStatus
    );

    // ✅ ✅ BEST PRACTICE (OPTIONAL - USE THIS INSTEAD)
    Optional<AccessNotification> findFirstByPatientIdAndDoctorIdAndAccessStatusAndAccessEndedAtIsNull(
            String patientId,
            String doctorId,
            String accessStatus
    );
}