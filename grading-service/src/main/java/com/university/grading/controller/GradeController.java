package com.university.grading.controller;

import com.university.grading.model.Grade;
import com.university.grading.service.GradeManagementService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/grades")
public class GradeController {

    private final GradeManagementService gradeService;

    public GradeController(GradeManagementService gradeService) {
        this.gradeService = gradeService;
    }

    @PostMapping
    public ResponseEntity<Grade> uploadGrade(@RequestBody Grade grade) {
        Grade saved = gradeService.uploadGrade(grade);
        return ResponseEntity.status(HttpStatus.CREATED).body(saved);
    }

    @PutMapping("/{gradeId}")
    public ResponseEntity<Grade> modifyGrade(
            @PathVariable Long gradeId,
            @RequestBody Map<String, Object> payload) {
        Double score = payload.get("score") != null ? Double.valueOf(payload.get("score").toString()) : null;
        String remarks = payload.get("remarks") != null ? payload.get("remarks").toString() : null;
        Grade updated = gradeService.modifyGrade(gradeId, score, remarks);
        return ResponseEntity.ok(updated);
    }

    @GetMapping("/student/{studentId}")
    public ResponseEntity<List<Grade>> getGradesByStudent(@PathVariable Long studentId) {
        return ResponseEntity.ok(gradeService.getGradesByStudent(studentId));
    }

    @GetMapping("/course/{courseId}")
    public ResponseEntity<List<Grade>> getGradesByCourse(@PathVariable Long courseId) {
        return ResponseEntity.ok(gradeService.getGradesByCourse(courseId));
    }
}
