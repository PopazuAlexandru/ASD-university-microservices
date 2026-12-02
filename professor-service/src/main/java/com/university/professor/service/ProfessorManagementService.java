package com.university.professor.service;

import com.university.professor.model.CourseAssignment;
import com.university.professor.model.Professor;
import com.university.professor.repository.CourseAssignmentRepository;
import com.university.professor.repository.ProfessorRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.server.ResponseStatusException;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Service
public class ProfessorManagementService {

    private final ProfessorRepository professorRepository;
    private final CourseAssignmentRepository assignmentRepository;
    private final RestTemplate restTemplate;

    @Value("${services.course.url}")
    private String courseServiceUrl;

    public ProfessorManagementService(ProfessorRepository professorRepository,
                                      CourseAssignmentRepository assignmentRepository,
                                      RestTemplate restTemplate) {
        this.professorRepository = professorRepository;
        this.assignmentRepository = assignmentRepository;
        this.restTemplate = restTemplate;
    }

    public Professor createProfessor(Professor professor) {
        if (professor.getFirstName() == null || professor.getLastName() == null || professor.getEmail() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "firstName, lastName, and email are required");
        }
        return professorRepository.save(professor);
    }

    public List<Professor> getAllProfessors() {
        return professorRepository.findAll();
    }

    public Professor getProfessorById(Long id) {
        return professorRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Professor not found with id: " + id));
    }

    public Professor updatePersonalData(Long id, Professor updated) {
        Professor existing = getProfessorById(id);
        if (updated.getFirstName() != null) existing.setFirstName(updated.getFirstName());
        if (updated.getLastName() != null) existing.setLastName(updated.getLastName());
        if (updated.getEmail() != null) existing.setEmail(updated.getEmail());
        if (updated.getDepartment() != null) existing.setDepartment(updated.getDepartment());
        if (updated.getAcademicTitle() != null) existing.setAcademicTitle(updated.getAcademicTitle());
        return professorRepository.save(existing);
    }

    public List<CourseAssignment> getAssignments(Long professorId) {
        getProfessorById(professorId);
        return assignmentRepository.findByProfessorId(professorId);
    }

    @Transactional
    public List<CourseAssignment> updateAssignments(Long professorId, List<CourseAssignment> incomingAssignments) {
        getProfessorById(professorId);
        if (incomingAssignments == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Assignments list is required");
        }

        List<CourseAssignment> savedList = new ArrayList<>();
        for (CourseAssignment item : incomingAssignments) {
            if (item.getCourseId() == null) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "courseId is required for each assignment");
            }
            // Synchronous REST call to Course Management Service
            String courseTitle = validateAndFetchCourseTitle(item.getCourseId());
            CourseAssignment assignment = new CourseAssignment();
            assignment.setProfessorId(professorId);
            assignment.setCourseId(item.getCourseId());
            assignment.setCourseTitleSnapshot(courseTitle);
            assignment.setTeachingRole(item.getTeachingRole() != null ? item.getTeachingRole() : "LECTURER");
            savedList.add(assignment);
        }

        // Replace existing assignments for this professor
        List<CourseAssignment> old = assignmentRepository.findByProfessorId(professorId);
        assignmentRepository.deleteAll(old);
        return assignmentRepository.saveAll(savedList);
    }

    private String validateAndFetchCourseTitle(Long courseId) {
        try {
            ResponseEntity<Map<String, Object>> response = restTemplate.exchange(
                    courseServiceUrl + "/" + courseId,
                    HttpMethod.GET,
                    null,
                    new ParameterizedTypeReference<>() {}
            );
            if (response.getBody() != null && response.getBody().get("title") != null) {
                return response.getBody().get("title").toString();
            }
            return "Course #" + courseId;
        } catch (RestClientException ex) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Course validation failed via synchronous REST call to Course Service (" + courseServiceUrl + "/" + courseId + ")"
            );
        }
    }
}
