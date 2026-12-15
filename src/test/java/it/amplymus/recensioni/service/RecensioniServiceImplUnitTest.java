package it.amplymus.recensioni.service;

import it.amplymus.account.model.Utente;
import it.amplymus.account.service.AccountService;
import it.amplymus.catalogo.model.Album;
import it.amplymus.catalogo.service.CatalogoService;
import it.amplymus.common.enums.TipoContenuto;
import it.amplymus.common.exception.OperazioneNonConsentitaException;
import it.amplymus.common.exception.RisorsaNonTrovataException;
import it.amplymus.recensioni.dao.CommentoDAO;
import it.amplymus.recensioni.dao.RecensioneDAO;
import it.amplymus.recensioni.dto.RecensioneForm;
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
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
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

    private static Utente utente(String username, boolean verificato, boolean amministratore) {
        Utente u = new Utente();
        u.setUsername(username);
        u.setVerificato(verificato);
        u.setAmministratore(amministratore);
        return u;
    }

    /** Recensione gia' presente nel database, scritta da "autore". */
    private static Recensione recensioneDi(Utente autore) {
        Recensione r = new Recensione();
        r.setAutore(autore);
        ReflectionTestUtils.setField(r, "id", 10L);   // l'id lo assegnerebbe il database: qui lo impostiamo a mano
        return r;
    }

    @Test
    @DisplayName("TC_2.TF_1 - utente non verificato, dati validi: la recensione viene salvata")
    void scriviRecensioneValida() {
        Utente luca = utente("luca.moretti", false, false);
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
        Utente giulia = utente("giulia.rossi", true, false);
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
        Utente luca = utente("luca.moretti", false, false);
        when(recensioneDAO.findByAlbumIdApiOrderByDataDesc(6575789L)).thenReturn(List.of(recensioneDi(luca)));

        assertThrows(OperazioneNonConsentitaException.class,
                () -> recensioni.scriviRecensione("luca.moretti", TipoContenuto.ALBUM, ID_ALBUM, form));

        verify(recensioneDAO, never()).save(any());
        verifyNoInteractions(catalogoService);
    }

    @Test
    @DisplayName("Recensione di un altro utente sullo stesso contenuto: non blocca la scrittura")
    void recensioneDiAltroUtenteNonBlocca() {
        Utente luca = utente("luca.moretti", false, false);
        when(recensioneDAO.findByAlbumIdApiOrderByDataDesc(6575789L))
                .thenReturn(List.of(recensioneDi(utente("giulia.rossi", true, false))));
        when(accountService.trovaEntita("luca.moretti")).thenReturn(luca);
        when(catalogoService.ottieniOCrea(TipoContenuto.ALBUM, ID_ALBUM)).thenReturn(album);
        when(recensioneDAO.save(any(Recensione.class))).thenAnswer(inv -> inv.getArgument(0));

        recensioni.scriviRecensione("luca.moretti", TipoContenuto.ALBUM, ID_ALBUM, form);

        verify(recensioneDAO).save(any(Recensione.class));
    }

    @Test
    @DisplayName("TC_2.TF_15 - errore del database durante il salvataggio: l'errore arriva al chiamante")
    void erroreDatabase() {
        when(accountService.trovaEntita("luca.moretti")).thenReturn(utente("luca.moretti", false, false));
        when(catalogoService.ottieniOCrea(TipoContenuto.ALBUM, ID_ALBUM)).thenReturn(album);
        when(recensioneDAO.save(any(Recensione.class)))
                .thenThrow(new DataAccessResourceFailureException("database non raggiungibile"));

        assertThrows(DataAccessResourceFailureException.class,
                () -> recensioni.scriviRecensione("luca.moretti", TipoContenuto.ALBUM, ID_ALBUM, form));
    }

    @Test
    @DisplayName("Amministratore: non puo' scrivere recensioni")
    void amministratoreNonScrive() {
        when(accountService.trovaEntita("admin")).thenReturn(utente("admin", false, true));

        assertThrows(OperazioneNonConsentitaException.class,
                () -> recensioni.scriviRecensione("admin", TipoContenuto.ALBUM, ID_ALBUM, form));

        verify(recensioneDAO, never()).save(any());
        verifyNoInteractions(catalogoService);
    }

    @Test
    @DisplayName("Contenuto inesistente nel catalogo: errore, nessun salvataggio")
    void contenutoInesistente() {
        when(accountService.trovaEntita("luca.moretti")).thenReturn(utente("luca.moretti", false, false));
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
        when(accountService.trovaEntita("luca.moretti")).thenReturn(utente("luca.moretti", false, false));
        when(catalogoService.ottieniOCrea(tipo, "27")).thenReturn(album);
        when(recensioneDAO.save(any(Recensione.class))).thenAnswer(inv -> inv.getArgument(0));

        recensioni.scriviRecensione("luca.moretti", tipo, "27", form);

        verify(recensioneDAO).save(any(Recensione.class));
    }
}
