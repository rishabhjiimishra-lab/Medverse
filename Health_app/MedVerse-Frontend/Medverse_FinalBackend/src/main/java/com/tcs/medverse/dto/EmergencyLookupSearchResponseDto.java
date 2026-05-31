package com.tcs.medverse.dto;

import com.tcs.medverse.dto.*;
import com.tcs.medverse.exception.*;
import com.tcs.medverse.dto.response.*;
import com.tcs.medverse.dto.request.*;
import com.tcs.medverse.service.*;
import com.tcs.medverse.repository.*;
import java.util.List;

public class EmergencyLookupSearchResponseDto {

    public static final String SINGLE = "SINGLE";
    public static final String MULTIPLE = "MULTIPLE";

    private String resultType;
    private String message;

    private PatientDetailsResponseDto patientDetails;
    private List<PatientSummaryResponseDto> patients;

    public EmergencyLookupSearchResponseDto() {}

    public String getResultType() { return resultType; }
    public void setResultType(String resultType) { this.resultType = resultType; }

    public String getMessage() { return message; }
    public void setMessage(String message) { this.message = message; }

    public PatientDetailsResponseDto getPatientDetails() { return patientDetails; }
    public void setPatientDetails(PatientDetailsResponseDto patientDetails) { this.patientDetails = patientDetails; }

    public List<PatientSummaryResponseDto> getPatients() { return patients; }
    public void setPatients(List<PatientSummaryResponseDto> patients) { this.patients = patients; }
}