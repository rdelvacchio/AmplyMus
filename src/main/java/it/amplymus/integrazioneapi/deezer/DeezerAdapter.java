package it.amplymus.integrazioneapi.deezer;

import it.amplymus.common.exception.RisorsaNonTrovataException;
import it.amplymus.common.exception.ServizioEsternoNonDisponibileException;
import it.amplymus.integrazioneapi.service.IntegrazioneAPIService;
import it.amplymus.integrazioneapi.dto.AlbumDto;
import it.amplymus.integrazioneapi.dto.ArtistaDto;
import it.amplymus.integrazioneapi.dto.BranoDto;
import it.amplymus.integrazioneapi.dto.RisultatiRicercaDto;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.util.List;
import java.util.function.Supplier;

/**
 * ADAPTER (pattern Adapter): implementa IntegrazioneAPIService (Target) chiamando l'API REST
 * di Deezer (Adaptee) e traducendo il suo JSON nei DTO del sistema. Nessuna classe fuori da questo
 * package conosce Deezer: per cambiare fornitore basta scrivere un altro Adapter.
 *
 * Traduce anche gli errori:
 *  - id inesistente (Deezer: error.code 800)       -> RisorsaNonTrovataException      -> pagina 404
 *  - timeout, rete giu', HTTP 5xx, quota superata -> ServizioEsternoNonDisponibileException -> pagina 503
 */
@Service
public class DeezerAdapter implements IntegrazioneAPIService {

    /** Quanti risultati chiedere per ogni categoria nella ricerca. */
    private static final int LIMITE_RICERCA = 8;

    private final RestClient deezer;

    public DeezerAdapter(RestClient deezerRestClient) {
        this.deezer = deezerRestClient;
    }

    // ------------------------------------------------------------------ Target: IntegrazioneAPIService

    @Override
    public RisultatiRicercaDto cercaContenuti(String testo) {
        DeezerLista<DeezerArtist> artisti = chiama(() -> deezer.get()
                .uri(u -> u.path("/search/artist").queryParam("q", testo).queryParam("limit", LIMITE_RICERCA).build())
                .retrieve().body(new ParameterizedTypeReference<DeezerLista<DeezerArtist>>() { }));
        DeezerLista<DeezerAlbum> album = chiama(() -> deezer.get()
                .uri(u -> u.path("/search/album").queryParam("q", testo).queryParam("limit", LIMITE_RICERCA).build())
                .retrieve().body(new ParameterizedTypeReference<DeezerLista<DeezerAlbum>>() { }));
        DeezerLista<DeezerTrack> brani = chiama(() -> deezer.get()
                .uri(u -> u.path("/search/track").queryParam("q", testo).queryParam("limit", LIMITE_RICERCA).build())
                .retrieve().body(new ParameterizedTypeReference<DeezerLista<DeezerTrack>>() { }));
        controllaErrore(artisti.error(), testo);
        controllaErrore(album.error(), testo);
        controllaErrore(brani.error(), testo);

        return new RisultatiRicercaDto(
                artisti.elementi().stream().map(a -> versoArtista(a, List.of(), List.of())).toList(),
                album.elementi().stream().map(a -> versoAlbum(a, List.of())).toList(),
                brani.elementi().stream().map(this::versoBrano).toList());
    }

    @Override
    public ArtistaDto recuperaInfoArtista(String idApi) {
        DeezerArtist artista = chiama(() -> deezer.get().uri("/artist/{id}", idApi).retrieve().body(DeezerArtist.class));
        controllaErrore(artista.error(), "artista " + idApi);

        DeezerLista<DeezerAlbum> discografia = chiama(() -> deezer.get()
                .uri(u -> u.path("/artist/{id}/albums").queryParam("limit", 50).build(idApi))
                .retrieve().body(new ParameterizedTypeReference<DeezerLista<DeezerAlbum>>() { }));
        controllaErrore(discografia.error(), "discografia " + idApi);

        // Deezer non da' i generi di un artista: usiamo quelli del suo primo album (una chiamata in piu')
        List<String> generi = discografia.elementi().isEmpty()
                ? List.of()
                : recuperaInfoAlbum(String.valueOf(discografia.elementi().get(0).id())).generi();

        List<AlbumDto> album = discografia.elementi().stream()
                .map(a -> new AlbumDto(String.valueOf(a.id()), a.title(), a.coverBig(),
                        String.valueOf(artista.id()), artista.name(), List.of(), List.of()))
                .toList();
        return versoArtista(artista, generi, album);
    }

    @Override
    public AlbumDto recuperaInfoAlbum(String idApi) {
        DeezerAlbum album = chiama(() -> deezer.get().uri("/album/{id}", idApi).retrieve().body(DeezerAlbum.class));
        controllaErrore(album.error(), "album " + idApi);
        List<String> generi = album.genres() == null ? List.of()
                : album.genres().elementi().stream().map(DeezerAlbum.DeezerGenere::name).toList();
        return versoAlbum(album, generi);
    }

    @Override
    public BranoDto recuperaInfoBrano(String idApi) {
        DeezerTrack brano = chiama(() -> deezer.get().uri("/track/{id}", idApi).retrieve().body(DeezerTrack.class));
        controllaErrore(brano.error(), "brano " + idApi);
        return versoBrano(brano);
    }

    @Override
    public String recuperaAnteprima(String idApiBrano) {
        // L'URL mp3 di Deezer scade dopo pochi minuti: va chiesto ogni volta, mai salvato.
        return recuperaInfoBrano(idApiBrano).anteprimaUrl();
    }

    // ------------------------------------------------------------------ conversioni JSON Deezer -> DTO

    private ArtistaDto versoArtista(DeezerArtist a, List<String> generi, List<AlbumDto> discografia) {
        return new ArtistaDto(String.valueOf(a.id()), a.name(), a.pictureBig(), generi, discografia);
    }

    private AlbumDto versoAlbum(DeezerAlbum a, List<String> generi) {
        String idArtista = a.artist() == null ? null : String.valueOf(a.artist().id());
        String nomeArtista = a.artist() == null ? null : a.artist().name();
        List<BranoDto> brani = a.tracks() == null ? List.of() : a.tracks().elementi().stream()
                .map(t -> new BranoDto(String.valueOf(t.id()), titolo(t), idArtista(t, idArtista), nomeArtista(t, nomeArtista),
                        String.valueOf(a.id()), a.title(), a.coverBig(), durata(t), t.preview(), generi))
                .toList();
        return new AlbumDto(String.valueOf(a.id()), a.title(), a.coverBig(), idArtista, nomeArtista, generi, brani);
    }

    private BranoDto versoBrano(DeezerTrack t) {
        return new BranoDto(String.valueOf(t.id()), titolo(t),
                t.artist() == null ? null : String.valueOf(t.artist().id()),
                t.artist() == null ? null : t.artist().name(),
                t.album() == null ? null : String.valueOf(t.album().id()),
                t.album() == null ? null : t.album().title(),
                t.album() == null ? null : t.album().coverBig(),
                durata(t), t.preview(), List.of());
    }

    /** "Dreams" invece di "Dreams (2004 Remaster)". */
    private static String titolo(DeezerTrack t) {
        return t.titleShort() != null && !t.titleShort().isBlank() ? t.titleShort() : t.title();
    }

    private static int durata(DeezerTrack t) {
        return t.duration() == null ? 0 : t.duration();
    }

    private static String idArtista(DeezerTrack t, String predefinito) {
        return t.artist() != null ? String.valueOf(t.artist().id()) : predefinito;
    }

    private static String nomeArtista(DeezerTrack t, String predefinito) {
        return t.artist() != null && t.artist().name() != null ? t.artist().name() : predefinito;
    }

    // ------------------------------------------------------------------ gestione errori

    /** Esegue la chiamata HTTP e trasforma i problemi di rete in ServizioEsternoNonDisponibileException. */
    private <T> T chiama(Supplier<T> chiamata) {
        try {
            T risposta = chiamata.get();
            if (risposta == null) {
                throw new ServizioEsternoNonDisponibileException("Risposta vuota da Deezer", null);
            }
            return risposta;
        } catch (RestClientException e) {         // timeout, connessione rifiutata, HTTP 4xx/5xx, JSON illeggibile
            throw new ServizioEsternoNonDisponibileException("Deezer non raggiungibile", e);
        }
    }

    private static void controllaErrore(DeezerErrore errore, String cosa) {
        if (errore == null) return;
        if (errore.code() == DeezerErrore.NESSUN_DATO) {
            throw new RisorsaNonTrovataException("Contenuto non trovato: " + cosa);
        }
        throw new ServizioEsternoNonDisponibileException("Errore Deezer " + errore.code() + ": " + errore.message(), null);
    }
}
