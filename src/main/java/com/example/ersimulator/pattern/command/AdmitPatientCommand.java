package com.example.ersimulator.pattern.command;

import com.example.ersimulator.model.Patient;
import com.example.ersimulator.pattern.facade.EmergencyRoomFacade;

public class AdmitPatientCommand implements HospitalCommand {
    private final EmergencyRoomFacade facade;
    private final Patient patientData;
    private final String[] resultBox; // Referans olarak sonucun donmesi icin

    public AdmitPatientCommand(EmergencyRoomFacade facade, Patient patientData, String[] resultBox) {
        this.facade = facade;
        this.patientData = patientData;
        this.resultBox = resultBox;
    }

    @Override
    public void execute() {
        Patient admitted = facade.admitPatient(
                patientData.getName(), 
                patientData.getAge(), 
                patientData.getComplaint(), 
                patientData.getUrgencyLevel()
        );
        if (resultBox != null) {
            resultBox[0] = admitted.getId().toString();
        }
    }
}
