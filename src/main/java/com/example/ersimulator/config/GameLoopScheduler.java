package com.example.ersimulator.config;

import com.example.ersimulator.model.Patient;
import com.example.ersimulator.pattern.command.DischargePatientCommand;
import com.example.ersimulator.pattern.command.HospitalInvoker;
import com.example.ersimulator.pattern.facade.EmergencyRoomFacade;
import com.example.ersimulator.pattern.singleton.HospitalSimulationManager;
import com.example.ersimulator.repository.PatientRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class GameLoopScheduler {

    @Autowired
    private PatientRepository patientRepository;

    @Autowired
    private EmergencyRoomFacade facade;

    @Autowired
    private HospitalInvoker invoker;

    // Her saniyede 1 kez calisan devasa Simülasyon Kalbi (Tick Base)
    @Scheduled(fixedRate = 1000)
    public void simulationTick() {
        HospitalSimulationManager manager = HospitalSimulationManager.getInstance();
        
        // Eger simulasyon durdurulmussa hic islem yapma
        if (!manager.isSimulationRunning()) {
            return;
        }

        // 1. Durumlarin Geri Sayimi: Tedavideki tum hastalarin saniyesini 1 azalt
        List<Patient> treatingPatients = patientRepository.findByCurrentStateStr("IN_TREATMENT");
        for (Patient p : treatingPatients) {
            int remaining = p.getTreatmentTimeRemaining();
            if (remaining > 0) {
                p.setTreatmentTimeRemaining(remaining - 1);
                patientRepository.save(p);
            } else {
                // Suresi 0 olmus! Bunu otomatik taburcu et
                // 8. Command Design Pattern'i kullanarak Invoker uzerinden isle
                DischargePatientCommand cmd = new DischargePatientCommand(facade, p.getId());
                invoker.executeCommand(cmd);
            }
        }
        
        // 2. Bekleme Salonundaki hastaları boşa çıkan doktorlara otomatik ata
        // Facade zaten atamayı deniyor ancak surekli kontrol mekanizmasi olarak buraya da tetik koyabiliriz
        List<Patient> waitingPatients = patientRepository.findByCurrentStateStr("WAITING");
        if (!waitingPatients.isEmpty()) {
            // Sadece boş doktor varsa atama dener (AssignNextPatient o isi yapiyor)
            facade.assignDoctorToNextPatient();
        }
    }
}
