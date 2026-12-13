package it.amplymus.recensioni.dto;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.Test;

import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.*;

/** Lunghezza di titolo (1-100) e testo (1-2000) della recensione. */
class RecensioneFormTest {

    private final Validator validator = Validation.buildDefaultValidatorFactory().getValidator();

    private static RecensioneForm form(String titolo, String testo) {
        RecensioneForm f = new RecensioneForm();
        f.setTitolo(titolo);
        f.setTesto(testo);
        f.setValutazione(4);
        return f;
    }

    private Set<String> campiSbagliati(RecensioneForm f) {
        return validator.validate(f).stream()
                .map(ConstraintViolation::getPropertyPath).map(Object::toString)
                .collect(Collectors.toSet());
    }

    private static final String TESTO_OK = "Un disco molto bello.";
    private static final String TITOLO_OK = "Bello";

    @Test void titoloVuoto() { assertEquals(Set.of("titolo"), campiSbagliati(form("", TESTO_OK))); }
    @Test void titoloSoloSpazi() { assertEquals(Set.of("titolo"), campiSbagliati(form("     ", TESTO_OK))); }
    @Test void titoloLunghezza1() { assertTrue(campiSbagliati(form("a", TESTO_OK)).isEmpty()); }
    @Test void titoloLunghezzaIntermedia() { assertTrue(campiSbagliati(form("b".repeat(50), TESTO_OK)).isEmpty()); }
    @Test void titoloLunghezza100() { assertTrue(campiSbagliati(form("c".repeat(100), TESTO_OK)).isEmpty()); }
    @Test void titoloLunghezza101() { assertEquals(Set.of("titolo"), campiSbagliati(form("d".repeat(101), TESTO_OK))); }

    @Test void testoVuoto() { assertEquals(Set.of("testo"), campiSbagliati(form(TITOLO_OK, ""))); }
    @Test void testoSoloSpazi() { assertEquals(Set.of("testo"), campiSbagliati(form(TITOLO_OK, "   \n  "))); }
    @Test void testoLunghezza1() { assertTrue(campiSbagliati(form(TITOLO_OK, "a")).isEmpty()); }
    @Test void testoLunghezzaIntermedia() { assertTrue(campiSbagliati(form(TITOLO_OK, "b".repeat(1000))).isEmpty()); }
    @Test void testoLunghezza2000() { assertTrue(campiSbagliati(form(TITOLO_OK, "c".repeat(2000))).isEmpty()); }
    @Test void testoLunghezza2001() { assertEquals(Set.of("testo"), campiSbagliati(form(TITOLO_OK, "d".repeat(2001)))); }

    @Test
    void gliSpaziEsterniNonContano() {
        RecensioneForm f = form("  " + "e".repeat(100) + "  ", "  ok  ");
        assertTrue(campiSbagliati(f).isEmpty());
        assertEquals(100, f.getTitolo().length());
        assertEquals("ok", f.getTesto());
    }
}
