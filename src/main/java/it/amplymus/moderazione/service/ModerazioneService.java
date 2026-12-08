package it.amplymus.moderazione.service;

import it.amplymus.social.dto.SegnalazioneDto;
import it.amplymus.verificato.dto.RichiestaVerificaDto;

import java.util.List;

/**
 * Area riservata agli amministratori. Non ha entity ne' DAO propri: e' una Facade che delega
 * ad AccountService, RecensioniService, SocialService e VerificatoService.
 * Accesso e uscita dall'area riservata li gestisce Spring Security (/admin/** solo ROLE_ADMIN).
 */
public interface ModerazioneService {

    /** Rimuove un utente con tutti i suoi contenuti. Gli amministratori non si possono rimuovere. */
    void rimuoviUtente(String username);

    /** Rimuove una recensione con like, commenti e segnalazioni. */
    void rimuoviRecensione(Long idRecensione);

    void rimuoviCommento(Long idCommento);

    List<SegnalazioneDto> consultaSegnalazioni();

    /** Archivia la segnalazione senza toccare il contenuto. */
    void rimuoviSegnalazione(Long idSegnalazione);

    List<RichiestaVerificaDto> consultaRichiesteVerifica();

    void approvaVerifica(Long idRichiesta);

    void rifiutaVerifica(Long idRichiesta);
}
