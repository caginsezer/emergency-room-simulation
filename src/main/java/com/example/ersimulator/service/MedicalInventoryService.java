package com.example.ersimulator.service;

import org.springframework.stereotype.Service;
import java.util.HashMap;
import java.util.Map;

@Service
public class MedicalInventoryService {
    private int bloodUnits = 10;
    private int serums = 15;
    private int syringes = 20;
    private int painkillers = 30;
    private int bandages = 30;
    private int antibiotics = 20;
    private int vaccines = 15;

    public boolean hasStockForRed() {
        return bloodUnits >= 2 && serums >= 1 && syringes >= 1 && antibiotics >= 1;
    }

    public void consumeForRed() {
        bloodUnits -= 2; serums -= 1; syringes -= 1; antibiotics -= 1;
    }

    public boolean hasStockForYellow() {
        return serums >= 1 && painkillers >= 1 && syringes >= 1 && antibiotics >= 1;
    }

    public void consumeForYellow() {
        serums -= 1; painkillers -= 1; syringes -= 1; antibiotics -= 1;
    }

    public boolean hasStockForGreen() {
        return (bandages >= 1 && painkillers >= 1) || vaccines >= 1;
    }

    public void consumeForGreen() {
        if (bandages >= 1) {
            bandages -= 1; painkillers -= 1;
        } else {
            vaccines -= 1; syringes -= 1;
        }
    }

    public void restockAll() {
        this.bloodUnits = 20;
        this.serums = 30;
        this.syringes = 40;
        this.painkillers = 50;
        this.bandages = 50;
        this.antibiotics = 30;
        this.vaccines = 25;
    }

    public Map<String, Integer> getInventoryStatus() {
        Map<String, Integer> status = new HashMap<>();
        status.put("bloodUnits", bloodUnits);
        status.put("serums", serums);
        status.put("syringes", syringes);
        status.put("painkillers", painkillers);
        status.put("bandages", bandages);
        status.put("antibiotics", antibiotics);
        status.put("vaccines", vaccines);
        return status;
    }
}
