package it.amplymus;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

/** Verifica che il contesto Spring parta: entity, DAO e query derivate vengono validati all'avvio. */
@SpringBootTest
@ActiveProfiles("test")
class AmplymusApplicationTests {

    @Test
    void contextLoads() {
    }
}
