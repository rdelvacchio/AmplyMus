package it.amplymus.recensioni.service;

import it.amplymus.account.model.Utente;
import it.amplymus.account.service.AccountService;
import it.amplymus.catalogo.dto.ContenutoDto;
import it.amplymus.catalogo.model.Album;
import it.amplymus.catalogo.service.CatalogoService;
import it.amplymus.common.enums.TipoContenuto;
import it.amplymus.common.exception.OperazioneNonConsentitaException;
import it.amplymus.common.exception.RisorsaNonTrovataException;
import it.amplymus.recensioni.dao.CommentoDAO;
import it.amplymus.recensioni.dao.RecensioneDAO;
import it.amplymus.recensioni.dto.CommentoDto;
import it.amplymus.recensioni.dto.RecensioneDto;
import it.amplymus.recensioni.dto.RecensioneForm;
import it.amplymus.recensioni.model.Commento;
import it.amplymus.recensioni.model.Recensione;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.data.domain.PageRequest;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static it.amplymus.testutil.Entita.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

/**
 * Unit test della scrittura di una recensione in RecensioniServiceImpl.
 * DAO, AccountService e CatalogoService sono mock: nessun database e nessun servizio esterno.
 * I controlli sui campi del form (lunghezze, campi vuoti, valutazione) sono in RecensioneFormTest.
 */
@ExtendWith(MockitoExtension.class)
class RecensioniServiceImplUnitTest {

    private static final String ID_ALBUM = "6575789";   // album Random Access Memories

    @Mock RecensioneDAO recensioneDAO;
    @Mock CommentoDAO commentoDAO;
    @Mock AccountService accountService;
    @Mock CatalogoService catalogoService;

    @InjectMocks RecensioniServiceImpl recensioni;

    private RecensioneForm form;
    private Album album;

    @BeforeEach
    void prepara() {
        form = new RecensioneForm();
        form.setTitolo("  Un capolavoro senza tempo ");
        form.setTesto("Produzione impeccabile e brani che restano in testa al primo ascolto.");
        form.setValutazione(4);
        album = new Album(Long.valueOf(ID_ALBUM));
    }



    @Test
    @DisplayName("TC_2.TF_1 - utente non verificato, dati validi: la recensione viene salvata")
    void scriviRecensioneValida() {
        Utente luca = utente(1, "luca.moretti");
        when(accountService.trovaEntita("luca.moretti")).thenReturn(luca);
        when(catalogoService.ottieniOCrea(TipoContenuto.ALBUM, ID_ALBUM)).thenReturn(album);
        when(recensioneDAO.save(any(Recensione.class))).thenAnswer(inv -> inv.getArgument(0));

        recensioni.scriviRecensione("luca.moretti", TipoContenuto.ALBUM, ID_ALBUM, form);

        ArgumentCaptor<Recensione> salvata = ArgumentCaptor.forClass(Recensione.class);
        verify(recensioneDAO).save(salvata.capture());
        Recensione r = salvata.getValue();
        assertSame(luca, r.getAutore());
        assertSame(album, r.getContenuto());
        assertEquals("Un capolavoro senza tempo", r.getTitolo());   // spazi esterni tolti
        assertEquals(4, r.getValutazione());
        assertNotNull(r.getData());
    }

    @Test
    @DisplayName("TC_2.TF_6 - utente verificato: la recensione viene salvata con l'autore verificato")
    void scriviRecensioneUtenteVerificato() {
        Utente giulia = verificato(2, "giulia.rossi");
        when(accountService.trovaEntita("giulia.rossi")).thenReturn(giulia);
        when(catalogoService.ottieniOCrea(TipoContenuto.ALBUM, ID_ALBUM)).thenReturn(album);
        when(recensioneDAO.save(any(Recensione.class))).thenAnswer(inv -> inv.getArgument(0));

        recensioni.scriviRecensione("giulia.rossi", TipoContenuto.ALBUM, ID_ALBUM, form);

        ArgumentCaptor<Recensione> salvata = ArgumentCaptor.forClass(Recensione.class);
        verify(recensioneDAO).save(salvata.capture());
        assertTrue(salvata.getValue().getAutore().isVerificato());
    }

    @Test
    @DisplayName("TC_2.TF_14 - recensione gia' scritta sullo stesso contenuto: errore, nessun salvataggio")
    void recensioneGiaScritta() {
        Utente luca = utente(1, "luca.moretti");
        when(recensioneDAO.findByAlbumIdApiOrderByDataDesc(6575789L)).thenReturn(List.of(recensione(10, luca)));

        assertThrows(OperazioneNonConsentitaException.class,
                () -> recensioni.scriviRecensione("luca.moretti", TipoContenuto.ALBUM, ID_ALBUM, form));

        verify(recensioneDAO, never()).save(any());
        verifyNoInteractions(catalogoService);
    }

    @Test
    @DisplayName("Recensione di un altro utente sullo stesso contenuto: non blocca la scrittura")
    void recensioneDiAltroUtenteNonBlocca() {
        Utente luca = utente(1, "luca.moretti");
        when(recensioneDAO.findByAlbumIdApiOrderByDataDesc(6575789L))
                .thenReturn(List.of(recensione(10, verificato(2, "giulia.rossi"))));
        when(accountService.trovaEntita("luca.moretti")).thenReturn(luca);
        when(catalogoService.ottieniOCrea(TipoContenuto.ALBUM, ID_ALBUM)).thenReturn(album);
        when(recensioneDAO.save(any(Recensione.class))).thenAnswer(inv -> inv.getArgument(0));

        recensioni.scriviRecensione("luca.moretti", TipoContenuto.ALBUM, ID_ALBUM, form);

        verify(recensioneDAO).save(any(Recensione.class));
    }

    @Test
    @DisplayName("TC_2.TF_15 - errore del database durante il salvataggio: l'errore arriva al chiamante")
    void erroreDatabase() {
        when(accountService.trovaEntita("luca.moretti")).thenReturn(utente(1, "luca.moretti"));
        when(catalogoService.ottieniOCrea(TipoContenuto.ALBUM, ID_ALBUM)).thenReturn(album);
        when(recensioneDAO.save(any(Recensione.class)))
                .thenThrow(new DataAccessResourceFailureException("database non raggiungibile"));

        assertThrows(DataAccessResourceFailureException.class,
                () -> recensioni.scriviRecensione("luca.moretti", TipoContenuto.ALBUM, ID_ALBUM, form));
    }

    @Test
    @DisplayName("Amministratore: non puo' scrivere recensioni")
    void amministratoreNonScrive() {
        when(accountService.trovaEntita("admin")).thenReturn(amministratore(9, "admin"));

        assertThrows(OperazioneNonConsentitaException.class,
                () -> recensioni.scriviRecensione("admin", TipoContenuto.ALBUM, ID_ALBUM, form));

        verify(recensioneDAO, never()).save(any());
        verifyNoInteractions(catalogoService);
    }

    @Test
    @DisplayName("Contenuto inesistente nel catalogo: errore, nessun salvataggio")
    void contenutoInesistente() {
        when(accountService.trovaEntita("luca.moretti")).thenReturn(utente(1, "luca.moretti"));
        when(catalogoService.ottieniOCrea(TipoContenuto.ALBUM, "999999999"))
                .thenThrow(new RisorsaNonTrovataException("Contenuto non trovato"));

        assertThrows(RisorsaNonTrovataException.class,
                () -> recensioni.scriviRecensione("luca.moretti", TipoContenuto.ALBUM, "999999999", form));

        verify(recensioneDAO, never()).save(any());
    }

    @Test
    @DisplayName("Id del contenuto non numerico: pagina non trovata")
    void idNonNumerico() {
        assertThrows(RisorsaNonTrovataException.class,
                () -> recensioni.scriviRecensione("luca.moretti", TipoContenuto.ALBUM, "abc", form));
        verifyNoInteractions(recensioneDAO, catalogoService);
    }

    /** Un test ripetuto per ARTISTA, ALBUM e BRANO: copre tutti i rami dello switch sul tipo. */
    @ParameterizedTest(name = "Recensione su {0}: salvata")
    @EnumSource(TipoContenuto.class)
    void scriviSuOgniTipoDiContenuto(TipoContenuto tipo) {
        when(accountService.trovaEntita("luca.moretti")).thenReturn(utente(1, "luca.moretti"));
        when(catalogoService.ottieniOCrea(tipo, "27")).thenReturn(album);
        when(recensioneDAO.save(any(Recensione.class))).thenAnswer(inv -> inv.getArgument(0));

        recensioni.scriviRecensione("luca.moretti", tipo, "27", form);

        verify(recensioneDAO).save(any(Recensione.class));
    }

    // ================================================================= consultazione

    private final ContenutoDto ramDescritto =
            new ContenutoDto(TipoContenuto.ALBUM, ID_ALBUM, "Random Access Memories", "Daft Punk", null);

    @Test
    @DisplayName("Consulta recensioni di un album: con like, commenti e 'mi piace' dell'utente corrente")
    void consultaRecensioni() {
        Recensione r = recensione(10, utente(2, "giulia.rossi"));
        r.setContenuto(album);
        r.setData(LocalDateTime.now());
        when(recensioneDAO.findByAlbumIdApiOrderByDataDesc(6575789L)).thenReturn(List.of(r));
        when(catalogoService.descriviContenuto(album)).thenReturn(ramDescritto);
        when(recensioneDAO.contaLike(10L)).thenReturn(3L);
        when(commentoDAO.countByRecensioneId(10L)).thenReturn(2L);
        when(recensioneDAO.haMessoLike(10L, "luca.moretti")).thenReturn(true);

        List<RecensioneDto> lista = recensioni.consultaRecensioni(TipoContenuto.ALBUM, ID_ALBUM, "luca.moretti");

        RecensioneDto dto = lista.get(0);
        assertEquals("giulia.rossi", dto.autoreUsername());
        assertEquals(3, dto.numeroLike());
        assertEquals(2, dto.numeroCommenti());
        assertTrue(dto.likeDaUtenteCorrente());
    }

    @Test
    @DisplayName("Consulta recensioni da ospite: il 'mi piace' non viene chiesto")
    void consultaRecensioniOspite() {
        Recensione r = recensione(10, utente(2, "giulia.rossi"));
        when(recensioneDAO.findByArtistaIdApiOrderByDataDesc(27L)).thenReturn(List.of(r));

        RecensioneDto dto = recensioni.consultaRecensioni(TipoContenuto.ARTISTA, "27", null).get(0);

        assertFalse(dto.likeDaUtenteCorrente());
        verify(recensioneDAO, never()).haMessoLike(anyLong(), anyString());
    }

    @Test
    @DisplayName("Consulta recensioni di un brano: interroga il DAO dei brani")
    void consultaRecensioniBrano() {
        assertTrue(recensioni.consultaRecensioni(TipoContenuto.BRANO, "67238735", null).isEmpty());
        verify(recensioneDAO).findByBranoIdApiOrderByDataDesc(67238735L);
    }

    @Test
    @DisplayName("Consulta commenti: in ordine, con autore e badge")
    void consultaCommenti() {
        Utente luca = utente(1, "luca.moretti");
        Commento c = commento(50, luca, recensione(10, utente(2, "giulia.rossi")));
        when(commentoDAO.findByRecensioneIdOrderByDataAsc(10L)).thenReturn(List.of(c));

        List<CommentoDto> commenti = recensioni.consultaCommenti(10L);

        assertEquals(1, commenti.size());
        assertEquals("luca.moretti", commenti.get(0).autoreUsername());
    }

    @Test
    @DisplayName("Recensione per id: trovata e convertita")
    void trovaPerId() {
        when(recensioneDAO.findById(10L)).thenReturn(Optional.of(recensione(10, utente(2, "giulia.rossi"))));

        assertEquals(10L, recensioni.trovaPerId(10L, null).id());
    }

    @Test
    @DisplayName("Recensione inesistente: errore 'non trovata'")
    void recensioneInesistente() {
        when(recensioneDAO.findById(99L)).thenReturn(Optional.empty());

        assertThrows(RisorsaNonTrovataException.class, () -> recensioni.trovaPerId(99L, null));
    }

    @Test
    @DisplayName("idRecensioneDi: null per l'ospite, l'id se l'utente ha gia' recensito")
    void idRecensioneDi() {
        Utente luca = utente(1, "luca.moretti");
        when(recensioneDAO.findByBranoIdApiOrderByDataDesc(5L)).thenReturn(List.of(recensione(10, luca)));

        assertNull(recensioni.idRecensioneDi(null, TipoContenuto.BRANO, "5"));
        assertEquals(10L, recensioni.idRecensioneDi("luca.moretti", TipoContenuto.BRANO, "5"));
    }

    @Test
    @DisplayName("Recensioni di un utente, casuali e degli autori seguiti")
    void elenchi() {
        Recensione r = recensione(10, utente(2, "giulia.rossi"));
        Set<Utente> autori = Set.of(r.getAutore());
        when(recensioneDAO.findByAutoreUsernameOrderByDataDesc("giulia.rossi")).thenReturn(List.of(r));
        when(recensioneDAO.findCasuali(6)).thenReturn(List.of(r));
        when(recensioneDAO.findByAutoreInOrderByDataDesc(autori, PageRequest.of(0, 10))).thenReturn(List.of(r));

        assertEquals(1, recensioni.recensioniDiUtente("giulia.rossi", null).size());
        assertEquals(1, recensioni.recensioniCasuali(6, null).size());
        assertEquals(1, recensioni.recensioniDiAutori(autori, 0, 10, null).size());
    }

    @Test
    @DisplayName("Seguiti senza nessun autore: lista vuota senza interrogare il DAO")
    void recensioniDiNessunAutore() {
        assertTrue(recensioni.recensioniDiAutori(Set.of(), 0, 10, null).isEmpty());
        verifyNoInteractions(recensioneDAO);
    }

    @Test
    @DisplayName("Contatori per le statistiche: recensioni, like e commenti ricevuti")
    void contatori() {
        when(recensioneDAO.countByAutoreUsername("giulia.rossi")).thenReturn(7L);
        when(recensioneDAO.contaLikeRicevuti("giulia.rossi")).thenReturn(20L);
        when(recensioneDAO.contaCommentiRicevuti("giulia.rossi")).thenReturn(4L);

        assertEquals(7, recensioni.contaRecensioni("giulia.rossi"));
        assertEquals(20, recensioni.contaLikeRicevuti("giulia.rossi"));
        assertEquals(4, recensioni.contaCommentiRicevuti("giulia.rossi"));
    }

    @Test
    @DisplayName("Id del contenuto non numerico in consultazione: pagina non trovata")
    void consultaIdNonNumerico() {
        assertThrows(RisorsaNonTrovataException.class,
                () -> recensioni.consultaRecensioni(TipoContenuto.ALBUM, "abc", null));
    }

    // ================================================================= modifica ed eliminazione

    @Test
    @DisplayName("Modifica della propria recensione: titolo, testo e voto aggiornati")
    void modifica() {
        Recensione r = recensione(10, utente(1, "luca.moretti"));
        when(recensioneDAO.findById(10L)).thenReturn(Optional.of(r));

        recensioni.modificaRecensione("luca.moretti", 10L, form);

        assertEquals("Un capolavoro senza tempo", r.getTitolo());
        assertEquals(4, r.getValutazione());
    }

    @Test
    @DisplayName("Modifica della recensione di un altro: operazione non consentita")
    void modificaAltrui() {
        Recensione r = recensione(10, utente(2, "giulia.rossi"));
        when(recensioneDAO.findById(10L)).thenReturn(Optional.of(r));

        assertThrows(OperazioneNonConsentitaException.class,
                () -> recensioni.modificaRecensione("luca.moretti", 10L, form));
        assertEquals("Titolo", r.getTitolo());
    }

    @Test
    @DisplayName("Eliminazione della propria recensione: cancellata e pulizia del catalogo")
    void elimina() {
        Recensione r = recensione(10, utente(1, "luca.moretti"));
        when(recensioneDAO.findById(10L)).thenReturn(Optional.of(r));

        recensioni.eliminaRecensione("luca.moretti", 10L);

        verify(recensioneDAO).delete(r);
        verify(catalogoService).eliminaContenutiInutilizzati();
    }

    @Test
    @DisplayName("Eliminazione della recensione di un altro: operazione non consentita")
    void eliminaAltrui() {
        when(recensioneDAO.findById(10L)).thenReturn(Optional.of(recensione(10, utente(2, "giulia.rossi"))));

        assertThrows(OperazioneNonConsentitaException.class, () -> recensioni.eliminaRecensione("luca.moretti", 10L));
        verify(recensioneDAO, never()).delete(any());
    }

    @Test
    @DisplayName("Rimozione da parte del moderatore: nessun controllo sull'autore")
    void rimuovi() {
        Recensione r = recensione(10, utente(2, "giulia.rossi"));
        when(recensioneDAO.findById(10L)).thenReturn(Optional.of(r));

        recensioni.rimuoviRecensione(10L);

        verify(recensioneDAO).delete(r);
        verify(catalogoService).eliminaContenutiInutilizzati();
    }

    // ================================================================= commenti (supporto per Social)

    @Test
    @DisplayName("Commenti: trova, salva ed elimina (tenendo allineata la lista della recensione)")
    void commenti() {
        Recensione r = recensione(10, utente(2, "giulia.rossi"));
        Commento c = commento(50, utente(1, "luca.moretti"), r);
        when(commentoDAO.findById(50L)).thenReturn(Optional.of(c));
        when(commentoDAO.save(c)).thenReturn(c);

        assertSame(c, recensioni.trovaCommento(50L));
        assertEquals(50L, recensioni.salvaCommento(c));
        recensioni.eliminaCommento(c);

        assertFalse(r.getCommenti().contains(c));
        verify(commentoDAO).delete(c);
    }

    @Test
    @DisplayName("Commento inesistente: errore 'non trovato'")
    void commentoInesistente() {
        when(commentoDAO.findById(99L)).thenReturn(Optional.empty());
        assertThrows(RisorsaNonTrovataException.class, () -> recensioni.trovaCommento(99L));
    }
}
