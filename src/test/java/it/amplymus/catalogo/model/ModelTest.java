package it.amplymus.catalogo.model;

import it.amplymus.common.enums.TipoContenuto;
import it.amplymus.recensioni.dto.RecensioneForm;
import it.amplymus.recensioni.model.Recensione;
import it.amplymus.verificato.model.Preferito;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.api.Test;

import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

/** Contenuti del catalogo e le entity che puntano a uno di essi (recensione, preferito). */
class ModelTest {

    static Stream<Arguments> contenuti() {
        return Stream.of(
                Arguments.of(new Artista(27L), TipoContenuto.ARTISTA),
                Arguments.of(new Album(6575789L), TipoContenuto.ALBUM),
                Arguments.of(new Brano(67238735L), TipoContenuto.BRANO));
    }

    @ParameterizedTest(name = "{1}")
    @MethodSource("contenuti")
    void tipo(ContenutoAPI c, TipoContenuto tipo) {
        assertEquals(tipo, c.getTipo());
    }

    @ParameterizedTest(name = "{1}")
    @MethodSource("contenuti")
    void recensione(ContenutoAPI c, TipoContenuto tipo) {
        Recensione r = new Recensione();
        r.setContenuto(c);
        assertSame(c, r.getContenuto());
    }

    @ParameterizedTest(name = "{1}")
    @MethodSource("contenuti")
    void preferito(ContenutoAPI c, TipoContenuto tipo) {
        Preferito p = new Preferito(null, c);
        assertSame(c, p.getContenuto());
        assertEquals(tipo == TipoContenuto.ARTISTA, p.getArtista() != null);
        assertEquals(tipo == TipoContenuto.ALBUM, p.getAlbum() != null);
        assertEquals(tipo == TipoContenuto.BRANO, p.getBrano() != null);
    }

    @Test
    void cambioContenuto() {
        Recensione r = new Recensione();
        r.setContenuto(new Artista(1L));
        r.setContenuto(new Brano(2L));
        assertEquals(TipoContenuto.BRANO, r.getContenuto().getTipo());
        r.setContenuto(null);
        assertNull(r.getContenuto());
    }

    @Test
    void uguaglianza() {
        Album a = new Album(1L);
        assertEquals(a, a);
        assertEquals(a, new Album(1L));
        assertEquals(a.hashCode(), new Album(1L).hashCode());
        assertNotEquals(a, new Album(2L));
        assertNotEquals(a, new Brano(1L));      // stesso id, tipo diverso
        assertNotEquals(a, null);
        assertNotEquals(new Album(null), new Album(null));
    }

    @Test
    void formSenzaSpazi() {
        RecensioneForm f = new RecensioneForm();
        f.setTitolo("  Titolo  ");
        f.setTesto(null);
        assertEquals("Titolo", f.getTitolo());
        assertNull(f.getTesto());
    }
}
