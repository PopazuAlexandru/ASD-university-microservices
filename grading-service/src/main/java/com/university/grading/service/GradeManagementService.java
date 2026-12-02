package com.university.grading.service;

import com.university.grading.model.Grade;
import com.university.grading.repository.GradeRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class GradeManagementService {

    private final GradeRepository gradeRepository;
    private final RestTemplate restTemplate;

    @Value("${services.student.url}")
    private String studentServiceUrl;

    @Value("${services.course.url}")
    private String courseServiceUrl;

    @Value("${services.validation.enabled}")
    private boolean validationEnabled;

    public GradeManagementService(GradeRepository gradeRepository, RestTemplate restTemplate) {
        this.gradeRepository = gradeRepository;
        this.restTemplate = restTemplate;
    }

    public Grade uploadGrade(Grade grade) {
        if (grade.getStudentId() == null || grade.getCourseId() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "studentId and courseId are required");
        }
        if (grade.getScore() == null || grade.getScore() < 1.0 || grade.getScore() > 10.0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Grade score must be between 1.0 and 10.0");
        }

        if (validationEnabled) {
            validateRemoteEntity(studentServiceUrl + "/" + grade.getStudentId(), "Student");
            validateRemoteEntity(courseServiceUrl + "/" + grade.getCourseId(), "Course");
        }

        return gradeRepository.save(grade);
    }

    public Grade modifyGrade(Long gradeId, Double newScore, String remarks) {
        if (newScore == null || newScore < 1.0 || newScore > 10.0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Grade score must be between 1.0 and 10.0");
        }

        Grade existing = gradeRepository.findById(gradeId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Grade not found: " + gradeId));
        existing.setScore(newScore);
        if (remarks != null) {
            existing.setRemarks(remarks);
        }
        return gradeRepository.save(existing);
    }

    public List<Grade> getGradesByStudent(Long studentId) {
        return gradeRepository.findByStudentId(studentId);
    }

    public List<Grade> getGradesByCourse(Long courseId) {
        return gradeRepository.findByCourseId(courseId);
    }

    private void validateRemoteEntity(String url, String entityName) {
        try {
            restTemplate.getForEntity(url, String.class);
        } catch (RestClientException ex) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    entityName + " validation failed via synchronous REST call to " + url
            );
        }
    }
}
