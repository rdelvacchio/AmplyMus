package it.amplymus.integrazioneapi.deezer;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * JSON grezzo di un album Deezer (GET /album/{id}, /search/album, /artist/{id}/albums, campo "album" dei brani).
 * genres e tracks ci sono solo nel dettaglio (/album/{id}); negli elenchi arrivano null.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record DeezerAlbum(Long id,
                          String title,
                          @JsonProperty("cover_big") String coverBig,
                          DeezerArtist artist,
                          DeezerLista<DeezerGenere> genres,
                          DeezerLista<DeezerTrack> tracks,
                          DeezerErrore error) {

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record DeezerGenere(Long id, String name) { }
}
