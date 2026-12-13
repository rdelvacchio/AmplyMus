package it.amplymus.catalogo.controller;

import it.amplymus.catalogo.service.CatalogoService;
import it.amplymus.recensioni.service.RecensioniService;
import it.amplymus.verificato.service.VerificatoService;
import org.junit.jupiter.api.Test;
import org.springframework.ui.ExtendedModelMap;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

/** Lunghezza del testo di ricerca: da 1 a 100 caratteri, spazi esterni esclusi. */
class RicercaTest {

    private final CatalogoService catalogo = mock(CatalogoService.class);
    private final CatalogoController controller = new CatalogoController(catalogo,
            mock(RecensioniService.class), mock(VerificatoService.class));

    private ExtendedModelMap cerca(String q) {
        ExtendedModelMap model = new ExtendedModelMap();
        assertEquals("catalogo/ricerca", controller.ricerca(q, "musica", model));
        return model;
    }

    private void nonCerca(ExtendedModelMap model, String errore) {
        assertEquals(Boolean.TRUE, model.get(errore));
        verify(catalogo, never()).ricercaContenuti(anyString());
    }

    private void cercaCon(String atteso) {
        verify(catalogo).ricercaContenuti(atteso);
    }

    @Test void campoVuoto() { nonCerca(cerca(""), "ricercaVuota"); }
    @Test void soloSpazi() { nonCerca(cerca("    "), "ricercaVuota"); }
    @Test void lunghezza1() { cerca("a"); cercaCon("a"); }
    @Test void lunghezzaIntermedia() { cerca("daft punk"); cercaCon("daft punk"); }
    @Test void lunghezza100() { String q = "x".repeat(100); cerca(q); cercaCon(q); }
    @Test void lunghezza101() { nonCerca(cerca("y".repeat(101)), "ricercaTroppoLunga"); }

    @Test
    void gliSpaziEsterniNonContano() {
        String q = "z".repeat(100);
        cerca("   " + q + "   ");
        cercaCon(q);
    }

    @Test
    void primaVisitaSenzaAvvisi() {
        ExtendedModelMap model = cerca(null);
        assertEquals(Boolean.FALSE, model.get("ricercaVuota"));
        assertEquals(Boolean.FALSE, model.get("ricercaTroppoLunga"));
        verifyNoInteractions(catalogo);
    }
}
