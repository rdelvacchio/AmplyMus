package it.amplymus.integrazioneapi.dto;

import java.util.List;

/** Artista in forma indipendente da Deezer: se un giorno si cambia API, questi record restano uguali. */
public record ArtistaDto(String idApi, String nome, String immagineUrl, List<String> generi, List<AlbumDto> discografia) { }
