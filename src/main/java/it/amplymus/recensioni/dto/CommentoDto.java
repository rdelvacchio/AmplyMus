package it.amplymus.recensioni.dto;

import java.time.LocalDateTime;

public record CommentoDto(Long id, String testo, LocalDateTime data,
                          String autoreUsername, boolean autoreVerificato) { }
