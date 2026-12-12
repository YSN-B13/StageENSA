package ma.ensa.stageensa;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

/**
 * Tests unitaires de fumée pour la Phase 0 (Java 25, Spring Security BCrypt, JUnit 5).
 */
class PrototypeSmokeTest {

    @Test
    void bcryptPasswordEncoderWorksOnJava25() {
        BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();
        String hash = encoder.encode("StageENSA-2026!");
        assertNotEquals("StageENSA-2026!", hash);
        assertTrue(encoder.matches("StageENSA-2026!", hash));
    }

    @Test
    void java25RuntimeVersionIsPresent() {
        assertEquals(25, Runtime.version().feature());
    }
}
