package it.amplymus.moderazione.service;

import it.amplymus.social.dto.SegnalazioneDto;
import it.amplymus.verificato.dto.RichiestaVerificaDto;
import java.util.List;

/**
 * Area riservata agli amministratori. Non ha entity ne' DAO propri: e' una Facade che delega
 * ad AccountService, RecensioniService, SocialService e VerificatoService.
 * Accesso e uscita dall'area riservata li gestisce Spring Security (/admin/** solo ROLE_ADMIN).
 * Precondizione comune a tutti i metodi: il chiamante ha il ruolo ADMIN, altrimenti
 * Spring Security lancia AuthorizationDeniedException e non succede niente.
 */
public interface ModerazioneService {

    /**
     * Rimuove un utente con tutti i suoi contenuti.
     *
     * @pre esiste l'utente e non e' amministratore
     * @post come AccountService.eliminaAccount: l'utente e i suoi contenuti non esistono piu'
     * @throws it.amplymus.common.exception.OperazioneNonConsentitaException se l'utente e' un amministratore
     * @throws it.amplymus.common.exception.RisorsaNonTrovataException se l'utente non esiste
     */
    void rimuoviUtente(String username);

    /**
     * Rimuove una recensione con like, commenti e segnalazioni.
     *
     * @pre esiste la recensione
     * @post come RecensioniService.rimuoviRecensione
     */
    void rimuoviRecensione(Long idRecensione);

    /**
     * Rimuove un commento con le sue segnalazioni.
     *
     * @pre esiste il commento
     * @post come SocialService.rimuoviCommento
     */
    void rimuoviCommento(Long idCommento);

    /**
     * Segnalazioni da valutare, dalla piu' recente.
     *
     * @post il database non cambia
     */
    List<SegnalazioneDto> consultaSegnalazioni();

    /**
     * Archivia la segnalazione senza toccare il contenuto.
     *
     * @pre esiste la segnalazione
     * @post la segnalazione non esiste piu'; il contenuto segnalato non cambia
     */
    void rimuoviSegnalazione(Long idSegnalazione);

    /**
     * Richieste di verifica in attesa, dalla piu' vecchia.
     *
     * @post lista vuota se non ci sono richieste; il database non cambia
     */
    List<RichiestaVerificaDto> consultaRichiesteVerifica();

    /**
     * Approva una richiesta di verifica (dopo la conferma dell'amministratore).
     *
     * @pre esiste la richiesta; il suo utente non e' amministratore
     * @post come VerificatoService.approvaRichiesta: utente verificato, richiesta non piu' in attesa
     */
    void approvaVerifica(Long idRichiesta);

    /**
     * Rifiuta una richiesta di verifica (dopo la conferma dell'amministratore).
     *
     * @pre esiste la richiesta
     * @post come VerificatoService.rifiutaRichiesta: richiesta non piu' in attesa, utente non verificato
     */
    void rifiutaVerifica(Long idRichiesta);
}
