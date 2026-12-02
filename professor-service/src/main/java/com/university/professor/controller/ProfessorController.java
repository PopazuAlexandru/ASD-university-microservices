package com.university.professor.controller;

import com.university.professor.model.CourseAssignment;
import com.university.professor.model.Professor;
import com.university.professor.service.ProfessorManagementService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/professors")
public class ProfessorController {

    private final ProfessorManagementService professorService;

    public ProfessorController(ProfessorManagementService professorService) {
        this.professorService = professorService;
    }

    @PostMapping
    public ResponseEntity<Professor> createProfessor(@RequestBody Professor professor) {
        return ResponseEntity.status(HttpStatus.CREATED).body(professorService.createProfessor(professor));
    }

    @GetMapping
    public ResponseEntity<List<Professor>> getAllProfessors() {
        return ResponseEntity.ok(professorService.getAllProfessors());
    }

    @GetMapping("/{id}")
    public ResponseEntity<Professor> getProfessorById(@PathVariable Long id) {
        return ResponseEntity.ok(professorService.getProfessorById(id));
    }

    @PutMapping("/{id}")
    public ResponseEntity<Professor> updatePersonalData(@PathVariable Long id, @RequestBody Professor professor) {
        return ResponseEntity.ok(professorService.updatePersonalData(id, professor));
    }

    @GetMapping("/{id}/assignments")
    public ResponseEntity<List<CourseAssignment>> getAssignments(@PathVariable Long id) {
        return ResponseEntity.ok(professorService.getAssignments(id));
    }

    @PutMapping("/{id}/assignments")
    public ResponseEntity<List<CourseAssignment>> updateAssignments(
            @PathVariable Long id,
            @RequestBody List<CourseAssignment> assignments) {
        return ResponseEntity.ok(professorService.updateAssignments(id, assignments));
    }
}
