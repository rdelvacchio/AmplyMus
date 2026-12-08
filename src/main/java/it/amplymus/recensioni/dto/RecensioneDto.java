package it.amplymus.recensioni.dto;

import it.amplymus.catalogo.dto.ContenutoDto;

import java.time.LocalDateTime;

/** Recensione pronta per la vista. autoreVerificato serve al badge. */
public record RecensioneDto(
        Long id,
        String titolo,
        String testo,
        int valutazione,
        LocalDateTime data,
        String autoreUsername,
        boolean autoreVerificato,
        ContenutoDto contenuto,
        long numeroLike,
        long numeroCommenti,
        boolean likeDaUtenteCorrente
) { }
