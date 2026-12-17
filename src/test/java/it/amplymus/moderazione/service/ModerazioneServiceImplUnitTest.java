package it.amplymus.moderazione.service;

import it.amplymus.account.model.Utente;
import it.amplymus.account.service.AccountService;
import it.amplymus.common.exception.OperazioneNonConsentitaException;
import it.amplymus.recensioni.service.RecensioniService;
import it.amplymus.social.service.SocialService;
import it.amplymus.verificato.dto.RichiestaVerificaDto;
import it.amplymus.verificato.service.VerificatoService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataAccessResourceFailureException;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

/**
 * Unit test della gestione delle richieste di verifica in ModerazioneServiceImpl.
 * ModerazioneServiceImpl e' un Facade: qui si controlla che deleghi al service giusto.
 * Il controllo del ruolo ADMIN (@PreAuthorize) richiede Spring ed e' verificato in ServiziTest.
 */
@ExtendWith(MockitoExtension.class)
class ModerazioneServiceImplUnitTest {

    @Mock AccountService accountService;
    @Mock RecensioniService recensioniService;
    @Mock SocialService socialService;
    @Mock VerificatoService verificatoService;

    @InjectMocks ModerazioneServiceImpl moderazione;

    @Test
    @DisplayName("TC_3.TF_1..4 - elenco richieste: mostra le richieste in attesa")
    void elencoRichieste() {
        RichiestaVerificaDto luca = new RichiestaVerificaDto(1L, "luca.moretti", "Scrivo di musica", LocalDateTime.now());
        when(verificatoService.elencoRichiesteInAttesa()).thenReturn(List.of(luca));

        List<RichiestaVerificaDto> elenco = moderazione.consultaRichiesteVerifica();

        assertEquals(1, elenco.size());
        assertEquals("luca.moretti", elenco.get(0).username());
    }

    @Test
    @DisplayName("TC_3.TF_5 - nessuna richiesta in attesa: elenco vuoto")
    void nessunaRichiesta() {
        when(verificatoService.elencoRichiesteInAttesa()).thenReturn(List.of());

        assertTrue(moderazione.consultaRichiesteVerifica().isEmpty());
    }

    @Test
    @DisplayName("TC_3.TF_1 - Approva: la richiesta viene approvata")
    void approva() {
        moderazione.approvaVerifica(1L);

        verify(verificatoService).approvaRichiesta(1L);
        verify(verificatoService, never()).rifiutaRichiesta(anyLong());
    }

    @Test
    @DisplayName("TC_3.TF_2 - Rifiuta: la richiesta viene rifiutata")
    void rifiuta() {
        moderazione.rifiutaVerifica(1L);

        verify(verificatoService).rifiutaRichiesta(1L);
        verify(verificatoService, never()).approvaRichiesta(anyLong());
    }

    @Test
    @DisplayName("TC_3.TF_6 - errore del database durante l'approvazione: l'errore arriva al chiamante")
    void erroreDatabase() {
        doThrow(new DataAccessResourceFailureException("database non raggiungibile"))
                .when(verificatoService).approvaRichiesta(1L);

        assertThrows(DataAccessResourceFailureException.class, () -> moderazione.approvaVerifica(1L));
    }

    @Test
    @DisplayName("Rimozione di un utente registrato: l'account viene eliminato")
    void rimuoviUtente() {
        Utente luca = new Utente();
        luca.setUsername("luca.moretti");
        when(accountService.trovaEntita("luca.moretti")).thenReturn(luca);

        moderazione.rimuoviUtente("luca.moretti");

        verify(accountService).eliminaAccount("luca.moretti");
    }

    @Test
    @DisplayName("Rimozione di un amministratore: operazione non consentita")
    void rimuoviAmministratore() {
        Utente admin = new Utente();
        admin.setUsername("admin");
        admin.setAmministratore(true);
        when(accountService.trovaEntita("admin")).thenReturn(admin);

        assertThrows(OperazioneNonConsentitaException.class, () -> moderazione.rimuoviUtente("admin"));
        verify(accountService, never()).eliminaAccount(anyString());
    }

    @Test
    @DisplayName("Rimozione di recensione, commento e segnalazione: delegate al service giusto")
    void rimozioni() {
        moderazione.rimuoviRecensione(10L);
        moderazione.rimuoviCommento(50L);
        moderazione.rimuoviSegnalazione(1L);

        verify(recensioniService).rimuoviRecensione(10L);
        verify(socialService).rimuoviCommento(50L);
        verify(socialService).rimuoviSegnalazione(1L);
    }

    @Test
    @DisplayName("Elenco segnalazioni: preso da SocialService")
    void segnalazioni() {
        when(socialService.elencoSegnalazioni()).thenReturn(List.of());

        assertTrue(moderazione.consultaSegnalazioni().isEmpty());
    }
}
