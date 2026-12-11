package com.sms.student.service;

import com.sms.student.dto.StudentRequest;
import com.sms.student.dto.StudentResponse;
import com.sms.student.entity.Student;
import com.sms.student.exception.DuplicateEmailException;
import com.sms.student.exception.StudentNotFoundException;
import com.sms.student.mapper.StudentMapper;
import com.sms.student.repository.StudentRepository;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional(readOnly = true)
public class StudentService {

    private final StudentRepository studentRepository;

    public StudentService(StudentRepository studentRepository) {
        this.studentRepository = studentRepository;
    }

    @Transactional
    public StudentResponse createStudent(StudentRequest request) {
        String email = StudentMapper.normalizeEmail(request.email());
        if (studentRepository.existsByEmail(email)) {
            throw new DuplicateEmailException(email);
        }
        Student saved = studentRepository.saveAndFlush(StudentMapper.toEntity(request));
        return StudentMapper.toResponse(saved);
    }

    public List<StudentResponse> getAllStudents() {
        return studentRepository.findAll(Sort.by("studentId")).stream()
                .map(StudentMapper::toResponse)
                .toList();
    }

    public StudentResponse getStudentById(Long id) {
        return StudentMapper.toResponse(findOrThrow(id));
    }

    @Transactional
    public StudentResponse updateStudent(Long id, StudentRequest request) {
        Student student = findOrThrow(id);
        String email = StudentMapper.normalizeEmail(request.email());
        if (studentRepository.existsByEmailAndStudentIdNot(email, id)) {
            throw new DuplicateEmailException(email);
        }
        StudentMapper.updateEntity(student, request);
        // flush now so updatedAt is set and constraint violations surface inside this method
        return StudentMapper.toResponse(studentRepository.saveAndFlush(student));
    }

    @Transactional
    public void deleteStudent(Long id) {
        studentRepository.delete(findOrThrow(id));
    }

    private Student findOrThrow(Long id) {
        return studentRepository.findById(id).orElseThrow(() -> new StudentNotFoundException(id));
    }
}
