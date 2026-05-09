package com.example.ersimulator.pattern.mediator;

import com.example.ersimulator.service.MedicalInventoryService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.Map;

@Component
public class CentralHospitalMediator implements HospitalMediator {

    @Autowired
    private MedicalInventoryService inventoryService;

    @Override
    public synchronized boolean requestSuppliesForTreatment(String urgencyLevel) {
        if ("RED".equalsIgnoreCase(urgencyLevel)) {
            if (inventoryService.hasStockForRed()) {
                inventoryService.consumeForRed();
                return true;
            }
        } else if ("YELLOW".equalsIgnoreCase(urgencyLevel)) {
            if (inventoryService.hasStockForYellow()) {
                inventoryService.consumeForYellow();
                return true;
            }
        } else if ("GREEN".equalsIgnoreCase(urgencyLevel)) {
            if (inventoryService.hasStockForGreen()) {
                inventoryService.consumeForGreen();
                return true;
            }
        }
        return false;
    }

    @Override
    public void triggerRestock() {
        inventoryService.restockAll();
    }

    @Override
    public Map<String, Integer> checkInventory() {
        return inventoryService.getInventoryStatus();
    }
}
