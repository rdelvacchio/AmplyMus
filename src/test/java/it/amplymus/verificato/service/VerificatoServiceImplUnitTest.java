package it.amplymus.verificato.service;

import it.amplymus.account.dto.UtenteDto;
import it.amplymus.account.model.Utente;
import it.amplymus.account.service.AccountService;
import it.amplymus.catalogo.dto.ContenutoDto;
import it.amplymus.catalogo.model.Album;
import it.amplymus.catalogo.model.Brano;
import it.amplymus.catalogo.service.CatalogoService;
import it.amplymus.common.enums.TipoContenuto;
import it.amplymus.common.exception.OperazioneNonConsentitaException;
import it.amplymus.common.exception.RisorsaNonTrovataException;
import it.amplymus.recensioni.service.RecensioniService;
import it.amplymus.verificato.dao.PlaylistDAO;
import it.amplymus.verificato.dao.PreferitoDAO;
import it.amplymus.verificato.dao.RichiestaVerificaDAO;
import it.amplymus.verificato.dto.PlaylistDto;
import it.amplymus.verificato.dto.PlaylistForm;
import it.amplymus.verificato.dto.RichiestaVerificaDto;
import it.amplymus.verificato.dto.RichiestaVerificaForm;
import it.amplymus.verificato.dto.StatisticheDto;
import it.amplymus.verificato.model.Playlist;
import it.amplymus.verificato.model.Preferito;
import it.amplymus.verificato.model.RichiestaVerifica;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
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

/** Unit test di VerificatoServiceImpl: i tre DAO e gli altri service sono mock. */
@ExtendWith(MockitoExtension.class)
class VerificatoServiceImplUnitTest {

    @Mock PlaylistDAO playlistDAO;
    @Mock PreferitoDAO preferitoDAO;
    @Mock RichiestaVerificaDAO richiestaDAO;
    @Mock AccountService accountService;
    @Mock CatalogoService catalogoService;
    @Mock RecensioniService recensioniService;

    @InjectMocks VerificatoServiceImpl verificato;

    private Utente luca;      // non verificato
    private Utente giulia;    // verificato
    private Utente admin;

    @BeforeEach
    void prepara() {
        luca = utente(1, "luca.moretti");
        giulia = verificato(2, "giulia.rossi");
        admin = amministratore(9, "admin");
    }

    private static RichiestaVerifica richiestaDi(Utente u) {
        RichiestaVerifica r = new RichiestaVerifica();
        r.setUtente(u);
        r.setMotivazione("Scrivo di musica da anni");
        r.setData(LocalDateTime.now());
        return r;
    }

    // ============================================================== richiesta di verifica (utente)

    @Nested
    @DisplayName("Invio richiesta di verifica e badge")
    class InvioRichiesta {

        private RichiestaVerificaForm form() {
            RichiestaVerificaForm f = new RichiestaVerificaForm();
            f.setMotivazione("  Scrivo di musica da anni  ");
            return f;
        }

        @Test
        @DisplayName("Utente non verificato senza richieste: la richiesta viene salvata")
        void inviaRichiesta() {
            when(accountService.trovaEntita("luca.moretti")).thenReturn(luca);
            when(richiestaDAO.existsByUtenteUsername("luca.moretti")).thenReturn(false);

            verificato.inviaRichiestaVerifica("luca.moretti", form());

            ArgumentCaptor<RichiestaVerifica> r = ArgumentCaptor.forClass(RichiestaVerifica.class);
            verify(richiestaDAO).save(r.capture());
            assertSame(luca, r.getValue().getUtente());
            assertEquals("Scrivo di musica da anni", r.getValue().getMotivazione());
            assertNotNull(r.getValue().getData());
        }

        @Test
        @DisplayName("Amministratore: non puo' chiedere la verifica")
        void amministratore() {
            when(accountService.trovaEntita("admin")).thenReturn(admin);

            assertThrows(OperazioneNonConsentitaException.class, () -> verificato.inviaRichiestaVerifica("admin", form()));
            verify(richiestaDAO, never()).save(any());
        }

        @Test
        @DisplayName("Utente gia' verificato: richiesta rifiutata")
        void giaVerificato() {
            when(accountService.trovaEntita("giulia.rossi")).thenReturn(giulia);

            assertThrows(OperazioneNonConsentitaException.class, () -> verificato.inviaRichiestaVerifica("giulia.rossi", form()));
            verify(richiestaDAO, never()).save(any());
        }

        @Test
        @DisplayName("Richiesta gia' in attesa: seconda richiesta rifiutata")
        void giaInAttesa() {
            when(accountService.trovaEntita("luca.moretti")).thenReturn(luca);
            when(richiestaDAO.existsByUtenteUsername("luca.moretti")).thenReturn(true);

            assertThrows(OperazioneNonConsentitaException.class, () -> verificato.inviaRichiestaVerifica("luca.moretti", form()));
            verify(richiestaDAO, never()).save(any());
        }

        @Test
        @DisplayName("haRichiestaInAttesa: chiede al DAO")
        void haRichiesta() {
            when(richiestaDAO.existsByUtenteUsername("luca.moretti")).thenReturn(true);
            assertTrue(verificato.haRichiestaInAttesa("luca.moretti"));
        }

        @Test
        @DisplayName("Badge: presente solo per gli utenti verificati")
        void badge() {
            when(accountService.trovaPerUsername("giulia.rossi")).thenReturn(new UtenteDto(2L, "giulia.rossi", null, true));
            when(accountService.trovaPerUsername("luca.moretti")).thenReturn(new UtenteDto(1L, "luca.moretti", null, false));

            assertTrue(verificato.haBadge("giulia.rossi"));
            assertFalse(verificato.haBadge("luca.moretti"));
        }

        @Test
        @DisplayName("Statistiche: recensioni, like e commenti ricevuti")
        void statistiche() {
            when(recensioniService.contaRecensioni("giulia.rossi")).thenReturn(7L);
            when(recensioniService.contaLikeRicevuti("giulia.rossi")).thenReturn(20L);
            when(recensioniService.contaCommentiRicevuti("giulia.rossi")).thenReturn(4L);

            assertEquals(new StatisticheDto(7, 20, 4), verificato.consultaStatistiche("giulia.rossi"));
        }
    }

    // ============================================================== richieste (moderazione)

    @Nested
    @DisplayName("Gestione richieste da parte dell'amministratore")
    class GestioneRichieste {

        @Test
        @DisplayName("TC_3.TF_1 - Approva: l'utente diventa verificato e la richiesta viene eliminata")
        void approva() {
            RichiestaVerifica r = richiestaDi(luca);
            when(richiestaDAO.findById(1L)).thenReturn(Optional.of(r));

            verificato.approvaRichiesta(1L);

            verify(accountService).impostaVerificato(1L, true);
            verify(richiestaDAO).delete(r);
        }

        @Test
        @DisplayName("TC_3.TF_2 - Rifiuta: la richiesta viene eliminata e l'utente resta non verificato")
        void rifiuta() {
            RichiestaVerifica r = richiestaDi(luca);
            when(richiestaDAO.findById(1L)).thenReturn(Optional.of(r));

            verificato.rifiutaRichiesta(1L);

            verify(richiestaDAO).delete(r);
            verifyNoInteractions(accountService);
        }

        @Test
        @DisplayName("Approva la richiesta di un amministratore: errore, la richiesta resta")
        void approvaAmministratore() {
            when(richiestaDAO.findById(2L)).thenReturn(Optional.of(richiestaDi(admin)));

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
        void elenco() {
            when(richiestaDAO.findAllByOrderByDataAsc()).thenReturn(List.of(richiestaDi(luca)));

            List<RichiestaVerificaDto> elenco = verificato.elencoRichiesteInAttesa();

            assertEquals(1, elenco.size());
            assertEquals("luca.moretti", elenco.get(0).username());
            assertEquals("Scrivo di musica da anni", elenco.get(0).motivazione());
        }
    }

    // ============================================================== playlist

    @Nested
    @DisplayName("Playlist")
    class Playlists {

        private PlaylistForm form(String titolo) {
            PlaylistForm f = new PlaylistForm();
            f.setTitolo(titolo);
            return f;
        }

        @Test
        @DisplayName("Crea playlist (utente verificato): salvata con titolo senza spazi esterni")
        void crea() {
            when(accountService.trovaEntita("giulia.rossi")).thenReturn(giulia);
            when(playlistDAO.save(any(Playlist.class))).thenAnswer(inv -> inv.getArgument(0));

            verificato.creaPlaylist("giulia.rossi", form("  Classici anni '70 "));

            ArgumentCaptor<Playlist> p = ArgumentCaptor.forClass(Playlist.class);
            verify(playlistDAO).save(p.capture());
            assertEquals("Classici anni '70", p.getValue().getTitolo());
            assertSame(giulia, p.getValue().getAutore());
        }

        @Test
        @DisplayName("Crea playlist (utente non verificato): funzione riservata")
        void creaNonVerificato() {
            when(accountService.trovaEntita("luca.moretti")).thenReturn(luca);

            assertThrows(OperazioneNonConsentitaException.class, () -> verificato.creaPlaylist("luca.moretti", form("x")));
            verifyNoInteractions(playlistDAO);
        }

        @Test
        @DisplayName("Crea playlist (amministratore): funzione riservata")
        void creaAmministratore() {
            when(accountService.trovaEntita("admin")).thenReturn(admin);

            assertThrows(OperazioneNonConsentitaException.class, () -> verificato.creaPlaylist("admin", form("x")));
        }

        @Test
        @DisplayName("Rinomina la propria playlist: il titolo cambia")
        void rinomina() {
            Playlist p = playlist(5, giulia, "Vecchio");
            when(accountService.trovaEntita("giulia.rossi")).thenReturn(giulia);
            when(playlistDAO.findById(5L)).thenReturn(Optional.of(p));

            verificato.rinominaPlaylist("giulia.rossi", 5L, form(" Nuovo "));

            assertEquals("Nuovo", p.getTitolo());
        }

        @Test
        @DisplayName("Rinomina la playlist di un altro: operazione non consentita")
        void rinominaAltrui() {
            Utente marco = verificato(3, "marco_bianchi");
            Playlist p = playlist(5, marco, "Di Marco");
            when(accountService.trovaEntita("giulia.rossi")).thenReturn(giulia);
            when(playlistDAO.findById(5L)).thenReturn(Optional.of(p));

            assertThrows(OperazioneNonConsentitaException.class,
                    () -> verificato.rinominaPlaylist("giulia.rossi", 5L, form("Mia")));
            assertEquals("Di Marco", p.getTitolo());
        }

        @Test
        @DisplayName("Playlist inesistente: errore 'non trovata'")
        void playlistInesistente() {
            when(accountService.trovaEntita("giulia.rossi")).thenReturn(giulia);
            when(playlistDAO.findById(99L)).thenReturn(Optional.empty());

            assertThrows(RisorsaNonTrovataException.class,
                    () -> verificato.rinominaPlaylist("giulia.rossi", 99L, form("x")));
        }

        @Test
        @DisplayName("Aggiungi brano: entra nella playlist")
        void aggiungiBrano() {
            Playlist p = playlist(5, giulia, "Mia");
            Brano getLucky = new Brano(67238735L);
            when(accountService.trovaEntita("giulia.rossi")).thenReturn(giulia);
            when(playlistDAO.findById(5L)).thenReturn(Optional.of(p));
            when(catalogoService.ottieniOCrea(TipoContenuto.BRANO, "67238735")).thenReturn(getLucky);

            verificato.aggiungiBrano("giulia.rossi", 5L, "67238735");

            assertEquals(List.of(getLucky), p.getBrani());
        }

        @Test
        @DisplayName("Aggiungi un brano gia' presente: errore, nessun doppione")
        void aggiungiBranoDoppio() {
            Playlist p = playlist(5, giulia, "Mia");
            p.getBrani().add(new Brano(67238735L));
            when(accountService.trovaEntita("giulia.rossi")).thenReturn(giulia);
            when(playlistDAO.findById(5L)).thenReturn(Optional.of(p));
            when(catalogoService.ottieniOCrea(TipoContenuto.BRANO, "67238735")).thenReturn(new Brano(67238735L));

            assertThrows(OperazioneNonConsentitaException.class,
                    () -> verificato.aggiungiBrano("giulia.rossi", 5L, "67238735"));
            assertEquals(1, p.getBrani().size());
        }

        @Test
        @DisplayName("Rimuovi brano: esce dalla playlist e si puliscono i contenuti inutilizzati")
        void rimuoviBrano() {
            Playlist p = playlist(5, giulia, "Mia");
            p.getBrani().add(new Brano(67238735L));
            when(accountService.trovaEntita("giulia.rossi")).thenReturn(giulia);
            when(playlistDAO.findById(5L)).thenReturn(Optional.of(p));

            verificato.rimuoviBrano("giulia.rossi", 5L, "67238735");

            assertTrue(p.getBrani().isEmpty());
            verify(catalogoService).eliminaContenutiInutilizzati();
        }

        @Test
        @DisplayName("Elimina la propria playlist")
        void elimina() {
            Playlist p = playlist(5, giulia, "Mia");
            when(accountService.trovaEntita("giulia.rossi")).thenReturn(giulia);
            when(playlistDAO.findById(5L)).thenReturn(Optional.of(p));

            verificato.eliminaPlaylist("giulia.rossi", 5L);

            verify(playlistDAO).delete(p);
            verify(catalogoService).eliminaContenutiInutilizzati();
        }

        @Test
        @DisplayName("Dettaglio playlist: titolo, autore e brani descritti dal catalogo")
        void trova() {
            Playlist p = playlist(5, giulia, "Mia");
            Brano b = new Brano(67238735L);
            p.getBrani().add(b);
            ContenutoDto descritto = new ContenutoDto(TipoContenuto.BRANO, "67238735", "Get Lucky", "Daft Punk", null);
            when(playlistDAO.findById(5L)).thenReturn(Optional.of(p));
            when(catalogoService.descriviContenuto(b)).thenReturn(descritto);

            PlaylistDto dto = verificato.trovaPlaylist(5L);

            assertEquals("Mia", dto.titolo());
            assertEquals("giulia.rossi", dto.autoreUsername());
            assertEquals(1, dto.numeroBrani());
            assertEquals(List.of(descritto), dto.brani());
        }

        @Test
        @DisplayName("Dettaglio di una playlist inesistente: errore 'non trovata'")
        void trovaInesistente() {
            when(playlistDAO.findById(99L)).thenReturn(Optional.empty());
            assertThrows(RisorsaNonTrovataException.class, () -> verificato.trovaPlaylist(99L));
        }

        @Test
        @DisplayName("Elenco playlist di un utente: con il numero di brani")
        void elenco() {
            Playlist p = playlist(5, giulia, "Mia");
            p.getBrani().add(new Brano(1L));
            p.getBrani().add(new Brano(2L));
            when(playlistDAO.findByAutoreUsernameOrderByTitolo("giulia.rossi")).thenReturn(List.of(p));

            List<PlaylistDto> elenco = verificato.consultaPlaylist("giulia.rossi");

            assertEquals(1, elenco.size());
            assertEquals(2, elenco.get(0).numeroBrani());
        }
    }

    // ============================================================== preferiti

    @Nested
    @DisplayName("Preferiti")
    class Preferiti {

        private final Album ram = new Album(6575789L);

        @Test
        @DisplayName("Aggiungi ai preferiti: salvato")
        void aggiungi() {
            when(accountService.trovaEntita("giulia.rossi")).thenReturn(giulia);
            when(preferitoDAO.findByUtenteUsernameAndAlbumIdApi("giulia.rossi", 6575789L)).thenReturn(Optional.empty());
            when(catalogoService.ottieniOCrea(TipoContenuto.ALBUM, "6575789")).thenReturn(ram);

            verificato.aggiungiPreferito("giulia.rossi", TipoContenuto.ALBUM, "6575789");

            ArgumentCaptor<Preferito> p = ArgumentCaptor.forClass(Preferito.class);
            verify(preferitoDAO).save(p.capture());
            assertSame(ram, p.getValue().getContenuto());
            assertSame(giulia, p.getValue().getUtente());
        }

        @Test
        @DisplayName("Aggiungi un contenuto gia' tra i preferiti: nessun doppione")
        void aggiungiGiaPresente() {
            when(accountService.trovaEntita("giulia.rossi")).thenReturn(giulia);
            when(preferitoDAO.findByUtenteUsernameAndAlbumIdApi("giulia.rossi", 6575789L))
                    .thenReturn(Optional.of(new Preferito(giulia, ram)));

            verificato.aggiungiPreferito("giulia.rossi", TipoContenuto.ALBUM, "6575789");

            verify(preferitoDAO, never()).save(any());
            verifyNoInteractions(catalogoService);
        }

        @Test
        @DisplayName("Aggiungi ai preferiti (utente non verificato): funzione riservata")
        void aggiungiNonVerificato() {
            when(accountService.trovaEntita("luca.moretti")).thenReturn(luca);

            assertThrows(OperazioneNonConsentitaException.class,
                    () -> verificato.aggiungiPreferito("luca.moretti", TipoContenuto.ALBUM, "6575789"));
            verify(preferitoDAO, never()).save(any());
        }

        @Test
        @DisplayName("Rimuovi dai preferiti: eliminato e pulizia dei contenuti inutilizzati")
        void rimuovi() {
            Preferito p = new Preferito(giulia, ram);
            when(preferitoDAO.findByUtenteUsernameAndAlbumIdApi("giulia.rossi", 6575789L)).thenReturn(Optional.of(p));

            verificato.rimuoviPreferito("giulia.rossi", TipoContenuto.ALBUM, "6575789");

            verify(preferitoDAO).delete(p);
            verify(catalogoService).eliminaContenutiInutilizzati();
        }

        @Test
        @DisplayName("Rimuovi un contenuto che non e' tra i preferiti: nessuna eliminazione")
        void rimuoviAssente() {
            when(preferitoDAO.findByUtenteUsernameAndAlbumIdApi("giulia.rossi", 6575789L)).thenReturn(Optional.empty());

            verificato.rimuoviPreferito("giulia.rossi", TipoContenuto.ALBUM, "6575789");

            verify(preferitoDAO, never()).delete(any());
        }

        @ParameterizedTest(name = "isPreferito su {0}: interroga il DAO giusto")
        @EnumSource(TipoContenuto.class)
        void isPreferitoPerTipo(TipoContenuto tipo) {
            Preferito p = new Preferito(giulia, ram);
            switch (tipo) {
                case ARTISTA -> when(preferitoDAO.findByUtenteUsernameAndArtistaIdApi("giulia.rossi", 27L)).thenReturn(Optional.of(p));
                case ALBUM -> when(preferitoDAO.findByUtenteUsernameAndAlbumIdApi("giulia.rossi", 27L)).thenReturn(Optional.of(p));
                case BRANO -> when(preferitoDAO.findByUtenteUsernameAndBranoIdApi("giulia.rossi", 27L)).thenReturn(Optional.of(p));
            }
            assertTrue(verificato.isPreferito("giulia.rossi", tipo, "27"));
        }

        @Test
        @DisplayName("isPreferito per un ospite (nessun login): sempre falso")
        void isPreferitoOspite() {
            assertFalse(verificato.isPreferito(null, TipoContenuto.ALBUM, "6575789"));
            verifyNoInteractions(preferitoDAO);
        }

        @Test
        @DisplayName("isPreferito con id non numerico: falso")
        void isPreferitoIdNonValido() {
            assertFalse(verificato.isPreferito("giulia.rossi", TipoContenuto.ALBUM, "abc"));
            verifyNoInteractions(preferitoDAO);
        }

        @Test
        @DisplayName("Elenco preferiti: descritti dal catalogo")
        void elenco() {
            ContenutoDto descritto = new ContenutoDto(TipoContenuto.ALBUM, "6575789", "Random Access Memories", "Daft Punk", null);
            when(preferitoDAO.findByUtenteUsername("giulia.rossi")).thenReturn(List.of(new Preferito(giulia, ram)));
            when(catalogoService.descriviContenuto(ram)).thenReturn(descritto);

            assertEquals(List.of(descritto), verificato.consultaPreferiti("giulia.rossi"));
        }
    }
}
