package it.amplymus.integrazioneapi.deezer;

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
    void recuperaInfoAlbumTraduceIlJsonDiDeezer() {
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
    void recuperaInfoBranoLeggeArtistaEAlbum() {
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
    void idInesistenteDiventaRisorsaNonTrovata() {
        // Deezer risponde 200 OK ma con un oggetto "error" (codice 800 = nessun dato)
        deezerFinto.expect(requestTo("https://api.deezer.com/album/999999999")).andRespond(withSuccess("""
                {"error":{"type":"DataException","message":"no data","code":800}}
                """, MediaType.APPLICATION_JSON));

        assertThrows(RisorsaNonTrovataException.class, () -> adapter.recuperaInfoAlbum("999999999"));
    }

    @Test
    void deezerGiuDiventaServizioNonDisponibile() {
        deezerFinto.expect(requestTo("https://api.deezer.com/track/1")).andRespond(withStatus(HttpStatus.SERVICE_UNAVAILABLE));

        assertThrows(ServizioEsternoNonDisponibileException.class, () -> adapter.recuperaInfoBrano("1"));
    }

    @Test
    void altroErroreDeezerDiventaServizioNonDisponibile() {
        deezerFinto.expect(requestTo("https://api.deezer.com/track/1")).andRespond(withSuccess("""
                {"error":{"type":"Exception","message":"Quota limit exceeded","code":4}}
                """, MediaType.APPLICATION_JSON));

        assertThrows(ServizioEsternoNonDisponibileException.class, () -> adapter.recuperaInfoBrano("1"));
    }
}
