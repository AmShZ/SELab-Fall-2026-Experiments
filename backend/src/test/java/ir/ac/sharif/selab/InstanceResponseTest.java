package ir.ac.sharif.selab;

import ir.ac.sharif.selab.web.InstanceController;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class InstanceResponseTest {
    @Test
    void aValidDelayReturnsOkAndIdentifiesTheReplica() {
        var response = new InstanceController().whoami(1L);
        assertThat(response.getStatusCode().value()).isEqualTo(200);
        assertThat(response.getBody().get("instance")).isEqualTo(
                response.getHeaders().getFirst("X-Backend-Instance"));
        assertThat(response.getBody().get("version")).isNotBlank();
    }
}
