package uz.mentr.api;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

/**
 * Bootstrap test — verifies the full Spring application context loads without errors.
 * This is the minimum CI smoke test for the backend.
 */
@SpringBootTest
@ActiveProfiles("test")
class MentrApplicationTest {

    @Test
    void contextLoads() {
        // If this test passes, the Spring context boots correctly.
    }
}
