package com.university.course;

import com.university.course.model.Course;
import com.university.course.repository.CourseRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;

@SpringBootApplication
public class CourseServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(CourseServiceApplication.class, args);
    }

    @Bean
    CommandLineRunner seedCourses(CourseRepository repo) {
        return args -> {
            if (repo.count() == 0) {
                Course c1 = new Course();
                c1.setCode("CS-401");
                c1.setTitle("Software Design and Architecture");
                c1.setDescription("Design patterns, Enterprise Integration Patterns, and Microservices.");
                c1.setCurriculum("Week 1-4: GoF Patterns; Week 5-8: EIP; Week 9-12: Microservices & Cloud.");
                c1.setCredits(6);
                repo.save(c1);
            }
        };
    }
}
