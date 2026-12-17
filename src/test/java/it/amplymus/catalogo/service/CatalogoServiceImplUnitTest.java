package it.amplymus.catalogo.service;

import it.amplymus.account.dto.UtenteDto;
import it.amplymus.account.service.AccountService;
import it.amplymus.catalogo.dao.AlbumDAO;
import it.amplymus.catalogo.dao.ArtistaDAO;
import it.amplymus.catalogo.dao.BranoDAO;
import it.amplymus.catalogo.dto.ContenutoDto;
import it.amplymus.catalogo.model.Album;
import it.amplymus.catalogo.model.Artista;
import it.amplymus.catalogo.model.Brano;
import it.amplymus.catalogo.model.ContenutoAPI;
import it.amplymus.common.enums.TipoContenuto;
import it.amplymus.common.exception.RisorsaNonTrovataException;
import it.amplymus.common.exception.ServizioEsternoNonDisponibileException;
import it.amplymus.integrazioneapi.service.IntegrazioneAPIService;
import it.amplymus.integrazioneapi.dto.AlbumDto;
import it.amplymus.integrazioneapi.dto.ArtistaDto;
import it.amplymus.integrazioneapi.dto.BranoDto;
import it.amplymus.integrazioneapi.dto.RisultatiRicercaDto;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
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

    // ---------- schede artista, album, brano e anteprima

    private static BranoDto brano(String idAlbum, List<String> generi) {
        return new BranoDto("67238735", "Get Lucky", "27", "Daft Punk", idAlbum, "Random Access Memories",
                null, 369, null, generi);
    }

    private static AlbumDto album(List<String> generi) {
        return new AlbumDto("6575789", "Random Access Memories", null, "27", "Daft Punk", generi, List.of());
    }

    @Test
    @DisplayName("Scheda artista: id valido passato al servizio esterno")
    void schedaArtista() {
        ArtistaDto daftPunk = new ArtistaDto("27", "Daft Punk", null, List.of(), List.of());
        when(integrazioneAPI.recuperaInfoArtista("27")).thenReturn(daftPunk);

        assertSame(daftPunk, catalogo.consultaInfoArtista(" 27 "));
    }

    @Test
    @DisplayName("Scheda album: id valido passato al servizio esterno")
    void schedaAlbum() {
        when(integrazioneAPI.recuperaInfoAlbum("6575789")).thenReturn(album(List.of("Dance")));

        assertEquals("Random Access Memories", catalogo.consultaInfoAlbum("6575789").titolo());
    }

    @ParameterizedTest(name = "Id \"{0}\" non valido: pagina non trovata")
    @ValueSource(strings = {"abc", "0", "-5", ""})
    void idNonValido(String id) {
        assertThrows(RisorsaNonTrovataException.class, () -> catalogo.consultaInfoAlbum(id));
        verifyNoInteractions(integrazioneAPI);
    }

    @Test
    @DisplayName("Id null: pagina non trovata")
    void idNull() {
        assertThrows(RisorsaNonTrovataException.class, () -> catalogo.consultaInfoArtista(null));
    }

    @Test
    @DisplayName("Scheda brano senza generi: i generi vengono presi dall'album")
    void schedaBranoGeneriDallAlbum() {
        when(integrazioneAPI.recuperaInfoBrano("67238735")).thenReturn(brano("6575789", List.of()));
        when(integrazioneAPI.recuperaInfoAlbum("6575789")).thenReturn(album(List.of("Dance", "Elettronica")));

        assertEquals(List.of("Dance", "Elettronica"), catalogo.consultaInfoBrano("67238735").generi());
    }

    @Test
    @DisplayName("Scheda brano con generi gia' presenti: l'album non viene chiesto")
    void schedaBranoConGeneri() {
        when(integrazioneAPI.recuperaInfoBrano("67238735")).thenReturn(brano("6575789", List.of("Funk")));

        assertEquals(List.of("Funk"), catalogo.consultaInfoBrano("67238735").generi());
        verify(integrazioneAPI, never()).recuperaInfoAlbum(any());
    }

    @Test
    @DisplayName("Scheda brano senza album: restituito cosi' com'e'")
    void schedaBranoSenzaAlbum() {
        when(integrazioneAPI.recuperaInfoBrano("67238735")).thenReturn(brano(null, List.of()));

        assertNull(catalogo.consultaInfoBrano("67238735").idApiAlbum());
        verify(integrazioneAPI, never()).recuperaInfoAlbum(any());
    }

    @Test
    @DisplayName("Anteprima: URL dal servizio esterno")
    void anteprima() {
        when(integrazioneAPI.recuperaAnteprima("67238735")).thenReturn("https://cdn/anteprima.mp3");

        assertEquals("https://cdn/anteprima.mp3", catalogo.ascoltaAnteprima("67238735"));
    }

    // ---------- ottieniOCrea

    @Test
    @DisplayName("ottieniOCrea: album gia' nel database, nessuna chiamata esterna")
    void ottieniAlbumEsistente() {
        Album ram = new Album(6575789L);
        when(albumDAO.findById(6575789L)).thenReturn(Optional.of(ram));

        assertSame(ram, catalogo.ottieniOCrea(TipoContenuto.ALBUM, "6575789"));
        verifyNoInteractions(integrazioneAPI);
        verify(albumDAO, never()).save(any());
    }

    @ParameterizedTest(name = "ottieniOCrea: {0} nuovo, verificato sul servizio esterno e salvato")
    @EnumSource(TipoContenuto.class)
    void ottieniOCreaNuovo(TipoContenuto tipo) {
        lenient().when(artistaDAO.findById(27L)).thenReturn(Optional.empty());
        lenient().when(albumDAO.findById(27L)).thenReturn(Optional.empty());
        lenient().when(branoDAO.findById(27L)).thenReturn(Optional.empty());
        lenient().when(artistaDAO.save(any(Artista.class))).thenAnswer(inv -> inv.getArgument(0));
        lenient().when(albumDAO.save(any(Album.class))).thenAnswer(inv -> inv.getArgument(0));
        lenient().when(branoDAO.save(any(Brano.class))).thenAnswer(inv -> inv.getArgument(0));

        ContenutoAPI c = catalogo.ottieniOCrea(tipo, "27");

        assertEquals(tipo, c.getTipo());
        assertEquals(27L, c.getIdApi());
        switch (tipo) {
            case ARTISTA -> verify(integrazioneAPI).recuperaInfoArtista("27");
            case ALBUM -> verify(integrazioneAPI).recuperaInfoAlbum("27");
            case BRANO -> verify(integrazioneAPI).recuperaInfoBrano("27");
        }
    }

    @Test
    @DisplayName("ottieniOCrea: id inesistente sul servizio esterno, niente salvataggio")
    void ottieniOCreaInesistente() {
        when(branoDAO.findById(999L)).thenReturn(Optional.empty());
        when(integrazioneAPI.recuperaInfoBrano("999")).thenThrow(new RisorsaNonTrovataException("non trovato"));

        assertThrows(RisorsaNonTrovataException.class, () -> catalogo.ottieniOCrea(TipoContenuto.BRANO, "999"));
        verify(branoDAO, never()).save(any());
    }

    @Test
    @DisplayName("Pulizia: artisti, album e brani non piu' usati vengono eliminati")
    void eliminaInutilizzati() {
        catalogo.eliminaContenutiInutilizzati();

        verify(artistaDAO).eliminaInutilizzati();
        verify(albumDAO).eliminaInutilizzati();
        verify(branoDAO).eliminaInutilizzati();
    }

    // ---------- descriviContenuto

    @ParameterizedTest(name = "descriviContenuto: {0} con titolo e immagine")
    @EnumSource(TipoContenuto.class)
    void descrivi(TipoContenuto tipo) {
        lenient().when(integrazioneAPI.recuperaInfoArtista("27")).thenReturn(new ArtistaDto("27", "Daft Punk", "img", List.of(), List.of()));
        lenient().when(integrazioneAPI.recuperaInfoAlbum("27")).thenReturn(album(List.of()));
        lenient().when(integrazioneAPI.recuperaInfoBrano("27")).thenReturn(brano("6575789", List.of()));

        ContenutoDto d = catalogo.descriviContenuto(tipo, "27");

        assertEquals(tipo, d.tipo());
        assertNotEquals("Contenuto non disponibile", d.titolo());
    }

    @Test
    @DisplayName("descriviContenuto: la seconda volta usa la memoria, senza richiamare il servizio")
    void descriviUsaCache() {
        when(integrazioneAPI.recuperaInfoAlbum("6575789")).thenReturn(album(List.of()));

        catalogo.descriviContenuto(TipoContenuto.ALBUM, "6575789");
        catalogo.descriviContenuto(new Album(6575789L));

        verify(integrazioneAPI, times(1)).recuperaInfoAlbum("6575789");
    }

    @Test
    @DisplayName("descriviContenuto con servizio esterno giu': 'Contenuto non disponibile', poi si riprova")
    void descriviServizioGiu() {
        when(integrazioneAPI.recuperaInfoAlbum("6575789"))
                .thenThrow(new ServizioEsternoNonDisponibileException("timeout", null))
                .thenReturn(album(List.of()));

        assertEquals("Contenuto non disponibile", catalogo.descriviContenuto(TipoContenuto.ALBUM, "6575789").titolo());
        assertEquals("Random Access Memories", catalogo.descriviContenuto(TipoContenuto.ALBUM, "6575789").titolo());
    }
}
