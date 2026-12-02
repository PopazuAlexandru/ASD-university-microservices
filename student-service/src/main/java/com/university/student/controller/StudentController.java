package com.university.student.controller;

import com.university.student.model.CourseRegistration;
import com.university.student.model.Student;
import com.university.student.service.StudentManagementService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/students")
public class StudentController {

    private final StudentManagementService studentService;

    public StudentController(StudentManagementService studentService) {
        this.studentService = studentService;
    }

    @PostMapping
    public ResponseEntity<Student> createStudent(@RequestBody Student student) {
        return ResponseEntity.status(HttpStatus.CREATED).body(studentService.createStudent(student));
    }

    @GetMapping
    public ResponseEntity<List<Student>> getAllStudents() {
        return ResponseEntity.ok(studentService.getAllStudents());
    }

    @GetMapping("/{id}")
    public ResponseEntity<Student> getStudentById(@PathVariable Long id) {
        return ResponseEntity.ok(studentService.getStudentById(id));
    }

    @PutMapping("/{id}")
    public ResponseEntity<Student> updatePersonalData(@PathVariable Long id, @RequestBody Student student) {
        return ResponseEntity.ok(studentService.updatePersonalData(id, student));
    }

    @PostMapping("/{id}/registrations")
    public ResponseEntity<CourseRegistration> registerForCourse(
            @PathVariable Long id,
            @RequestBody Map<String, Long> payload) {
        CourseRegistration reg = studentService.registerForCourse(id, payload.get("courseId"));
        return ResponseEntity.status(HttpStatus.CREATED).body(reg);
    }

    @GetMapping("/{id}/registrations")
    public ResponseEntity<List<CourseRegistration>> getRegistrations(@PathVariable Long id) {
        return ResponseEntity.ok(studentService.getRegistrations(id));
    }

    @GetMapping("/{id}/grades")
    public ResponseEntity<List<Map<String, Object>>> getStudentGrades(@PathVariable Long id) {
        return ResponseEntity.ok(studentService.getStudentGrades(id));
    }
}
