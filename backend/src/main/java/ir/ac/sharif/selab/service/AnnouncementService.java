package ir.ac.sharif.selab.service;

import ir.ac.sharif.selab.domain.Announcement;
import ir.ac.sharif.selab.domain.AppUser;
import ir.ac.sharif.selab.domain.Course;
import ir.ac.sharif.selab.domain.CourseStatus;
import ir.ac.sharif.selab.domain.Role;
import ir.ac.sharif.selab.repository.AnnouncementRepository;
import ir.ac.sharif.selab.repository.EnrollmentRepository;
import ir.ac.sharif.selab.web.BadRequestException;
import ir.ac.sharif.selab.web.ForbiddenException;
import ir.ac.sharif.selab.web.dto.AnnouncementDto;
import ir.ac.sharif.selab.web.dto.CreateAnnouncementRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class AnnouncementService {

    private final AnnouncementRepository announcements;
    private final EnrollmentRepository enrollments;
    private final CourseService courses;
    private final DemoUserResolver demoUsers;
    private final EnrolledAudience audience;
    private final AudienceSummaryFormatter summaryFormatter;

    public AnnouncementService(AnnouncementRepository announcements,
                               EnrollmentRepository enrollments,
                               CourseService courses,
                               DemoUserResolver demoUsers,
                               EnrolledAudience audience,
                               AudienceSummaryFormatter summaryFormatter) {
        this.announcements = announcements;
        this.enrollments = enrollments;
        this.courses = courses;
        this.demoUsers = demoUsers;
        this.audience = audience;
        this.summaryFormatter = summaryFormatter;
    }

    @Transactional(readOnly = true)
    public List<AnnouncementDto> list(Long courseId, Long userId) {
        AppUser user = demoUsers.require(userId);
        Course course = courses.findCourse(courseId);
        if (user.getRole() == Role.INSTRUCTOR) {
            demoUsers.requireOwner(course.getInstructor(), user.getId());
        } else {
            if (course.getStatus() != CourseStatus.PUBLISHED) {
                throw new ForbiddenException("این درس منتشر نشده است");
            }
            if (!enrollments.existsByCourseIdAndStudentId(courseId, user.getId())) {
                throw new ForbiddenException("ابتدا در این درس ثبت‌نام کنید");
            }
        }
        return announcements.findByCourseIdOrderByCreatedAtDesc(courseId).stream()
                .map(this::toDto)
                .toList();
    }

    @Transactional
    public AnnouncementDto publish(Long courseId, Long instructorId, CreateAnnouncementRequest request) {
        AppUser instructor = demoUsers.requireInstructor(instructorId);
        Course course = courses.findCourse(courseId);
        demoUsers.requireOwner(course.getInstructor(), instructor.getId());
        if (course.getStatus() != CourseStatus.PUBLISHED) {
            throw new BadRequestException("اعلان فقط برای درس منتشرشده ثبت می‌شود");
        }
        validateRequest(request);
        List<String> names = audience.namesFor(courseId);
        Announcement announcement = new Announcement(
                course,
                request.title().trim(),
                request.body().trim(),
                summaryFormatter.format(names),
                names.size());
        return toDto(announcements.save(announcement));
    }

    private void validateRequest(CreateAnnouncementRequest request) {
        if (request.title() == null || request.title().trim().isEmpty()) {
            throw new BadRequestException("عنوان اعلان الزامی است");
        }
        if (request.body() == null || request.body().trim().isEmpty()) {
            throw new BadRequestException("متن اعلان الزامی است");
        }
    }

    private AnnouncementDto toDto(Announcement announcement) {
        return new AnnouncementDto(
                announcement.getId(),
                announcement.getTitle(),
                announcement.getBody(),
                announcement.getCreatedAt(),
                announcement.getAudienceCount(),
                announcement.getAudienceSummary());
    }
}
