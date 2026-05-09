package com.example.ersimulator.pattern.command;

import com.example.ersimulator.pattern.facade.EmergencyRoomFacade;

public class DischargePatientCommand implements HospitalCommand {
    private final EmergencyRoomFacade facade;
    private final Long patientId;

    public DischargePatientCommand(EmergencyRoomFacade facade, Long patientId) {
        this.facade = facade;
        this.patientId = patientId;
    }

    @Override
    public void execute() {
        facade.dischargePatient(patientId);
    }
}
