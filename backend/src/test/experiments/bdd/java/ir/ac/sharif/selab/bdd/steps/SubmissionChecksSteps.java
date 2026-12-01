package ir.ac.sharif.selab.bdd.steps;

import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import ir.ac.sharif.selab.bdd.ScenarioState;
import ir.ac.sharif.selab.service.ReportService;
import org.springframework.beans.factory.annotation.Autowired;
import static org.assertj.core.api.Assertions.assertThat;

public class SubmissionChecksSteps {
    @Autowired private ScenarioState state;
    @Autowired private ReportService reports;

    @When("the instructor requests the course report")
    public void requestReport() {
        state.report = reports.overview(state.instructor.getId());
    }

    @Then("the assignment report has {int} submission and participation of {int} percent")
    public void checkReport(int count, int percentage) {
        var course = state.report.stream()
                .filter(row -> row.courseId().equals(state.course.getId())).findFirst().orElseThrow();
        assertThat(course.enrollmentCount()).isEqualTo(1);
        assertThat(course.assignments()).hasSize(1);
        var assignment = course.assignments().get(0);
        assertThat(assignment.assignmentId()).isEqualTo(state.assignment.getId());
        assertThat(assignment.submissionCount()).isEqualTo(count);
        assertThat(assignment.ratePercent()).isEqualTo(percentage);
    }
}
