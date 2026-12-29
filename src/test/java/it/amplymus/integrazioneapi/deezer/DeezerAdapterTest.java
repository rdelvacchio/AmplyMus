package it.amplymus.integrazioneapi.deezer;

import static org.hamcrest.Matchers.startsWith;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import it.amplymus.integrazioneapi.dto.RisultatiRicercaDto;
import it.amplymus.integrazioneapi.dto.ArtistaDto;
import it.amplymus.common.exception.RisorsaNonTrovataException;
import it.amplymus.common.exception.ServizioEsternoNonDisponibileException;
import it.amplymus.integrazioneapi.dto.AlbumDto;
import it.amplymus.integrazioneapi.dto.BranoDto;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

/**
 * Test di unita' dell'Adapter: Deezer NON viene chiamato davvero.
 * MockRestServiceServer finge di essere Deezer e risponde con JSON copiati da risposte reali.
 */
class DeezerAdapterTest {

    private MockRestServiceServer deezerFinto;
    private DeezerAdapter adapter;

    @BeforeEach
    void prepara() {
        RestClient.Builder builder = RestClient.builder().baseUrl("https://api.deezer.com");
        deezerFinto = MockRestServiceServer.bindTo(builder).build();
        adapter = new DeezerAdapter(builder.build());
    }

    @Test
    void infoAlbum() {
        deezerFinto.expect(requestTo("https://api.deezer.com/album/6237061")).andRespond(withSuccess("""
                {"id":6237061,"title":"Rumours",
                 "cover_big":"https://cdn-images.dzcdn.net/images/cover/9732751ce91d786dcf30069853697078/500x500-000000-80-0-0.jpg",
                 "genres":{"data":[{"id":152,"name":"Rock"}]},
                 "artist":{"id":169,"name":"Fleetwood Mac"},
                 "tracks":{"data":[
                   {"id":63480986,"title":"Second Hand News (2004 Remaster)","title_short":"Second Hand News","duration":176,"preview":"https://x/1.mp3"},
                   {"id":63480987,"title":"Dreams","title_short":"Dreams","duration":257,"preview":"https://x/2.mp3"}]}}
                """, MediaType.APPLICATION_JSON));

        AlbumDto album = adapter.recuperaInfoAlbum("6237061");

        assertEquals("Rumours", album.titolo());
        assertEquals("169", album.idApiArtista());
        assertEquals("Fleetwood Mac", album.nomeArtista());
        assertEquals(java.util.List.of("Rock"), album.generi());
        assertEquals(2, album.brani().size());
        BranoDto primo = album.brani().get(0);
        assertEquals("Second Hand News", primo.titolo());       // title_short, senza "(2004 Remaster)"
        assertEquals(176, primo.durataSecondi());
        assertEquals("Fleetwood Mac", primo.nomeArtista());
        deezerFinto.verify();
    }

    @Test
    void infoBrano() {
        deezerFinto.expect(requestTo("https://api.deezer.com/track/63480987")).andRespond(withSuccess("""
                {"id":63480987,"title":"Dreams","title_short":"Dreams","duration":257,"preview":"https://x/2.mp3",
                 "artist":{"id":169,"name":"Fleetwood Mac"},"album":{"id":6237061,"title":"Rumours"}}
                """, MediaType.APPLICATION_JSON));

        BranoDto brano = adapter.recuperaInfoBrano("63480987");

        assertEquals("Dreams", brano.titolo());
        assertEquals("6237061", brano.idApiAlbum());
        assertEquals("Rumours", brano.titoloAlbum());
        assertEquals("https://x/2.mp3", brano.anteprimaUrl());
    }

    @Test
    void idInesistente() {
        // Deezer risponde 200 OK ma con un oggetto "error" (codice 800 = nessun dato)
        deezerFinto.expect(requestTo("https://api.deezer.com/album/999999999")).andRespond(withSuccess("""
                {"error":{"type":"DataException","message":"no data","code":800}}
                """, MediaType.APPLICATION_JSON));

        assertThrows(RisorsaNonTrovataException.class, () -> adapter.recuperaInfoAlbum("999999999"));
    }

    @Test
    void deezerGiu() {
        deezerFinto.expect(requestTo("https://api.deezer.com/track/1")).andRespond(withStatus(HttpStatus.SERVICE_UNAVAILABLE));

        assertThrows(ServizioEsternoNonDisponibileException.class, () -> adapter.recuperaInfoBrano("1"));
    }

    @Test
    void erroreGenerico() {
        deezerFinto.expect(requestTo("https://api.deezer.com/track/1")).andRespond(withSuccess("""
                {"error":{"type":"Exception","message":"Quota limit exceeded","code":4}}
                """, MediaType.APPLICATION_JSON));

        assertThrows(ServizioEsternoNonDisponibileException.class, () -> adapter.recuperaInfoBrano("1"));
    }

    @Test
    @DisplayName("Ricerca: tre chiamate (artisti, album, brani) tradotte nei DTO")
    void ricercaOk() {
        deezerFinto.expect(requestTo(startsWith("https://api.deezer.com/search/artist?q=daft"))).andRespond(withSuccess("""
                {"data":[{"id":27,"name":"Daft Punk","picture_big":"https://x/dp.jpg"}],"total":1}
                """, MediaType.APPLICATION_JSON));
        deezerFinto.expect(requestTo(startsWith("https://api.deezer.com/search/album?q=daft"))).andRespond(withSuccess("""
                {"data":[{"id":6575789,"title":"Random Access Memories","artist":{"id":27,"name":"Daft Punk"}}]}
                """, MediaType.APPLICATION_JSON));
        deezerFinto.expect(requestTo(startsWith("https://api.deezer.com/search/track?q=daft"))).andRespond(withSuccess("""
                {"data":[{"id":67238735,"title":"Get Lucky (Radio Edit)","title_short":"Get Lucky","duration":248,
                          "artist":{"id":27,"name":"Daft Punk"},"album":{"id":6575789,"title":"Random Access Memories"}}]}
                """, MediaType.APPLICATION_JSON));

        RisultatiRicercaDto r = adapter.cercaContenuti("daft");

        assertEquals("Daft Punk", r.artisti().get(0).nome());
        assertEquals("https://x/dp.jpg", r.artisti().get(0).immagineUrl());
        assertEquals("Random Access Memories", r.album().get(0).titolo());
        assertEquals("Get Lucky", r.brani().get(0).titolo());
        assertEquals("6575789", r.brani().get(0).idApiAlbum());
        deezerFinto.verify();
    }

    @Test
    @DisplayName("Ricerca senza risultati: liste vuote (campo data assente)")
    void ricercaVuota() {
        deezerFinto.expect(requestTo(startsWith("https://api.deezer.com/search/artist"))).andRespond(withSuccess("{\"total\":0}", MediaType.APPLICATION_JSON));
        deezerFinto.expect(requestTo(startsWith("https://api.deezer.com/search/album"))).andRespond(withSuccess("{\"data\":[]}", MediaType.APPLICATION_JSON));
        deezerFinto.expect(requestTo(startsWith("https://api.deezer.com/search/track"))).andRespond(withSuccess("{\"data\":[]}", MediaType.APPLICATION_JSON));

        assertTrue(adapter.cercaContenuti("zzzz").vuoto());
    }

    @Test
    @DisplayName("Ricerca con errore di quota nella risposta: servizio non disponibile")
    void ricercaConErrore() {
        deezerFinto.expect(requestTo(startsWith("https://api.deezer.com/search/artist"))).andRespond(withSuccess(
                "{\"error\":{\"type\":\"Exception\",\"message\":\"Quota\",\"code\":4}}", MediaType.APPLICATION_JSON));
        deezerFinto.expect(requestTo(startsWith("https://api.deezer.com/search/album"))).andRespond(withSuccess("{\"data\":[]}", MediaType.APPLICATION_JSON));
        deezerFinto.expect(requestTo(startsWith("https://api.deezer.com/search/track"))).andRespond(withSuccess("{\"data\":[]}", MediaType.APPLICATION_JSON));

        assertThrows(ServizioEsternoNonDisponibileException.class, () -> adapter.cercaContenuti("daft"));
    }

    @Test
    @DisplayName("Scheda artista: discografia e generi presi dal primo album")
    void artistaConDiscografia() {
        deezerFinto.expect(requestTo("https://api.deezer.com/artist/27")).andRespond(withSuccess("""
                {"id":27,"name":"Daft Punk","picture_big":"https://x/dp.jpg"}
                """, MediaType.APPLICATION_JSON));
        deezerFinto.expect(requestTo(startsWith("https://api.deezer.com/artist/27/albums"))).andRespond(withSuccess("""
                {"data":[{"id":6575789,"title":"Random Access Memories","cover_big":"https://x/ram.jpg"},
                         {"id":302127,"title":"Discovery"}]}
                """, MediaType.APPLICATION_JSON));
        deezerFinto.expect(requestTo("https://api.deezer.com/album/6575789")).andRespond(withSuccess("""
                {"id":6575789,"title":"Random Access Memories","genres":{"data":[{"id":113,"name":"Dance"}]}}
                """, MediaType.APPLICATION_JSON));

        ArtistaDto a = adapter.recuperaInfoArtista("27");

        assertEquals("Daft Punk", a.nome());
        assertEquals(List.of("Dance"), a.generi());
        assertEquals(2, a.discografia().size());
        assertEquals("Daft Punk", a.discografia().get(1).nomeArtista());
        deezerFinto.verify();
    }

    @Test
    @DisplayName("Scheda artista senza album: nessun genere e nessuna chiamata in piu'")
    void artistaSenzaDiscografia() {
        deezerFinto.expect(requestTo("https://api.deezer.com/artist/5")).andRespond(withSuccess("{\"id\":5,\"name\":\"Nuovo\"}", MediaType.APPLICATION_JSON));
        deezerFinto.expect(requestTo(startsWith("https://api.deezer.com/artist/5/albums"))).andRespond(withSuccess("{\"data\":[]}", MediaType.APPLICATION_JSON));

        ArtistaDto a = adapter.recuperaInfoArtista("5");

        assertTrue(a.generi().isEmpty());
        assertTrue(a.discografia().isEmpty());
        deezerFinto.verify();
    }

    @Test
    @DisplayName("Artista inesistente: risorsa non trovata")
    void artistaInesistente() {
        deezerFinto.expect(requestTo("https://api.deezer.com/artist/999")).andRespond(withSuccess(
                "{\"error\":{\"type\":\"DataException\",\"message\":\"no data\",\"code\":800}}", MediaType.APPLICATION_JSON));

        assertThrows(RisorsaNonTrovataException.class, () -> adapter.recuperaInfoArtista("999"));
    }

    @Test
    @DisplayName("Album senza artista, generi e brani: campi vuoti, nessun errore")
    void albumMinimo() {
        deezerFinto.expect(requestTo("https://api.deezer.com/album/1")).andRespond(withSuccess(
                "{\"id\":1,\"title\":\"Senza dati\"}", MediaType.APPLICATION_JSON));

        AlbumDto a = adapter.recuperaInfoAlbum("1");

        assertNull(a.nomeArtista());
        assertTrue(a.generi().isEmpty());
        assertTrue(a.brani().isEmpty());
    }

    @Test
    @DisplayName("Brano di un album con artista diverso dall'album (featuring): vince quello del brano")
    void albumConBranoFeaturing() {
        deezerFinto.expect(requestTo("https://api.deezer.com/album/2")).andRespond(withSuccess("""
                {"id":2,"title":"Compilation","artist":{"id":1,"name":"Vari"},
                 "tracks":{"data":[{"id":10,"title":"Canzone","title_short":"","artist":{"id":7,"name":"Ospite"}},
                                   {"id":11,"title":"Altra","artist":{"id":8}}]}}
                """, MediaType.APPLICATION_JSON));

        AlbumDto a = adapter.recuperaInfoAlbum("2");

        assertEquals("Canzone", a.brani().get(0).titolo());          // title_short vuoto: si usa title
        assertEquals("Ospite", a.brani().get(0).nomeArtista());
        assertEquals("8", a.brani().get(1).idApiArtista());
        assertEquals("Vari", a.brani().get(1).nomeArtista());          // nome mancante: quello dell'album
        assertEquals(0, a.brani().get(1).durataSecondi());             // durata mancante: 0
    }

    @Test
    @DisplayName("Brano senza artista e senza album: campi null")
    void branoMinimo() {
        deezerFinto.expect(requestTo("https://api.deezer.com/track/3")).andRespond(withSuccess(
                "{\"id\":3,\"title\":\"Solo titolo\"}", MediaType.APPLICATION_JSON));

        BranoDto b = adapter.recuperaInfoBrano("3");

        assertNull(b.nomeArtista());
        assertNull(b.idApiAlbum());
        assertEquals("Solo titolo", b.titolo());
    }

    @Test
    @DisplayName("Anteprima: URL mp3 chiesto ogni volta al servizio")
    void anteprima() {
        deezerFinto.expect(requestTo("https://api.deezer.com/track/63480987")).andRespond(withSuccess(
                "{\"id\":63480987,\"title\":\"Dreams\",\"preview\":\"https://x/2.mp3\"}", MediaType.APPLICATION_JSON));

        assertEquals("https://x/2.mp3", adapter.recuperaAnteprima("63480987"));
    }

    @Test
    @DisplayName("Risposta vuota: servizio non disponibile")
    void rispostaVuota() {
        deezerFinto.expect(requestTo("https://api.deezer.com/track/4")).andRespond(withSuccess("", MediaType.APPLICATION_JSON));

        assertThrows(ServizioEsternoNonDisponibileException.class, () -> adapter.recuperaInfoBrano("4"));
    }
}
