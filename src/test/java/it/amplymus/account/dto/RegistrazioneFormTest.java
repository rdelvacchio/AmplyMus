package it.amplymus.account.dto;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.Test;

import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.*;

/** Controlla le regole di RegoleAccount senza avviare Spring. */
class RegistrazioneFormTest {

    private final Validator validator = Validation.buildDefaultValidatorFactory().getValidator();

    private static RegistrazioneForm form(String username, String email, String password) {
        RegistrazioneForm f = new RegistrazioneForm();
        f.setUsername(username);
        f.setEmail(email);
        f.setPassword(password);
        f.setConfermaPassword(password);
        return f;
    }

    private Set<String> campiSbagliati(RegistrazioneForm f) {
        return validator.validate(f).stream()
                .map(ConstraintViolation::getPropertyPath).map(Object::toString)
                .collect(Collectors.toSet());
    }

    @Test
    void datiCorrettiPassano() {
        assertTrue(campiSbagliati(form("mario.rossi_97", "mario@gmail.com", "Segreta!2026")).isEmpty());
    }

    @Test
    void passwordDeboliSonoRifiutate() {
        for (String debole : new String[]{"corta1!", "tuttominuscole1!", "TUTTOMAIUSCOLE1!", "SenzaNumeri!", "SenzaSimboli1", "Con spazio1!"}) {
            assertEquals(Set.of("password"), campiSbagliati(form("mario", "mario@gmail.com", debole)), debole);
        }
    }

    @Test
    void usernameEdEmailSbagliatiSonoRifiutati() {
        assertTrue(campiSbagliati(form("ma", "mario@gmail.com", "Segreta!2026")).contains("username"));
        assertTrue(campiSbagliati(form("mario rossi", "mario@gmail.com", "Segreta!2026")).contains("username"));
        assertTrue(campiSbagliati(form("mario", "mario@gmail", "Segreta!2026")).contains("email"));
        assertTrue(campiSbagliati(form("mario", "mario.gmail.com", "Segreta!2026")).contains("email"));
    }
}
