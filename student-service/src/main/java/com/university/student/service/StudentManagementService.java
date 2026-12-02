package com.university.student.service;

import com.university.student.model.CourseRegistration;
import com.university.student.model.Student;
import com.university.student.repository.RegistrationRepository;
import com.university.student.repository.StudentRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Map;

@Service
public class StudentManagementService {

    private final StudentRepository studentRepository;
    private final RegistrationRepository registrationRepository;
    private final RestTemplate restTemplate;

    @Value("${services.course.url}")
    private String courseServiceUrl;

    @Value("${services.grading.url}")
    private String gradingServiceUrl;

    public StudentManagementService(StudentRepository studentRepository,
                                    RegistrationRepository registrationRepository,
                                    RestTemplate restTemplate) {
        this.studentRepository = studentRepository;
        this.registrationRepository = registrationRepository;
        this.restTemplate = restTemplate;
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

        // Synchronous REST call to Course Management Service
        String courseTitle = "Unknown Course";
        try {
            ResponseEntity<Map<String, Object>> response = restTemplate.exchange(
                    courseServiceUrl + "/" + courseId,
                    HttpMethod.GET,
                    null,
                    new ParameterizedTypeReference<>() {}
            );
            if (response.getBody() != null && response.getBody().get("title") != null) {
                courseTitle = response.getBody().get("title").toString();
            }
        } catch (RestClientException ex) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Course validation failed via synchronous REST call to Course Service (" + courseServiceUrl + "/" + courseId + ")"
            );
        }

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
        // Synchronous REST call to Grading Service
        try {
            ResponseEntity<List<Map<String, Object>>> response = restTemplate.exchange(
                    gradingServiceUrl + "/student/" + studentId,
                    HttpMethod.GET,
                    null,
                    new ParameterizedTypeReference<>() {}
            );
            return response.getBody() != null ? response.getBody() : List.of();
        } catch (RestClientException ex) {
            throw new ResponseStatusException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "Could not retrieve grades from Grading Service at " + gradingServiceUrl
            );
        }
    }
}
