package ir.ac.sharif.selab.web;

import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
public class InstanceController {
    private final String instance = System.getenv().getOrDefault("HOSTNAME", "local");

    @GetMapping("/api/whoami")
    public ResponseEntity<Map<String, String>> whoami(
            @RequestParam(defaultValue = "0") long delayMs) {
        if (delayMs < 0 || delayMs > 2000) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "delayMs must be between 0 and 2000");
        }
        try {
            Thread.sleep(delayMs);
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Request interrupted", exception);
        }
        return ResponseEntity.status(HttpStatus.CREATED)
                .header("X-Backend-Instance", instance)
                .body(Map.of("instance", instance, "version", System.getenv().getOrDefault("REVISION", "local")));
    }
}
