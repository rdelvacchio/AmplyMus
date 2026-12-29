package it.amplymus.common;

import it.amplymus.account.dto.ModificaProfiloForm;
import it.amplymus.social.dto.CommentoForm;
import it.amplymus.social.dto.SegnalazioneForm;
import it.amplymus.verificato.dto.PlaylistForm;
import it.amplymus.verificato.dto.RichiestaVerificaForm;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Vincoli di validazione (@NotBlank, @Size, @Pattern) dei form che non hanno un test dedicato.
 * Si usa il Validator di Jakarta direttamente, senza avviare Spring.
 */
class ValidazioneFormTest {

    private static final Validator VALIDATOR = Validation.buildDefaultValidatorFactory().getValidator();

    /** Nomi dei campi che violano un vincolo. */
    private static Set<String> campiSbagliati(Object form) {
        return VALIDATOR.validate(form).stream()
                .map(ConstraintViolation::getPropertyPath).map(Object::toString)
                .collect(Collectors.toSet());
    }

    @Nested
    @DisplayName("Modifica profilo")
    class ModificaProfilo {

        private ModificaProfiloForm form(String email, String bio, String password) {
            ModificaProfiloForm f = new ModificaProfiloForm();
            f.setEmail(email);
            f.setBio(bio);
            f.setNuovaPassword(password);
            return f;
        }

        @Test
        @DisplayName("Dati validi, password vuota (= non cambiarla): nessun errore")
        void validiPasswordVuota() {
            assertTrue(campiSbagliati(form("mario@gmail.com", "Amo il jazz", "")).isEmpty());
        }

        @Test
        @DisplayName("Nuova password valida: nessun errore")
        void passwordValida() {
            assertTrue(campiSbagliati(form("mario@gmail.com", null, "Segreta!2026")).isEmpty());
        }

        @ParameterizedTest(name = "Email \"{0}\": rifiutata")
        @ValueSource(strings = {"", "mario", "mario@localhost", "mario@@gmail.com"})
        void emailNonValida(String email) {
            assertTrue(campiSbagliati(form(email, null, "")).contains("email"));
        }

        @Test
        @DisplayName("Bio di 500 caratteri accettata, 501 rifiutata")
        void bioLimite() {
            assertTrue(campiSbagliati(form("mario@gmail.com", "b".repeat(500), "")).isEmpty());
            assertEquals(Set.of("bio"), campiSbagliati(form("mario@gmail.com", "b".repeat(501), "")));
        }

        @ParameterizedTest(name = "Nuova password \"{0}\": rifiutata")
        @ValueSource(strings = {"corta1!", "senzamaiuscole1!", "SenzaNumeri!", "SenzaSimboli1", "Con spazio1!"})
        void passwordDebole(String password) {
            assertEquals(Set.of("nuovaPassword"), campiSbagliati(form("mario@gmail.com", null, password)));
        }
    }

    @Nested
    @DisplayName("Commento (1-1000 caratteri)")
    class Commento {

        private CommentoForm form(String testo) {
            CommentoForm f = new CommentoForm();
            f.setTesto(testo);
            return f;
        }

        @ParameterizedTest(name = "Commento vuoto o di soli spazi: rifiutato")
        @NullAndEmptySource
        @ValueSource(strings = {"   "})
        void vuoto(String testo) {
            assertEquals(Set.of("testo"), campiSbagliati(form(testo)));
        }

        @Test
        @DisplayName("1 e 1000 caratteri accettati, 1001 rifiutato")
        void limiti() {
            assertTrue(campiSbagliati(form("x")).isEmpty());
            assertTrue(campiSbagliati(form("x".repeat(1000))).isEmpty());
            assertEquals(Set.of("testo"), campiSbagliati(form("x".repeat(1001))));
        }
    }

    @Nested
    @DisplayName("Segnalazione (motivo 1-500 caratteri)")
    class Segnalazione {

        private SegnalazioneForm form(String motivo) {
            SegnalazioneForm f = new SegnalazioneForm();
            f.setMotivo(motivo);
            return f;
        }

        @ParameterizedTest(name = "Motivo vuoto o di soli spazi: rifiutato")
        @NullAndEmptySource
        @ValueSource(strings = {"  "})
        void vuoto(String motivo) {
            assertEquals(Set.of("motivo"), campiSbagliati(form(motivo)));
        }

        @Test
        @DisplayName("500 caratteri accettati, 501 rifiutato")
        void limiti() {
            assertTrue(campiSbagliati(form("m".repeat(500))).isEmpty());
            assertEquals(Set.of("motivo"), campiSbagliati(form("m".repeat(501))));
        }
    }

    @Nested
    @DisplayName("Playlist (titolo 1-100 caratteri)")
    class Playlist {

        private PlaylistForm form(String titolo) {
            PlaylistForm f = new PlaylistForm();
            f.setTitolo(titolo);
            return f;
        }

        @ParameterizedTest(name = "Titolo vuoto o di soli spazi: rifiutato")
        @NullAndEmptySource
        @ValueSource(strings = {"  "})
        void vuoto(String titolo) {
            assertEquals(Set.of("titolo"), campiSbagliati(form(titolo)));
        }

        @Test
        @DisplayName("100 caratteri accettati, 101 rifiutato")
        void limiti() {
            assertTrue(campiSbagliati(form("t".repeat(100))).isEmpty());
            assertEquals(Set.of("titolo"), campiSbagliati(form("t".repeat(101))));
        }
    }

    @Nested
    @DisplayName("Richiesta di verifica (motivazione 1-1000 caratteri)")
    class RichiestaVerifica {

        private RichiestaVerificaForm form(String motivazione) {
            RichiestaVerificaForm f = new RichiestaVerificaForm();
            f.setMotivazione(motivazione);
            return f;
        }

        @ParameterizedTest(name = "Motivazione vuota o di soli spazi: rifiutata")
        @NullAndEmptySource
        @ValueSource(strings = {"  "})
        void vuota(String motivazione) {
            assertEquals(Set.of("motivazione"), campiSbagliati(form(motivazione)));
        }

        @Test
        @DisplayName("1000 caratteri accettati, 1001 rifiutata")
        void limiti() {
            assertTrue(campiSbagliati(form("m".repeat(1000))).isEmpty());
            assertEquals(Set.of("motivazione"), campiSbagliati(form("m".repeat(1001))));
        }
    }
}
