package it.amplymus.integrazioneapi.deezer;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

/** JSON grezzo di un artista Deezer (GET /artist/{id}, /search/artist, campo "artist" di brani e album). */
@JsonIgnoreProperties(ignoreUnknown = true)
public record DeezerArtist(Long id,
                           String name,
                           @JsonProperty("picture_big") String pictureBig,
                           DeezerErrore error) { }
