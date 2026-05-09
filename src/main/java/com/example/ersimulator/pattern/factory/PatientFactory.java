package com.example.ersimulator.pattern.factory;

import com.example.ersimulator.model.Patient;

public class PatientFactory {

    // Factory Method & Builder Pattern Birlikte Kullanımı
    public static Patient createPatient(String name, int age, String complaint, String type) {
        if (type == null) {
            return null;
        }
        
        com.example.ersimulator.pattern.builder.PatientBuilder builder = new com.example.ersimulator.pattern.builder.PatientBuilder()
            .setName(name)
            .setAge(age)
            .setComplaint(complaint)
            .setUrgencyLevel(type.toUpperCase());
        
        switch (type.toUpperCase()) {
            case "RED":
                return builder.setTreatmentTimeRemaining(20).build(); // 20 saniye tedavi
            case "YELLOW":
                return builder.setTreatmentTimeRemaining(10).build(); // 10 saniye tedavi
            case "GREEN":
                return builder.setTreatmentTimeRemaining(5).build();  // 5 saniye tedavi
            default:
                throw new IllegalArgumentException("Unknown Patient Type: " + type);
        }
    }
}
