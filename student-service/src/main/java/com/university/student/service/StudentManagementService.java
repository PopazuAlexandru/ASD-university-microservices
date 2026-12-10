package com.university.student.service;

import com.university.student.model.CourseRegistration;
import com.university.student.model.Student;
import com.university.student.repository.RegistrationRepository;
import com.university.student.repository.StudentRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.client.circuitbreaker.CircuitBreaker;
import org.springframework.cloud.client.circuitbreaker.CircuitBreakerFactory;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class StudentManagementService {

    private static final Logger log = LoggerFactory.getLogger(StudentManagementService.class);

    private final StudentRepository studentRepository;
    private final RegistrationRepository registrationRepository;
    private final RestTemplate restTemplate;
    private final CircuitBreakerFactory<?, ?> circuitBreakerFactory;

    @Value("${services.course.url}")
    private String courseServiceUrl;

    @Value("${services.grading.url}")
    private String gradingServiceUrl;

    public StudentManagementService(StudentRepository studentRepository,
                                    RegistrationRepository registrationRepository,
                                    RestTemplate restTemplate,
                                    CircuitBreakerFactory<?, ?> circuitBreakerFactory) {
        this.studentRepository = studentRepository;
        this.registrationRepository = registrationRepository;
        this.restTemplate = restTemplate;
        this.circuitBreakerFactory = circuitBreakerFactory;
    }

    public Student createStudent(Student student) {
        if (student.getFirstName() == null || student.getLastName() == null || student.getEmail() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "firstName, lastName, and email are required");
        }
        return studentRepository.save(student);
    }

    public List<Student> getAllStudents() {
        return studentRepository.findAll();
    }

    public Student getStudentById(Long id) {
        return studentRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Student not found with id: " + id));
    }

    public Student updatePersonalData(Long id, Student updated) {
        Student existing = getStudentById(id);
        if (updated.getFirstName() != null) existing.setFirstName(updated.getFirstName());
        if (updated.getLastName() != null) existing.setLastName(updated.getLastName());
        if (updated.getEmail() != null) existing.setEmail(updated.getEmail());
        if (updated.getStudentGroup() != null) existing.setStudentGroup(updated.getStudentGroup());
        return studentRepository.save(existing);
    }

    public CourseRegistration registerForCourse(Long studentId, Long courseId) {
        getStudentById(studentId);
        if (courseId == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "courseId is required");
        }
        if (registrationRepository.existsByStudentIdAndCourseId(studentId, courseId)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Student is already registered for course " + courseId);
        }

        // Dynamic service discovery call to Course Management Service protected by Circuit Breaker
        CircuitBreaker courseCB = circuitBreakerFactory.create("courseServiceCB");
        String courseTitle = courseCB.run(
                () -> {
                    ResponseEntity<Map<String, Object>> response = restTemplate.exchange(
                            courseServiceUrl + "/" + courseId,
                            HttpMethod.GET,
                            null,
                            new ParameterizedTypeReference<>() {}
                    );
                    if (response.getBody() != null && response.getBody().get("title") != null) {
                        return response.getBody().get("title").toString();
                    }
                    return "Unknown Course";
                },
                throwable -> {
                    log.warn("Circuit Breaker fallback triggered for courseServiceCB (courseId={}): {}", courseId, throwable.getMessage());
                    if (throwable instanceof HttpClientErrorException.NotFound) {
                        throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Course not found with id: " + courseId);
                    }
                    throw new ResponseStatusException(
                            HttpStatus.SERVICE_UNAVAILABLE,
                            "Circuit Breaker Fallback: Course Service is temporarily unavailable. Registration cannot be verified right now."
                    );
                }
        );

        CourseRegistration reg = new CourseRegistration();
        reg.setStudentId(studentId);
        reg.setCourseId(courseId);
        reg.setCourseTitleSnapshot(courseTitle);
        return registrationRepository.save(reg);
    }

    public List<CourseRegistration> getRegistrations(Long studentId) {
        getStudentById(studentId);
        return registrationRepository.findByStudentId(studentId);
    }

    public List<Map<String, Object>> getStudentGrades(Long studentId) {
        getStudentById(studentId);

        // Dynamic service discovery call to Grading Service protected by Resilience4j Circuit Breaker
        CircuitBreaker gradingCB = circuitBreakerFactory.create("gradingServiceCB");
        return gradingCB.run(
                () -> {
                    ResponseEntity<List<Map<String, Object>>> response = restTemplate.exchange(
                            gradingServiceUrl + "/student/" + studentId,
                            HttpMethod.GET,
                            null,
                            new ParameterizedTypeReference<>() {}
                    );
                    return response.getBody() != null ? response.getBody() : List.of();
                },
                throwable -> {
                    log.warn("Circuit Breaker fallback triggered for gradingServiceCB (studentId={}): {}", studentId, throwable.getMessage());
                    Map<String, Object> fallbackPayload = new LinkedHashMap<>();
                    fallbackPayload.put("studentId", studentId);
                    fallbackPayload.put("fallback", true);
                    fallbackPayload.put("circuitBreaker", "gradingServiceCB");
                    fallbackPayload.put("status", "GRADING_SERVICE_UNAVAILABLE");
                    fallbackPayload.put("message", "Fallback response: Grading Service is currently down or unreachable. Displaying cached/empty grade list.");
                    fallbackPayload.put("reason", throwable.getClass().getSimpleName() + ": " + throwable.getMessage());
                    fallbackPayload.put("timestamp", LocalDateTime.now().toString());
                    fallbackPayload.put("grades", List.of());
                    return List.of(fallbackPayload);
                }
        );
    }
}
