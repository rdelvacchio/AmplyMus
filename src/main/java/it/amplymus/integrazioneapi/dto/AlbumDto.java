package it.amplymus.integrazioneapi.dto;

import java.util.List;

public record AlbumDto(String idApi, String titolo, String copertinaUrl,
                       String idApiArtista, String nomeArtista,
                       List<String> generi, List<BranoDto> brani) { }
