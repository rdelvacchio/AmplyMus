package it.amplymus.account.dto;

/** Dati pubblici di un utente, da mostrare nelle pagine (mai email o password). */
public record UtenteDto(
        Long id,
        String username,
        String bio,
        String immagine,
        boolean verificato
) { }
