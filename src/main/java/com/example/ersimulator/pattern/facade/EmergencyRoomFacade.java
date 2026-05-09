package com.example.ersimulator.pattern.facade;

import com.example.ersimulator.model.Doctor;
import com.example.ersimulator.model.Patient;
import com.example.ersimulator.pattern.factory.PatientFactory;
import com.example.ersimulator.pattern.observer.EmergencyNotifier;
import com.example.ersimulator.pattern.singleton.HospitalSimulationManager;
import com.example.ersimulator.pattern.state.InTreatmentState;
import com.example.ersimulator.pattern.state.PatientState;
import com.example.ersimulator.pattern.state.WaitingState;
import com.example.ersimulator.pattern.state.QuarantinedState;
import com.example.ersimulator.pattern.strategy.PriorityTriageStrategy;
import com.example.ersimulator.pattern.strategy.TriageStrategy;
import com.example.ersimulator.repository.DoctorRepository;
import com.example.ersimulator.repository.PatientRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class EmergencyRoomFacade {

    @Autowired
    private PatientRepository patientRepository;

    @Autowired
    private DoctorRepository doctorRepository;

    @Autowired
    private EmergencyNotifier emergencyNotifier;

    @Autowired
    private PriorityTriageStrategy priorityTriageStrategy;

    @Autowired
    private com.example.ersimulator.pattern.mediator.HospitalMediator mediator;

    public Patient admitPatient(String name, int age, String complaint, String urgencyLevel) {
        // 1. Singleton ile simülasyon kontrolü
        if (!HospitalSimulationManager.getInstance().isSimulationRunning()) {
            throw new RuntimeException("Simulation is paused!");
        }

        // 2. Factory ile hasta oluştur
        Patient newPatient = PatientFactory.createPatient(name, age, complaint, urgencyLevel);
        
        // 3. State deseni ile ilk durumu ayarla
        newPatient.setCurrentStateStr("WAITING");
        patientRepository.save(newPatient);

        // OTONOM SALGIN TESPİTİ (Aynı şikayetten 3 kişi birikirse hepsi karantinaya)
        List<Patient> waiting = patientRepository.findByCurrentStateStr("WAITING");
        long similarCases = waiting.stream().filter(p -> p.getComplaint().equalsIgnoreCase(complaint)).count();

        if (similarCases >= 3) {
            // Hepsini karantinaya taşı
            waiting.stream()
                .filter(p -> p.getComplaint().equalsIgnoreCase(complaint))
                .forEach(p -> {
                    p.setCurrentStateStr("QUARANTINED");
                    patientRepository.save(p);
                });
            System.out.println("🚨 Otonom Salgın Tespiti Tetiklendi: " + complaint);
        }

        // 4. Observer ile bildirim (sadece kırmızı kodda yapalım)
        if ("RED".equalsIgnoreCase(urgencyLevel)) {
            emergencyNotifier.notifyObservers(newPatient);
        }
        
        // Doktor atamaya çalış
        assignDoctorToPatient(newPatient);

        return newPatient;
    }

    public void assignDoctorToPatient(Patient patient) {
        if ("WAITING".equals(patient.getCurrentStateStr()) || "QUARANTINED".equals(patient.getCurrentStateStr())) {
            List<Doctor> availableDoctors = doctorRepository.findByIsAvailable(true);
            if (!availableDoctors.isEmpty()) {
                
                // 10. Mediator Pattern: Tedavi icin yeterli stok var mi?
                boolean hasSupplies = mediator.requestSuppliesForTreatment(patient.getUrgencyLevel());
                if (!hasSupplies) {
                    // Yeterli stok yok, atama yapilamaz! Hasta beklemeye devam eder.
                    System.out.println("STOK YETERSİZ! " + patient.getName() + " için atama yapılamadı.");
                    return;
                }

                Doctor assigned = availableDoctors.get(0);
                
                // RESTING KONTROLÜ
                if(assigned.isResting()) {
                    System.out.println(assigned.getName() + " dinleniyor, atama yapılamaz.");
                    return;
                }

                assigned.setAvailable(false);
                patient.setAssignedDoctor(assigned);

                // YORGUNLUK / UZMANLIK ETKİSİ (Dinamik Tedavi Süresi)
                int baseTime = patient.getTreatmentTimeRemaining();
                double multiplier = 1.0;

                // 1. Enerji Düşüklüğü Cezası
                if (assigned.getEnergyLevel() < 30) {
                    multiplier += 0.5; // %50 yavaşlama
                }

                // 2. Uzmanlık Bonusu
                String spec = assigned.getSpecialization();
                String urgency = patient.getUrgencyLevel();
                if (("Surgeon".equalsIgnoreCase(spec) && "RED".equalsIgnoreCase(urgency)) ||
                    ("GP".equalsIgnoreCase(spec) && "GREEN".equalsIgnoreCase(urgency)) ||
                    ("Cardiologist".equalsIgnoreCase(spec) && "YELLOW".equalsIgnoreCase(urgency))) {
                    multiplier -= 0.3; // %30 hızlanma
                }

                int finalTime = (int) (baseTime * multiplier);
                patient.setTreatmentTimeRemaining(finalTime);

                // State'i değiştir
                PatientState state;
                if ("QUARANTINED".equals(patient.getCurrentStateStr())) {
                    state = new QuarantinedState();
                } else {
                    state = new WaitingState();
                }
                state.nextState(patient); // WAITING/QUARANTINED -> IN_TREATMENT
                
                doctorRepository.save(assigned);
                patientRepository.save(patient);
            }
        }
    }

    public void dischargePatient(Long patientId) {
        Patient patient = patientRepository.findById(patientId).orElseThrow();
        if ("IN_TREATMENT".equals(patient.getCurrentStateStr())) {
            
            // 9. Decorator Pattern: Fatura hesaplama (Şikayete göre ilaç ekle)
            com.example.ersimulator.pattern.decorator.Treatment treatment = new com.example.ersimulator.pattern.decorator.BasicTreatment();
            String complaint = patient.getComplaint().toLowerCase();

            if ("RED".equalsIgnoreCase(patient.getUrgencyLevel())) {
                treatment = new com.example.ersimulator.pattern.decorator.SerumDecorator(
                              new com.example.ersimulator.pattern.decorator.BloodUnitDecorator(treatment));
            } else if ("YELLOW".equalsIgnoreCase(patient.getUrgencyLevel())) {
                treatment = new com.example.ersimulator.pattern.decorator.SerumDecorator(
                              new com.example.ersimulator.pattern.decorator.PainkillerDecorator(treatment));
            }

            // Şikayete özel ilaç ekleme (Drug Logic)
            if (complaint.contains("ateş") || complaint.contains("enfeksiyon")) {
                treatment = new com.example.ersimulator.pattern.decorator.AntibioticDecorator(treatment);
            } else if (complaint.contains("ağrı")) {
                treatment = new com.example.ersimulator.pattern.decorator.PainkillerDecorator(treatment);
            } else if (complaint.contains("ısırık") || complaint.contains("kesik")) {
                treatment = new com.example.ersimulator.pattern.decorator.VaccineDecorator(treatment);
            }

            patient.setFinalBill(String.format("Malzemeler: %s | Fatura: %.2f TL", treatment.getDescription(), treatment.getCost()));

            PatientState state = new InTreatmentState();
            state.nextState(patient); // IN_TREATMENT -> DISCHARGED
            
            Doctor doctor = patient.getAssignedDoctor();
            if (doctor != null) {
                // Doktor yorulsun
                int fatigue = 10;
                if ("RED".equalsIgnoreCase(patient.getUrgencyLevel())) fatigue = 20;
                
                doctor.setEnergyLevel(Math.max(0, doctor.getEnergyLevel() - fatigue));
                doctor.setAvailable(true);
                doctor.setPatientsTreated(doctor.getPatientsTreated() + 1);
                
                // Otomatik dinlenme (Eğer enerji %10 altına düşerse)
                if (doctor.getEnergyLevel() < 10) {
                    doctor.setResting(true);
                }

                doctorRepository.save(doctor);
            }
            patient.setAssignedDoctor(null);
            patientRepository.save(patient);
            
            // Boşa çıkan doktora yeni hasta ata
            assignDoctorToNextPatient();
        }
    }
    
    public void assignDoctorToNextPatient() {
        List<Patient> quarantinedPatients = patientRepository.findByCurrentStateStr("QUARANTINED");
        List<Patient> waitingPatients = patientRepository.findByCurrentStateStr("WAITING");
        
        if (quarantinedPatients.isEmpty() && waitingPatients.isEmpty()) return;
        
        Patient nextPatient;
        if (!quarantinedPatients.isEmpty()) {
            List<Patient> sortedQ = priorityTriageStrategy.sortPatients(quarantinedPatients);
            nextPatient = sortedQ.get(0);
        } else {
            List<Patient> sortedW = priorityTriageStrategy.sortPatients(waitingPatients);
            nextPatient = sortedW.get(0);
        }
        
        assignDoctorToPatient(nextPatient);
    }

    public List<Patient> getWaitingPatients() {
        List<Patient> waiting = patientRepository.findByCurrentStateStr("WAITING");
        return priorityTriageStrategy.sortPatients(waiting);
    }
    
    public List<Patient> getInTreatmentPatients() {
        return patientRepository.findByCurrentStateStr("IN_TREATMENT");
    }

    public List<Patient> getQuarantinedPatients() {
        List<Patient> quarantined = patientRepository.findByCurrentStateStr("QUARANTINED");
        return priorityTriageStrategy.sortPatients(quarantined);
    }

    public List<Doctor> getAllDoctors() {
        return doctorRepository.findAll();
    }
    
    public void triggerEpidemic(int count) {
        if (!HospitalSimulationManager.getInstance().isSimulationRunning()) {
            throw new RuntimeException("Simulation is paused!");
        }

        for (int i = 0; i < count; i++) {
            Patient newPatient = PatientFactory.createPatient("Salgın Vakası " + (i + 1), 30 + (int)(Math.random() * 40), "Grip (Salgın Şüphesi)", "RED");
            PatientState state = new QuarantinedState();
            newPatient.setCurrentStateStr("QUARANTINED");
            patientRepository.save(newPatient);
            emergencyNotifier.notifyObservers(newPatient);
            assignDoctorToPatient(newPatient);
        }
    }
}
