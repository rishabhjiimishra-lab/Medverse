package com.tcs.medverse.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.LocalDateTime;

@Entity
@Table(name = "patient_medical_profile", schema = "dev")
public class PatientMedicalProfile {

    @Id
    @Column(name = "patient_id", length = 8)
    private String patientId;

    @Column(name = "blood_group", length = 5)
    private String bloodGroup;

    @Column(name = "allergies", columnDefinition = "TEXT")
    private String allergies;

    @Column(name = "chronic_conditions", columnDefinition = "TEXT")
    private String chronicConditions;

    @Column(name = "current_medication", columnDefinition = "TEXT")
    private String currentMedication;

    @Column(name = "medical_reports", columnDefinition = "TEXT")
    private String medicalReports;

    @Column(name = "last_disease")
    private String lastDisease;

    @Column(name = "last_findings", columnDefinition = "TEXT")
    private String lastFindings;

    @Column(name = "last_updated_by_doctor_id", length = 8)
    private String lastUpdatedByDoctorId;

    @Column(name = "last_updated_session_id", length = 50)
    private String lastUpdatedSessionId;

    @Column(name = "last_updated_at")
    private LocalDateTime lastUpdatedAt;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    public PatientMedicalProfile() {
    }

    public String getPatientId() {
        return patientId;
    }

    public void setPatientId(String patientId) {
        this.patientId = patientId;
    }

    public String getBloodGroup() {
        return bloodGroup;
    }

    public void setBloodGroup(String bloodGroup) {
        this.bloodGroup = bloodGroup;
    }

    public String getAllergies() {
        return allergies;
    }

    public void setAllergies(String allergies) {
        this.allergies = allergies;
    }

    public String getChronicConditions() {
        return chronicConditions;
    }

    public void setChronicConditions(String chronicConditions) {
        this.chronicConditions = chronicConditions;
    }

    public String getCurrentMedication() {
        return currentMedication;
    }

    public void setCurrentMedication(String currentMedication) {
        this.currentMedication = currentMedication;
    }

    public String getMedicalReports() {
        return medicalReports;
    }

    public void setMedicalReports(String medicalReports) {
        this.medicalReports = medicalReports;
    }

    public String getLastDisease() {
        return lastDisease;
    }

    public void setLastDisease(String lastDisease) {
        this.lastDisease = lastDisease;
    }

    public String getLastFindings() {
        return lastFindings;
    }

    public void setLastFindings(String lastFindings) {
        this.lastFindings = lastFindings;
    }

    public String getLastUpdatedByDoctorId() {
        return lastUpdatedByDoctorId;
    }

    public void setLastUpdatedByDoctorId(String lastUpdatedByDoctorId) {
        this.lastUpdatedByDoctorId = lastUpdatedByDoctorId;
    }

    public String getLastUpdatedSessionId() {
        return lastUpdatedSessionId;
    }

    public void setLastUpdatedSessionId(String lastUpdatedSessionId) {
        this.lastUpdatedSessionId = lastUpdatedSessionId;
    }

    public LocalDateTime getLastUpdatedAt() {
        return lastUpdatedAt;
    }

    public void setLastUpdatedAt(LocalDateTime lastUpdatedAt) {
        this.lastUpdatedAt = lastUpdatedAt;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }
}
