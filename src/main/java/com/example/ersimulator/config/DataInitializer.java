package com.example.ersimulator.config;

import com.example.ersimulator.model.Doctor;
import com.example.ersimulator.repository.DoctorRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class DataInitializer {

    @Bean
    CommandLineRunner initDatabase(DoctorRepository doctorRepository) {
        return args -> {
            if (doctorRepository.count() == 0) {
                doctorRepository.save(new Doctor("Dr. Gregory House", "Surgeon"));
                doctorRepository.save(new Doctor("Dr. Meredith Grey", "Cardiologist"));
                doctorRepository.save(new Doctor("Dr. John Watson", "GP"));
            }
        };
    }
}
