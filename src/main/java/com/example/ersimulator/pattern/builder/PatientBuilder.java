package com.example.ersimulator.pattern.builder;

import com.example.ersimulator.model.Patient;

public class PatientBuilder {
    private String name;
    private int age;
    private String complaint;
    private String urgencyLevel;
    private int treatmentTimeRemaining;

    public PatientBuilder setName(String name) {
        this.name = name;
        return this;
    }

    public PatientBuilder setAge(int age) {
        this.age = age;
        return this;
    }

    public PatientBuilder setComplaint(String complaint) {
        this.complaint = complaint;
        return this;
    }

    public PatientBuilder setUrgencyLevel(String urgencyLevel) {
        this.urgencyLevel = urgencyLevel;
        return this;
    }

    public PatientBuilder setTreatmentTimeRemaining(int treatmentTimeRemaining) {
        this.treatmentTimeRemaining = treatmentTimeRemaining;
        return this;
    }

    public Patient build() {
        Patient patient = new Patient(name, age, complaint, urgencyLevel);
        patient.setTreatmentTimeRemaining(treatmentTimeRemaining);
        return patient;
    }
}
