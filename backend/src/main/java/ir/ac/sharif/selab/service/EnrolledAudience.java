package ir.ac.sharif.selab.service;

import ir.ac.sharif.selab.domain.AppUser;
import ir.ac.sharif.selab.domain.Enrollment;
import ir.ac.sharif.selab.repository.EnrollmentRepository;
import org.springframework.stereotype.Component;
import java.util.List;
import java.util.Objects;

@Component
public class EnrolledAudience {
    private final EnrollmentRepository enrollments;

    public EnrolledAudience(EnrollmentRepository enrollments) {
        this.enrollments = enrollments;
    }

    public List<String> namesFor(Long courseId) {
        return enrollments.findByCourseId(courseId).stream()
                .map(Enrollment::getStudent).filter(Objects::nonNull)
                .map(AppUser::getFullName).filter(Objects::nonNull)
                .sorted().toList();
    }
}
