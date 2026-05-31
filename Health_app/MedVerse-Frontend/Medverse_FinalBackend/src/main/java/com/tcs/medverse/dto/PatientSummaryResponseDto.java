package com.tcs.medverse.dto;



public class PatientSummaryResponseDto {

    private String patientId;
    private String name;
    private String district;
    private String state;
    private Integer pincode;

    public PatientSummaryResponseDto() {}

    public String getPatientId() { return patientId; }
    public void setPatientId(String patientId) { this.patientId = patientId; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getDistrict() { return district; }
    public void setDistrict(String district) { this.district = district; }

    public String getState() { return state; }
    public void setState(String state) { this.state = state; }

    public Integer getPincode() { return pincode; }
    public void setPincode(Integer pincode) { this.pincode = pincode; }
}
