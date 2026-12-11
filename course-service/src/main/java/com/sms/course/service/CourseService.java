package com.sms.course.service;

import com.sms.course.dto.CourseRequest;
import com.sms.course.dto.CourseResponse;
import com.sms.course.entity.Course;
import com.sms.course.exception.CourseNotFoundException;
import com.sms.course.exception.DuplicateCourseCodeException;
import com.sms.course.mapper.CourseMapper;
import com.sms.course.repository.CourseRepository;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional(readOnly = true)
public class CourseService {

    private final CourseRepository courseRepository;

    public CourseService(CourseRepository courseRepository) {
        this.courseRepository = courseRepository;
    }

    @Transactional
    public CourseResponse createCourse(CourseRequest request) {
        String code = CourseMapper.normalizeCode(request.courseCode());
        if (courseRepository.existsByCourseCode(code)) {
            throw new DuplicateCourseCodeException(code);
        }
        Course saved = courseRepository.saveAndFlush(CourseMapper.toEntity(request));
        return CourseMapper.toResponse(saved);
    }

    public List<CourseResponse> getAllCourses() {
        return courseRepository.findAll(Sort.by("courseId")).stream()
                .map(CourseMapper::toResponse)
                .toList();
    }

    public CourseResponse getCourseById(Long id) {
        return CourseMapper.toResponse(findOrThrow(id));
    }

    @Transactional
    public CourseResponse updateCourse(Long id, CourseRequest request) {
        Course course = findOrThrow(id);
        String code = CourseMapper.normalizeCode(request.courseCode());
        if (courseRepository.existsByCourseCodeAndCourseIdNot(code, id)) {
            throw new DuplicateCourseCodeException(code);
        }
        CourseMapper.updateEntity(course, request);
        // flush now so constraint violations surface inside this method
        return CourseMapper.toResponse(courseRepository.saveAndFlush(course));
    }

    @Transactional
    public void deleteCourse(Long id) {
        courseRepository.delete(findOrThrow(id));
    }

    private Course findOrThrow(Long id) {
        return courseRepository.findById(id).orElseThrow(() -> new CourseNotFoundException(id));
    }
}
