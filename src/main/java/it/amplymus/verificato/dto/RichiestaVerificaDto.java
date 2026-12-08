package it.amplymus.verificato.dto;

import java.time.LocalDateTime;

/** Riga dell'elenco richieste in attesa: username e motivazione. */
public record RichiestaVerificaDto(Long id, String username, String motivazione, LocalDateTime data) { }
