package ir.ac.sharif.selab.bdd.steps;

import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import ir.ac.sharif.selab.bdd.BddFixtures;
import ir.ac.sharif.selab.bdd.ScenarioState;
import ir.ac.sharif.selab.repository.SubmissionRepository;
import ir.ac.sharif.selab.service.SubmissionService;
import ir.ac.sharif.selab.web.ApiException;
import ir.ac.sharif.selab.web.dto.GradeRequest;
import ir.ac.sharif.selab.web.dto.SubmissionDto;
import org.springframework.beans.factory.annotation.Autowired;
import java.time.Duration;
import java.time.Instant;
import java.util.function.Supplier;
import static org.assertj.core.api.Assertions.assertThat;

public class SubmissionLifecycleSteps {
    @Autowired private ScenarioState state;
    @Autowired private BddFixtures fixtures;
    @Autowired private SubmissionService submissions;
    @Autowired private SubmissionRepository repository;

    @Given("the student has an existing answer {string}")
    public void existingAnswer(String content) {
        state.submission = submissions.submit(state.assignment.getId(), state.student.getId(), content, null);
        state.originalSubmission = visibleAnswer();
    }

    @Given("that answer has grade {int} and feedback {string}")
    public void existingAssessment(int grade, String feedback) {
        state.submission = submissions.grade(state.submission.id(), state.instructor.getId(),
                new GradeRequest(grade, feedback));
        state.originalSubmission = visibleAnswer();
    }

    @Given("the submitting student is not enrolled in the course")
    public void unenrolledStudent() {
        state.student = fixtures.student();
    }

    @Given("the assignment is a draft")
    public void draftAssignment() {
        state.assignment = fixtures.assignment(state.course, false, Instant.now().plus(Duration.ofDays(5)));
    }

    @Given("the assignment deadline passed yesterday")
    public void expiredAssignment() {
        state.assignment = fixtures.assignment(state.course, true, Instant.now().minus(Duration.ofDays(1)));
    }

    @When("the student submits content {string} and URL {string}")
    public void submit(String content, String url) {
        state.pendingContent = content;
        state.pendingUrl = url;
        capture(() -> submissions.submit(state.assignment.getId(), state.student.getId(), content, url));
    }

    @Then("the answer is accepted with content {string} and URL {string}")
    public void accepted(String content, String url) {
        assertThat(state.failure).isNull();
        assertThat(state.submission).isNotNull();
        SubmissionDto visible = visibleAnswer();
        assertThat(visible.id()).isEqualTo(state.submission.id());
        assertThat(visible.assignmentId()).isEqualTo(state.assignment.getId());
        assertThat(visible.studentName()).isEqualTo(state.student.getFullName());
        assertThat(visible.content()).isEqualTo(normalize(content));
        assertThat(visible.url()).isEqualTo(normalize(url));
        assertThat(visible.grade()).isNull();
        assertThat(repository.findByAssignmentIdOrderBySubmittedAtAsc(state.assignment.getId())).hasSize(1);
    }

    @Then("the instructor sees exactly that answer in the review list")
    public void reviewList() {
        assertThat(submissions.listForAssignment(state.assignment.getId(), state.instructor.getId()))
                .containsExactly(visibleAnswer());
    }

    @Then("the same submission is updated without a duplicate")
    public void sameSubmission() {
        assertThat(visibleAnswer().id()).isEqualTo(state.originalSubmission.id());
        assertThat(repository.findByAssignmentIdOrderBySubmittedAtAsc(state.assignment.getId())).hasSize(1);
    }

    @Then("submission is rejected with status {int} and message {string}")
    public void rejected(int status, String message) {
        assertThat(state.failure).isNotNull();
        assertThat(state.failure.getStatus().value()).isEqualTo(status);
        assertThat(state.failure).hasMessage(message);
        assertThat(state.submission).isNull();
    }

    @Then("no answer is stored for the student")
    public void noAnswer() {
        assertThat(repository.findByAssignmentIdAndStudentId(state.assignment.getId(), state.student.getId())).isEmpty();
    }

    @Then("the existing answer and assessment are unchanged")
    public void unchanged() {
        assertThat(visibleAnswer()).isEqualTo(state.originalSubmission);
        assertThat(repository.findByAssignmentIdOrderBySubmittedAtAsc(state.assignment.getId())).hasSize(1);
    }

    @Then("the content result is {string} with message {string}")
    public void contentResult(String outcome, String message) {
        assertThat(outcome).isIn("accepted", "rejected");
        if (outcome.equals("accepted")) {
            assertThat(message).isEmpty();
            accepted(state.pendingContent, state.pendingUrl);
        } else {
            rejected(400, message);
            noAnswer();
        }
    }

    @When("the instructor attempts grade {int} with feedback {string}")
    public void attemptGrade(int grade, String feedback) {
        state.attemptedGrade = grade;
        state.attemptedFeedback = feedback;
        capture(() -> submissions.grade(state.originalSubmission.id(), state.instructor.getId(),
                new GradeRequest(grade, feedback)));
    }

    @Then("the grading result is {string} with letter {string} and message {string}")
    public void gradingResult(String outcome, String letter, String message) {
        assertThat(outcome).isIn("accepted", "rejected");
        if (outcome.equals("rejected")) {
            assertThat(letter).isEmpty();
            rejected(400, message);
            unchanged();
        } else {
            assertThat(message).isEmpty();
            assertThat(state.failure).isNull();
            SubmissionDto visible = visibleAnswer();
            assertThat(visible.grade()).isEqualTo(state.attemptedGrade);
            assertThat(visible.letter()).isEqualTo(letter);
            assertThat(visible.feedback()).isEqualTo(state.attemptedFeedback);
            assertThat(visible.reviewedAt()).isNotNull();
            assertThat(visible.content()).isEqualTo(state.originalSubmission.content());
            assertThat(visible.id()).isEqualTo(state.originalSubmission.id());
            assertThat(state.submission.grade()).isEqualTo(visible.grade());
            assertThat(state.submission.letter()).isEqualTo(letter);
        }
    }

    private void capture(Supplier<SubmissionDto> action) {
        state.failure = null;
        state.submission = null;
        try {
            state.submission = action.get();
        } catch (ApiException exception) {
            state.failure = exception;
        }
    }

    private SubmissionDto visibleAnswer() {
        return submissions.mySubmissions(state.student.getId()).stream()
                .filter(answer -> answer.assignmentId().equals(state.assignment.getId()))
                .findFirst().orElseThrow();
    }

    private String normalize(String value) {
        return value.trim().isEmpty() ? null : value.trim();
    }
}
