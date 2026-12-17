package it.amplymus.social.service;

import it.amplymus.account.dto.UtenteDto;
import it.amplymus.account.model.Utente;
import it.amplymus.account.service.AccountService;
import it.amplymus.common.exception.OperazioneNonConsentitaException;
import it.amplymus.common.exception.RisorsaNonTrovataException;
import it.amplymus.recensioni.model.Commento;
import it.amplymus.recensioni.model.Recensione;
import it.amplymus.recensioni.service.RecensioniService;
import it.amplymus.social.dao.SegnalazioneDAO;
import it.amplymus.social.dto.CommentoForm;
import it.amplymus.social.dto.ProfiloDto;
import it.amplymus.social.dto.SegnalazioneDto;
import it.amplymus.social.dto.SegnalazioneForm;
import it.amplymus.social.model.Segnalazione;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static it.amplymus.testutil.Entita.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/** Unit test di SocialServiceImpl: SegnalazioneDAO, AccountService e RecensioniService sono mock. */
@ExtendWith(MockitoExtension.class)
class SocialServiceImplUnitTest {

    @Mock SegnalazioneDAO segnalazioneDAO;
    @Mock AccountService accountService;
    @Mock RecensioniService recensioniService;

    @InjectMocks SocialServiceImpl social;

    private Utente luca;
    private Utente giulia;
    private Recensione recensioneDiGiulia;

    @BeforeEach
    void prepara() {
        luca = utente(1, "luca.moretti");
        giulia = verificato(2, "giulia.rossi");
        recensioneDiGiulia = recensione(10, giulia);
    }

    @Nested
    @DisplayName("Profilo, Scopri e Seguiti")
    class Profilo {

        @Test
        @DisplayName("Profilo di un altro utente: dati, contatori e stato del follow")
        void profiloAltrui() {
            when(accountService.trovaPerUsername("giulia.rossi")).thenReturn(new UtenteDto(2L, "giulia.rossi", null, true));
            when(recensioniService.recensioniDiUtente("giulia.rossi", "luca.moretti")).thenReturn(List.of());
            when(accountService.contaFollower("giulia.rossi")).thenReturn(5L);
            when(accountService.contaSeguiti("giulia.rossi")).thenReturn(3L);
            when(accountService.segue("luca.moretti", "giulia.rossi")).thenReturn(true);

            ProfiloDto p = social.consultaProfilo("giulia.rossi", "luca.moretti");

            assertEquals(5, p.numeroFollower());
            assertEquals(3, p.numeroSeguiti());
            assertTrue(p.seguitoDaUtenteCorrente());
            assertFalse(p.profiloProprio());
        }

        @Test
        @DisplayName("Il proprio profilo: niente bottone Segui")
        void profiloProprio() {
            when(accountService.trovaPerUsername("luca.moretti")).thenReturn(new UtenteDto(1L, "luca.moretti", null, false));

            ProfiloDto p = social.consultaProfilo("luca.moretti", "luca.moretti");

            assertTrue(p.profiloProprio());
            assertFalse(p.seguitoDaUtenteCorrente());
            verify(accountService, never()).segue(any(), any());
        }

        @Test
        @DisplayName("Profilo inesistente: errore 'non trovato'")
        void profiloInesistente() {
            when(accountService.trovaPerUsername("nessuno")).thenThrow(new RisorsaNonTrovataException("Utente non trovato"));

            assertThrows(RisorsaNonTrovataException.class, () -> social.consultaProfilo("nessuno", null));
        }

        @Test
        @DisplayName("Scopri: delega a RecensioniService le recensioni casuali")
        void scopri() {
            social.consultaScopri(6, "luca.moretti");
            verify(recensioniService).recensioniCasuali(6, "luca.moretti");
        }

        @Test
        @DisplayName("Seguiti: recensioni degli utenti seguiti, 10 per pagina")
        void seguiti() {
            luca.getSeguiti().add(giulia);
            when(accountService.trovaEntita("luca.moretti")).thenReturn(luca);

            social.consultaSeguiti("luca.moretti", 0);

            verify(recensioniService).recensioniDiAutori(luca.getSeguiti(), 0, 10, "luca.moretti");
        }
    }

    @Nested
    @DisplayName("Like")
    class Like {

        @Test
        @DisplayName("Aggiungi like: l'utente entra tra i like della recensione")
        void aggiungi() {
            when(recensioniService.trovaEntita(10L)).thenReturn(recensioneDiGiulia);
            when(accountService.trovaEntita("luca.moretti")).thenReturn(luca);

            social.aggiungiLike("luca.moretti", 10L);

            assertTrue(recensioneDiGiulia.getLike().contains(luca));
        }

        @Test
        @DisplayName("Rimuovi like: l'utente esce dai like della recensione")
        void rimuovi() {
            recensioneDiGiulia.getLike().add(luca);
            when(recensioniService.trovaEntita(10L)).thenReturn(recensioneDiGiulia);
            when(accountService.trovaEntita("luca.moretti")).thenReturn(luca);

            social.rimuoviLike("luca.moretti", 10L);

            assertFalse(recensioneDiGiulia.getLike().contains(luca));
        }
    }

    @Nested
    @DisplayName("Commenti")
    class Commenti {

        private CommentoForm form(String testo) {
            CommentoForm f = new CommentoForm();
            f.setTesto(testo);
            return f;
        }

        @Test
        @DisplayName("Scrivi commento: salvato con autore, recensione e testo senza spazi esterni")
        void scrivi() {
            when(accountService.trovaEntita("luca.moretti")).thenReturn(luca);
            when(recensioniService.trovaEntita(10L)).thenReturn(recensioneDiGiulia);
            when(recensioniService.salvaCommento(any())).thenReturn(50L);

            Long id = social.scriviCommento("luca.moretti", 10L, form("  Bella recensione  "));

            assertEquals(50L, id);
            ArgumentCaptor<Commento> salvato = ArgumentCaptor.forClass(Commento.class);
            verify(recensioniService).salvaCommento(salvato.capture());
            assertEquals("Bella recensione", salvato.getValue().getTesto());
            assertSame(luca, salvato.getValue().getAutore());
            assertSame(recensioneDiGiulia, salvato.getValue().getRecensione());
            assertNotNull(salvato.getValue().getData());
        }

        @Test
        @DisplayName("Amministratore: non puo' commentare")
        void amministratoreNonCommenta() {
            when(accountService.trovaEntita("admin")).thenReturn(amministratore(9, "admin"));

            assertThrows(OperazioneNonConsentitaException.class,
                    () -> social.scriviCommento("admin", 10L, form("ciao")));
            verify(recensioniService, never()).salvaCommento(any());
        }

        @Test
        @DisplayName("Modifica del proprio commento: il testo cambia")
        void modificaProprio() {
            Commento c = commento(50, luca, recensioneDiGiulia);
            when(recensioniService.trovaCommento(50L)).thenReturn(c);

            social.modificaCommento("luca.moretti", 50L, form(" Nuovo testo "));

            assertEquals("Nuovo testo", c.getTesto());
        }

        @Test
        @DisplayName("Modifica del commento di un altro: operazione non consentita")
        void modificaAltrui() {
            Commento c = commento(50, luca, recensioneDiGiulia);
            when(recensioniService.trovaCommento(50L)).thenReturn(c);

            assertThrows(OperazioneNonConsentitaException.class,
                    () -> social.modificaCommento("giulia.rossi", 50L, form("x")));
            assertEquals("Testo del commento", c.getTesto());
        }

        @Test
        @DisplayName("Elimina il proprio commento: restituisce l'id della recensione")
        void eliminaProprio() {
            Commento c = commento(50, luca, recensioneDiGiulia);
            when(recensioniService.trovaCommento(50L)).thenReturn(c);

            assertEquals(10L, social.eliminaCommento("luca.moretti", 50L));
            verify(recensioniService).eliminaCommento(c);
        }

        @Test
        @DisplayName("Elimina il commento di un altro: operazione non consentita")
        void eliminaAltrui() {
            when(recensioniService.trovaCommento(50L)).thenReturn(commento(50, luca, recensioneDiGiulia));

            assertThrows(OperazioneNonConsentitaException.class, () -> social.eliminaCommento("giulia.rossi", 50L));
            verify(recensioniService, never()).eliminaCommento(any());
        }

        @Test
        @DisplayName("Rimozione da parte del moderatore: nessun controllo sull'autore")
        void rimuoviDaModeratore() {
            Commento c = commento(50, luca, recensioneDiGiulia);
            when(recensioniService.trovaCommento(50L)).thenReturn(c);

            social.rimuoviCommento(50L);

            verify(recensioniService).eliminaCommento(c);
        }
    }

    @Nested
    @DisplayName("Follow")
    class Follow {

        @Test
        @DisplayName("Follow: l'altro utente entra tra i seguiti")
        void follow() {
            when(accountService.trovaEntita("luca.moretti")).thenReturn(luca);
            when(accountService.trovaEntita("giulia.rossi")).thenReturn(giulia);

            social.follow("luca.moretti", "giulia.rossi");

            assertTrue(luca.getSeguiti().contains(giulia));
        }

        @Test
        @DisplayName("Follow a se stessi: operazione non consentita")
        void followSeStesso() {
            when(accountService.trovaEntita("luca.moretti")).thenReturn(luca);

            assertThrows(OperazioneNonConsentitaException.class, () -> social.follow("luca.moretti", "luca.moretti"));
            assertTrue(luca.getSeguiti().isEmpty());
        }

        @Test
        @DisplayName("Seguiti per la sezione Scopri: username delle persone seguite")
        void usernameSeguiti() {
            luca.getSeguiti().add(giulia);
            when(accountService.trovaEntita("luca.moretti")).thenReturn(luca);

            assertEquals(java.util.Set.of("giulia.rossi"), social.usernameSeguiti("luca.moretti"));
        }

        @Test
        @DisplayName("Seguiti per la sezione Scopri: visitatore senza login, insieme vuoto")
        void usernameSeguitiVisitatore() {
            assertTrue(social.usernameSeguiti(null).isEmpty());
            verifyNoInteractions(accountService);
        }

        @Test
        @DisplayName("Unfollow: l'altro utente esce dai seguiti")
        void unfollow() {
            luca.getSeguiti().add(giulia);
            when(accountService.trovaEntita("luca.moretti")).thenReturn(luca);
            when(accountService.trovaEntita("giulia.rossi")).thenReturn(giulia);

            social.unfollow("luca.moretti", "giulia.rossi");

            assertFalse(luca.getSeguiti().contains(giulia));
        }
    }

    @Nested
    @DisplayName("Segnalazioni")
    class Segnalazioni {

        private SegnalazioneForm form() {
            SegnalazioneForm f = new SegnalazioneForm();
            f.setMotivo("  Linguaggio offensivo ");
            return f;
        }

        @Test
        @DisplayName("Segnala la recensione di un altro: segnalazione salvata")
        void segnalaRecensione() {
            when(recensioniService.trovaEntita(10L)).thenReturn(recensioneDiGiulia);
            when(accountService.trovaEntita("luca.moretti")).thenReturn(luca);

            social.segnalaRecensione("luca.moretti", 10L, form());

            ArgumentCaptor<Segnalazione> s = ArgumentCaptor.forClass(Segnalazione.class);
            verify(segnalazioneDAO).save(s.capture());
            assertSame(recensioneDiGiulia, s.getValue().getRecensione());
            assertNull(s.getValue().getCommento());
            assertEquals("Linguaggio offensivo", s.getValue().getMotivo());
            assertSame(luca, s.getValue().getAutore());
        }

        @Test
        @DisplayName("Segnala la propria recensione: operazione non consentita")
        void segnalaPropriaRecensione() {
            when(recensioniService.trovaEntita(10L)).thenReturn(recensioneDiGiulia);

            assertThrows(OperazioneNonConsentitaException.class,
                    () -> social.segnalaRecensione("giulia.rossi", 10L, form()));
            verifyNoInteractions(segnalazioneDAO);
        }

        @Test
        @DisplayName("Segnala il commento di un altro: salvata, restituisce l'id della recensione")
        void segnalaCommento() {
            Commento c = commento(50, giulia, recensioneDiGiulia);
            when(recensioniService.trovaCommento(50L)).thenReturn(c);
            when(accountService.trovaEntita("luca.moretti")).thenReturn(luca);

            assertEquals(10L, social.segnalaCommento("luca.moretti", 50L, form()));

            ArgumentCaptor<Segnalazione> s = ArgumentCaptor.forClass(Segnalazione.class);
            verify(segnalazioneDAO).save(s.capture());
            assertSame(c, s.getValue().getCommento());
            assertNull(s.getValue().getRecensione());
        }

        @Test
        @DisplayName("Segnala il proprio commento: operazione non consentita")
        void segnalaProprioCommento() {
            when(recensioniService.trovaCommento(50L)).thenReturn(commento(50, luca, recensioneDiGiulia));

            assertThrows(OperazioneNonConsentitaException.class,
                    () -> social.segnalaCommento("luca.moretti", 50L, form()));
            verifyNoInteractions(segnalazioneDAO);
        }

        @Test
        @DisplayName("Elenco segnalazioni: una su recensione e una su commento")
        void elenco() {
            Segnalazione suRecensione = new Segnalazione();
            impostaId(suRecensione, 1);
            suRecensione.setAutore(luca);
            suRecensione.setMotivo("spam");
            suRecensione.setData(LocalDateTime.now());
            suRecensione.setRecensione(recensioneDiGiulia);

            Segnalazione suCommento = new Segnalazione();
            impostaId(suCommento, 2);
            suCommento.setAutore(giulia);
            suCommento.setMotivo("offensivo");
            suCommento.setData(LocalDateTime.now());
            suCommento.setCommento(commento(50, luca, recensioneDiGiulia));

            when(segnalazioneDAO.findAllByOrderByDataDesc()).thenReturn(List.of(suRecensione, suCommento));

            List<SegnalazioneDto> elenco = social.elencoSegnalazioni();

            assertEquals("RECENSIONE", elenco.get(0).tipoContenuto());
            assertEquals(10L, elenco.get(0).idContenuto());
            assertEquals("giulia.rossi", elenco.get(0).autoreContenuto());
            assertEquals("Titolo - Testo della recensione", elenco.get(0).testoContenuto());

            assertEquals("COMMENTO", elenco.get(1).tipoContenuto());
            assertEquals(50L, elenco.get(1).idContenuto());
            assertEquals(10L, elenco.get(1).idRecensione());
            assertEquals("luca.moretti", elenco.get(1).autoreContenuto());
        }

        @Test
        @DisplayName("Rimuovi segnalazione esistente: eliminata")
        void rimuovi() {
            Segnalazione s = new Segnalazione();
            when(segnalazioneDAO.findById(1L)).thenReturn(Optional.of(s));

            social.rimuoviSegnalazione(1L);

            verify(segnalazioneDAO).delete(s);
        }

        @Test
        @DisplayName("Rimuovi segnalazione inesistente: errore 'non trovata'")
        void rimuoviInesistente() {
            when(segnalazioneDAO.findById(99L)).thenReturn(Optional.empty());

            assertThrows(RisorsaNonTrovataException.class, () -> social.rimuoviSegnalazione(99L));
        }
    }
}
