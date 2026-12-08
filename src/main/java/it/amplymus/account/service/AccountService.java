package it.amplymus.account.service;

import it.amplymus.account.dto.ModificaProfiloForm;
import it.amplymus.account.dto.RegistrazioneForm;
import it.amplymus.account.dto.UtenteDto;
import it.amplymus.account.model.Utente;

import java.util.List;

/**
 * Gestione degli account.
 * Login e logout non compaiono qui: li esegue Spring Security, che carica l'utente con UtenteDetailsService.
 */
public interface AccountService {

    /**
     * Registrazione di un nuovo utente.
     * @throws it.amplymus.common.exception.OperazioneNonConsentitaException username o email gia' in uso,
     *         password e conferma diverse
     */
    UtenteDto registra(RegistrazioneForm form);

    /**
     * Modifica del profilo dell'utente autenticato.
     * @throws it.amplymus.common.exception.OperazioneNonConsentitaException email gia' usata da un altro utente
     */
    UtenteDto modificaProfilo(String username, ModificaProfiloForm form);

    /** Eliminazione del proprio account con tutti i contenuti (ON DELETE CASCADE nel database). */
    void eliminaAccount(String username);

    /** Ricerca utenti per parte dello username. */
    List<UtenteDto> cercaPerUsername(String testo);

    /** Rende un utente verificato (o lo toglie). */
    void impostaVerificato(Long idUtente, boolean verificato);

    UtenteDto trovaPerUsername(String username);

    /**
     * Restituisce l'entity: serve agli altri service per creare associazioni
     * (autore di una recensione, utenti seguiti...) dentro la stessa transazione.
     */
    Utente trovaEntita(String username);

    // --- follow (i dati stanno nella tabella follow, che appartiene all'utente) ---

    long contaFollower(String username);

    long contaSeguiti(String username);

    /** follower segue seguito? */
    boolean segue(String follower, String seguito);
}
