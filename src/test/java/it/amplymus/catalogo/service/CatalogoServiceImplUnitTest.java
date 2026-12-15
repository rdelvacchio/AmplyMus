package it.amplymus.catalogo.service;

import it.amplymus.account.dto.UtenteDto;
import it.amplymus.account.service.AccountService;
import it.amplymus.catalogo.dao.AlbumDAO;
import it.amplymus.catalogo.dao.ArtistaDAO;
import it.amplymus.catalogo.dao.BranoDAO;
import it.amplymus.common.exception.ServizioEsternoNonDisponibileException;
import it.amplymus.integrazioneapi.service.IntegrazioneAPIService;
import it.amplymus.integrazioneapi.dto.ArtistaDto;
import it.amplymus.integrazioneapi.dto.RisultatiRicercaDto;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

/**
 * Unit test della ricerca in CatalogoServiceImpl.
 * Il servizio musicale esterno e AccountService sono mock: nessuna chiamata a internet, nessun database.
 */
@ExtendWith(MockitoExtension.class)
class CatalogoServiceImplUnitTest {

    @Mock IntegrazioneAPIService integrazioneAPI;
    @Mock AccountService accountService;
    @Mock ArtistaDAO artistaDAO;
    @Mock AlbumDAO albumDAO;
    @Mock BranoDAO branoDAO;

    @InjectMocks CatalogoServiceImpl catalogo;

    private static RisultatiRicercaDto unArtista() {
        ArtistaDto daftPunk = new ArtistaDto("27", "Daft Punk", null, List.of(), List.of());
        return new RisultatiRicercaDto(List.of(daftPunk), List.of(), List.of());
    }

    // ---------- ricerca contenuti musicali

    @Test
    @DisplayName("TC_1.TF_1 - ricerca valida: passa il testo al servizio esterno e restituisce i risultati")
    void ricercaValida() {
        when(integrazioneAPI.cercaContenuti("Daft Punk")).thenReturn(unArtista());

        RisultatiRicercaDto r = catalogo.ricercaContenuti("Daft Punk");

        assertEquals("Daft Punk", r.artisti().get(0).nome());
        verify(integrazioneAPI).cercaContenuti("Daft Punk");
    }

    @Test
    @DisplayName("Ricerca con spazi esterni: gli spazi vengono tolti prima di cercare")
    void ricercaConSpaziEsterni() {
        when(integrazioneAPI.cercaContenuti("Daft Punk")).thenReturn(unArtista());

        catalogo.ricercaContenuti("   Daft Punk  ");

        verify(integrazioneAPI).cercaContenuti("Daft Punk");
    }

    @Test
    @DisplayName("TC_1.TF_6 - ricerca vuota: nessuna chiamata al servizio esterno, risultati vuoti")
    void ricercaVuota() {
        RisultatiRicercaDto r = catalogo.ricercaContenuti("");

        assertTrue(r.vuoto());
        verifyNoInteractions(integrazioneAPI);
    }

    @Test
    @DisplayName("TC_1.TF_7 - ricerca di soli spazi: trattata come vuota")
    void ricercaSoloSpazi() {
        assertTrue(catalogo.ricercaContenuti("   ").vuoto());
        verifyNoInteractions(integrazioneAPI);
    }

    @Test
    @DisplayName("Ricerca null (prima apertura della pagina): risultati vuoti")
    void ricercaNull() {
        assertTrue(catalogo.ricercaContenuti(null).vuoto());
        verifyNoInteractions(integrazioneAPI);
    }

    @Test
    @DisplayName("TC_1.TF_9 - servizio esterno non disponibile: l'errore arriva al chiamante")
    void servizioNonDisponibile() {
        when(integrazioneAPI.cercaContenuti(anyString()))
                .thenThrow(new ServizioEsternoNonDisponibileException("timeout", null));

        assertThrows(ServizioEsternoNonDisponibileException.class,
                () -> catalogo.ricercaContenuti("Daft Punk"));
    }

    // ---------- ricerca utenti

    @Test
    @DisplayName("TC_1.TF_5 - filtro Utenti: la ricerca viene passata ad AccountService")
    void ricercaUtenti() {
        UtenteDto giulia = new UtenteDto(1L, "giulia.rossi", null, true);
        when(accountService.cercaPerUsername("giulia")).thenReturn(List.of(giulia));

        List<UtenteDto> trovati = catalogo.ricercaUtenti("giulia");

        assertEquals(1, trovati.size());
        assertEquals("giulia.rossi", trovati.get(0).username());
        verifyNoInteractions(integrazioneAPI);   // gli utenti non si cercano sul servizio musicale
    }

    @Test
    @DisplayName("Filtro Utenti con ricerca vuota: lista vuota senza interrogare AccountService")
    void ricercaUtentiVuota() {
        assertTrue(catalogo.ricercaUtenti(" ").isEmpty());
        assertTrue(catalogo.ricercaUtenti(null).isEmpty());
        verifyNoInteractions(accountService);
    }
}
