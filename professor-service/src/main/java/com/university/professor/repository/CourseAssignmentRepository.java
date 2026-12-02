package com.university.professor.repository;

import com.university.professor.model.CourseAssignment;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface CourseAssignmentRepository extends JpaRepository<CourseAssignment, Long> {
    List<CourseAssignment> findByProfessorId(Long professorId);
}
