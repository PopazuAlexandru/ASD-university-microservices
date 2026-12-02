package com.university.professor.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "course_assignments")
public class CourseAssignment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long professorId;

    @Column(nullable = false)
    private Long courseId;

    private String courseTitleSnapshot;

    private String teachingRole; // e.g. LECTURER, LAB_INSTRUCTOR

    private LocalDateTime assignedAt;

    @PrePersist
    @PreUpdate
    public void onSave() {
        this.assignedAt = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getProfessorId() { return professorId; }
    public void setProfessorId(Long professorId) { this.professorId = professorId; }

    public Long getCourseId() { return courseId; }
    public void setCourseId(Long courseId) { this.courseId = courseId; }

    public String getCourseTitleSnapshot() { return courseTitleSnapshot; }
    public void setCourseTitleSnapshot(String courseTitleSnapshot) { this.courseTitleSnapshot = courseTitleSnapshot; }

    public String getTeachingRole() { return teachingRole; }
    public void setTeachingRole(String teachingRole) { this.teachingRole = teachingRole; }

    public LocalDateTime getAssignedAt() { return assignedAt; }
    public void setAssignedAt(LocalDateTime assignedAt) { this.assignedAt = assignedAt; }
}
