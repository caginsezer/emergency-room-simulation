package com.example.ersimulator.pattern.singleton;

import org.springframework.stereotype.Component;

@Component
public class HospitalSimulationManager {

    private static HospitalSimulationManager instance;
    private boolean isSimulationRunning;
    private int simulationSpeedMultiplier;

    // Özel yapıcı (Private Constructor)
    private HospitalSimulationManager() {
        this.isSimulationRunning = true;
        this.simulationSpeedMultiplier = 1;
    }

    // Thread-safe Singleton Instance
    public static synchronized HospitalSimulationManager getInstance() {
        if (instance == null) {
            instance = new HospitalSimulationManager();
        }
        return instance;
    }

    public boolean isSimulationRunning() {
        return isSimulationRunning;
    }

    public void setSimulationRunning(boolean simulationRunning) {
        isSimulationRunning = simulationRunning;
    }

    public int getSimulationSpeedMultiplier() {
        return simulationSpeedMultiplier;
    }

    public void setSimulationSpeedMultiplier(int simulationSpeedMultiplier) {
        this.simulationSpeedMultiplier = simulationSpeedMultiplier;
    }
}
