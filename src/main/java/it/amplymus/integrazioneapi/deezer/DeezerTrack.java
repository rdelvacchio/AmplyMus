package it.amplymus.integrazioneapi.deezer;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * JSON "grezzo" di un brano Deezer (GET /track/{id}, elementi di /search/track e dei brani di un album).
 * Resta dentro il package deezer: DeezerAdapter lo converte in BranoDto.
 * ignoreUnknown = true: Deezer manda molti piu' campi di quelli che ci servono.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record DeezerTrack(Long id,
                          String title,
                          @JsonProperty("title_short") String titleShort,
                          Integer duration,
                          String preview,
                          DeezerArtist artist,
                          DeezerAlbum album,
                          DeezerErrore error) { }
