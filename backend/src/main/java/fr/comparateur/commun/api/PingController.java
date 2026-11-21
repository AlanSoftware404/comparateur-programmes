package fr.comparateur.commun.api;

import java.time.Instant;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Endpoint minimal pour vérifier que le front joint bien le back.
 */
@RestController
@RequestMapping("/api")
public class PingController {

    public record PingResponse(String message, Instant timestamp) {}

    @GetMapping("/ping")
    public PingResponse ping() {
        return new PingResponse("Le backend répond", Instant.now());
    }
}
