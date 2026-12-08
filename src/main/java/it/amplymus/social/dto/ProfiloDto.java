package it.amplymus.social.dto;

import it.amplymus.account.dto.UtenteDto;
import it.amplymus.recensioni.dto.RecensioneDto;

import java.util.List;

/** Consultazione profilo: dati dell'utente, sue recensioni, contatori e stato del follow. */
public record ProfiloDto(
        UtenteDto utente,
        List<RecensioneDto> recensioni,
        long numeroFollower,
        long numeroSeguiti,
        boolean seguitoDaUtenteCorrente,
        boolean profiloProprio
) { }
