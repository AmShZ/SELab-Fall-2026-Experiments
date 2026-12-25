package ir.ac.sharif.selab.web;

import org.springframework.context.annotation.Profile;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

// Copied only into the isolated E2E checkout. No update/delete API ships in the image.
@Profile("e2e")
@RestController
public class DraftController {
    private final JdbcTemplate sql;
    private static final String FILTER = " where id=? and instructor_id=? and status='DRAFT' and code like 'E2E-%'";
    public record Edit(String title) {}

    DraftController(JdbcTemplate sql) {
        this.sql = sql;
    }

    @PatchMapping("/api/test/drafts/{id}")
    public void edit(@PathVariable long id, @RequestHeader("X-Demo-User-Id") long owner, @RequestBody Edit edit) {
        if (sql.update("update courses set title=?" + FILTER, edit.title(), id, owner) != 1) {
            throw new NotFoundException("Missing draft");
        }
    }

    @DeleteMapping("/api/test/drafts/{id}")
    public void remove(@PathVariable long id, @RequestHeader("X-Demo-User-Id") long owner) {
        if (sql.update("delete from courses" + FILTER, id, owner) != 1) {
            throw new NotFoundException("Missing draft");
        }
    }
}
