package com.university.student;

import com.university.student.model.Student;
import com.university.student.repository.StudentRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.loadbalancer.LoadBalanced;
import org.springframework.context.annotation.Bean;
import org.springframework.web.client.RestTemplate;

@SpringBootApplication
public class StudentServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(StudentServiceApplication.class, args);
    }

    @Bean
    @LoadBalanced
    public RestTemplate restTemplate() {
        return new RestTemplate();
    }

    @Bean
    CommandLineRunner seedStudents(StudentRepository repo) {
        return args -> {
            if (repo.count() == 0) {
                Student s1 = new Student();
                s1.setFirstName("George Alexandru");
                s1.setLastName("Popazu");
                s1.setEmail("george.popazu@student.university.ro");
                s1.setStudentGroup("1241 EC");
                repo.save(s1);
            }
        };
    }
}
