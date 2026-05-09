package com.example.ersimulator.pattern.mediator;

import java.util.Map;

public interface HospitalMediator {
    // Merkezi depo aracı görevleri
    boolean requestSuppliesForTreatment(String urgencyLevel);
    void triggerRestock();
    Map<String, Integer> checkInventory();
}
