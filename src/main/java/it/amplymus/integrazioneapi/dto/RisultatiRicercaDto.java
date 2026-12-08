package it.amplymus.integrazioneapi.dto;

import java.util.List;

public record RisultatiRicercaDto(List<ArtistaDto> artisti, List<AlbumDto> album, List<BranoDto> brani) {
    public boolean vuoto() {
        return artisti.isEmpty() && album.isEmpty() && brani.isEmpty();
    }
}
