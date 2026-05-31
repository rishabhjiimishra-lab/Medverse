package com.tcs.medverse.dto;

import java.util.List;

public class PatientMedicalRecordResponse {

    private PatientMedicalProfileResponse currentProfile;
    private List<MedicalProfileUpdateResponse> previousRecords;

    public PatientMedicalRecordResponse() {
    }

    public PatientMedicalProfileResponse getCurrentProfile() {
        return currentProfile;
    }

    public void setCurrentProfile(PatientMedicalProfileResponse currentProfile) {
        this.currentProfile = currentProfile;
    }

    public List<MedicalProfileUpdateResponse> getPreviousRecords() {
        return previousRecords;
    }

    public void setPreviousRecords(List<MedicalProfileUpdateResponse> previousRecords) {
        this.previousRecords = previousRecords;
    }
}