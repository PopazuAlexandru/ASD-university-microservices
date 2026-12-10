package com.university.professor;

import com.university.professor.model.Professor;
import com.university.professor.repository.ProfessorRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.loadbalancer.LoadBalanced;
import org.springframework.context.annotation.Bean;
import org.springframework.web.client.RestTemplate;

@SpringBootApplication
public class ProfessorServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(ProfessorServiceApplication.class, args);
    }

    @Bean
    @LoadBalanced
    public RestTemplate restTemplate() {
        return new RestTemplate();
    }

    @Bean
    CommandLineRunner seedProfessors(ProfessorRepository repo) {
        return args -> {
            if (repo.count() == 0) {
                Professor p1 = new Professor();
                p1.setFirstName("Elena");
                p1.setLastName("Ionescu");
                p1.setEmail("elena.ionescu@university.ro");
                p1.setDepartment("Computer Science");
                p1.setAcademicTitle("Associate Professor");
                repo.save(p1);
            }
        };
    }
}
