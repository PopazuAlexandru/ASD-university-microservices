package com.university.course.service;

import com.university.course.model.Course;
import com.university.course.repository.CourseRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class CourseManagementService {

    private final CourseRepository courseRepository;

    public CourseManagementService(CourseRepository courseRepository) {
        this.courseRepository = courseRepository;
    }

    public Course createCourse(Course course) {
        if (course.getCode() == null || course.getTitle() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Course code and title are required");
        }
        return courseRepository.save(course);
    }

    public List<Course> getAllCourses() {
        return courseRepository.findAll();
    }

    public Course getCourseById(Long id) {
        return courseRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Course not found with id: " + id));
    }

    public Course updateCourse(Long id, Course updated) {
        Course existing = getCourseById(id);
        if (updated.getCode() != null) existing.setCode(updated.getCode());
        if (updated.getTitle() != null) existing.setTitle(updated.getTitle());
        if (updated.getDescription() != null) existing.setDescription(updated.getDescription());
        if (updated.getCurriculum() != null) existing.setCurriculum(updated.getCurriculum());
        if (updated.getCredits() != null) existing.setCredits(updated.getCredits());
        return courseRepository.save(existing);
    }

    public void deleteCourse(Long id) {
        Course existing = getCourseById(id);
        courseRepository.delete(existing);
    }
}
