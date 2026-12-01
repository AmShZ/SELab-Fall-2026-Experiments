package ir.ac.sharif.selab.bdd;

import ir.ac.sharif.selab.domain.AppUser;
import ir.ac.sharif.selab.domain.Assignment;
import ir.ac.sharif.selab.domain.Course;
import ir.ac.sharif.selab.domain.Enrollment;
import ir.ac.sharif.selab.domain.Role;
import ir.ac.sharif.selab.domain.Submission;
import ir.ac.sharif.selab.repository.AppUserRepository;
import ir.ac.sharif.selab.repository.AssignmentRepository;
import ir.ac.sharif.selab.repository.CourseRepository;
import ir.ac.sharif.selab.repository.EnrollmentRepository;
import ir.ac.sharif.selab.repository.SubmissionRepository;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.Instant;
import java.util.concurrent.atomic.AtomicInteger;

@Component
public class BddFixtures {

    private static final AtomicInteger SEQUENCE = new AtomicInteger();

    private final AppUserRepository users;
    private final CourseRepository courses;
    private final EnrollmentRepository enrollments;
    private final AssignmentRepository assignments;
    private final SubmissionRepository submissions;

    public BddFixtures(AppUserRepository users,
                       CourseRepository courses,
                       EnrollmentRepository enrollments,
                       AssignmentRepository assignments,
                       SubmissionRepository submissions) {
        this.users = users;
        this.courses = courses;
        this.enrollments = enrollments;
        this.assignments = assignments;
        this.submissions = submissions;
    }

    public AppUser instructor() {
        return users.save(new AppUser("استاد سناریو " + SEQUENCE.incrementAndGet(), Role.INSTRUCTOR));
    }

    public AppUser student() {
        return users.save(new AppUser("دانشجوی سناریو " + SEQUENCE.incrementAndGet(), Role.STUDENT));
    }

    public Course publishedCourse(AppUser instructor) {
        Course course = new Course(
                "BDD" + SEQUENCE.incrementAndGet(),
                "درس سناریو " + SEQUENCE.get(),
                instructor);
        course.publish();
        return courses.save(course);
    }

    public void enroll(Course course, AppUser student) {
        enrollments.save(new Enrollment(course, student, Instant.now()));
    }

    public Assignment publishedAssignment(Course course) {
        Assignment assignment = new Assignment(
                course,
                "تکلیف سناریو " + SEQUENCE.incrementAndGet(),
                "توضیح تکلیف سناریو",
                Instant.now().plus(Duration.ofDays(5)));
        assignment.publish();
        return assignments.save(assignment);
    }

    public Submission submission(Assignment assignment, AppUser student, String content, String url) {
        return submissions.save(new Submission(assignment, student, content, url));
    }
    public Assignment assignment(Course course, boolean published, Instant deadline) {
        Assignment assignment = new Assignment(course,
                "تکلیف سناریو " + SEQUENCE.incrementAndGet(), "توضیح", deadline);
        if (published) {
            assignment.publish();
        }
        return assignments.save(assignment);
    }
}
