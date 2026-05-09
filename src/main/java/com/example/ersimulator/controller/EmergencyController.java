package com.example.ersimulator.controller;

import com.example.ersimulator.model.Doctor;
import com.example.ersimulator.model.Patient;
import com.example.ersimulator.pattern.facade.EmergencyRoomFacade;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/emergency")
@CrossOrigin(origins = "*", allowedHeaders = "*", methods = {RequestMethod.GET, RequestMethod.POST, RequestMethod.PUT, RequestMethod.DELETE}) 
public class EmergencyController {

    @Autowired
    private EmergencyRoomFacade emergencyRoomFacade;

    @Autowired
    private com.example.ersimulator.pattern.command.HospitalInvoker invoker;

    @Autowired
    private com.example.ersimulator.pattern.mediator.HospitalMediator mediator;

    @Autowired
    private com.example.ersimulator.repository.DoctorRepository doctorRepository;

    // 1. Hasta Kabul
    @PostMapping("/admit")
    public ResponseEntity<Patient> admitPatient(@RequestBody Map<String, String> payload) {
        String name = payload.get("name");
        int age = Integer.parseInt(payload.get("age"));
        String complaint = payload.get("complaint");
        String urgencyLevel = payload.get("urgencyLevel"); // RED, YELLOW, GREEN

        Patient tempParam = new Patient();
        tempParam.setName(name);
        tempParam.setAge(age);
        tempParam.setComplaint(complaint);
        tempParam.setUrgencyLevel(urgencyLevel);

        String[] resultId = new String[1];
        com.example.ersimulator.pattern.command.AdmitPatientCommand cmd = 
            new com.example.ersimulator.pattern.command.AdmitPatientCommand(emergencyRoomFacade, tempParam, resultId);
        
        invoker.executeCommand(cmd);

        // Fetch back real entity
        Patient patient = emergencyRoomFacade.getWaitingPatients().stream()
                .filter(p -> p.getId().toString().equals(resultId[0]))
                .findFirst()
                .orElseGet(() -> emergencyRoomFacade.getInTreatmentPatients().stream()
                        .filter(p -> p.getId().toString().equals(resultId[0]))
                        .findFirst().orElse(tempParam));

        return ResponseEntity.ok(patient);
    }

    // 2. Bekleyen Hastaları Getir
    @GetMapping("/patients/waiting")
    public ResponseEntity<List<Patient>> getWaitingPatients() {
        return ResponseEntity.ok(emergencyRoomFacade.getWaitingPatients());
    }

    // 2.1 Karantinadaki Hastaları Getir
    @GetMapping("/patients/quarantined")
    public ResponseEntity<List<Patient>> getQuarantinedPatients() {
        return ResponseEntity.ok(emergencyRoomFacade.getQuarantinedPatients());
    }

    // 3. Tedavi Gören Hastaları Getir
    @GetMapping("/patients/treating")
    public ResponseEntity<List<Patient>> getInTreatmentPatients() {
        return ResponseEntity.ok(emergencyRoomFacade.getInTreatmentPatients());
    }

    // 4. Doktorların Durumunu Getir
    @GetMapping("/doctors")
    public ResponseEntity<List<Doctor>> getAllDoctors() {
        return ResponseEntity.ok(emergencyRoomFacade.getAllDoctors());
    }

    // 5. Hastayı Taburcu Et
    @PostMapping("/discharge/{patientId}")
    public ResponseEntity<Patient> dischargePatient(@PathVariable Long patientId) {
        // Taburcu öncesi hastayı bulalım ki faturasını görelim
        Patient patient = emergencyRoomFacade.getInTreatmentPatients().stream()
                .filter(p -> p.getId().equals(patientId))
                .findFirst()
                .orElse(null);

        com.example.ersimulator.pattern.command.DischargePatientCommand cmd = 
            new com.example.ersimulator.pattern.command.DischargePatientCommand(emergencyRoomFacade, patientId);
        invoker.executeCommand(cmd);
        
        return ResponseEntity.ok(patient);
    }

    // 6. Simülasyon Durdur / Başlat (Singleton Deseni Entegrasyonu)
    @PostMapping("/simulation/toggle")
    public ResponseEntity<Map<String, Boolean>> toggleSimulation() {
        com.example.ersimulator.pattern.singleton.HospitalSimulationManager manager = 
            com.example.ersimulator.pattern.singleton.HospitalSimulationManager.getInstance();
        
        manager.setSimulationRunning(!manager.isSimulationRunning());
        return ResponseEntity.ok(Map.of("isRunning", manager.isSimulationRunning()));
    }

    @GetMapping("/simulation/status")
    public ResponseEntity<Map<String, Boolean>> getSimulationStatus() {
        return ResponseEntity.ok(Map.of(
            "isRunning", 
            com.example.ersimulator.pattern.singleton.HospitalSimulationManager.getInstance().isSimulationRunning()
        ));
    }

    // 7. Stok Durumunu Getir
    @GetMapping("/inventory")
    public ResponseEntity<Map<String, Integer>> getInventory() {
        return ResponseEntity.ok(mediator.checkInventory());
    }

    // 8. Stokları Yenile
    @PostMapping("/inventory/restock")
    public ResponseEntity<String> restockInventory() {
        mediator.triggerRestock();
        return ResponseEntity.ok("Stoklar başarıyla yenilendi.");
    }
    
    // 9. Doktoru Dinlendir
    @PostMapping("/doctors/rest/{doctorId}")
    public ResponseEntity<Doctor> restDoctor(@PathVariable Long doctorId) {
        Doctor doctor = doctorRepository.findById(doctorId).orElseThrow();
        doctor.setResting(true);
        doctor.setEnergyLevel(Math.min(100, doctor.getEnergyLevel() + 30));
        if (doctor.getEnergyLevel() >= 100) {
            doctor.setResting(false);
        }
        doctorRepository.save(doctor);
        return ResponseEntity.ok(doctor);
    }

    // 10. Salgın Alarmı Tetikle
    @PostMapping("/epidemic")
    public ResponseEntity<String> triggerEpidemic() {
        emergencyRoomFacade.triggerEpidemic(10); // 10 hasta üretir
        return ResponseEntity.ok("Salgın alarmı verildi! 10 hasta karantinaya alındı.");
    }
}
