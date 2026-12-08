package it.amplymus.social.dto;

import java.time.LocalDateTime;

/**
 * Riga dell'elenco segnalazioni dell'area riservata.
 * @param tipoContenuto "RECENSIONE" oppure "COMMENTO"
 * @param idContenuto   id della recensione o del commento segnalato
 * @param idRecensione  recensione da aprire per vedere il contenuto nel suo contesto
 */
public record SegnalazioneDto(
        Long id,
        String motivo,
        LocalDateTime data,
        String autoreSegnalazione,
        String tipoContenuto,
        Long idContenuto,
        Long idRecensione,
        String testoContenuto,
        String autoreContenuto
) { }
