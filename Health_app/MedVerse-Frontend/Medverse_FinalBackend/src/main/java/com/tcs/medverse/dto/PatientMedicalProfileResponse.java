package com.tcs.medverse.dto;

public class PatientMedicalProfileResponse {

    private String patientId;
    private String bloodGroup;
    private String allergies;
    private String chronicConditions;
    private String currentMedication;
    private String medicalReports;
    private String lastDisease;
    private String lastFindings;
    private String lastUpdatedByDoctorId;
    private String lastUpdatedSessionId;
    private String lastUpdatedAt;
    private String createdAt;
    private String updatedAt;

    public PatientMedicalProfileResponse() {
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

    public String getLastUpdatedAt() {
        return lastUpdatedAt;
    }

    public void setLastUpdatedAt(String lastUpdatedAt) {
        this.lastUpdatedAt = lastUpdatedAt;
    }

    public String getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(String createdAt) {
        this.createdAt = createdAt;
    }

    public String getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(String updatedAt) {
        this.updatedAt = updatedAt;
    }
}