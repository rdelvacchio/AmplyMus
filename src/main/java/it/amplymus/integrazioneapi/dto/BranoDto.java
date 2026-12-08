package it.amplymus.integrazioneapi.dto;

import java.util.List;

/** Brano in forma indipendente da Deezer. copertinaUrl e' la copertina del suo album. */
public record BranoDto(String idApi, String titolo,
                       String idApiArtista, String nomeArtista,
                       String idApiAlbum, String titoloAlbum, String copertinaUrl,
                       int durataSecondi, String anteprimaUrl, List<String> generi) { }
