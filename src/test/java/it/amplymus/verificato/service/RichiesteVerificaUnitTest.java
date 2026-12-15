package it.amplymus.verificato.service;

import it.amplymus.account.model.Utente;
import it.amplymus.account.service.AccountService;
import it.amplymus.catalogo.service.CatalogoService;
import it.amplymus.common.exception.OperazioneNonConsentitaException;
import it.amplymus.common.exception.RisorsaNonTrovataException;
import it.amplymus.recensioni.service.RecensioniService;
import it.amplymus.verificato.dao.PlaylistDAO;
import it.amplymus.verificato.dao.PreferitoDAO;
import it.amplymus.verificato.dao.RichiestaVerificaDAO;
import it.amplymus.verificato.dto.RichiestaVerificaDto;
import it.amplymus.verificato.model.RichiestaVerifica;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * Unit test di approvazione e rifiuto delle richieste di verifica in VerificatoServiceImpl
 * (la logica a cui ModerazioneServiceImpl delega). DAO e altri service sono mock.
 */
@ExtendWith(MockitoExtension.class)
class RichiesteVerificaUnitTest {

    @Mock PlaylistDAO playlistDAO;
    @Mock PreferitoDAO preferitoDAO;
    @Mock RichiestaVerificaDAO richiestaDAO;
    @Mock AccountService accountService;
    @Mock CatalogoService catalogoService;
    @Mock RecensioniService recensioniService;

    @InjectMocks VerificatoServiceImpl verificato;

    private static RichiestaVerifica richiestaDi(String username, boolean amministratore) {
        Utente u = new Utente();
        u.setUsername(username);
        u.setAmministratore(amministratore);
        RichiestaVerifica r = new RichiestaVerifica();
        r.setUtente(u);
        r.setMotivazione("Scrivo di musica da anni");
        r.setData(LocalDateTime.now());
        return r;
    }

    @Test
    @DisplayName("TC_3.TF_1 - Approva: l'utente diventa verificato e la richiesta viene eliminata")
    void approva() {
        RichiestaVerifica r = richiestaDi("luca.moretti", false);
        when(richiestaDAO.findById(1L)).thenReturn(Optional.of(r));

        verificato.approvaRichiesta(1L);

        verify(accountService).impostaVerificato(r.getUtente().getId(), true);
        verify(richiestaDAO).delete(r);
    }

    @Test
    @DisplayName("TC_3.TF_2 - Rifiuta: la richiesta viene eliminata e l'utente resta non verificato")
    void rifiuta() {
        RichiestaVerifica r = richiestaDi("luca.moretti", false);
        when(richiestaDAO.findById(1L)).thenReturn(Optional.of(r));

        verificato.rifiutaRichiesta(1L);

        verify(richiestaDAO).delete(r);
        verifyNoInteractions(accountService);   // nessun cambio di stato dell'utente
    }

    @Test
    @DisplayName("Approva la richiesta di un amministratore: errore, la richiesta resta")
    void approvaAmministratore() {
        when(richiestaDAO.findById(2L)).thenReturn(Optional.of(richiestaDi("admin", true)));

        assertThrows(OperazioneNonConsentitaException.class, () -> verificato.approvaRichiesta(2L));

        verifyNoInteractions(accountService);
        verify(richiestaDAO, never()).delete(any());
    }

    @Test
    @DisplayName("Richiesta gia' gestita (non piu' presente): errore 'non trovata'")
    void richiestaInesistente() {
        when(richiestaDAO.findById(99L)).thenReturn(Optional.empty());

        assertThrows(RisorsaNonTrovataException.class, () -> verificato.approvaRichiesta(99L));
        assertThrows(RisorsaNonTrovataException.class, () -> verificato.rifiutaRichiesta(99L));
        verify(richiestaDAO, never()).delete(any());
    }

    @Test
    @DisplayName("TC_3.TF_1..5 - elenco richieste in attesa: username e motivazione")
    void elencoRichieste() {
        when(richiestaDAO.findAllByOrderByDataAsc()).thenReturn(List.of(richiestaDi("luca.moretti", false)));

        List<RichiestaVerificaDto> elenco = verificato.elencoRichiesteInAttesa();

        assertEquals(1, elenco.size());
        assertEquals("luca.moretti", elenco.get(0).username());
        assertEquals("Scrivo di musica da anni", elenco.get(0).motivazione());
    }
}
